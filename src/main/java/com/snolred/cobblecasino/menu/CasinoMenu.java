package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.GameTime;
import com.snolred.cobblecasino.net.CasinoNet;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * 코블 카지노 화면들의 공통 바탕.
 * 서버: handle() 로 버튼 동작을 처리하고 sync() 로 화면에 상태(CompoundTag)를 보낸다.
 * 클라이언트: 받은 상태를 ClientUi 에 두고 화면이 그것을 그린다.
 */
public abstract class CasinoMenu extends AbstractContainerMenu {
    protected final @Nullable ServerPlayer player;
    protected final @Nullable BlockPos pos;
    /** 화면 아래 한 줄 안내 (서버) */
    protected String message = "";
    protected int messageColor = 0;
    protected int playerStart;

    protected CasinoMenu(@Nullable MenuType<?> type, int id, Inventory inv, @Nullable BlockPos pos) {
        super(type, id);
        this.player = inv.player instanceof ServerPlayer sp ? sp : null;
        this.pos = pos;
    }

    /** 서버에서만 불림 */
    public abstract void handle(ServerPlayer sp, int action, long amount, String text);

    /** true 면 서버가 몇 틱마다 상태를 다시 보낸다 (같이 하는 테이블 · 카운트다운) */
    public boolean live() {
        return false;
    }

    /** 화면으로 보낼 상태 (서버) */
    protected abstract void write(CompoundTag t);

    public void sync() {
        if (player == null) return;
        CompoundTag t = new CompoundTag();
        write(t);
        t.putString("msg", message);
        t.putInt("msg_color", messageColor);
        CasinoNet.send(player, new CasinoNet.State(containerId, t));
    }

    protected MinecraftServer server() {
        return player == null ? null : player.level().getServer();
    }

    protected BankData bank() {
        return BankData.get(server());
    }

    protected long day() {
        return GameTime.day(server());
    }

    protected void ok(String msg) {
        message = msg;
        messageColor = 0;
    }

    protected void fail(String msg) {
        message = msg;
        messageColor = 1;
        if (player != null) player.sendOverlayMessage(Component.literal(msg).withStyle(ChatFormatting.RED));
    }

    protected void sound(SoundEvent s, float pitch) {
        if (player != null) player.level().playSound(null, player.blockPosition(), s, SoundSource.BLOCKS, 0.6F, pitch);
    }

    protected void ding() {
        sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.5F);
    }

    protected void buzz() {
        sound(SoundEvents.VILLAGER_NO, 1.0F);
    }

    protected void addPlayerSlots(Inventory inv, int x, int y) {
        playerStart = slots.size();
        addStandardInventorySlots(inv, x, y);
    }

    /** 쉬프트 클릭: 내 가방 ↔ 기계 칸 */
    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < playerStart) {
            if (!moveItemStackTo(stack, playerStart, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            for (int i = 0; i < playerStart && !moved; i++) {
                if (slots.get(i).mayPlace(stack)) moved = moveItemStackTo(stack, i, i + 1, false);
            }
            if (!moved) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player p) {
        return pos == null || p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 64.0;
    }

    /** 칸에 든 것을 모두 돌려준다 */
    protected void giveBack(Player p, Container c) {
        clearContainer(p, c);
    }

    public static String fmt(long n) {
        return String.format("%,d", n);
    }
}
