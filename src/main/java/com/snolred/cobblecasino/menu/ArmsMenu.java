package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.game.Wager;
import com.snolred.cobblecasino.registry.ModItems;
import com.snolred.cobblecasino.registry.ModMenus;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * 뒷골목 무기상: 빠따 · 못 박은 빠따 · 무기용 도끼 · 권총 · 탄환. 더러운 칩도 받는다 (세탁 대신 쓰는 출구, 칩은 사라짐).
 */
public class ArmsMenu extends CasinoMenu {
    public static final int A_BUY = 1;

    public record Ware(String id, String name, Supplier<Item> item, int count, long price, String note) {}

    public static final List<Ware> WARES = List.of(
            new Ware("bat", "빠따", () -> ModItems.BAT.get(), 1, 300, "공격력 5 · 넉백 II · 크리티컬 홈런"),
            new Ware("nailed_bat", "못 박은 빠따", () -> ModItems.NAILED_BAT.get(), 1, 600, "공격력 6 · 넉백 II"),
            new Ware("war_axe", "무기용 도끼", () -> ModItems.WAR_AXE.get(), 1, 900, "공격력 8 · 우클릭 던지기 · 방패 5초 봉쇄"),
            new Ware("pistol", "권총", () -> ModItems.PISTOL.get(), 1, 3000, "발당 7 · 6발 · 머리 1.5배 · 시끄러움"),
            new Ware("bullets", "탄환 12발", () -> ModItems.BULLET.get(), 12, 240, "철 + 화약으로도 만들 수 있음"));

    public ArmsMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private ArmsMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.ARMS.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new ArmsMenu(id, inv, pos), Component.translatable("container.cobblecasino.arms")),
                buf -> {});
        if (sp.containerMenu instanceof ArmsMenu m) {
            m.ok("물건 좋아. 더러운 칩도 받아. 카지노 안에서는 못 쓰는 거 알지?");
            m.sync();
        }
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        if (action != A_BUY) return;
        Ware w = null;
        for (Ware x : WARES) if (x.id().equals(text)) w = x;
        if (w == null) return;
        if (Wager.take(sp, w.price()) == null) {
            fail("칩이 모자라 (" + fmt(w.price()) + "칩)");
            buzz();
            return;
        }
        bank().burn(day(), w.price());
        Chips.giveStack(sp, new ItemStack(w.item().get(), w.count()));
        ding();
        ok(w.name() + " 가져가. 조심해서 쓰고");
    }

    @Override
    protected void write(CompoundTag t) {
        t.putLong("chips", Wager.available(player));
        t.putLong("dirty", Chips.dirtyOn(player));
    }
}
