package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.game.Blackjack;
import com.snolred.cobblecasino.game.Cards;
import com.snolred.cobblecasino.game.House;
import com.snolred.cobblecasino.game.Wager;
import com.snolred.cobblecasino.registry.ModMenus;
import com.snolred.cobblecasino.world.CasinoState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * 블랙잭 (딜러가 붙은 카드 테이블). 한 테이블에 최대 4명이 각자 딜러와 1:1로 한다. 카드는 테이블의 6덱 슈에서 나온다.
 * 판돈을 칩 단위로 올리고 DEAL → 히트 · 스탠드 · 더블 · 스플릿. 블랙잭은 3:2, 딜러는 소프트 17에서 멈춤.
 * 화면을 닫으면 남은 손은 모두 스탠드로 끝낸다.
 */
public class BlackjackMenu extends CasinoMenu {
    public static final int A_ADD = 1, A_CLEAR = 2, A_DEAL = 3, A_HIT = 4, A_STAND = 5, A_DOUBLE = 6, A_SPLIT = 7, A_CALL = 8, A_DISMISS = 9;
    public static final long[] UNITS = {10, 50, 100, 500};
    public static final int MAX_SEATS = 4;

    private long pending;
    private int phase; // 0 = 베팅, 1 = 진행 중, 2 = 결과
    private final List<Blackjack.Hand> hands = new ArrayList<>();
    private final List<Integer> dealer = new ArrayList<>();
    private int active;
    private Wager.@Nullable Stake stake;
    private long reserved, lastBet, lastPayout;
    private int roundId;
    private CasinoState.@Nullable House house;

