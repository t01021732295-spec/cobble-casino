package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.bank.GameTime;
import com.snolred.cobblecasino.bank.Tiers;
import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.world.CasinoState;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/**
 * VVIP 룸 (VVIP 카드부터).
 * /casino build 가 VVIP 룸 안쪽 상자를 CasinoState 에 적어 두고, 그 안의 게임은 VVIP 규칙으로 돈다.
 * - 하이리밋 슬롯 (1,000 · 5,000 · 10,000 · 50,000칩) · 하이리밋 룰렛 (같은 칩)
 * - VVIP 바: 아무 음료나 하루 3잔 공짜
 * - 컨시어지 선물: VVIP 커튼 우클릭으로 하루 1번 더러운 칩 (등급이 높을수록 많이)
 * 게임 판돈은 여전히 등급의 한 판 최대 베팅까지만 걸 수 있다.
 */
public final class Vvip {
    private Vvip() {}

    public static final int TIER = 7;
    public static final int FREE_DRINKS = 3;
    public static final String DRINK_KEY = "vvip_drink", GIFT_KEY = "vvip_gift";
    /** 컨시어지 선물 (인덱스 = 등급 - 7): VVIP · 다이아 VVIP · 로열 · 블랙 다이아몬드 */
    public static final long[] GIFT = {1_000, 2_000, 3_000, 5_000};

    private static String dim(Level level) {
        return level.dimension().identifier().toString();
    }

    public static void addRoom(ServerLevel level, BlockPos a, BlockPos b) {
        String k = dim(level) + "|" + Math.min(a.getX(), b.getX()) + "|" + Math.min(a.getY(), b.getY()) + "|" + Math.min(a.getZ(), b.getZ())
                + "|" + Math.max(a.getX(), b.getX()) + "|" + Math.max(a.getY(), b.getY()) + "|" + Math.max(a.getZ(), b.getZ());
        CasinoState cs = CasinoState.get(level.getServer());
        if (!cs.vvipRooms.contains(k)) {
            cs.vvipRooms.add(k);
            cs.setDirty();
        }
    }

    public static boolean inRoom(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel sl) || pos == null) return false;
        String d = dim(level);
        for (String r : CasinoState.get(sl.getServer()).vvipRooms) {
            String[] p = r.split("\\|");
            if (p.length != 7 || !p[0].equals(d)) continue;
            try {
                if (pos.getX() >= Integer.parseInt(p[1]) && pos.getY() >= Integer.parseInt(p[2]) && pos.getZ() >= Integer.parseInt(p[3])
                        && pos.getX() <= Integer.parseInt(p[4]) && pos.getY() <= Integer.parseInt(p[5]) && pos.getZ() <= Integer.parseInt(p[6]))
                    return true;
            } catch (NumberFormatException ignored) {
            }
        }
        return false;
    }

    /** VVIP 룸 게임을 할 수 있나 (안 되면 이유) */
    public static String blocked(ServerPlayer sp) {
        if (Perks.has(sp, TIER)) return null;
        return "VVIP 룸 게임은 " + Tiers.NAME[TIER - 1] + " 등급부터예요";
    }

    public static int freeDrinksLeft(ServerPlayer sp) {
        return Perks.has(sp, TIER) ? Perks.left(sp, DRINK_KEY, FREE_DRINKS) : 0;
    }

    /** VVIP 커튼 우클릭: 하루 1번 컨시어지 선물 */
    public static void concierge(ServerPlayer sp, BlockPos pos) {
        int tier = Perks.perkTier(sp.level().getServer(), sp.getUUID());
        if (tier < TIER) return;
        if (Perks.left(sp, GIFT_KEY, 1) <= 0) {
            sp.sendOverlayMessage(Component.literal("🎩 오늘 선물은 이미 받으셨어요. 하이리밋 슬롯 · 룰렛과 무료 음료 " + freeDrinksLeft(sp)
                    + "잔이 남아 있어요").withStyle(ChatFormatting.LIGHT_PURPLE));
            return;
        }
        long gift = GIFT[Math.min(GIFT.length - 1, tier - TIER)];
        Perks.use(sp, GIFT_KEY);
        Progress.unlock(sp, "concierge");
        Chips.give(sp, gift, true);
        var server = sp.level().getServer();
        BankData d = BankData.get(server);
        d.mint(GameTime.day(server), gift);
        d.record(GameTime.day(server), sp.getName().getString(), "VVIP 선물", 0, gift, Tiers.NAME[tier - 1]);
        ServerLevel sl = (ServerLevel) sp.level();
        sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
        sl.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, sp.getX(), sp.getY() + 1.2, sp.getZ(), 20, 0.5, 0.5, 0.5, 0.1);
        sp.sendSystemMessage(Component.literal("🎩 컨시어지: " + sp.getName().getString() + " 님, 오늘의 " + Tiers.NAME[tier - 1] + " 웰컴 칩 "
                + String.format("%,d", gift) + "칩이에요 (더러운 칩). 안에서 하이리밋 슬롯 · 룰렛을 즐겨 보세요").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
