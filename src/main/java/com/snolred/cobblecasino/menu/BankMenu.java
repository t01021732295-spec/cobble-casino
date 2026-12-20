package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.BankOps;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.bank.Codes;
import com.snolred.cobblecasino.bank.Tiers;
import com.snolred.cobblecasino.item.BankCardItem;
import com.snolred.cobblecasino.registry.ModItems;
import com.snolred.cobblecasino.registry.ModMenus;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * 은행 창구 (2×1): 계좌 개설, 카드 발급·재발급, 비밀번호, 한도 없는 입출금, 송금, 수표, 분실 신고, 잠금 해제, ATM 구매.
 * 창구는 본인 확인으로 거래하므로 카드가 없어도 된다.
 */
public class BankMenu extends CasinoMenu {
    public static final int TRAY = 9;
    public static final int A_OPEN = 1, A_ISSUE_CARD = 2, A_CHANGE_PIN = 3, A_DEPOSIT = 4, A_WITHDRAW = 5, A_TRANSFER = 6, A_CHECK = 7,
            A_STOP_CHECK = 8, A_REPORT_LOST = 9, A_UNLOCK = 10, A_BUY_ATM = 11, A_LOAN = 12, A_LOAN_REPAY = 13, A_LOAN_EXTEND = 14, A_UPGRADE = 15;

    private final SimpleContainer tray = new SimpleContainer(TRAY);

