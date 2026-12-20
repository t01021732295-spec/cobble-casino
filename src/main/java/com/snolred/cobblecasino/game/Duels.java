package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.GameTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.jspecify.annotations.Nullable;

/**
 * 동전 결투: 상대를 지목해 금액을 제안하고, 상대가 수락하면 바로 던진다. 둘이 같은 금액을 걸고 이긴 사람이 다 가져간다 (수수료 2%).
 * 제안은 1분 동안 유효하고, 받은 사람은 동전 결투대 화면이나 채팅의 [수락]으로 받는다.
 */
public final class Duels {
    private Duels() {}

    public record Offer(UUID from, String fromName, UUID to, String toName, long amount, boolean heads, long expires) {}

    /** 최근 결과 (화면 연출용) */
    public record Flip(int id, String a, String b, boolean heads, String winner, long pot, long fee) {}

    /** 받은 사람 → 제안 */
    private static final Map<UUID, Offer> OFFERS = new HashMap<>();
    private static final Map<UUID, Flip> LAST = new HashMap<>();
    private static int flipId;

    public static @Nullable Offer incoming(UUID to, long now) {
        Offer o = OFFERS.get(to);
        if (o != null && now > o.expires) {
            OFFERS.remove(to);
            return null;
        }
        return o;
    }

    public static @Nullable Offer outgoing(UUID from, long now) {
        for (Offer o : OFFERS.values()) if (o.from.equals(from) && now <= o.expires) return o;
        return null;
    }

    public static @Nullable Flip last(UUID p) {
        return LAST.get(p);
    }

    public static String propose(ServerPlayer from, @Nullable ServerPlayer to, long amount, boolean heads) {
        if (to == null) return "!상대를 찾지 못했어요";
        if (to == from) return "!나 자신과는 겨룰 수 없어요";
        long max = Wager.maxBet(BankData.get(from.level().getServer()), from);
        if (amount == Wager.ALL_IN) {
            amount = Wager.allInRoom(from, max, 0); // 올인: 가진 칩 몽땅 (한 판 최대까지)
            AllIn.intend(from);
        }
        if (amount < 10) return "!10칩 이상 걸어 주세요";
        if (amount > max) return "!지금 등급은 한 판에 " + GameTime.fmt(max) + "칩까지예요";
        if (Wager.available(from) < amount) return "!가진 칩이 모자라요";
        long now = from.level().getGameTime();
        OFFERS.values().removeIf(o -> o.from.equals(from.getUUID()));
        OFFERS.put(to.getUUID(), new Offer(from.getUUID(), from.getName().getString(), to.getUUID(), to.getName().getString(), amount, heads, now + 1200));
        to.sendSystemMessage(Component.literal("🪙 " + from.getName().getString() + " 님이 " + GameTime.fmt(amount) + "칩 동전 결투를 신청했어요 ("
                        + (heads ? "상대는 앞면" : "상대는 뒷면") + "). ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal("[수락]").withStyle(s -> s.withColor(ChatFormatting.GREEN).withBold(true)
                        .withClickEvent(new ClickEvent.RunCommand("/duel accept"))))
                .append(Component.literal(" "))
                .append(Component.literal("[거절]").withStyle(s -> s.withColor(ChatFormatting.RED).withClickEvent(new ClickEvent.RunCommand("/duel deny")))));
        return to.getName().getString() + " 님에게 " + GameTime.fmt(amount) + "칩 결투를 신청했어요. 1분 안에 수락하면 바로 던져요";
    }

    public static String deny(ServerPlayer to) {
        Offer o = OFFERS.remove(to.getUUID());
        if (o == null) return "!받은 결투 신청이 없어요";
        ServerPlayer from = to.level().getServer().getPlayerList().getPlayer(o.from);
        if (from != null) from.sendSystemMessage(Component.literal("🪙 " + to.getName().getString() + " 님이 결투를 거절했어요").withStyle(ChatFormatting.GRAY));
        return "결투를 거절했어요";
    }

    public static String accept(ServerPlayer to) {
        MinecraftServer server = to.level().getServer();
        Offer o = incoming(to.getUUID(), to.level().getGameTime());
        if (o == null) return "!받은 결투 신청이 없거나 시간이 지났어요";
        ServerPlayer from = server.getPlayerList().getPlayer(o.from);
        if (from == null) {
            OFFERS.remove(to.getUUID());
            return "!신청한 사람이 접속해 있지 않아요";
        }
        if (Wager.available(to) < o.amount) return "!가진 칩이 모자라요 (" + GameTime.fmt(o.amount) + "칩 필요)";
        if (Wager.available(from) < o.amount) {
            OFFERS.remove(to.getUUID());
            return "!" + o.fromName + " 님 칩이 모자라 결투가 취소됐어요";
        }
        Wager.Stake sa = Wager.take(from, o.amount);
        Wager.Stake sb = Wager.take(to, o.amount);
        if (sa == null || sb == null) {
            if (sa != null) Wager.pay(from, sa, o.amount);
            if (sb != null) Wager.pay(to, sb, o.amount);
            return "!칩을 받지 못했어요";
        }
        OFFERS.remove(to.getUUID());
        boolean heads = Wager.RNG.nextBoolean();
        boolean fromWins = heads == o.heads;
        long pot = o.amount * 2;
        long fee = (long) Math.ceil(pot * CasinoConfig.DUEL_FEE.get());
        ServerPlayer w = fromWins ? from : to, l = fromWins ? to : from;
        Wager.pay(w, fromWins ? sa : sb, pot - fee);
        BankData.get(server).burn(GameTime.day(server), fee);
        Wager.recordPvp(w, "동전 결투", o.amount, pot - fee, "vs " + l.getName().getString() + (heads ? " 앞면" : " 뒷면"));
        Wager.recordPvp(l, "동전 결투", o.amount, 0, "vs " + w.getName().getString() + (heads ? " 앞면" : " 뒷면"));
        Flip f = new Flip(++flipId, o.fromName, o.toName, heads, w.getName().getString(), pot - fee, fee);
        LAST.put(from.getUUID(), f);
        LAST.put(to.getUUID(), f);
        String line = "🪙 " + (heads ? "앞면" : "뒷면") + "! " + w.getName().getString() + " 님이 " + GameTime.fmt(pot - fee) + "칩을 가져갔어요 (수수료 " + fee + ")";
        for (ServerPlayer p : new ServerPlayer[]{from, to}) {
            p.sendSystemMessage(Component.literal(line).withStyle(ChatFormatting.GOLD));
            p.level().playSound(null, p.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0F, 1.6F);
        }
        w.level().playSound(null, w.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.4F);
        return line;
    }
}
