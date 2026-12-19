package com.snolred.cobblecasino.event;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.bank.GameTime;
import com.snolred.cobblecasino.bank.Rates;
import com.snolred.cobblecasino.bank.Zones;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** 카지노 구역 규칙(PvP·몹 스폰 차단), 예금 이자, 환율 회복, 더러운 칩 단속 */
public final class CasinoEvents {
    private CasinoEvents() {}

    /** 구역 안에서는 플레이어끼리 때릴 수 없다 */
    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player victim) || !(victim.level() instanceof ServerLevel level)) return;
        if (!(event.getSource().getEntity() instanceof Player attacker) || attacker == victim) return;
        if (Zones.inside(level, victim.blockPosition()) || Zones.inside(level, attacker.blockPosition())) {
            event.setCanceled(true);
        }
    }

    /** 구역 안에서는 몬스터가 저절로 생기지 않는다 */
    @SubscribeEvent
    public static void onSpawn(FinalizeSpawnEvent event) {
        Mob mob = event.getEntity();
        if (!(mob instanceof Enemy) || event.isSpawnCancelled()) return;
        if (!(event.getLevel().getLevel() instanceof ServerLevel level)) return;
        EntitySpawnReason r = event.getSpawnType();
        boolean natural = r == EntitySpawnReason.NATURAL || r == EntitySpawnReason.CHUNK_GENERATION || r == EntitySpawnReason.PATROL
                || r == EntitySpawnReason.REINFORCEMENT || r == EntitySpawnReason.EVENT;
        if (natural && Zones.inside(level, mob.blockPosition())) event.setSpawnCancelled(true);
    }

    private static long lastDay = -1;

    /** 하루에 한 번: 환율 회복, 게임 7일마다 예금 이자 */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 200 != 0) return;
        long day = GameTime.day(server);
        if (day == lastDay) return;
        lastDay = day;
        Rates.refresh(server);
        com.snolred.cobblecasino.bank.Loans.daily(server, day);
        com.snolred.cobblecasino.game.Perks.daily(server, day);
        BankData d = BankData.get(server);
        double rate = CasinoConfig.INTEREST.get();
        long cap = CasinoConfig.INTEREST_CAP.get();
        for (BankData.Account a : d.accounts.values()) {
            if (day - a.lastInterestDay < 7) continue;
            long periods = (day - a.lastInterestDay) / 7;
            a.lastInterestDay += periods * 7;
            long add = Math.min(cap, (long) Math.floor(a.balance * rate));
            if (add <= 0) continue;
            d.change(a, add, day, "예금 이자", "");
            d.mint(day, add);
            ServerPlayer p = server.getPlayerList().getPlayer(a.owner);
            if (p != null) p.sendSystemMessage(Component.literal("🏦 예금 이자 " + GameTime.fmt(add) + "칩이 들어왔어요").withStyle(ChatFormatting.GREEN));
        }
        d.setDirty();
    }

    /** 더러운 칩을 많이 들고 다니면 가끔 조사관이 일부를 압수한다 (설정에서 끌 수 있음) */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 6000 != 1200) return;
        if (!CasinoConfig.CRACKDOWN.get() || p.isCreative() || p.isSpectator()) return;
        long dirty = Chips.dirtyOn(p);
        if (dirty <= CasinoConfig.CRACKDOWN_OVER.get() || p.getRandom().nextInt(4) != 0) return;
        long take = Math.max(1, dirty / 10);
        if (Chips.take(p, take, true)) {
            var server = p.level().getServer();
            BankData.get(server).burn(GameTime.day(server), take);
            p.sendSystemMessage(Component.literal("🚨 조사관이 더러운 칩 " + GameTime.fmt(take) + "칩을 압수했어요. 쌓아 두지 말고 세탁소에 맡기세요")
                    .withStyle(ChatFormatting.RED));
        }
    }
}
