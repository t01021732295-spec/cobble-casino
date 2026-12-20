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

    /** 마지막으로 보낸 값: 계좌 없음 = -1 */
    private static final Map<UUID, Long> SENT = new HashMap<>();

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 7) return;
        var server = p.level().getServer();
        if (server == null) return;
        long now = BankData.get(server).account(p.getUUID()).map(a -> a.balance).orElse(-1L);
        Long last = SENT.get(p.getUUID());
        if (last != null && last == now) return;
        SENT.put(p.getUUID(), now);
        CasinoNet.sendHud(p, new CasinoNet.Hud(now >= 0, Math.max(0, now)));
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
