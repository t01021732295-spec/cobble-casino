package com.snolred.cobblecasino.event;

import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.net.CasinoNet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * 화면 왼쪽 위 정보판에 계좌 잔액을 보낸다.
 * 1초에 한 번 잔액을 보고, 지난번에 보낸 값과 다를 때만 작은 패킷을 보낸다 (렉 방지).
 */
public final class HudSync {
    private HudSync() {}

    /** 마지막으로 보낸 값 (계좌 · 챌린지 단계 · 번 칩) */
    private static final Map<UUID, String> SENT = new HashMap<>();

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 7) return;
        var server = p.level().getServer();
        if (server == null) return;
        // 0.13.0 엔드리스 챌린지: 1초마다 통과 · 실패 판정
        com.snolred.cobblecasino.game.Challenge.tick(p);
        long now = BankData.get(server).account(p.getUUID()).map(a -> a.balance).orElse(-1L);
        var ch = com.snolred.cobblecasino.game.Challenge.of(p);
        int stage = ch.active ? ch.stage : 0;
        long got = ch.active ? com.snolred.cobblecasino.game.Challenge.wealth(p) - ch.base : 0;
        long left = ch.active ? Math.max(0, ch.deadline - com.snolred.cobblecasino.game.Challenge.now(server)) : 0;
        // 남은 시간은 화면이 알아서 줄이므로, 단계 · 번 칩이 바뀌었거나 30초마다만 다시 보낸다
        String key = now + "|" + stage + "|" + got + "|" + (left / 600);
        if (key.equals(SENT.get(p.getUUID()))) return;
        SENT.put(p.getUUID(), key);
        CasinoNet.sendHud(p, new CasinoNet.Hud(now >= 0, Math.max(0, now), stage, got, ch.active ? ch.goal : 0, left));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }
}
