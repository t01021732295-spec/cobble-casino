package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.bank.GameTime;
import com.snolred.cobblecasino.world.CasinoState;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 사채 강제 노동: 수금꾼에게 죽으면 사채업자의 지하 흑요석 광산(기반암 방)으로 끌려가 다이아몬드 곡괭이로 흑요석 30개를 캐야 풀려난다.
 * - 광산: 오버월드 x 20,000 근처 · y -50, 사람마다 따로 (기반암 9×7×9, 안쪽 바닥 두 겹이 흑요석 98개)
 * - 다 캐기 전엔 방 밖으로 나가면(진주 · 명령 · 다른 차원 제외) 1초 안에 다시 끌려온다. 죽어도 다시 광산
 * - 다 캐면: 흑요석과 곡괭이는 회수, 원래 다시 태어난 자리로 돌려보내고, 빚 10%(최소 1,000칩) 탕감 · 기한 3일 연장
 * 상태는 CasinoState 의 혜택 태그(perk)에 저장돼서 서버를 껐다 켜도 이어진다.
 */
public final class Labor {
    private Labor() {}

    public static final int NEED = 30;
    private static final String K = "labor";
    private static final int BASE_X = 20_000, BASE_Z = 20_000, Y = -50;

    private static CompoundTag tag(MinecraftServer server, ServerPlayer p) {
        return CasinoState.get(server).perk(p.getUUID());
    }

    public static boolean active(ServerPlayer p) {
        return tag(p.level().getServer(), p).getBooleanOr(K, false);
    }

    /** 수금꾼에게 죽었을 때 */
    public static void sentence(ServerPlayer p) {
        MinecraftServer server = p.level().getServer();
        CasinoState cs = CasinoState.get(server);
        CompoundTag t = cs.perk(p.getUUID());
        if (t.getBooleanOr(K, false)) return;
        int slot = Math.floorMod(p.getUUID().hashCode(), 64);
        t.putBoolean(K, true);
        t.putBoolean(K + "_built", false);
        t.putBoolean(K + "_ret", false);
        t.putInt(K + "_x", BASE_X + slot * 16);
        t.putInt(K + "_z", BASE_Z);
        cs.setDirty();
        Sharks.clearCollectors(server, p.getUUID());
        p.sendSystemMessage(Component.literal("⛏ 사채업자: 몸으로라도 갚아야지. 지하 광산에서 흑요석 " + NEED + "개 캐 오면 풀어 주지")
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
    }

    private static BlockPos center(CompoundTag t) {
        return new BlockPos(t.getIntOr(K + "_x", BASE_X), Y, t.getIntOr(K + "_z", BASE_Z));
    }

    /** 안쪽 (흑요석 두 겹 + 빈칸 세 겹) */
    private static boolean inside(BlockPos c, BlockPos p) {
        return Math.abs(p.getX() - c.getX()) <= 3 && Math.abs(p.getZ() - c.getZ()) <= 3 && p.getY() >= c.getY() && p.getY() <= c.getY() + 5;
    }

    private static void build(ServerLevel level, BlockPos c) {
        BlockState bedrock = Blocks.BEDROCK.defaultBlockState(), obsidian = Blocks.OBSIDIAN.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        BlockState light = Blocks.LIGHT.defaultBlockState();
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) for (int dy = -1; dy <= 5; dy++) {
            boolean wall = Math.abs(dx) == 4 || Math.abs(dz) == 4 || dy == -1 || dy == 5;
            BlockState s = wall ? bedrock : dy <= 1 ? obsidian : (dy == 4 && Math.abs(dx) == 3 && Math.abs(dz) == 3) ? light : air;
            level.setBlock(c.offset(dx, dy, dz), s, 2);
        }
    }