    public BlackjackMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private BlackjackMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.BLACKJACK.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        int seated = 0;
        for (ServerPlayer o : sp.level().getServer().getPlayerList().getPlayers()) {
            if (o != sp && o.containerMenu instanceof BlackjackMenu m && pos.equals(m.pos)) seated++;
        }
        if (seated >= MAX_SEATS) {
            sp.sendOverlayMessage(Component.literal("🃏 자리가 다 찼어요 (최대 " + MAX_SEATS + "명)"));
            return;
        }
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new BlackjackMenu(id, inv, pos), Component.translatable("container.cobblecasino.blackjack")),
                buf -> {});
        if (sp.containerMenu instanceof BlackjackMenu m) {
            m.ok("칩을 눌러 판돈을 정하고 DEAL을 누르세요");
            m.sync();
        }
    }

    public @Nullable BlockPos tablePos() {
        return pos;
    }

    public boolean inHand() {
        return phase == 1;
    }

    private String tableKey() {
        return House.key(player.level(), pos);
    }

    private Cards.Shoe shoe() {
        return Cards.shoe(tableKey());
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        if (pos == null) return;
        ServerLevel level = (ServerLevel) sp.level();
        BankData d = bank();
        CasinoState.House h = House.of(level, pos);
        switch (action) {
            case A_ADD -> {
                if (phase == 1) return;
                boolean all = amount == Wager.ALL_IN;
                boolean ok = all;
                for (long u : UNITS) ok |= u == amount;
                if (!ok) return;
                long max = House.maxBetAt(d, sp, h);
                if (all) {
                    amount = Wager.allInRoom(sp, max, pending);
                    if (amount <= 0) {
                        fail(Wager.allInBlocked(sp, max, pending));
                        return;
                    }
                    pending += amount;
                    if (phase == 2) phase = 0;
                    com.snolred.cobblecasino.game.AllIn.intend(sp);
                    sound(SoundEvents.ANVIL_PLACE, 0.7F);
                    ok("올인! 판돈 " + fmt(pending) + "칩");
                    return;
                }
                if (pending + amount > max) {
                    fail("이 테이블에서는 한 판에 " + fmt(max) + "칩까지예요");
                    return;
                }
                pending += amount;
                if (phase == 2) phase = 0;
                sound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1.6F);
                ok("판돈 " + fmt(pending) + "칩");
            }
            case A_CLEAR -> {
                if (phase == 1) return;
                pending = 0;
                com.snolred.cobblecasino.game.AllIn.cancel(sp.getUUID());
                ok("판돈을 거뒀어요");
            }
            case A_CALL -> {
                String r = CardTables.callDealer(sp, pos);
                if (r.startsWith("!")) fail(r.substring(1));
                else ok(r);
            }
            case A_DISMISS -> {
                if (phase == 1) {
                    fail("판을 끝낸 뒤에 돌려보내 주세요");
                    return;
                }
                String r = CardTables.dismissDealer(sp, pos);
                if (r.startsWith("!")) fail(r.substring(1));
                else {
                    ok(r);
                    sp.closeContainer();
                }
            }
            case A_DEAL -> deal(sp, level, h);
            case A_HIT -> {
                if (phase != 1) return;
                Blackjack.Hand hd = hands.get(active);
                hd.cards.add(shoe().draw());
                sound(SoundEvents.BOOK_PAGE_TURN, 1.4F);
                int t = Blackjack.total(hd.cards);
                if (t >= 21) {
                    hd.done = true;
                    advance(sp, h);
                }
            }
            case A_STAND -> {
                if (phase != 1) return;
                hands.get(active).done = true;
                advance(sp, h);
            }
            case A_DOUBLE -> {
                if (phase != 1) return;
                Blackjack.Hand hd = hands.get(active);
                if (hd.cards.size() != 2 || hd.doubled) return;
                Wager.Stake more = Wager.take(sp, hd.bet);
                if (more == null) {
                    fail("더블할 칩이 모자라요");
                    return;
                }
                stake = Wager.plus(stake, more);
                hd.bet *= 2;
                hd.doubled = true;
                hd.cards.add(shoe().draw());
                hd.done = true;
                sound(SoundEvents.ARMOR_EQUIP_GOLD.value(), 1.2F);
                advance(sp, h);
            }
            case A_SPLIT -> {
                if (phase != 1 || hands.size() != 1) return;
                Blackjack.Hand hd = hands.get(0);
                if (!Blackjack.canSplit(hd.cards)) return;
                Wager.Stake more = Wager.take(sp, hd.bet);
                if (more == null) {
                    fail("스플릿할 칩이 모자라요");
                    return;
                }
                stake = Wager.plus(stake, more);
                Blackjack.Hand second = new Blackjack.Hand(hd.bet);
                second.fromSplit = true;
                hd.fromSplit = true;
                second.cards.add(hd.cards.remove(1));
                hd.cards.add(shoe().draw());
                second.cards.add(shoe().draw());
                hands.add(second);
                if (Cards.rank(hd.cards.get(0)) == 12) { // A 스플릿은 한 장씩만
                    hd.done = true;
                    second.done = true;
                }
                sound(SoundEvents.BOOK_PAGE_TURN, 1.2F);
                if (Blackjack.total(hd.cards) == 21) hd.done = true;
                advance(sp, h);
            }
            default -> {
            }
        }
    }

    private void deal(ServerPlayer sp, ServerLevel level, CasinoState.@Nullable House h) {
        if (phase == 1) return;
        if (CardTables.dealer(level, pos) == null) {
            fail("딜러가 없어요");
            return;
        }
        String blocked = House.blocked(sp, h);
        if (blocked != null) {
            fail(blocked);
            return;
        }
        long bet = pending > 0 ? pending : lastBet;
        if (bet <= 0) {
            fail("먼저 칩을 눌러 판돈을 정해 주세요");
            return;
        }
        long max = House.maxBetAt(bank(), sp, h);
        if (bet > max) {
            fail("이 테이블에서는 한 판에 " + fmt(max) + "칩까지예요");
            return;
        }
        if (h != null && !House.reserve(h, bet * 4)) {
            fail(h.ownerName + " 님 하우스 금고가 지금은 그만큼 받아 줄 수 없어요");
            return;
        }
        Wager.Stake s = Wager.take(sp, bet);
        if (s == null) {
            if (h != null) House.release(h, bet * 4);
            fail("칩이 모자라요");
            buzz();
            return;
        }
        house = h;
        reserved = h != null ? bet * 4 : 0;
        stake = s;
        lastBet = bet;
        pending = bet;
        hands.clear();
        dealer.clear();
        Blackjack.Hand hd = new Blackjack.Hand(bet);
        hands.add(hd);
        Cards.Shoe shoe = shoe();
        hd.cards.add(shoe.draw());
        dealer.add(shoe.draw());
        hd.cards.add(shoe.draw());
        dealer.add(shoe.draw());
        active = 0;
        phase = 1;
        roundId++;
        sound(SoundEvents.BOOK_PAGE_TURN, 1.0F);
        message = "";
        if (Blackjack.natural(hd.cards) || Blackjack.natural(dealer)) {
            hd.done = true;
            finish(sp);
        } else {
            ok("히트 · 스탠드 · 더블" + (Blackjack.canSplit(hd.cards) ? " · 스플릿" : "") + "을 고르세요");
        }
    }

    /** 다음 손으로, 다 끝났으면 딜러 차례와 정산 */
    private void advance(ServerPlayer sp, CasinoState.@Nullable House h) {
        while (active < hands.size() && hands.get(active).done) active++;
        if (active >= hands.size()) finish(sp);
        else if (hands.size() > 1) ok((active + 1) + "번째 손 차례예요");
    }

    private void finish(ServerPlayer sp) {
        boolean anyAlive = false;
        for (Blackjack.Hand hd : hands) if (Blackjack.total(hd.cards) <= 21) anyAlive = true;
        boolean playerNatural = hands.size() == 1 && Blackjack.natural(hands.get(0).cards);
        if (anyAlive && !playerNatural) Blackjack.dealerPlay(dealer, shoe());
        long bet = 0, payout = 0;
        StringBuilder sb = new StringBuilder("딜러 " + Cards.names(dealer) + " (" + Blackjack.total(dealer) + ")");
        for (Blackjack.Hand hd : hands) {
            bet += hd.bet;
            double m = Blackjack.settle(hd.cards, dealer, hd.fromSplit);
            payout += (long) Math.floor(hd.bet * m);
            sb.append(" / 나 ").append(Cards.names(hd.cards)).append(" (").append(Blackjack.total(hd.cards)).append(") ").append(hd.bet);
        }
        if (stake != null) Wager.pay(sp, stake, payout);
        if (house != null) {
            House.release(house, reserved);
            House.settle(sp, house, "블랙잭", bet, payout, sb.toString());
        } else {
            Wager.settle(sp, "블랙잭", bet, payout, sb.toString());
        }
        reserved = 0;
        house = null;
        stake = null;
        phase = 2;
        lastPayout = payout;
        int dt = Blackjack.total(dealer);
        String head = playerNatural && payout > bet ? "블랙잭!" : dt > 21 ? "딜러 버스트!" : "딜러 " + dt;
        if (payout > bet) {
            ok(head + " " + fmt(payout) + "칩을 받았어요 (이익 " + fmt(payout - bet) + "칩은 더러운 칩)");
            sound(SoundEvents.PLAYER_LEVELUP, 1.6F);
        } else if (payout == bet) {
            ok(head + ". 비겼어요, " + fmt(payout) + "칩을 돌려받았어요");
        } else if (payout > 0) {
            ok(head + ". " + fmt(payout) + "칩을 돌려받았어요");
        } else {
            message = head + ". 하우스가 가져갔어요";
            messageColor = 2;
            sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7F);
        }
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        if (p instanceof ServerPlayer sp && phase == 1) {
            for (Blackjack.Hand hd : hands) hd.done = true;
            finish(sp);
        }
    }

    @Override
    protected void write(CompoundTag t) {
        if (pos == null) return;
        ServerLevel level = (ServerLevel) player.level();
        CasinoState.House h = House.of(level, pos);
        t.putInt("phase", phase);
        t.putInt("round", roundId);
        t.putLong("pending", pending);
        t.putLong("last_bet", lastBet);
        t.putLong("payout", lastPayout);
        ListTag hl = new ListTag();
        for (int i = 0; i < hands.size(); i++) {
            Blackjack.Hand hd = hands.get(i);
            CompoundTag ht = new CompoundTag();
            ht.putIntArray("cards", hd.cards.stream().mapToInt(Integer::intValue).toArray());
            ht.putInt("total", Blackjack.total(hd.cards));
            ht.putBoolean("soft", Blackjack.soft(hd.cards));
            ht.putLong("bet", hd.bet);
            ht.putBoolean("done", hd.done);
            if (phase == 2) ht.putDouble("mult", Blackjack.settle(hd.cards, dealer, hd.fromSplit));
            hl.add(ht);
        }
        t.put("hands", hl);
        t.putInt("active", active);
        if (phase == 1) {
            t.putIntArray("dealer", new int[]{dealer.get(0), -1});
            t.putInt("dealer_total", Blackjack.value(dealer.get(0)));
        } else {
            t.putIntArray("dealer", dealer.stream().mapToInt(Integer::intValue).toArray());
            t.putInt("dealer_total", dealer.isEmpty() ? 0 : Blackjack.total(dealer));
        }
        boolean canDouble = phase == 1 && active < hands.size() && hands.get(active).cards.size() == 2 && !hands.get(active).doubled;
        t.putBoolean("can_double", canDouble);
        t.putBoolean("can_split", phase == 1 && hands.size() == 1 && Blackjack.canSplit(hands.get(0).cards));
        t.putBoolean("dealer_here", CardTables.dealer(level, pos) != null);
        t.putLong("clean", Chips.cleanOn(player));
        t.putLong("dirty", Chips.dirtyOn(player));
        t.putLong("max", House.maxBetAt(bank(), player, h));
        t.putString("house", h == null ? "" : h.ownerName);
        t.putInt("shoe", shoe().left());
    }
}
