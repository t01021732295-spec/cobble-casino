package com.snolred.cobblecasino.bank;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.world.CasinoState;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * 코블 은행 대출 (2단계). 한 사람당 대출 1건.
 * 한도는 신용 등급(0~10, 처음 3)으로 정하고, 플래티넘(5등급)부터 +20%, 최대 50,000칩.
 * 게임 7일 안에 10%(플래티넘 9%) 이자를 붙여 갚는다. 한 번 연장하면 이자가 한 번 더 붙는다.
 * 연체하면 신용이 2 내려가고 VIP 혜택이 멈추며, 환전 · 입금할 때마다 절반이 자동 상환된다.
 * 3일 넘게 밀리면 추심원이 들고 다니는 칩을 하루 한 번 빼앗아 간다 (장비 · 재료는 안 건드림).
 * 서버 전체 대출 잔액은 칩 총량의 30%를 넘지 못한다.
 */
public final class Loans {
    private Loans() {}

    /** 신용 등급별 한도 */
    public static final long[] LIMIT = {0, 0, 500, 1_000, 2_000, 4_000, 7_000, 12_000, 20_000, 32_000, 50_000};
    public static final String[] CREDIT_NAME = {"거래 불가", "매우 나쁨", "나쁨", "보통", "보통+", "좋음", "좋음+", "우수", "우수+", "최우수", "최우수+"};

    public record Result(boolean ok, String msg) {}

    public static int credit(BankData.Account a) {
        return Math.max(0, Math.min(10, a.credit));
    }

    public static double rate(BankData.Account a) {
        return a.tier() >= 5 ? CasinoConfig.LOAN_RATE_PLATINUM.get() : CasinoConfig.LOAN_RATE.get();
    }

    public static long limit(BankData.Account a) {
        long l = LIMIT[credit(a)];
        if (a.tier() >= 5) l = Math.round(l * 1.2);
        return Math.min(l, Math.round(CasinoConfig.LOAN_MAX.get() * (a.tier() >= 5 ? 1.2 : 1.0)));
    }

    /** 서버 전체가 더 빌려줄 수 있는 돈 */
    public static long poolLeft(MinecraftServer server) {
        BankData d = BankData.get(server);
        long base = Math.max(d.circulating(), 50_000L);
        return Math.max(0, (long) Math.floor(base * CasinoConfig.LOAN_POOL.get()) - CasinoState.get(server).totalLoans());
    }

    public static boolean overdue(MinecraftServer server, CasinoState.Loan l) {
        return GameTime.day(server) > l.dueDay;
    }

    public static Result borrow(ServerPlayer sp, BankData.Account a, long amount) {
        MinecraftServer server = sp.level().getServer();
        CasinoState cs = CasinoState.get(server);
        BankData d = BankData.get(server);
        long day = GameTime.day(server);
        if (amount <= 0) return new Result(false, "빌릴 금액을 정해 주세요");
        if (cs.loans.containsKey(a.owner)) return new Result(false, "이미 대출이 있어요. 다 갚은 뒤에 다시 빌릴 수 있어요");
        long lim = limit(a);
        if (lim <= 0) return new Result(false, "신용 등급이 낮아 대출이 안 돼요. 사채는 뒷골목에서…");
        if (amount > lim) return new Result(false, "지금 신용으로는 " + GameTime.fmt(lim) + "칩까지 빌릴 수 있어요");
        if (amount > poolLeft(server)) return new Result(false, "은행이 빌려줄 돈이 모자라요 (서버 전체 대출 한도)");
        CasinoState.Loan l = new CasinoState.Loan();
        l.principal = amount;
        l.owed = amount + Math.round(amount * rate(a));
        l.takenDay = day;
        l.dueDay = day + CasinoConfig.LOAN_DAYS.get();
        cs.loans.put(a.owner, l);
        cs.setDirty();
        d.change(a, amount, day, "대출", "갚을 돈 " + GameTime.fmt(l.owed));
        d.mint(day, amount);
        return new Result(true, GameTime.fmt(amount) + "칩을 계좌로 빌려드렸어요. 게임 " + (l.dueDay + 1) + "일까지 " + GameTime.fmt(l.owed) + "칩을 갚아 주세요");
    }

    /** 계좌 잔액에서 갚는다 */
    public static Result repay(ServerPlayer sp, BankData.Account a, long amount) {
        MinecraftServer server = sp.level().getServer();
        CasinoState cs = CasinoState.get(server);
        CasinoState.Loan l = cs.loans.get(a.owner);
        if (l == null) return new Result(false, "갚을 대출이 없어요");
        long pay = Math.min(amount <= 0 ? l.owed : amount, l.owed);
        if (a.balance < pay) {
            if (a.balance <= 0) return new Result(false, "잔액이 없어요. 먼저 입금해 주세요");
            pay = a.balance;
        }
        return applyPayment(server, a, l, pay, "대출 상환");
    }

    private static Result applyPayment(MinecraftServer server, BankData.Account a, CasinoState.Loan l, long pay, String kind) {
        BankData d = BankData.get(server);
        CasinoState cs = CasinoState.get(server);
        long day = GameTime.day(server);
        d.change(a, -pay, day, kind, "남은 빚 " + GameTime.fmt(l.owed - pay));
        d.burn(day, pay);
        l.owed -= pay;
        cs.setDirty();
        if (l.owed <= 0) {
            cs.loans.remove(a.owner);
            boolean onTime = !l.lateMarked;
            if (onTime) a.credit = Math.min(10, a.credit + 1);
            d.setDirty();
            return new Result(true, "대출을 다 갚았어요" + (onTime ? ". 신용 등급이 올랐어요 (" + CREDIT_NAME[credit(a)] + ")" : ""));
        }
        return new Result(true, GameTime.fmt(pay) + "칩을 갚았어요. 남은 빚 " + GameTime.fmt(l.owed) + "칩");
    }

