package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.bank.GameTime;
import com.snolred.cobblecasino.registry.ModItems;
import com.snolred.cobblecasino.world.CasinoState;
import com.snolred.cobblecasino.world.ProgressData;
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
import net.minecraft.world.item.ItemStack;

/**
 * 0.13.0 엔드리스 챌린지 모드 (플레이 방식).
 * 도전을 시작하면 단계마다 기한(게임 2일 = 실제 40분) 안에 목표 이익만큼 재산을 늘려야 통과.
 * 통과하면 보상(목표의 10%, 깨끗한 칩)을 받고 바로 다음 단계(목표 1.6배)로 끝없이 이어진다. 기한을 넘기면 실패로 끝.
 * 재산 = 가방의 칩(깨끗한 + 더러운) + 은행 계좌 잔액 - 은행 대출 빚 - 사채 빚. 어떻게 벌든 상관없다.
 * 시간은 오버월드 게임 틱이라 잠을 자도 기한이 건너뛰어지지 않고, 서버를 끄면 멈춘다.
 */
public final class Challenge {
    private Challenge() {}

    /** 단계 기한: 게임 2일 (48,000틱 = 실제 40분) */
    public static final long DEADLINE = 48_000L;
    public static final long GOAL0 = 1_000;
    public static final double GROWTH = 1.6;
    /** 단계 통과 보상 = 목표 이익의 이만큼 */
    public static final double REWARD = 0.10;
    public static final int REASON_TIME = 0, REASON_GIVEUP = 1;
    private static final int LOG_MAX = 60, HIST_MAX = 12;

    /** stage 단계의 목표 이익 (100칩 단위로 반올림) */
    public static long goal(int stage) {
        double g = GOAL0 * Math.pow(GROWTH, Math.max(0, stage - 1));
        return Math.max(100, Math.round(g / 100.0) * 100);
    }

    public static long reward(long goal) {
        return Math.max(100, Math.round(goal * REWARD / 100.0) * 100);
    }

    public static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    /** 재산 = 가방 칩 + 계좌 - 대출 빚 - 사채 빚 */
    public static long wealth(ServerPlayer p) {
        MinecraftServer server = p.level().getServer();
        long w = Chips.cleanOn(p) + Chips.dirtyOn(p);
        w += BankData.get(server).account(p.getUUID()).map(a -> a.balance).orElse(0L);
        CasinoState cs = CasinoState.get(server);
        w -= cs.loan(p.getUUID()).map(l -> l.owed).orElse(0L);
        CasinoState.Shark sh = cs.sharks.get(p.getUUID());
        if (sh != null) w -= sh.owed;
        return w;
    }

    public static ProgressData.Ch of(ServerPlayer p) {
        return Progress.me(p).ch;
    }

    private static void dirty(ServerPlayer p) {
        ProgressData.get(p.level().getServer()).setDirty();
    }

