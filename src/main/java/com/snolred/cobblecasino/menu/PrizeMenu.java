package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.game.Prizes;
import com.snolred.cobblecasino.registry.ModMenus;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/**
 * 경품 상점 (경품 진열대 2×1 블록). 딴 칩이 빠져나가는 유일한 출구.
 * 깨끗한 칩이나 계좌 잔액으로만 사고, 더러운 칩은 받지 않는다. 한정 경품은 서버 전체 주간 재고.
 * 실버 카드(3등급)부터 할인.
 */
public class PrizeMenu extends CasinoMenu {
    public static final int A_TAB = 1, A_SELECT = 2, A_BUY_CHIPS = 3, A_BUY_BANK = 4;

    private int tab;
    private String sel = Prizes.ALL.get(0).id();

    public PrizeMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private PrizeMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.PRIZE.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new PrizeMenu(id, inv, pos), Component.translatable("container.cobblecasino.prize")),
                buf -> {});
        if (sp.containerMenu instanceof PrizeMenu m) {
            m.ok("경품을 고르고 교환하세요. 더러운 칩은 받지 않아요");
            m.sync();
        }
    }

    private void refreshWeek(BankData d) {
        long w = Prizes.weekKey();
        if (d.prizeWeek != w) {
            d.prizeWeek = w;
            d.prizeSold.clear();
            d.setDirty();
        }
    }

    private int discountPct(BankData d) {
        return d.tierOf(player.getUUID()) >= 3 ? (int) Math.round(CasinoConfig.PRIZE_DISCOUNT.get() * 100) : 0;
    }

    private long price(BankData d, Prizes.Prize p) {
        int pct = discountPct(d);
        return pct <= 0 ? p.price() : (long) Math.ceil(p.price() * (100 - pct) / 100.0);
    }

    /** 이번 주 남은 개수 (-1 = 제한 없음) */
    private int left(BankData d, Prizes.Prize p) {
        if (p.weekly() < 0) return -1;
        return Math.max(0, p.weekly() - d.prizeSold.getOrDefault(p.id(), 0));
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        BankData d = bank();
        refreshWeek(d);
        switch (action) {
            case A_TAB -> {
                tab = (int) Math.max(0, Math.min(Prizes.TABS.length - 1, amount));
                for (Prizes.Prize p : Prizes.ALL) {
                    if (p.tab() == tab) {
                        sel = p.id();
                        break;
                    }
                }
                ok("");
            }
            case A_SELECT -> {
                if (Prizes.byId(text) != null) sel = text;
                ok("");
            }
            case A_BUY_CHIPS, A_BUY_BANK -> {
                Prizes.Prize p = Prizes.byId(sel);
                if (p == null) return;
                int left = left(d, p);
                if (left == 0) {
                    fail("이번 주 재고가 없어요. 일요일 0시에 다시 채워져요");
                    buzz();
                    return;
                }
                long cost = price(d, p);
                if (action == A_BUY_CHIPS) {
                    long have = Chips.cleanOn(sp);
                    if (have < cost) {
                        fail("깨끗한 칩이 " + fmt(cost - have) + "개 모자라요" + (Chips.dirtyOn(sp) > 0 ? " (더러운 칩은 받지 않아요)" : ""));
                        buzz();
                        return;
                    }
                    Chips.take(sp, cost, false);
                } else {
                    Optional<BankData.Account> a = d.account(sp.getUUID());
                    if (a.isEmpty()) {
                        fail("계좌가 없어요. 은행 창구에서 열어 주세요");
                        return;
                    }
                    if (!d.change(a.get(), -cost, day(), "경품", p.name())) {
                        fail("계좌 잔액이 " + fmt(cost - a.get().balance) + "칩 모자라요");
                        buzz();
                        return;
                    }
                }
                if (p.weekly() >= 0) d.prizeSold.merge(p.id(), 1, Integer::sum);
                d.burn(day(), cost);
                d.record(day(), sp.getName().getString(), "경품", cost, 0, p.name());
                Chips.giveStack(sp, Prizes.make(p, sp.level().registryAccess()));
                sp.inventoryMenu.broadcastChanges();
                sound(SoundEvents.PLAYER_LEVELUP, 1.4F);
                ok(p.name() + " 교환 완료! 가방에 들어갔어요 (" + fmt(cost) + "칩" + (action == A_BUY_BANK ? ", 계좌에서" : "") + ")");
            }
            default -> {
            }
        }
    }

    @Override
    protected void write(CompoundTag t) {
        BankData d = bank();
        refreshWeek(d);
        t.putInt("tab", tab);
        t.putString("sel", sel);
        for (Prizes.Prize p : Prizes.ALL) {
            t.putLong("price_" + p.id(), price(d, p));
            t.putInt("left_" + p.id(), left(d, p));
        }
        t.putInt("discount", discountPct(d));
        t.putLong("clean", Chips.cleanOn(player));
        t.putLong("dirty", Chips.dirtyOn(player));
        t.putLong("bank", d.account(player.getUUID()).map(a -> a.balance).orElse(-1L));
    }
}
