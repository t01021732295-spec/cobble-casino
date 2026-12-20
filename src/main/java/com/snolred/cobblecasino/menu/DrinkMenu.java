package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.bank.Tiers;
import com.snolred.cobblecasino.game.Drinks;
import com.snolred.cobblecasino.game.Happenings;
import com.snolred.cobblecasino.game.Perks;
import com.snolred.cobblecasino.game.Wager;
import com.snolred.cobblecasino.registry.ModItems;
import com.snolred.cobblecasino.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * 음료 가게 (음료 자판기 · 커피 머신 · 칵테일 바). 가방의 칩으로 산다 (더러운 칩도 받음, 더러운 칩부터).
 * 해피 아워에는 반값. 골드 등급부터는 바에서 하루 1잔 공짜 (VIP 라운지 공짜 음료와 같은 횟수).
 */
public class DrinkMenu extends CasinoMenu {
    public static final int A_SELECT = 1, A_BUY = 2, A_BUY5 = 3, A_FREE = 4;
    public final int shop;
    private String sel;

    public DrinkMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, null, buf.readVarInt());
    }

    private DrinkMenu(int id, Inventory inv, @Nullable BlockPos pos, int shop) {
        super(ModMenus.DRINK.get(), id, inv, pos);
        this.shop = Math.max(0, Math.min(2, shop));
        for (Drinks.Drink d : Drinks.ALL) {
            if (d.shop() == this.shop) {
                sel = d.id();
                break;
            }
        }
    }

    public static java.util.function.BiConsumer<ServerPlayer, BlockPos> opener(int shop) {
        return (sp, pos) -> {
            sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new DrinkMenu(id, inv, pos, shop), Component.literal(Drinks.SHOP_NAME[shop])),
                    buf -> buf.writeVarInt(shop));
            if (sp.containerMenu instanceof DrinkMenu m) {
                m.ok(shop == Drinks.BAR ? "바텐더: 어떤 걸로 드릴까요?" : "음료를 고르고 사기를 누르세요");
                m.sync();
            }
        };
    }

    private long price(Drinks.Drink d) {
        long p = d.price();
        if (player != null && Happenings.happyHour(player.level().getServer())) p = Math.max(1, p / 2);
        return p;
    }

    private @Nullable Boolean vvip;

    /** VVIP 룸 안의 바 · 자판기 · 커피 머신 (VVIP 등급부터 아무 음료나 하루 3잔 공짜) */
    private boolean vvip() {
        if (vvip == null) vvip = com.snolred.cobblecasino.game.Vvip.inRoom(player.level(), pos);
        return vvip;
    }

    private int vvipFree(ServerPlayer sp) {
        return vvip() ? com.snolred.cobblecasino.game.Vvip.freeDrinksLeft(sp) : 0;
    }

    private boolean canFree(ServerPlayer sp) {
        if (vvipFree(sp) > 0) return true;
        return shop == Drinks.BAR && Perks.has(sp, 4) && Perks.left(sp, Perks.DRINK, 1) > 0;
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        switch (action) {
            case A_SELECT -> {
                Drinks.Drink d = Drinks.byId(text);
                if (d != null && d.shop() == shop) sel = d.id();
                ok("");
            }
            case A_BUY, A_BUY5, A_FREE -> {
                Drinks.Drink d = Drinks.byId(sel);
                if (d == null) return;
                BankData bd = bank();
                if (bd.tierOf(sp.getUUID()) < d.minTier()) {
                    fail(d.name() + "은(는) " + Tiers.NAME[d.minTier() - 1] + " 등급부터 주문할 수 있어요");
                    buzz();
                    return;
                }
                if (action == A_FREE && vvipFree(sp) > 0) {
                    Perks.use(sp, com.snolred.cobblecasino.game.Vvip.DRINK_KEY);
                    com.snolred.cobblecasino.game.Progress.unlock(sp, "vvip_drink");
                    Chips.giveStack(sp, new ItemStack(ModItems.DRINKS.get(d.id()).get()));
                    sound(SoundEvents.BOTTLE_FILL, 1.2F);
                    ok("VVIP 서비스: " + d.name() + " 한 잔! (오늘 " + vvipFree(sp) + "잔 더 공짜)");
                    return;
                }
                if (action == A_FREE) {
                    if (!canFree(sp)) {
                        fail("오늘 공짜 음료는 이미 받았어요");
                        return;
                    }
                    if (d.price() > 300) {
                        fail("공짜 음료는 300칩 이하 음료만 돼요");
                        return;
                    }
                    Perks.use(sp, Perks.DRINK);
                    Chips.giveStack(sp, new ItemStack(ModItems.DRINKS.get(d.id()).get()));
                    sound(SoundEvents.BOTTLE_FILL, 1.2F);
                    ok("바텐더: 오늘은 서비스예요. " + d.name() + " 한 잔!");
                    return;
                }
                int n = action == A_BUY5 ? 5 : 1;
                long cost = price(d) * n;
                Wager.Stake s = Wager.take(sp, cost);
                if (s == null) {
                    fail("칩이 " + fmt(cost - Wager.available(sp)) + "개 모자라요");
                    buzz();
                    return;
                }
                bd.burn(day(), cost);
                bd.record(day(), sp.getName().getString(), "음료", cost, 0, d.name() + " ×" + n);
                bd.setDirty();
                Chips.giveStack(sp, new ItemStack(ModItems.DRINKS.get(d.id()).get(), n));
                sp.inventoryMenu.broadcastChanges();
                sound(shop == Drinks.COFFEE ? SoundEvents.BREWING_STAND_BREW : shop == Drinks.BAR ? SoundEvents.BOTTLE_FILL : SoundEvents.IRON_TRAPDOOR_OPEN, 1.3F);
                ok(d.name() + " " + n + "개 (" + fmt(cost) + "칩)" + (Happenings.happyHour(sp.level().getServer()) ? " · 해피 아워 반값!" : ""));
            }
            default -> {
            }
        }
    }

    @Override
    protected void write(CompoundTag t) {
        t.putInt("shop", shop);
        t.putString("sel", sel == null ? "" : sel);
        for (Drinks.Drink d : Drinks.ALL) if (d.shop() == shop) t.putLong("price_" + d.id(), price(d));
        t.putInt("tier", bank().tierOf(player.getUUID()));
        t.putBoolean("happy", Happenings.happyHour(player.level().getServer()));
        t.putBoolean("free", canFree(player));
        t.putInt("vvip_free", vvipFree(player));
        t.putLong("chips", Wager.available(player));
    }
}