    /** 도전 시작. 결과 한 줄 (! 로 시작하면 실패) */
    public static String start(ServerPlayer p) {
        ProgressData.Ch c = of(p);
        if (c.active) return "!이미 " + c.stage + "단계 도전 중이에요";
        MinecraftServer server = p.level().getServer();
        long t = now(server), w = wealth(p);
        c.active = true;
        c.stage = 1;
        c.runStart = t;
        c.runStartMs = System.currentTimeMillis();
        c.runWealth = w;
        c.log.clear();
        c.runs++;
        beginStage(c, t, w);
        dirty(p);
        giveSheet(p);
        title(p, Component.literal("🏁 엔드리스 챌린지 시작!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Component.literal("1단계: 게임 2일 안에 +" + GameTime.fmt(c.goal) + "칩 벌기").withStyle(ChatFormatting.YELLOW));
        p.level().playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 0.6F, 1.2F);
        return "엔드리스 챌린지를 시작했어요. 1단계 목표: 지금 재산 " + GameTime.fmt(w) + "칩에서 +" + GameTime.fmt(c.goal) + "칩 (게임 2일 = 실제 40분 안에)";
    }

    private static void beginStage(ProgressData.Ch c, long t, long w) {
        c.base = w;
        c.goal = goal(c.stage);
        c.stageStart = t;
        c.deadline = t + DEADLINE;
    }

    /** 기록지가 없으면 한 장 준다 */
    private static void giveSheet(ServerPlayer p) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(ModItems.CHALLENGE_SHEET.get())) return;
        Chips.giveStack(p, new ItemStack(ModItems.CHALLENGE_SHEET.get()));
    }

    public static String giveUp(ServerPlayer p) {
        ProgressData.Ch c = of(p);
        if (!c.active) return "!지금은 도전 중이 아니에요";
        end(p, c, REASON_GIVEUP);
        return "도전을 그만뒀어요. " + (c.stage - 1) + "단계까지 통과했어요";
    }

    /** 1초마다 (PlayerTick): 목표를 채웠으면 통과, 기한이 지났으면 실패 */
    public static void tick(ServerPlayer p) {
        ProgressData.Ch c = of(p);
        if (!c.active) return;
        long w = wealth(p);
        if (w - c.base >= c.goal) {
            pass(p, c, w);
            return;
        }
        if (now(p.level().getServer()) >= c.deadline) end(p, c, REASON_TIME);
    }

    private static void pass(ServerPlayer p, ProgressData.Ch c, long w) {
        MinecraftServer server = p.level().getServer();
        long t = now(server);
        addLog(c, new long[]{c.stage, c.goal, w - c.base, t - c.stageStart, 1});
        int cleared = c.stage;
        long rew = reward(c.goal);
        Chips.give(p, rew, false);
        BankData.get(server).mint(GameTime.day(server), rew);
        if (cleared > c.best) c.best = cleared;
        c.stage++;
        beginStage(c, t, wealth(p));
        dirty(p);
        title(p, Component.literal("✅ " + cleared + "단계 통과!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                Component.literal("보상 " + GameTime.fmt(rew) + "칩 · 다음 " + c.stage + "단계 목표 +" + GameTime.fmt(c.goal) + "칩").withStyle(ChatFormatting.YELLOW));
        ServerLevel sl = (ServerLevel) p.level();
        sl.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
        sl.playSound(null, p.blockPosition(), SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 0.8F, 1.0F);
        sl.sendParticles(ParticleTypes.FIREWORK, p.getX(), p.getY() + 1.2, p.getZ(), 40, 0.5, 0.6, 0.5, 0.15);
        p.sendSystemMessage(Component.literal("🏁 엔드리스 챌린지 " + cleared + "단계 통과! 보상 " + GameTime.fmt(rew) + "칩 · " + c.stage + "단계 목표: 게임 2일 안에 +"
                + GameTime.fmt(c.goal) + "칩").withStyle(ChatFormatting.GREEN));
        Progress.unlock(p, "challenge_1");
        if (cleared >= 5) Progress.unlock(p, "challenge_5");
        if (cleared >= 10) Progress.unlock(p, "challenge_10");
        if (cleared % 5 == 0) {
            server.getPlayerList().broadcastSystemMessage(Component.literal("🏁 " + p.getName().getString() + " 님이 엔드리스 챌린지 " + cleared + "단계를 통과했어요!")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), false);
        }
    }

    private static void end(ServerPlayer p, ProgressData.Ch c, int reason) {
        MinecraftServer server = p.level().getServer();
        long t = now(server), w = wealth(p);
        addLog(c, new long[]{c.stage, c.goal, w - c.base, t - c.stageStart, 0});
        int cleared = c.stage - 1;
        long profit = w - c.runWealth;
        c.active = false;
        if (profit > c.bestProfit) c.bestProfit = profit;
        c.hist.add(0, new long[]{c.runStartMs, cleared, profit, reason, t - c.runStart});
        while (c.hist.size() > HIST_MAX) c.hist.remove(c.hist.size() - 1);
        dirty(p);
        String why = reason == REASON_TIME ? "기한 안에 목표를 못 채웠어요" : "도전을 그만뒀어요";
        title(p, Component.literal(reason == REASON_TIME ? "⌛ 챌린지 실패" : "🏳 챌린지 종료").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                Component.literal(c.stage + "단계에서 " + why + " · 기록 " + cleared + "단계").withStyle(ChatFormatting.GRAY));
        p.level().playSound(null, p.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.7F, 0.6F);
        p.sendSystemMessage(Component.literal("🏁 엔드리스 챌린지 끝: " + c.stage + "단계에서 " + why + ". 통과 " + cleared + "단계 · 도전 이익 "
                + (profit >= 0 ? "+" : "") + GameTime.fmt(profit) + "칩 (기록지에 남았어요)").withStyle(ChatFormatting.RED));
    }

    private static void addLog(ProgressData.Ch c, long[] row) {
        c.log.add(row);
        while (c.log.size() > LOG_MAX) c.log.remove(0);
    }

    private static void title(ServerPlayer p, Component title, Component sub) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(5, 60, 15));
        p.connection.send(new ClientboundSetSubtitleTextPacket(sub));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }
}