    public static Result extend(ServerPlayer sp, BankData.Account a) {
        MinecraftServer server = sp.level().getServer();
        CasinoState cs = CasinoState.get(server);
        CasinoState.Loan l = cs.loans.get(a.owner);
        if (l == null) return new Result(false, "연장할 대출이 없어요");
        if (l.extended) return new Result(false, "연장은 한 번만 돼요");
        if (overdue(server, l)) return new Result(false, "이미 기한이 지나 연장할 수 없어요");
        long extra = Math.round(l.principal * rate(a));
        l.owed += extra;
        l.dueDay += CasinoConfig.LOAN_DAYS.get();
        l.extended = true;
        cs.setDirty();
        return new Result(true, "기한을 게임 " + (l.dueDay + 1) + "일까지 늘렸어요. 이자 " + GameTime.fmt(extra) + "칩이 더 붙었어요");
    }

    /** 연체 중일 때 환전 · 입금하면 받은 돈의 절반을 자동으로 갚는다 (계좌에서). 갚은 액수를 돌려준다 */
    public static long autoCollectFromAccount(MinecraftServer server, BankData.Account a, long received) {
        CasinoState.Loan l = CasinoState.get(server).loans.get(a.owner);
        if (l == null || !overdue(server, l) || received <= 0) return 0;
        long pay = Math.min(Math.min(received / 2, l.owed), a.balance);
        if (pay <= 0) return 0;
        applyPayment(server, a, l, pay, "연체 자동 상환");
        return pay;
    }

    /** 연체 중일 때 환전소에서 받은 칩의 절반을 자동 상환 (가방의 깨끗한 칩에서) */
    public static long autoCollectFromChips(ServerPlayer sp, long received) {
        MinecraftServer server = sp.level().getServer();
        CasinoState cs = CasinoState.get(server);
        CasinoState.Loan l = cs.loans.get(sp.getUUID());
        BankData.Account a = BankData.get(server).accounts.get(sp.getUUID());
        if (l == null || a == null || !overdue(server, l) || received <= 0) return 0;
        long pay = Math.min(received / 2, l.owed);
        if (pay <= 0 || !Chips.take(sp, pay, false)) return 0;
        long day = GameTime.day(server);
        BankData.get(server).burn(day, pay);
        BankData.get(server).log(a.owner, day, "연체 자동 상환", -pay, a.balance, "환전 칩");
        l.owed -= pay;
        if (l.owed <= 0) cs.loans.remove(a.owner);
        cs.setDirty();
        return pay;
    }

    /** 하루에 한 번: 연체 표시, 오래 밀린 사람 추심 */
    public static void daily(MinecraftServer server, long day) {
        CasinoState cs = CasinoState.get(server);
        BankData d = BankData.get(server);
        for (var it = cs.loans.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            UUID u = e.getKey();
            CasinoState.Loan l = e.getValue();
            BankData.Account a = d.accounts.get(u);
            if (a == null) {
                it.remove();
                continue;
            }
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (day > l.dueDay && !l.lateMarked) {
                l.lateMarked = true;
                a.credit = Math.max(0, a.credit - 2);
                d.setDirty();
                if (p != null) {
                    p.sendSystemMessage(Component.literal("🏦 대출 기한이 지났어요. 신용 등급이 내려가고 VIP 혜택이 멈춰요. 환전 · 입금할 때마다 절반이 자동으로 갚아져요")
                            .withStyle(ChatFormatting.RED));
                }
            } else if (day == l.dueDay && p != null) {
                p.sendSystemMessage(Component.literal("🏦 오늘이 대출 기한이에요. 남은 빚 " + GameTime.fmt(l.owed) + "칩").withStyle(ChatFormatting.YELLOW));
            }
        }
        cs.setDirty();
    }

    /** 3일 넘게 밀린 사람에게서 추심원이 하루 한 번 들고 있는 깨끗한 칩의 10%를 가져간다 */
    public static void collector(ServerPlayer p) {
        MinecraftServer server = p.level().getServer();
        CasinoState cs = CasinoState.get(server);
        CasinoState.Loan l = cs.loans.get(p.getUUID());
        if (l == null) return;
        long day = GameTime.day(server);
        if (day - l.dueDay < 3 || l.lastCollectDay == day) return;
        long carried = Chips.cleanOn(p);
        long take = Math.min(l.owed, Math.max(0, carried / 10));
        l.lastCollectDay = day;
        cs.setDirty();
        if (take <= 0) return;
        if (!Chips.take(p, take, false)) return;
        BankData d = BankData.get(server);
        d.burn(day, take);
        BankData.Account a = d.accounts.get(p.getUUID());
        if (a != null) d.log(a.owner, day, "추심", -take, a.balance, "들고 있던 칩");
        l.owed -= take;
        if (l.owed <= 0) cs.loans.remove(p.getUUID());
        p.sendSystemMessage(Component.literal("🕴 은행 추심원이 따라와 들고 있던 칩 " + GameTime.fmt(take) + "칩을 가져갔어요 (남은 빚 "
                + GameTime.fmt(Math.max(0, l.owed)) + "칩)").withStyle(ChatFormatting.RED));
    }
}
