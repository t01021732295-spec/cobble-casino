package com.snolred.cobblecasino.event;

import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Loans;
import com.snolred.cobblecasino.bank.Zones;
import com.snolred.cobblecasino.entity.CollectorEntity;
import com.snolred.cobblecasino.game.PokerTable;
import com.snolred.cobblecasino.game.Sharks;
import com.snolred.cobblecasino.game.TableRound;
import com.snolred.cobblecasino.item.WarAxeItem;
import com.snolred.cobblecasino.menu.CasinoMenu;
import com.snolred.cobblecasino.registry.ModItems;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * 2단계 이벤트: 같이 하는 테이블 시계, 열린 테이블 화면 갱신, 사채 수금꾼 · 은행 추심, 뒷골목 무기 효과, 블랙 다이아몬드 빨간 카펫.
 */
public final class Phase2Events {
    private Phase2Events() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        TableRound.tickAll();
        PokerTable.tickAll();
        WarAxeItem.tick();
        if (server.getTickCount() % 5 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (p.containerMenu instanceof CasinoMenu m && m.live()) m.sync();
            }
        }
    }

    private static final Set<UUID> IN_ZONE = new HashSet<>();

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel level)) return;
        if (p.tickCount % 100 == 37 && !com.snolred.cobblecasino.game.Labor.active(p)) Sharks.tick(p);
        if (p.tickCount % 20 == 11) com.snolred.cobblecasino.game.Labor.tick(p);
        if (p.tickCount % 200 == 60) com.snolred.cobblecasino.game.GambleMode.tick(p);
        if (p.tickCount % 1200 == 600) Loans.collector(p);
        // 블랙 다이아몬드: 카지노 안 발밑 빨간 카펫, 들어올 때 서버 알림
        if (p.tickCount % 10 == 4) {
            BankData d = BankData.get(level.getServer());
            if (d.tierOf(p.getUUID()) < 10) {
                IN_ZONE.remove(p.getUUID());
                return;
            }
            boolean in = Zones.inside(level, p.blockPosition());
            if (in) {
                level.sendParticles(new DustParticleOptions(0xC8243A, 1.2F), p.getX(), p.getY() + 0.05, p.getZ(), 6, 0.35, 0.0, 0.35, 0.0);
                if (IN_ZONE.add(p.getUUID())) {
                    level.getServer().getPlayerList().broadcastSystemMessage(Component.literal("💎 블랙 다이아몬드 회원 " + p.getName().getString()
                            + " 님이 카지노에 들어왔어요").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), false);
                }
            } else {
                IN_ZONE.remove(p.getUUID());
            }
        }
    }

    private static boolean isWeapon(ItemStack s) {
        return s.is(ModItems.BAT.get()) || s.is(ModItems.NAILED_BAT.get()) || s.is(ModItems.WAR_AXE.get()) || s.is(ModItems.PISTOL.get());
    }

    /** 뒷골목 무기는 카지노 구역 안에서 쓸 수 없다 */
    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Player attacker) || !(attacker.level() instanceof ServerLevel level)) return;
        if (event.getSource().getDirectEntity() != attacker || !isWeapon(attacker.getMainHandItem())) return;
        if (Zones.inside(level, attacker.blockPosition()) || Zones.inside(level, event.getEntity().blockPosition())) {
            event.setCanceled(true);
            if (attacker instanceof ServerPlayer sp) sp.sendOverlayMessage(Component.literal("카지노 구역 안에서는 뒷골목 무기를 쓸 수 없어요").withStyle(ChatFormatting.RED));
        }
    }

    /** 빠따: 넉백 II, 크리티컬로 맞히면 '홈런' */
    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof Player p) || event.getSource().getDirectEntity() != p) return;
        ItemStack hand = p.getMainHandItem();
        if (!hand.is(ModItems.BAT.get()) && !hand.is(ModItems.NAILED_BAT.get())) return;
        LivingEntity v = event.getEntity();
        double yaw = Math.toRadians(p.getYRot());
        boolean crit = p.fallDistance > 0.0F && !p.onGround() && !p.isInWater();
        double power = crit ? 2.6 : 1.0;
        v.push(-Math.sin(yaw) * power * 0.5, crit ? 0.45 : 0.1, Math.cos(yaw) * power * 0.5);
        if (v instanceof ServerPlayer vp) vp.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(vp));
        if (crit) {
            p.level().playSound(null, v.getX(), v.getY(), v.getZ(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 1.2F, 1.5F);
            p.level().playSound(null, v.getX(), v.getY(), v.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.5F, 1.8F);
            if (p instanceof ServerPlayer sp) sp.sendOverlayMessage(Component.literal("⚾ 홈런!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) return;
        if (event.getEntity() instanceof CollectorEntity c) {
            Sharks.collectorKilled(level.getServer(), c);
        } else if (event.getEntity() instanceof ServerPlayer p && event.getSource().getEntity() instanceof CollectorEntity c && p.getUUID().equals(c.debtor())) {
            Sharks.debtorKilled(p);
            com.snolred.cobblecasino.game.Labor.sentence(p);
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof CollectorEntity) event.setCanceled(true);
    }
}
