package com.snolred.cobblecasino.bank;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.item.CheckItem;
import com.snolred.cobblecasino.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

/**
 * 창구와 ATM 이 함께 쓰는 거래. 결과는 Result(성공 여부, 안내 문장)로 돌려준다.
 * 더러운 칩은 입금·수표·송금에 쓸 수 없다.
 */
public final class BankOps {
    private BankOps() {}

    public record Result(boolean ok, String msg) {
        public static Result ok(String m) {
            return new Result(true, m);
        }

        public static Result no(String m) {
            return new Result(false, m);
        }
    }

    private static long day(ServerPlayer sp) {
        return GameTime.day(sp.level().getServer());
    }

    /** 칸에 넣은 깨끗한 칩과 수표를 계좌에 넣는다. 더러운 칩 · 막힌 수표는 손님에게 돌려준다. */
    public static Result deposit(ServerPlayer sp, BankData d, BankData.Account a, Container tray) {
        long chips = 0, checks = 0, returnedDirty = 0;
        List<String> bad = new ArrayList<>();
        for (int i = 0; i < tray.getContainerSize(); i++) {
            ItemStack s = tray.getItem(i);
            if (s.isEmpty()) continue;
            if (Chips.isClean(s)) {
                chips += Chips.value(s);
                tray.setItem(i, ItemStack.EMPTY);
            } else if (Chips.isCheck(s)) {
                long serial = CheckItem.serial(s);
                BankData.Check c = d.checks.get(serial);
                if (c == null) {
                    bad.add(CheckItem.serialText(serial) + " 위조");
                } else if (c.status == BankData.CHECK_STOPPED) {
                    bad.add(CheckItem.serialText(serial) + " 지급 정지");
                } else if (c.status == BankData.CHECK_CASHED) {
                    bad.add(CheckItem.serialText(serial) + " 이미 지급됨");
                    tray.setItem(i, ItemStack.EMPTY);
                } else {
                    c.status = BankData.CHECK_CASHED;
                    checks += c.amount;
                    tray.setItem(i, ItemStack.EMPTY);
                }
            } else if (Chips.isDirty(s)) {
                returnedDirty += Chips.value(s);
            }
        }
        // 남은 것(더러운 칩, 막힌 수표)은 손님 가방으로
        for (int i = 0; i < tray.getContainerSize(); i++) {
            ItemStack s = tray.getItem(i);
            if (!s.isEmpty()) {
                Chips.giveStack(sp, s.copy());
                tray.setItem(i, ItemStack.EMPTY);
            }
        }
        tray.setChanged();
        long total = chips + checks;
        if (total > 0) d.change(a, total, day(sp), "입금", checks > 0 ? "수표 " + GameTime.fmt(checks) : "칩");
        StringBuilder sb = new StringBuilder();
        if (total > 0) sb.append(GameTime.fmt(total)).append("칩을 넣었어요");
        if (returnedDirty > 0) {
            if (sb.length() > 0) sb.append(". ");
            sb.append("더러운 칩 ").append(GameTime.fmt(returnedDirty)).append("칩은 돌려드렸어요");
        }
        if (!bad.isEmpty()) {
            if (sb.length() > 0) sb.append(". ");
            sb.append("받지 못한 수표: ").append(String.join(", ", bad));
        }
        if (total <= 0) return Result.no(sb.length() > 0 ? sb.toString() : "입금할 깨끗한 칩이나 수표를 칸에 넣어 주세요");
        return Result.ok(sb.toString());
    }

    /** 출금 (atm 이면 하루 한도 적용) */
    public static Result withdraw(ServerPlayer sp, BankData d, BankData.Account a, long amount, boolean atm) {
        if (amount <= 0) return Result.no("금액을 골라 주세요");
        long day = day(sp);
        if (atm) {
            if (a.atmDay != day) {
                a.atmDay = day;
                a.atmOut = 0;
            }
            long left = CasinoConfig.ATM_DAILY.get() - a.atmOut;
            if (amount > left) return Result.no("ATM 하루 출금 한도를 넘어요 (오늘 남은 한도 " + GameTime.fmt(Math.max(0, left)) + "칩). 창구는 한도가 없어요");
        }
        if (a.balance < amount) return Result.no("잔액이 모자라요 (잔액 " + GameTime.fmt(a.balance) + "칩)");
        d.change(a, -amount, day, atm ? "ATM 출금" : "창구 출금", "");
        if (atm) a.atmOut += amount;
        Chips.give(sp, amount, false);
        return Result.ok(GameTime.fmt(amount) + "칩을 꺼냈어요 (" + Chips.describe(amount) + ")");
    }

    /** 받을 사람: 계좌번호(110-...) 또는 플레이어 이름 */
    public static Optional<BankData.Account> target(BankData d, String who) {
        String w = who.trim();
        if (w.isEmpty()) return Optional.empty();
        if (w.startsWith("110")) {
            String no = w.replaceAll("[^0-9]", "");
            if (no.length() == 12) return d.byNo(no.substring(0, 3) + "-" + no.substring(3, 6) + "-" + no.substring(6));
        }
        return d.byName(w);
    }

    public static long transferFee(BankData.Account from, long amount) {
        if (from.tier() >= 7) return 0;
        return (long) Math.ceil(amount * CasinoConfig.TRANSFER_FEE.get());
    }

