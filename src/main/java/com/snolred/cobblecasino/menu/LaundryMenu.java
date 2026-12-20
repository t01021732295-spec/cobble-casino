package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.bank.GameTime;
import com.snolred.cobblecasino.registry.ModMenus;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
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
 * 세탁소 카운터 (밤에만): 더러운 칩을 맡기면 수수료 20%를 떼고 게임 하루 뒤 깨끗한 칩으로 돌려준다.
 * 맡긴 동안에는 세탁업자 장부(은행 장부의 laundry)에 이름이 남는다.
 */
public class LaundryMenu extends CasinoMenu {
    public static final int TRAY = 9;
    public static final int A_DEPOSIT = 1, A_COLLECT = 2;
    private final SimpleContainer tray = new SimpleContainer(TRAY) {
        @Override
        public void setChanged() {
            super.setChanged();
            LaundryMenu.this.slotsChanged(this);
        }
    };

    public LaundryMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private LaundryMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.LAUNDRY.get(), id, inv, pos);
        for (int i = 0; i < TRAY; i++) {
            addSlot(new Slot(tray, i, 8 + i * 18, 92) {
                @Override
                public boolean mayPlace(ItemStack s) {
                    return Chips.isDirty(s);
                }
            });
        }
        addPlayerSlots(inv, 8, 124);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        var server = sp.level().getServer();
        BankData.Laundry l = BankData.get(server).laundry.get(sp.getUUID());
        boolean ready = l != null && GameTime.ticks(server) >= l.readyTick;
        if (CasinoConfig.LAUNDRY_NIGHT_ONLY.get() && !GameTime.night(server) && !ready) {
            sp.sendOverlayMessage(Component.literal("🌙 세탁소는 밤에만 문을 열어요").withStyle(ChatFormatting.DARK_PURPLE));
            return;
        }
        openDirect(sp, pos, ready);
    }

    public static void openDirect(ServerPlayer sp, BlockPos pos, boolean ready) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new LaundryMenu(id, inv, pos), Component.translatable("container.cobblecasino.laundry")),
                buf -> {});
        if (sp.containerMenu instanceof LaundryMenu m) {
            m.ok(ready ? "맡기신 칩이 다 됐어요. 찾아 가세요" : "조용히 맡기고 가세요. 장부에는 이름만 남아요");
            m.sync();
        }
    }

    private double fee() {
        return player != null ? com.snolred.cobblecasino.game.Perks.laundryFee(player) : CasinoConfig.LAUNDRY_FEE.get();
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        BankData d = bank();
        long now = GameTime.ticks(server());
        BankData.Laundry l = d.laundry.get(sp.getUUID());
        if (action == A_DEPOSIT) {
            long dirty = Chips.dirtyIn(tray);
            if (dirty <= 0) {
                fail("더러운 칩을 칸에 넣어 주세요");
                return;
            }
            for (int i = 0; i < TRAY; i++) if (Chips.isDirty(tray.getItem(i))) tray.setItem(i, ItemStack.EMPTY);
            tray.setChanged();
            long payout = (long) Math.floor(dirty * (1.0 - fee()));
            long cut = dirty - payout;
            long ready = now + com.snolred.cobblecasino.game.Perks.laundryTicks(sp);
            if (l == null) {
                d.laundry.put(sp.getUUID(), new BankData.Laundry(dirty, payout, ready));
            } else {
                l.dirty += dirty;
                l.payout += payout;
                l.readyTick = Math.max(l.readyTick, ready);
            }
            d.burn(day(), cut);
            d.log(sp.getUUID(), day(), "세탁 맡김", 0, d.account(sp.getUUID()).map(a -> a.balance).orElse(0L), fmt(dirty) + "칩");
            d.setDirty();
            ding();
            ok(fmt(dirty) + "칩을 맡겼어요. 게임 하루 뒤 " + fmt(payout) + "칩을 찾아 가세요");
            com.snolred.cobblecasino.game.Progress.unlock(sp, "launder");
        } else if (action == A_COLLECT) {
            if (l == null) {
                fail("맡긴 칩이 없어요");
                return;
            }
            if (now < l.readyTick) {
                fail("아직이에요. 게임 시간으로 " + hours(l.readyTick - now) + " 더 기다려 주세요");
                return;
            }
            long payout = l.payout;
            d.laundry.remove(sp.getUUID());
            d.setDirty();
            Chips.give(sp, payout, false);
            ding();
            ok("깨끗한 칩 " + fmt(payout) + "칩을 찾았어요");
        }
    }

    private static String hours(long ticks) {
        long h = (ticks + 999) / 1000;
        return h + "시간";
    }

    @Override
    protected void write(CompoundTag t) {
        BankData d = bank();
        long now = GameTime.ticks(server());
        BankData.Laundry l = d.laundry.get(player.getUUID());
        t.putInt("fee_pct", (int) Math.round(fee() * 100));
        t.putLong("tray", Chips.dirtyIn(tray));
        t.putLong("tray_payout", (long) Math.floor(Chips.dirtyIn(tray) * (1.0 - fee())));
        t.putLong("dirty_on", Chips.dirtyOn(player));
        t.putBoolean("pending", l != null);
        if (l != null) {
            t.putLong("p_dirty", l.dirty);
            t.putLong("p_payout", l.payout);
            t.putLong("p_left", Math.max(0, l.readyTick - now));
        }
    }

    @Override
    public void slotsChanged(net.minecraft.world.Container c) {
        super.slotsChanged(c);
        if (player != null) sync();
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        if (!p.level().isClientSide()) giveBack(p, tray);
    }
}