    public BankMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private BankMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.BANK.get(), id, inv, pos);
        for (int i = 0; i < TRAY; i++) {
            addSlot(new Slot(tray, i, 59 + i * 18, 174) {
                @Override
                public boolean mayPlace(ItemStack s) {
                    return Chips.isChip(s) || Chips.isCheck(s);
                }
            });
        }
        addPlayerSlots(inv, 59, 202);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new BankMenu(id, inv, pos), Component.translatable("container.cobblecasino.bank")),
                buf -> {});
        if (sp.containerMenu instanceof BankMenu m) {
            m.ok(BankData.get(sp.level().getServer()).account(sp.getUUID()).isPresent() ? "어서 오세요, 코블 은행입니다" : "처음이시군요. 계좌부터 열어 드릴까요?");
            m.sync();
        }
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        BankData d = bank();
        Optional<BankData.Account> oa = d.account(sp.getUUID());
        if (action == A_OPEN) {
            if (oa.isPresent()) {
                fail("이미 계좌가 있어요: " + oa.get().no);
                return;
            }
            BankData.Account a = d.open(sp.getUUID(), sp.getName().getString(), day());
            ding();
            ok("계좌를 열었어요: " + a.no + ". 이제 카드 탭에서 카드를 받으세요");
            return;
        }
        if (oa.isEmpty()) {
            fail("먼저 계좌를 열어 주세요");
            buzz();
            return;
        }
        BankData.Account a = oa.get();
        a.name = sp.getName().getString();
        BankData.Card card = a.card.isEmpty() ? null : d.cards.get(a.card);
        BankOps.Result r = null;
        switch (action) {
            case A_ISSUE_CARD -> {
                if (!Codes.validPin(text)) {
                    fail("비밀번호는 숫자 4자리예요");
                    return;
                }
                boolean reissue = card != null;
                if (card != null && !card.lost) {
                    fail("이미 카드가 있어요. 잃어버렸다면 분실·잠금 탭에서 신고해 주세요");
                    return;
                }
                long fee = reissue ? CasinoConfig.REISSUE_FEE.get() : 0;
                if (a.balance < fee) {
                    fail("재발급 수수료 " + fmt(fee) + "칩이 모자라요. 먼저 입금해 주세요");
                    return;
                }
                if (fee > 0) {
                    d.change(a, -fee, day(), "카드 재발급", "");
                    d.burn(day(), fee);
                }
                BankData.Card c = d.issueCard(a, a.tier(), text);
                Chips.giveStack(sp, BankCardItem.create(ModItems.card(c.tier), c.no, sp.getUUID(), a.name));
                d.log(sp.getUUID(), day(), reissue ? "카드 재발급" : "카드 발급", 0, a.balance, BankCardItem.pretty(c.no));
                ding();
                ok(Tiers.CARD[c.tier - 1] + " " + BankCardItem.pretty(c.no) + " 발급 완료" + (fee > 0 ? " (수수료 " + fmt(fee) + "칩)" : ""));
            }
            case A_CHANGE_PIN -> {
                if (card == null || card.lost) {
                    fail("쓰고 있는 카드가 없어요");
                    return;
                }
                if (!Codes.validPin(text)) {
                    fail("비밀번호는 숫자 4자리예요");
                    return;
                }
                card.setPin(text);
                card.locked = false;
                d.setDirty();
                ding();
                ok("카드 비밀번호를 바꿨어요");
            }
            case A_DEPOSIT -> {
                long before = a.balance;
                r = BankOps.deposit(sp, d, a, tray);
                long auto = com.snolred.cobblecasino.bank.Loans.autoCollectFromAccount(server(), a, Math.max(0, a.balance - before));
                if (auto > 0 && r.ok()) r = new BankOps.Result(true, r.msg() + ". 연체 대출 " + fmt(auto) + "칩이 자동으로 갚아졌어요");
            }
            case A_LOAN -> {
                var lr = com.snolred.cobblecasino.bank.Loans.borrow(sp, a, amount);
                r = new BankOps.Result(lr.ok(), lr.msg());
            }
            case A_LOAN_REPAY -> {
                var lr = com.snolred.cobblecasino.bank.Loans.repay(sp, a, amount);
                r = new BankOps.Result(lr.ok(), lr.msg());
            }
            case A_LOAN_EXTEND -> {
                var lr = com.snolred.cobblecasino.bank.Loans.extend(sp, a);
                r = new BankOps.Result(lr.ok(), lr.msg());
            }
            case A_UPGRADE -> {
                if (card == null || card.lost) {
                    fail("먼저 카드를 받아 주세요");
                    return;
                }
                int tier = a.tier();
                if (tier <= card.tier) {
                    fail("지금 등급(" + Tiers.NAME[tier - 1] + ") 카드를 이미 쓰고 있어요");
                    return;
                }
                card.tier = tier;
                d.setDirty();
                // 같은 번호 · 같은 비밀번호로 새 등급 카드를 찍어 준다 (예전 카드는 회수)
                var inv = sp.getInventory();
                for (int i = 0; i < inv.getContainerSize(); i++) {
                    ItemStack it = inv.getItem(i);
                    if (it.getItem() instanceof BankCardItem && card.no.equals(BankCardItem.number(it))) inv.setItem(i, ItemStack.EMPTY);
                }
                Chips.giveStack(sp, BankCardItem.create(ModItems.card(tier), card.no, sp.getUUID(), a.name));
                d.log(sp.getUUID(), day(), "카드 등급 올림", 0, a.balance, Tiers.CARD[tier - 1]);
                ding();
                ok(Tiers.CARD[tier - 1] + "로 바꿔 드렸어요. 번호와 비밀번호는 그대로예요. 특수 능력: " + Tiers.PERK[tier - 1]);
            }
            case A_WITHDRAW -> r = BankOps.withdraw(sp, d, a, amount, false);
            case A_TRANSFER -> r = BankOps.transfer(sp, d, a, text, amount);
            case A_CHECK -> r = BankOps.issueCheck(sp, d, a, amount);
            case A_STOP_CHECK -> r = BankOps.stopCheck(sp, d, a, amount);
            case A_REPORT_LOST -> {
                if (card == null || card.lost) {
                    fail("신고할 카드가 없어요");
                    return;
                }
                card.lost = true;
                d.log(sp.getUUID(), day(), "분실 신고", 0, a.balance, BankCardItem.pretty(card.no));
                d.setDirty();
                ok("옛 카드 " + BankCardItem.pretty(card.no) + "를 막았어요. 새 비밀번호를 정해 재발급받으세요 (" + fmt(CasinoConfig.REISSUE_FEE.get()) + "칩)");
            }
            case A_UNLOCK -> {
                if (card == null || !card.locked) {
                    fail("잠긴 카드가 없어요");
                    return;
                }
                card.locked = false;
                card.fails = 0;
                d.setDirty();
                ding();
                ok("카드 잠금을 풀었어요. 비밀번호가 기억나지 않으면 카드 탭에서 바꿀 수 있어요");
            }
            case A_BUY_ATM -> {
                long price = CasinoConfig.ATM_PRICE.get();
                if (a.balance < price) {
                    fail("ATM은 " + fmt(price) + "칩이에요. 잔액이 모자라요");
                    return;
                }
                d.change(a, -price, day(), "ATM 구매", "");
                d.burn(day(), price);
                Chips.giveStack(sp, new ItemStack(ModItems.ATM.get()));
                ding();
                ok("ATM을 샀어요. 카지노 인장 구역 안에 설치해 주세요");
            }
            default -> {
            }
        }
        if (r != null) {
            if (r.ok()) {
                ding();
                ok(r.msg());
            } else {
                buzz();
                fail(r.msg());
            }
        }
    }

    @Override
    protected void write(CompoundTag t) {
        BankData d = bank();
        Optional<BankData.Account> oa = d.account(player.getUUID());
        t.putBoolean("has", oa.isPresent());
        t.putLong("clean", Chips.cleanOn(player));
        t.putLong("dirty", Chips.dirtyOn(player));
        t.putLong("reissue_fee", CasinoConfig.REISSUE_FEE.get());
        t.putLong("atm_price", CasinoConfig.ATM_PRICE.get());
        t.putLong("check_min", CasinoConfig.CHECK_MIN.get());
        t.putLong("stop_fee", CasinoConfig.CHECK_STOP_FEE.get());
        t.putInt("fee_pct10", (int) Math.round(CasinoConfig.TRANSFER_FEE.get() * 1000));
        if (oa.isEmpty()) return;
        BankData.Account a = oa.get();
        t.putString("no", a.no);
        t.putString("name", a.name);
        t.putLong("balance", a.balance);
        t.putInt("tier", a.tier());
        t.putLong("bet", a.totalBet);
        BankData.Card c = a.card.isEmpty() ? null : d.cards.get(a.card);
        t.putBoolean("card", c != null);
        if (c != null) {
            t.putString("card_no", c.no);
            t.putInt("card_tier", c.tier);
            t.putBoolean("card_locked", c.locked);
            t.putBoolean("card_lost", c.lost);
        }
        // 대출 (2단계)
        var cs = com.snolred.cobblecasino.world.CasinoState.get(server());
        var loan = cs.loans.get(a.owner);
        t.putInt("credit", com.snolred.cobblecasino.bank.Loans.credit(a));
        t.putString("credit_name", com.snolred.cobblecasino.bank.Loans.CREDIT_NAME[com.snolred.cobblecasino.bank.Loans.credit(a)]);
        t.putLong("loan_limit", Math.min(com.snolred.cobblecasino.bank.Loans.limit(a), com.snolred.cobblecasino.bank.Loans.poolLeft(server())));
        t.putInt("loan_rate", (int) Math.round(com.snolred.cobblecasino.bank.Loans.rate(a) * 100));
        t.putInt("loan_days", CasinoConfig.LOAN_DAYS.get());
        t.putLong("today", day());
        if (loan != null) {
            t.putLong("loan_owed", loan.owed);
            t.putLong("loan_principal", loan.principal);
            t.putLong("loan_due", loan.dueDay);
            t.putBoolean("loan_extended", loan.extended);
        }
        t.putBoolean("can_upgrade", c != null && !c.lost && a.tier() > c.tier);
        t.putString("perk", Tiers.PERK[a.tier() - 1]);
        ListTag hist = new ListTag();
        for (BankData.Entry e : d.history(a.owner, 8)) {
            hist.add(StringTag.valueOf((e.day() + 1) + "일 · " + e.kind() + " " + (e.amount() > 0 ? "+" : "") + fmt(e.amount())
                    + (e.memo().isEmpty() ? "" : " · " + e.memo())));
        }
        t.put("history", hist);
        ListTag checks = new ListTag();
        for (BankData.Check c2 : BankOps.openChecks(d, a, 6)) {
            CompoundTag ct = new CompoundTag();
            ct.putLong("serial", c2.serial);
            ct.putLong("amount", c2.amount);
            checks.add(ct);
        }
        t.put("checks", checks);
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        if (!p.level().isClientSide()) giveBack(p, tray);
    }
}