    private static int remaining(ServerLevel level, BlockPos c) {
        int n = 0;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) for (int dy = 0; dy <= 1; dy++)
            if (level.getBlockState(c.offset(dx, dy, dz)).is(Blocks.OBSIDIAN)) n++;
        return n;
    }

    private static boolean isTool(ItemStack s) {
        return s.is(Items.DIAMOND_PICKAXE) && s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBooleanOr("cc_labor", false);
    }

    private static ItemStack tool() {
        ItemStack s = new ItemStack(Items.DIAMOND_PICKAXE);
        s.set(DataComponents.CUSTOM_NAME, Component.literal("채무자 곡괭이").withStyle(ChatFormatting.DARK_RED));
        CustomData.update(DataComponents.CUSTOM_DATA, s, x -> x.putBoolean("cc_labor", true));
        return s;
    }

    private static void title(ServerPlayer p, Component title, Component sub) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(5, 60, 15));
        p.connection.send(new ClientboundSetSubtitleTextPacket(sub));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }

    /** 플레이어 틱에서 1초마다 */
    public static void tick(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel level) || p.isCreative() || p.isSpectator() || !p.isAlive()) return;
        MinecraftServer server = level.getServer();
        CasinoState cs = CasinoState.get(server);
        CompoundTag t = cs.perk(p.getUUID());
        if (!t.getBooleanOr(K, false)) return;
        if (level.dimension() != Level.OVERWORLD) return; // 오버월드로 돌아오면 끌려간다
        BlockPos c = center(t);
        if (!t.getBooleanOr(K + "_built", false)) {
            build(level, c);
            t.putBoolean(K + "_built", true);
            t.putInt(K + "_left0", remaining(level, c));
            cs.setDirty();
        }
        int mined = t.getIntOr(K + "_left0", 98) - remaining(level, c);
        if (mined >= NEED) {
            release(p, level, t, cs);
            return;
        }
        if (!inside(c, p.blockPosition())) {
            if (!t.getBooleanOr(K + "_ret", false)) {
                // 처음 끌려갈 때: 지금 자리(다시 태어난 곳)를 기억해 두었다가 풀려날 때 돌려보낸다
                t.putInt(K + "_rx", p.getBlockX());
                t.putInt(K + "_ry", p.getBlockY());
                t.putInt(K + "_rz", p.getBlockZ());
                t.putBoolean(K + "_ret", true);
                cs.setDirty();
                title(p, Component.literal("⛏ 강제 노동").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
                        Component.literal("흑요석 " + NEED + "개를 캐야 나갈 수 있어요").withStyle(ChatFormatting.GRAY));
            }
            p.teleportTo(c.getX() + 0.5, c.getY() + 2, c.getZ() + 0.5);
            level.playSound(null, c.above(2), SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, 1.0F, 0.6F);
        }
        boolean has = false;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (isTool(inv.getItem(i))) has = true;
        if (!has) com.snolred.cobblecasino.bank.Chips.giveStack(p, tool());
        p.sendOverlayMessage(Component.literal("⛏ 흑요석 " + Math.max(0, mined) + " / " + NEED + " · 다 캐면 풀려나요").withStyle(ChatFormatting.GOLD));
    }

    private static void release(ServerPlayer p, ServerLevel level, CompoundTag t, CasinoState cs) {
        MinecraftServer server = level.getServer();
        var inv = p.getInventory();
        int obs = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (isTool(s)) inv.setItem(i, ItemStack.EMPTY);
            else if (s.is(Items.OBSIDIAN)) {
                obs += s.getCount();
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
        // 빚 탕감: 10% (최소 1,000칩) · 기한 3일 연장
        String debt = "";
        CasinoState.Shark s = cs.sharks.get(p.getUUID());
        if (s != null && s.owed > 0) {
            long cut = Math.min(s.owed, Math.max(1_000, s.owed / 10));
            s.owed -= cut;
            s.dueDay = Math.max(s.dueDay, GameTime.day(server)) + 3;
            s.lastSpawnDay = GameTime.day(server);
            if (s.owed <= 0) cs.sharks.remove(p.getUUID());
            debt = " · 빚 " + GameTime.fmt(cut) + "칩 탕감" + (s.owed > 0 ? " (남은 빚 " + GameTime.fmt(s.owed) + "칩, 기한 3일 연장)" : " (빚 끝)");
        }
        BlockPos back = t.getBooleanOr(K + "_ret", false) ? new BlockPos(t.getIntOr(K + "_rx", 0), t.getIntOr(K + "_ry", 80), t.getIntOr(K + "_rz", 0))
                : new BlockPos(0, 100, 0);
        for (String k : new String[]{"", "_built", "_ret", "_x", "_z", "_rx", "_ry", "_rz", "_left0"}) t.remove(K + k);
        int times = t.getIntOr(K + "_times", 0) + 1;
        t.putInt(K + "_times", times);
        Progress.unlock(p, "labor_done");
        if (times >= 3) Progress.unlock(p, "labor_3");
        cs.setDirty();
        p.teleportTo(back.getX() + 0.5, back.getY(), back.getZ() + 0.5);
        level.playSound(null, back, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 0.8F);
        title(p, Component.literal("풀려났어요").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                Component.literal("흑요석 " + obs + "개와 곡괭이는 사채업자가 가져갔어요").withStyle(ChatFormatting.GRAY));
        p.sendSystemMessage(Component.literal("⛏ 노동 끝. 흑요석 " + NEED + "개를 캐서 풀려났어요" + debt).withStyle(ChatFormatting.GOLD));
    }
}
