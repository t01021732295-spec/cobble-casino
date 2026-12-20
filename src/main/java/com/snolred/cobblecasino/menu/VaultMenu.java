package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.block.ChipVaultBlockEntity;
import com.snolred.cobblecasino.item.CheckItem;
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

/** 칩 금고 화면: 27칸 (칩·수표만). [정리] 은 작은 칩을 큰 칩으로 합친다. */
public class VaultMenu extends CasinoMenu {
    public static final int A_TIDY = 1, A_CODE = 2;
    private final Container items;
    private final @Nullable ChipVaultBlockEntity be;

    public VaultMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, null, new SimpleContainer(ChipVaultBlockEntity.SIZE), null);
    }

    private VaultMenu(int id, Inventory inv, @Nullable BlockPos pos, Container items, @Nullable ChipVaultBlockEntity be) {
        super(ModMenus.VAULT.get(), id, inv, pos);
        this.items = items;
        this.be = be;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                addSlot(new Slot(items, c + r * 9, 8 + c * 18, 30 + r * 18) {
                    @Override
                    public boolean mayPlace(ItemStack s) {
                        return Chips.isChip(s) || s.getItem() instanceof CheckItem;
                    }
                });
            }
        }
        addPlayerSlots(inv, 8, 112);
    }

    public static void open(ServerPlayer sp, ChipVaultBlockEntity be) {
        BlockPos pos = be.getBlockPos();
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new VaultMenu(id, inv, pos, be.items(), be),
                Component.translatable("container.cobblecasino.vault")), buf -> {});
        if (sp.containerMenu instanceof VaultMenu m) {
            m.ok("죽어도 금고 속 칩은 안전해요");
            m.sync();
        }
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        if (action == A_CODE) {
            if (be == null) return;
            if (text == null || text.isEmpty()) {
                be.randomizeCode();
                ding();
                ok("새 비밀번호: " + be.code() + " (남한테 알려 주지 마세요)");
                return;
            }
            if (!com.snolred.cobblecasino.game.VaultCrack.validCode(text)) {
                fail("비밀번호는 서로 다른 숫자 4개예요 (예: 2580)");
                return;
            }
            be.setCode(text);
            ding();
            ok("비밀번호를 " + text + " 로 바꿨어요");
            return;
        }
        if (action != A_TIDY) return;
        Chips.tidy(items);
        if (be != null) be.setChanged();
        broadcastChanges();
        ding();
        ok("작은 칩을 큰 칩으로 정리했어요");
    }

    @Override
    protected void write(CompoundTag t) {
        t.putLong("clean", Chips.cleanIn(items));
        t.putLong("dirty", Chips.dirtyIn(items));
        long checks = 0;
        int n = 0;
        for (int i = 0; i < items.getContainerSize(); i++) {
            ItemStack s = items.getItem(i);
            if (s.getItem() instanceof CheckItem) {
                checks += CheckItem.amount(s);
                n++;
            }
        }
        t.putLong("checks", checks);
        t.putInt("check_count", n);
        t.putString("owner", be == null ? "" : be.ownerName());
        t.putString("code", be == null ? "" : be.code());
    }

    @Override
    public boolean stillValid(Player p) {
        return be == null ? super.stillValid(p) : !be.isRemoved() && be.isOwner(p) && super.stillValid(p);
    }
}
