package com.snolred.cobblecasino.bank;

import net.minecraft.server.MinecraftServer;

/** 게임 날짜와 밤 판정 (오버월드 시계 기준) */
public final class GameTime {
    private GameTime() {}

    public static long ticks(MinecraftServer server) {
        return server.overworld().getOverworldClockTime();
    }

    public static long day(MinecraftServer server) {
        return ticks(server) / 24000L;
    }

    /** 해질녘 12,542틱 ~ 해뜨기 23,460틱 */
    public static boolean night(MinecraftServer server) {
        long t = ticks(server) % 24000L;
        return t >= 12542 && t < 23460;
    }

    public static String fmt(long n) {
        return String.format("%,d", n);
    }
}
