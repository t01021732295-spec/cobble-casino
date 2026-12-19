package com.snolred.cobblecasino.block;

import com.snolred.cobblecasino.registry.ModBlockEntities;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * 칩 금고: 칩·수표만 넣는 27칸. 주인만 열고 부술 수 있다.
 * 일부러 Container 를 구현하지 않아서 호퍼·깔때기 수레로는 넣지도 빼지도 못한다.
 */
public class ChipVaultBlockEntity extends BlockEntity {
    public static final int SIZE = 27;

    private final SimpleContainer items = new SimpleContainer(SIZE) {
        @Override
        public void setChanged() {
            super.setChanged();
            ChipVaultBlockEntity.this.setChanged();
        }
    };
    private @Nullable UUID owner;
    private String ownerName = "";

    public ChipVaultBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHIP_VAULT.get(), pos, state);
    }

    public SimpleContainer items() {
        return items;
    }

    public boolean hasOwner() {
        return owner != null;
    }

    public boolean isOwner(Player p) {
        return owner == null || owner.equals(p.getUUID());
    }

    public String ownerName() {
        return ownerName;
    }

    public void setOwner(Player p) {
        owner = p.getUUID();
        ownerName = p.getName().getString();
        setChanged();
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.store("items", ItemStack.OPTIONAL_CODEC.listOf(), items.getItems().stream().map(ItemStack::copy).toList());
        if (owner != null) out.store("owner", UUIDUtil.CODEC, owner);
        out.putString("owner_name", ownerName);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        List<ItemStack> list = in.read("items", ItemStack.OPTIONAL_CODEC.listOf()).orElse(List.of());
        for (int i = 0; i < SIZE; i++) items.setItem(i, i < list.size() ? list.get(i) : ItemStack.EMPTY);
        owner = in.read("owner", UUIDUtil.CODEC).orElse(null);
        ownerName = in.getStringOr("owner_name", "");
    }

    /** 주인이 금고를 부수면 안의 칩이 쏟아진다 */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level instanceof ServerLevel server) Containers.dropContents(server, pos, items);
    }
}
