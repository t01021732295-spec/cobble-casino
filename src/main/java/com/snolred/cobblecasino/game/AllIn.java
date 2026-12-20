package com.snolred.cobblecasino.game;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * 올인 연출 (서버 전용).
 * 판돈을 가져간 뒤 가방에 칩이 하나도 안 남으면(Wager.take) 그 판을 올인으로 표시하고,
 * 정산(Wager.settle · recordPvp) 때 큰 제목 · 소리 · 파티클로 결과를 보여 준다. 1,000칩 이상이면 서버 전체에 알린다.
 */
public final class AllIn {
    private AllIn() {}

    /** 올인 표시가 이 시간(틱)보다 오래되면 무시 (판이 취소된 경우) */
    private static final long STALE_TICKS = 20L * 60 * 10;
    public static final long ANNOUNCE = 1_000;

    private static final Map<UUID, Long> MARKED = new HashMap<>();
    /** 올인 버튼으로 걸어 둔 판 (아직 판돈을 안 가져감) */
    private static final Map<UUID, Long> INTENT = new HashMap<>();

    /** 올인 버튼을 눌렀다: 다음에 판돈을 가져갈 때 올인 판으로 본다 */
    public static void intend(ServerPlayer p) {
        INTENT.put(p.getUUID(), p.level().getGameTime());
    }

    /** 건 칩을 거뒀다 */
    public static void cancel(java.util.UUID u) {
        INTENT.remove(u);
    }

    /** 판돈을 가져갔다: 가방이 비었거나 올인 버튼으로 건 판이면 올인 */
    static void taken(ServerPlayer p, boolean empty) {
        Long at = INTENT.remove(p.getUUID());
        boolean intended = at != null && p.level().getGameTime() - at <= STALE_TICKS;
        if (empty || intended) mark(p);
        else unmark(p);
    }

    static void mark(ServerPlayer p) {
        MARKED.put(p.getUUID(), p.level().getGameTime());
    }

    static void unmark(ServerPlayer p) {
        MARKED.remove(p.getUUID());
    }

    public static boolean marked(ServerPlayer p) {
        Long at = MARKED.get(p.getUUID());
        return at != null && p.level().getGameTime() - at <= STALE_TICKS;
    }

    private static String fmt(long n) {
        return String.format("%,d", n);
    }

    static void resolve(ServerPlayer p, String game, long bet, long payout) {
        boolean was = marked(p);
        MARKED.remove(p.getUUID());
        if (!was || bet <= 0) return;
        MinecraftServer server = p.level().getServer();
        ServerLevel sl = (ServerLevel) p.level();
        String name = p.getName().getString();
        double x = p.getX(), y = p.getY() + 1.0, z = p.getZ();
        Component title, sub;
        if (payout > bet) {
            title = Component.literal("🔥 올인 성공! 🔥").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
            sub = Component.literal(fmt(bet) + "칩 → " + fmt(payout) + "칩 (×" + String.format("%.1f", payout / (double) bet) + ")")
                    .withStyle(ChatFormatting.YELLOW);
            sl.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
            sl.playSound(null, p.blockPosition(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 1.0F, 1.0F);
            sl.playSound(null, p.blockPosition(), SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 1.0F, 1.0F);
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y, z, 80, 0.6, 0.9, 0.6, 0.5);
            sl.sendParticles(ParticleTypes.FIREWORK, x, y + 0.6, z, 50, 0.5, 0.5, 0.5, 0.25);
            Progress.unlock(p, "all_in_win");
            if (payout >= bet * 5) Progress.unlock(p, "all_in_big");
            if (bet >= ANNOUNCE) {
                server.getPlayerList().broadcastSystemMessage(Component.literal("🔥 " + name + " 님이 " + game + "에 " + fmt(bet) + "칩 올인해서 "
                        + fmt(payout) + "칩을 받았어요!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
            }
        } else if (payout == bet) {
            title = Component.literal("휴… 본전").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD);
            sub = Component.literal("올인한 " + fmt(bet) + "칩을 그대로 돌려받았어요").withStyle(ChatFormatting.GRAY);
            sl.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
        } else {
            title = Component.literal("💸 올인 실패").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
            sub = Component.literal(payout > 0 ? fmt(bet) + "칩 중 " + fmt(payout) + "칩만 남았어요" : fmt(bet) + "칩을 몽땅 잃었어요")
                    .withStyle(ChatFormatting.GRAY);
            sl.playSound(null, p.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.8F, 0.5F);
            sl.playSound(null, p.blockPosition(), SoundEvents.WITHER_HURT, SoundSource.PLAYERS, 0.5F, 0.6F);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 40, 0.4, 0.6, 0.4, 0.02);
            sl.sendParticles(ParticleTypes.ASH, x, y + 0.8, z, 60, 0.6, 0.6, 0.6, 0.0);
            if (payout == 0) Progress.unlock(p, "all_in_lose");
            if (bet >= ANNOUNCE) {
                server.getPlayerList().broadcastSystemMessage(Component.literal("💸 " + name + " 님이 " + game + "에 " + fmt(bet) + "칩 올인했다가 "
                        + (payout > 0 ? fmt(bet - payout) + "칩을 잃었어요" : "몽땅 잃었어요")).withStyle(ChatFormatting.RED), false);
            }
        }
        p.connection.send(new ClientboundSetTitlesAnimationPacket(5, 50, 15));
        p.connection.send(new ClientboundSetSubtitleTextPacket(sub));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }
}
