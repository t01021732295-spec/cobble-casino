package com.snolred.cobblecasino.event;

import com.snolred.cobblecasino.game.Arena;
import com.snolred.cobblecasino.game.Crash;
import com.snolred.cobblecasino.game.Lotto;
import com.snolred.cobblecasino.game.MysteryOre;
import com.snolred.cobblecasino.game.Race;
import com.snolred.cobblecasino.game.Shows;
import com.snolred.cobblecasino.registry.ModBlocks;
import com.snolred.cobblecasino.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** 0.6.0 이벤트: 크래시 · 레이스 · 투기장 시계, 주간 복권 추첨, 출연자 보호, 미확인 광석 캐기, 크리에이티브 기본 탭 */
public final class Phase4Events {
    private Phase4Events() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        Crash.tickAll();
        Race.tickAll();
        Arena.tickAll();
        com.snolred.cobblecasino.game.GiantWheel.tickAll();
        if (event.getServer().getTickCount() % 200 == 77) Lotto.tick(event.getServer());
    }

    /** 서버를 껐다 켜서 남은 레이스 · 투기장 출연자는 지운다 */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel && Shows.isShow(event.getEntity()) && !Shows.live(event.getEntity())) event.setCanceled(true);
    }

    /** 출연자는 대본에 있는 공격(다른 출연자) 말고는 다치지 않는다 */
    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (!Shows.isShow(event.getEntity())) return;
        var src = event.getSource().getEntity();
        if (src == null || !Shows.isShow(src)) event.setCanceled(true);
    }

    /** 미확인 광석: 맞는 곡괭이로 캐면 광물이 무작위로 쏟아진다 */
    @SubscribeEvent
    public static void onBreak(BlockDropsEvent event) {
        if (!event.getState().is(ModBlocks.MYSTERY_ORE.get())) return;
        if (!(event.getBreaker() instanceof ServerPlayer sp)) return;
        ServerLevel level = event.getLevel();
        BlockPos pos = event.getPos();
        MysteryOre.Drop d = MysteryOre.roll(com.snolred.cobblecasino.game.Wager.RNG);
        for (var s : MysteryOre.stacks(d)) {
            event.getDrops().add(new net.minecraft.world.entity.item.ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, s));
        }
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, d.kind() <= 1 ? 40 : 12, 0.3, 0.3, 0.3, 0.25);
        level.sendParticles(ParticleTypes.WAX_OFF, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 20, 0.35, 0.35, 0.35, 0.5);
        level.playSound(null, pos, d.kind() <= 1 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.2F);
        String msg = "⛏ 미확인 광석에서 " + MysteryOre.NAME[d.kind()] + " " + d.count() + "개!";
        sp.sendOverlayMessage(Component.literal(msg).withStyle(d.kind() <= 1 ? ChatFormatting.AQUA : ChatFormatting.GOLD));
        if (d.kind() == 0) {
            level.getServer().getPlayerList().broadcastSystemMessage(Component.literal("💎 " + sp.getName().getString() + " 님이 미확인 광석에서 다이아몬드 "
                    + d.count() + "개를 캤어요!").withStyle(ChatFormatting.AQUA), false);
        }
    }

    /** 모드 블록 · 아이템을 바닐라 크리에이티브 탭에도 넣는다 (모드 탭은 크리에이티브 화면 다음 쪽에 있다) */
    public static void onCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        var key = event.getTabKey();
        if (key == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            for (var it : new net.minecraft.world.level.ItemLike[]{ModItems.CASINO_SEAL.get(), ModItems.EXCHANGE_COUNTER.get(), ModItems.BANK_COUNTER.get(),
                    ModItems.ATM.get(), ModItems.CHIP_VAULT.get(), ModItems.LAUNDRY_COUNTER.get(), ModItems.SLOT_MACHINE.get(), ModItems.ROULETTE_TABLE.get(),
                    ModItems.CARD_TABLE.get(), ModItems.DICE_TABLE.get(), ModItems.COIN_DUEL.get(), ModItems.VAULT_DOOR.get(), ModItems.PRIZE_SHELF.get(),
                    ModItems.JACKPOT_BOARD.get(), ModItems.LOAN_SHARK_DESK.get(), ModItems.BLACK_MARKET.get(), ModItems.CRASH_LAUNCHER.get(),
                    ModItems.RACE_GATE.get(), ModItems.ARENA_CAGE.get(), ModItems.LOTTO_MACHINE.get(), ModItems.GACHA_MACHINE.get(), ModItems.ORE_CRATE.get(),
                    ModItems.MYSTERY_ORE.get()}) event.accept(it);
        } else if (key == CreativeModeTabs.BUILDING_BLOCKS) {
            for (var it : new net.minecraft.world.level.ItemLike[]{ModItems.NEON_SIGN.get(), ModItems.CHIP_TILE.get(), ModItems.MINI_SLOT.get(),
                    ModItems.GOLD_STOOL.get(), ModItems.CHANDELIER.get(), ModItems.RABBIT_STATUE.get(), ModItems.VIP_CURTAIN.get(), ModItems.VVIP_CURTAIN.get()}) event.accept(it);
        } else if (key == CreativeModeTabs.INGREDIENTS) {
            ModItems.CHIPS.forEach(c -> event.accept(c.get()));
            ModItems.DIRTY_CHIPS.forEach(c -> event.accept(c.get()));
            event.accept(ModItems.CHECK.get());
        } else if (key == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            ModItems.CARDS.forEach(c -> event.accept(c.get()));
            event.accept(ModItems.CASINO_MAP.get());
            event.accept(ModItems.LUCKY_RABBIT_FOOT.get());
        } else if (key == CreativeModeTabs.COMBAT) {
            for (var it : new net.minecraft.world.level.ItemLike[]{ModItems.BAT.get(), ModItems.NAILED_BAT.get(), ModItems.WAR_AXE.get(), ModItems.PISTOL.get(),
                    ModItems.BULLET.get(), ModItems.NEON_JACKET.get(), ModItems.GOLD_PARTY_HAT.get()}) event.accept(it);
        }
    }
}
