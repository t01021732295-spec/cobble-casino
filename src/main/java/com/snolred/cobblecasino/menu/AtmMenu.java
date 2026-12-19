package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.BankOps;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.bank.Codes;
import com.snolred.cobblecasino.bank.Zones;
import com.snolred.cobblecasino.item.BankCardItem;
import com.snolred.cobblecasino.registry.ModMenus;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * 코블 은행 ATM (1×2). 카드 넣기 → 비밀번호 4자리 → 메뉴(입금·출금·송금·수표·잔액·내역·대출·카드 반환).
 * 남의 카드는 바로 뱉고, 비밀번호를 3번 틀리면 카드가 잠긴다. 하루 출금 2만 칩까지.
 */
public class AtmMenu extends CasinoMenu {
    public static final int TRAY = 9;
    public static final int STAGE_IDLE = 0, STAGE_PIN = 1, STAGE_MENU = 2;
    public static final int A_PIN = 1, A_DEPOSIT = 2, A_WITHDRAW = 3, A_TRANSFER = 4, A_CHECK = 5, A_STOP_CHECK = 6, A_CHANGE_PIN = 7,
            A_RECEIPT = 8, A_EJECT = 9, A_LOAN = 10, A_LOAN_REPAY = 11, A_LOAN_EXTEND = 12;

