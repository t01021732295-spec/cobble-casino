package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.bank.Rates;
import com.snolred.cobblecasino.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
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
 * 환전소 카운터: 철·금·에메랄드·다이아를 깨끗한 칩으로 바꾼다.
 * 동적 환율(많이 팔린 자원은 내려감)과 1인 하루 한도(2,000칩)를 지킨다. 칩을 자원으로 되돌리는 길은 없다.
 */
public class ExchangeMenu extends CasinoMenu {
    public static final int TRAY = 4;
    public static final int A_EXCHANGE = 1;

    private final SimpleContainer tray = new SimpleContainer(TRAY) {
        @Override
        public void setChanged() {
            super.setChanged();
            ExchangeMenu.this.slotsChanged(this);
        }
    };

    /** 클라이언트 */
    public ExchangeMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private ExchangeMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.EXCHANGE.get(), id, inv, pos);
        for (int i = 0; i < TRAY; i++) {
            addSlot(new Slot(tray, i, 26 + i * 22, 58) {
                @Override
                public boolean mayPlace(ItemStack s) {
                    return Rates.index(s) >= 0;
                }
            });
        }
        addPlayerSlots(inv, 26, 118);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        Rates.refresh(sp.level().getServer());
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new ExchangeMenu(id, inv, pos), Component.translatable("container.cobblecasino.exchange")),
                buf -> {});
        if (sp.containerMenu instanceof ExchangeMenu m) m.sync();
    }

    @Override
    public void slotsChanged(Container c) {
        super.slotsChanged(c);
        if (player != null) sync();
    }

    /** 지금 칸에 든 자원으로 받을 칩과 쓰는 개수 (한도 적용). [칩, 자원0 개수, 자원1 ...] */
    private long[] quote(BankData d, long room) {
        long[] out = new long[1 + TRAY];
        long left = room;
        for (int i = 0; i < TRAY; i++) {
            ItemStack s = tray.getItem(i);
            int k = Rates.index(s);
            if (k < 0 || s.isEmpty()) continue;
            double price = Rates.price(d, k);
            if (price <= 0) continue;
            int units = s.getCount();
            long chips = (long) Math.floor(units * price);
            if (chips > left) {
                units = (int) Math.floor(left / price);
                chips = (long) Math.floor(units * price);
            }
            out[1 + i] = units;
            out[0] += chips;
            left -= chips;
        }
        return out;
    }

    private long room(BankData d) {
        return Math.max(0, CasinoConfig.DAILY_LIMIT.get() - d.exchangedToday(player.getUUID(), day()));
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        if (action != A_EXCHANGE) return;
        BankData d = bank();
        Rates.refresh(server());
        long room = room(d);
        if (room <= 0) {
            fail("오늘 환전 한도를 다 썼어요. 내일 다시 와 주세요");
            buzz();
            return;
        }
        long[] q = quote(d, room);
        if (q[0] <= 0) {
            fail("칸에 철·금·에메랄드·다이아를 넣어 주세요");
            buzz();
            return;
        }
        // 실제로 계산: 칸마다 환율을 다시 읽으며 처리 (중간에 환율이 내려갈 수 있음)
        long total = 0;
        StringBuilder used = new StringBuilder();
        for (int i = 0; i < TRAY; i++) {
            int units = (int) q[1 + i];
            if (units <= 0) continue;
            ItemStack s = tray.getItem(i);
            int k = Rates.index(s);
            if (k < 0) continue;
            long chips = (long) Math.floor(units * Rates.price(d, k));
            if (total + chips > room) {
                units = (int) Math.floor((room - total) / Rates.price(d, k));
                chips = (long) Math.floor(units * Rates.price(d, k));
            }
            if (units <= 0) continue;
            s.shrink(units);
            Rates.sold(d, k, units);
            total += chips;
            if (used.length() > 0) used.append(", ");
            used.append(Rates.NAMES[k]).append(' ').append(units).append('개');
        }
        tray.setChanged();
        if (total <= 0) {
            fail("환전할 수 있는 양이 없어요");
            return;
        }
        d.addExchanged(sp.getUUID(), day(), total);
        d.mint(day(), total);
        Chips.give(sp, total, false);
        long auto = com.snolred.cobblecasino.bank.Loans.autoCollectFromChips(sp, total);
        ding();
        ok(used + " → " + fmt(total) + "칩 (" + Chips.describe(total) + ")" + (auto > 0 ? ". 연체 대출 " + fmt(auto) + "칩이 자동으로 갚아졌어요" : ""));
    }

    @Override
    protected void write(CompoundTag t) {
        BankData d = bank();
        long room = room(d);
        long[] q = quote(d, room);
        t.putLong("quote", q[0]);
        t.putLong("room", room);
        t.putLong("limit", CasinoConfig.DAILY_LIMIT.get());
        t.putString("breakdown", q[0] > 0 ? Chips.describe(q[0]) : "");
        for (int k = 0; k < Rates.KEYS.length; k++) {
            t.putInt("base" + k, Rates.base(k));
            t.putInt("pct" + k, (int) Math.round(Rates.mul(d, Rates.KEYS[k]) * 100));
            t.putInt("price100_" + k, (int) Math.round(Rates.price(d, k) * 100));
        }
        t.putLong("clean", Chips.cleanOn(player));
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        if (!p.level().isClientSide()) giveBack(p, tray);
    }
}