    public static Result transfer(ServerPlayer sp, BankData d, BankData.Account a, String who, long amount) {
        if (amount <= 0) return Result.no("보낼 금액을 정해 주세요");
        Optional<BankData.Account> to = target(d, who);
        if (to.isEmpty()) return Result.no("받는 계좌를 찾지 못했어요: " + who);
        BankData.Account b = to.get();
        if (b == a) return Result.no("내 계좌로는 보낼 수 없어요");
        long fee = transferFee(a, amount);
        if (a.balance < amount + fee) return Result.no("잔액이 모자라요 (보낼 돈 + 수수료 " + GameTime.fmt(fee) + "칩)");
        long day = day(sp);
        d.change(a, -amount, day, "송금", "→ " + b.name);
        if (fee > 0) {
            d.change(a, -fee, day, "송금 수수료", "");
            d.burn(day, fee);
        }
        d.change(b, amount, day, "받은 송금", "← " + a.name);
        ServerPlayer rcv = sp.level().getServer().getPlayerList().getPlayer(b.owner);
        if (rcv != null) {
            rcv.sendSystemMessage(Component.literal("🏦 " + a.name + " 님이 " + GameTime.fmt(amount) + "칩을 보냈어요 (잔액 "
                    + GameTime.fmt(b.balance) + "칩)").withStyle(ChatFormatting.GREEN));
        }
        return Result.ok(b.name + " 님에게 " + GameTime.fmt(amount) + "칩을 보냈어요" + (fee > 0 ? ". 수수료 " + GameTime.fmt(fee) + "칩" : ""));
    }

    public static Result issueCheck(ServerPlayer sp, BankData d, BankData.Account a, long amount) {
        long min = CasinoConfig.CHECK_MIN.get();
        if (amount < min) return Result.no("수표는 " + GameTime.fmt(min) + "칩부터 발행해요");
        if (a.balance < amount) return Result.no("잔액이 모자라요 (잔액 " + GameTime.fmt(a.balance) + "칩)");
        long day = day(sp);
        BankData.Check c = d.newCheck(a.owner, a.name, amount, day);
        d.change(a, -amount, day, "수표 발행", CheckItem.serialText(c.serial));
        Chips.giveStack(sp, CheckItem.create(ModItems.CHECK.get(), c.serial, amount, a.name));
        return Result.ok(GameTime.fmt(amount) + "칩 수표 " + CheckItem.serialText(c.serial) + "가 나왔어요");
    }

    public static Result stopCheck(ServerPlayer sp, BankData d, BankData.Account a, long serial) {
        BankData.Check c = d.checks.get(serial);
        if (c == null || !c.issuer.equals(a.owner)) return Result.no("내가 발행한 수표가 아니에요: " + CheckItem.serialText(serial));
        if (c.status != BankData.CHECK_VALID) return Result.no("이미 " + (c.status == BankData.CHECK_CASHED ? "지급된" : "지급 정지된") + " 수표예요");
        long fee = a.tier() >= 7 ? 0 : CasinoConfig.CHECK_STOP_FEE.get();
        if (a.balance < fee) return Result.no("지급 정지 수수료 " + GameTime.fmt(fee) + "칩이 모자라요");
        long day = day(sp);
        c.status = BankData.CHECK_STOPPED;
        if (fee > 0) {
            d.change(a, -fee, day, "지급 정지 수수료", CheckItem.serialText(serial));
            d.burn(day, fee);
        }
        // 지급 정지한 수표 금액은 계좌로 돌려준다
        d.change(a, c.amount, day, "지급 정지 환급", CheckItem.serialText(serial));
        d.setDirty();
        return Result.ok(CheckItem.serialText(serial) + " 수표 지급을 멈추고 " + GameTime.fmt(c.amount) + "칩을 계좌로 돌려드렸어요");
    }

    /** 아직 쓸 수 있는 내 수표 (최근 것부터 n장) */
    public static List<BankData.Check> openChecks(BankData d, BankData.Account a, int n) {
        List<BankData.Check> out = new ArrayList<>();
        for (BankData.Check c : d.checks.values()) if (c.issuer.equals(a.owner) && c.status == BankData.CHECK_VALID) out.add(c);
        out.sort((x, y) -> Long.compare(y.serial, x.serial));
        return out.size() > n ? out.subList(0, n) : out;
    }

    /** 명세표: 이름과 최근 거래가 적힌 종이 */
    public static void receipt(ServerPlayer sp, BankData d, BankData.Account a) {
        ItemStack paper = new ItemStack(Items.PAPER);
        paper.set(DataComponents.CUSTOM_NAME, Component.literal("코블 은행 명세표").withStyle(ChatFormatting.GREEN));
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(a.name + " · " + a.no).withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("잔액 " + GameTime.fmt(a.balance) + "칩 · 게임 " + (day(sp) + 1) + "일째").withStyle(ChatFormatting.WHITE));
        for (BankData.Entry e : d.history(a.owner, 6)) {
            lines.add(Component.literal((e.day() + 1) + "일 " + e.kind() + " " + (e.amount() > 0 ? "+" : "") + GameTime.fmt(e.amount())
                    + (e.memo().isEmpty() ? "" : " (" + e.memo() + ")")).withStyle(ChatFormatting.DARK_GRAY));
        }
        paper.set(DataComponents.LORE, new ItemLore(lines));
        Chips.giveStack(sp, paper);
    }
}
