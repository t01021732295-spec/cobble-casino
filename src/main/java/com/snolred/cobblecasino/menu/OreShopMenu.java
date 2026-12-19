package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.game.MysteryOre;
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

/** 광석 상자: 미확인 광석을 산다 (깨끗한 칩만). 캐는 건 월드에서. */
public class OreShopMenu extends CasinoMenu {
    public static final int A_BUY = 1;
    private int buyId, lastN;

    public OreShopMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private OreShopMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.ORE_SHOP.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new OreShopMenu(id, inv, pos), Component.translatable("container.cobblecasino.ore_shop")), buf -> {});
        if (sp.containerMenu instanceof OreShopMenu m) {
            m.ok("사서 바닥에 놓고 곡괭이로 캐 보세요. 무엇이 나올지는 캐 봐야 알아요");
            m.sync();
        }
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        if (action != A_BUY || (amount != 1 && amount != 5)) return;
        int n = (int) amount;
        long cost = MysteryOre.PRICE * n;
        if (Chips.cleanOn(sp) < cost) {
            fail("깨끗한 칩이 " + fmt(cost) + "칩 있어야 해요 (더러운 칩은 세탁소에서)");
            buzz();
            return;
        }
        if (!Chips.take(sp, cost, false)) return;
        Chips.giveStack(sp, new ItemStack(ModItems.MYSTERY_ORE.get(), n));
        Wager.spend(sp, "미확인 광석", cost, n + "개");
        buyId++;
        lastN = n;
        sound(SoundEvents.STONE_PLACE, 0.7F);
        ok("미확인 광석 " + n + "개를 샀어요. 곡괭이로 캐 보세요");
    }

    @Override
    protected void write(CompoundTag t) {
        t.putInt("buy", buyId);
        t.putInt("n", lastN);
        t.putLong("clean", Chips.cleanOn(player));
        t.putLong("dirty", Chips.dirtyOn(player));
    }
}