    private final SimpleContainer cardSlot = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            AtmMenu.this.slotsChanged(this);
        }
    };
    private final SimpleContainer tray = new SimpleContainer(TRAY);
    private int stage = STAGE_IDLE;
    private String cardNo = "";

    public AtmMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private AtmMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.ATM.get(), id, inv, pos);
        addSlot(new Slot(cardSlot, 0, 286, 132) {
            @Override
            public boolean mayPlace(ItemStack s) {
                return s.getItem() instanceof BankCardItem;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int i = 0; i < TRAY; i++) {
            addSlot(new Slot(tray, i, 79 + i * 18, 164) {
                @Override
                public boolean mayPlace(ItemStack s) {
                    return Chips.isChip(s) || Chips.isCheck(s);
                }
            });
        }
        addPlayerSlots(inv, 79, 188);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        if (CasinoConfig.ATM_NEEDS_SEAL.get() && sp.level() instanceof ServerLevel sl && !Zones.inside(sl, pos)) {
            sp.sendOverlayMessage(Component.literal("📵 이 ATM은 카지노 구역 밖이라 꺼져 있어요. 근처에 카지노 인장을 놓아 주세요").withStyle(ChatFormatting.RED));
            return;
        }
        openDirect(sp, pos);
    }

    /** 카드를 손에 들고 ATM 을 누르면 카드가 바로 들어간다 */
    public static void openDirect(ServerPlayer sp, BlockPos pos) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new AtmMenu(id, inv, pos), Component.translatable("container.cobblecasino.atm")),
                buf -> {});
        if (sp.containerMenu instanceof AtmMenu m) {
            m.ok("카드를 넣어 주세요");
            ItemStack hand = sp.getMainHandItem();
            if (hand.getItem() instanceof BankCardItem) m.cardSlot.setItem(0, hand.split(1));
            m.sync();
        }
    }

    /** 카드가 들어오면 바로 검사한다 */
    @Override
    public void slotsChanged(Container c) {
        super.slotsChanged(c);
        if (player == null || c != cardSlot) return;
        ItemStack s = cardSlot.getItem(0);
        if (s.isEmpty()) {
            if (stage != STAGE_IDLE) {
                stage = STAGE_IDLE;
                cardNo = "";
                ok("카드를 넣어 주세요");
            }
            sync();
            return;
        }
        if (stage != STAGE_IDLE) return;
        BankData d = bank();
        String no = BankCardItem.number(s);
        UUID owner = BankCardItem.owner(s);
        BankData.Card card = d.cards.get(no);
        String reason = null;
        if (owner == null || !owner.equals(player.getUUID()) || card == null || !card.owner.equals(player.getUUID())) reason = "본인 카드가 아니에요. 카드를 돌려드려요";
        else if (card.lost) reason = "분실 신고된 카드예요. 은행 창구에서 재발급받으세요";
        else if (card.locked) reason = "잠긴 카드예요. 은행 창구 분실·잠금 탭에서 풀어 주세요";
        else if (card.pinHash.isEmpty()) reason = "비밀번호가 없는 카드예요. 창구에서 정해 주세요";
        if (reason != null) {
            eject();
            buzz();
            fail(reason);
            sync();
            return;
        }
        cardNo = no;
        stage = STAGE_PIN;
        ok("비밀번호 4자리를 눌러 주세요");
        sync();
    }

    private void eject() {
        ItemStack s = cardSlot.removeItemNoUpdate(0);
        if (!s.isEmpty() && player != null) Chips.giveStack(player, s);
        stage = STAGE_IDLE;
        cardNo = "";
        cardSlot.setChanged();
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        BankData d = bank();
        BankData.Card card = d.cards.get(cardNo);
        if (action == A_EJECT) {
            eject();
            ok("카드를 받아 가세요");
            return;
        }
        if (stage == STAGE_IDLE || card == null) {
            fail("카드를 먼저 넣어 주세요");
            return;
        }
        if (stage == STAGE_PIN) {
            if (action != A_PIN) return;
            if (!Codes.validPin(text)) {
                fail("비밀번호는 숫자 4자리예요");
                return;
            }
            if (card.checkPin(text)) {
                card.fails = 0;
                d.setDirty();
                stage = STAGE_MENU;
                ding();
                ok("원하시는 거래를 골라 주세요");
            } else {
                card.fails++;
                int tries = CasinoConfig.PIN_TRIES.get();
                if (card.fails >= tries) {
                    card.locked = true;
                    d.setDirty();
                    eject();
                    buzz();
                    fail("비밀번호를 " + tries + "번 틀려서 카드가 잠겼어요. 은행 창구에서 풀어 주세요");
                } else {
                    d.setDirty();
                    buzz();
                    fail("비밀번호가 틀렸어요 (" + card.fails + "/" + tries + ")");
                }
            }
            return;
        }
        BankData.Account a = d.account(sp.getUUID()).orElse(null);
        if (a == null) {
            fail("계좌를 찾을 수 없어요");
            return;
        }
        BankOps.Result r = switch (action) {
            case A_DEPOSIT -> BankOps.deposit(sp, d, a, tray);
            case A_WITHDRAW -> BankOps.withdraw(sp, d, a, amount, true);
            case A_TRANSFER -> BankOps.transfer(sp, d, a, text, amount);
            case A_CHECK -> BankOps.issueCheck(sp, d, a, amount);
            case A_STOP_CHECK -> BankOps.stopCheck(sp, d, a, amount);
            case A_CHANGE_PIN -> changePin(d, card, text);
            case A_RECEIPT -> {
                BankOps.receipt(sp, d, a);
                yield new BankOps.Result(true, "명세표가 나왔어요");
            }
            case A_LOAN -> {
                if (amount <= 0) yield null;
                var lr = com.snolred.cobblecasino.bank.Loans.borrow(sp, a, amount);
                yield new BankOps.Result(lr.ok(), lr.msg());
            }
            case A_LOAN_REPAY -> {
                var lr = com.snolred.cobblecasino.bank.Loans.repay(sp, a, amount);
                yield new BankOps.Result(lr.ok(), lr.msg());
            }
            case A_LOAN_EXTEND -> {
                var lr = com.snolred.cobblecasino.bank.Loans.extend(sp, a);
                yield new BankOps.Result(lr.ok(), lr.msg());
            }
            default -> null;
        };
        if (r == null) return;
        if (r.ok()) {
            ding();
            ok(r.msg());
        } else {
            buzz();
            fail(r.msg());
        }
    }

    /** text = "지금번호새번호" (8자리) */
    private BankOps.Result changePin(BankData d, BankData.Card card, String text) {
        if (text.length() != 8 || !Codes.validPin(text.substring(0, 4)) || !Codes.validPin(text.substring(4))) {
            return new BankOps.Result(false, "지금 비밀번호와 새 비밀번호를 4자리씩 눌러 주세요");
        }
        if (!card.checkPin(text.substring(0, 4))) return new BankOps.Result(false, "지금 비밀번호가 틀렸어요");
        card.setPin(text.substring(4));
        d.setDirty();
        return new BankOps.Result(true, "비밀번호를 바꿨어요");
    }

    @Override
    protected void write(CompoundTag t) {
        t.putInt("stage", stage);
        BankData d = bank();
        BankData.Card card = d.cards.get(cardNo);
        if (card != null) {
            t.putString("card_no", card.no);
            t.putInt("card_tier", card.tier);
            t.putInt("fails", card.fails);
        }
        t.putLong("clean", Chips.cleanOn(player));
        t.putLong("dirty", Chips.dirtyOn(player));
        t.putLong("check_min", CasinoConfig.CHECK_MIN.get());
        d.account(player.getUUID()).ifPresent(acc -> {
            var srv = player.level().getServer();
            t.putString("loan_credit", com.snolred.cobblecasino.bank.Loans.CREDIT_NAME[com.snolred.cobblecasino.bank.Loans.credit(acc)]);
            t.putLong("loan_limit", Math.min(com.snolred.cobblecasino.bank.Loans.limit(acc), com.snolred.cobblecasino.bank.Loans.poolLeft(srv)));
            t.putInt("loan_rate", (int) Math.round(com.snolred.cobblecasino.bank.Loans.rate(acc) * 100));
            var ln = com.snolred.cobblecasino.world.CasinoState.get(srv).loans.get(player.getUUID());
            if (ln != null) {
                t.putLong("loan_owed", ln.owed);
                t.putLong("loan_left", ln.dueDay - com.snolred.cobblecasino.bank.GameTime.day(srv));
            }
        });
        t.putInt("fee_pct10", (int) Math.round(CasinoConfig.TRANSFER_FEE.get() * 1000));
        if (stage != STAGE_MENU) return;
        BankData.Account a = d.account(player.getUUID()).orElse(null);
        if (a == null) return;
        t.putString("no", a.no);
        t.putString("name", a.name);
        t.putLong("balance", a.balance);
        t.putInt("tier", a.tier());
        long today = day();
        long used = a.atmDay == today ? a.atmOut : 0;
        t.putLong("atm_left", Math.max(0, CasinoConfig.ATM_DAILY.get() - used));
        ListTag hist = new ListTag();
        for (BankData.Entry e : d.history(a.owner, 7)) {
            hist.add(StringTag.valueOf((e.day() + 1) + "일 " + e.kind() + " " + (e.amount() > 0 ? "+" : "") + fmt(e.amount())));
        }
        t.put("history", hist);
        ListTag others = new ListTag();
        for (BankData.Account o : d.accounts.values()) {
            if (o != a && others.size() < 6) others.add(StringTag.valueOf(o.name));
        }
        t.put("others", others);
        ListTag checks = new ListTag();
        for (BankData.Check c2 : BankOps.openChecks(d, a, 4)) {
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
        if (!p.level().isClientSide()) {
            giveBack(p, cardSlot);
            giveBack(p, tray);
        }
    }
}
