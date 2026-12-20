package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.GameTime;
import com.snolred.cobblecasino.block.QuadBlock;
import com.snolred.cobblecasino.block.TwoPartBlock;
import com.snolred.cobblecasino.entity.GuestEntity;
import com.snolred.cobblecasino.registry.ModBlocks;
import com.snolred.cobblecasino.registry.ModEntities;
import com.snolred.cobblecasino.world.ProgressData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * 0.8.0 카지노 경영. 카지노 사무실 블록 주변(가로 12칸 · 위아래 4칸)의 게임 기계와 장식이 손님을 부른다.
 * 손님은 실제로 걸어 다니지 않는 가상 손님이라 1분에 한 번만 계산한다 (렉 없음). 화면에 보이는 손님 NPC 는 카지노 하나에 4명까지.
 * 손님이 쓴 돈은 사무실 금고에 더러운 칩으로 쌓인다 (세탁소를 거쳐야 깨끗해짐). 게임 하루마다 유지비를 금고에서 뗀다.
 * 가끔 손님이 크게 따 가서 손해가 나기도 한다.
 */
public final class Business {
    private Business() {}

    public static final long OPEN_FEE = 20_000;
    public static final int RANGE = 12, HEIGHT = 4, MAX_GUEST_NPC = 4;
    public static final long[] ADS_COST = {5_000, 15_000, 40_000};
    public static final long[] STAFF_COST = {8_000, 20_000, 50_000};
    public static final long[] VIP_COST = {30_000, 80_000};
    public static final int VIP_TIER = 6;

    public static String key(Level level, BlockPos pos) {
        return level.dimension().identifier() + "|" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    public static ProgressData.@Nullable Biz of(Level level, BlockPos pos) {
        return ProgressData.get(level.getServer()).biz.get(key(level, pos));
    }

    /** 기계 한 대가 1분에 벌어 주는 기본 칩 */
    private static int weight(Block b) {
        if (b == ModBlocks.SLOT_MACHINE.get()) return 6;
        if (b == ModBlocks.ROULETTE_TABLE.get()) return 10;
        if (b == ModBlocks.CARD_TABLE.get()) return 12;
        if (b == ModBlocks.DICE_TABLE.get()) return 10;
        if (b == ModBlocks.BACCARAT_TABLE.get()) return 14;
        if (b == ModBlocks.DRAGON_TIGER_TABLE.get()) return 10;
        if (b == ModBlocks.BIG_WHEEL.get()) return 12;
        if (b == ModBlocks.CRASH_LAUNCHER.get()) return 8;
        if (b == ModBlocks.LOTTO_MACHINE.get()) return 4;
        if (b == ModBlocks.GACHA_MACHINE.get()) return 5;
        return 0;
    }

    private static int decor(Block b) {
        if (b == ModBlocks.CHANDELIER.get() || b == ModBlocks.RABBIT_STATUE.get() || b == ModBlocks.CHAMPAGNE_TOWER.get() || b == ModBlocks.GRAND_PIANO.get()) return 2;
        if (b == ModBlocks.DRINK_MACHINE.get() || b == ModBlocks.BAR_COUNTER.get() || b == ModBlocks.COFFEE_MACHINE.get()) return 3;
        if (b == ModBlocks.NEON_SIGN.get() || b == ModBlocks.CHIP_TILE.get() || b == ModBlocks.MINI_SLOT.get() || b == ModBlocks.GOLD_STOOL.get()
                || b == ModBlocks.JACKPOT_BOARD.get() || b == ModBlocks.VELVET_ROPE.get() || b == ModBlocks.POTTED_PALM.get()
                || b == ModBlocks.SECURITY_CAMERA.get() || b == ModBlocks.CHIP_STACK.get() || b == ModBlocks.COCKTAIL_TABLE.get()
                || b == ModBlocks.STAGE_LIGHT.get()) return 1;
        return 0;
    }

    /** 1개 짜리 블록이 아닌 기계는 본체 칸만 센다 */
    private static boolean mainPart(BlockState s) {
        if (s.hasProperty(TwoPartBlock.EXTRA) && s.getValue(TwoPartBlock.EXTRA)) return false;
        if (s.hasProperty(QuadBlock.PART) && s.getValue(QuadBlock.PART) != 0) return false;
        return true;
    }

    /** 사무실 주변을 훑는다 (5분에 한 번) */
    private static final Map<String, List<BlockPos>> MACHINES = new HashMap<>();

    public static void scan(ServerLevel level, BlockPos pos, ProgressData.Biz b) {
        int m = 0, dec = 0, w = 0;
        List<BlockPos> spots = new ArrayList<>();
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int dx = -RANGE; dx <= RANGE; dx++) {
            for (int dz = -RANGE; dz <= RANGE; dz++) {
                for (int dy = -HEIGHT; dy <= HEIGHT; dy++) {
                    q.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                    BlockState s = level.getBlockState(q);
                    if (s.isAir()) continue;
                    Block bl = s.getBlock();
                    int wt = weight(bl);
                    if (wt > 0 && mainPart(s)) {
                        m++;
                        w += wt;
                        if (spots.size() < 32) {
                            Direction f = s.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? s.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
                            spots.add(q.immutable().relative(f));
                        }
                    } else {
                        dec += decor(bl);
                    }
                }
            }
        }
        b.machines = m;
        b.decor = dec;
        b.scannedAt = level.getGameTime();
        MACHINES.put(key(level, pos), spots);
        b.perMinute = perMinute(b, w);
    }

    private static long perMinute(ProgressData.Biz b, int weights) {
        double decorMul = 1 + Math.min(40, b.decor) * 0.015;
        double upMul = 1 + 0.2 * b.ads + 0.1 * b.staff + 0.25 * b.vip;
        double repMul = 0.6 + b.rep / 100.0;
        return Math.round(weights * decorMul * upMul * repMul);
    }

    public static int targetRep(ProgressData.Biz b) {
        return Math.min(100, 30 + Math.min(40, b.decor) + b.staff * 8 + b.vip * 10 + b.ads * 3);
    }

    public static long upkeep(ProgressData.Biz b) {
        return b.machines * 30L + b.staff * 200L + b.ads * 150L + b.vip * 300L;
    }

    public static long guestsPerMinute(ProgressData.Biz b) {
        return (long) Math.ceil(b.machines * 0.5 * (1 + b.ads * 0.3));
    }

    private static @Nullable ServerLevel levelOf(MinecraftServer server, String key) {
        int bar = key.indexOf('|');
        if (bar < 0) return null;
        Identifier id = Identifier.tryParse(key.substring(0, bar));
        if (id == null) return null;
        return server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    private static @Nullable BlockPos posOf(String key) {
        int bar = key.indexOf('|');
        String[] p = key.substring(bar + 1).split(",");
        if (p.length != 3) return null;
        try {
            return new BlockPos(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 1분에 한 번 (event.Phase8Events) */
    public static void tick(MinecraftServer server) {
        ProgressData d = ProgressData.get(server);
        long day = GameTime.day(server);
        for (var it = d.biz.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            ProgressData.Biz b = e.getValue();
            ServerLevel level = levelOf(server, e.getKey());
            BlockPos pos = posOf(e.getKey());
            if (level == null || pos == null || !level.isLoaded(pos)) continue;
            if (!level.getBlockState(pos).is(ModBlocks.CASINO_OFFICE.get())) {
                it.remove();
                d.setDirty();
                continue;
            }
            if (!b.open) continue;
            if (level.getGameTime() - b.scannedAt > 20 * 60 * 5 || b.scannedAt < 0) scan(level, pos, b);
            if (b.todayDay != day) {
                b.todayDay = day;
                b.today = 0;
            }
            // 평판은 목표치로 1씩 움직인다
            int tr = targetRep(b);
            if (b.rep < tr) b.rep++;
            else if (b.rep > tr) b.rep--;
            long income;
            String note = null;
            if (b.machines > 0 && Wager.RNG.nextInt(50) == 0) {
                income = -b.perMinute * 4;
                note = "🎰 손님 한 명이 크게 따 갔어요 (" + GameTime.fmt(-income) + "칩 손해)";
                b.rep = Math.max(0, b.rep - 1);
            } else {
                income = Math.round(b.perMinute * (0.5 + Wager.RNG.nextDouble()));
            }
            b.till = Math.max(0, b.till + income);
            b.today += income;
            b.total += income;
            long g = guestsPerMinute(b);
            long before = b.guests;
            b.guests += g;
            if (b.lastUpkeepDay != day) {
                if (b.lastUpkeepDay >= 0) {
                    long up = upkeep(b);
                    if (b.till >= up) b.till -= up;
                    else {
                        b.till = 0;
                        b.rep = Math.max(0, b.rep - 10);
                        note = "💸 유지비를 못 내서 평판이 떨어졌어요";
                    }
                }
                b.lastUpkeepDay = day;
            }
            d.setDirty();
            ServerPlayer owner = b.owner == null ? null : server.getPlayerList().getPlayer(b.owner);
            if (owner != null) {
                if (note != null) owner.sendSystemMessage(Component.literal(note + " · " + b.name).withStyle(ChatFormatting.GOLD));
                if (before < 100 && b.guests >= 100) Progress.unlock(owner, "guests100");
            }
            guests(level, pos, e.getKey(), b);
        }
    }

    /** 보이는 손님 NPC 를 맞춘다: 수는 최대 4명, 1분마다 한 명은 다른 기계로 옮긴다 */
    private static void guests(ServerLevel level, BlockPos pos, String key, ProgressData.Biz b) {
        List<BlockPos> spots = MACHINES.getOrDefault(key, List.of());
        int want = b.open && !spots.isEmpty() ? (int) Math.min(MAX_GUEST_NPC, Math.max(1, guestsPerMinute(b) / 2)) : 0;
        AABB box = new AABB(pos).inflate(RANGE + 4, HEIGHT + 2, RANGE + 4);
        List<GuestEntity> have = level.getEntitiesOfClass(GuestEntity.class, box, ge -> key.equals(ge.office()));
        while (have.size() > want) have.remove(have.size() - 1).discard();
        while (have.size() < want) {
            GuestEntity ge = ModEntities.GUEST.get().create(level, EntitySpawnReason.MOB_SUMMONED);
            if (ge == null) break;
            ge.getPersistentData().putString(GuestEntity.OFFICE, key);
            BlockPos s = spots.get(Wager.RNG.nextInt(spots.size()));
            ge.snapTo(s.getX() + 0.5, s.getY(), s.getZ() + 0.5, Wager.RNG.nextFloat() * 360F, 0F);
            ge.setCustomName(Component.literal("손님"));
            if (!level.addFreshEntity(ge)) break;
            have.add(ge);
        }
        if (!have.isEmpty() && !spots.isEmpty()) {
            GuestEntity ge = have.get(Wager.RNG.nextInt(have.size()));
            BlockPos s = spots.get(Wager.RNG.nextInt(spots.size()));
            ge.teleportTo(s.getX() + 0.5, s.getY(), s.getZ() + 0.5);
        }
    }

    /** 손님 NPC 가 아직 있어도 되나 (사무실이 그대로 영업 중) */
    public static boolean guestValid(GuestEntity g) {
        if (!(g.level() instanceof ServerLevel level)) return true;
        String k = g.office();
        ProgressData.Biz b = ProgressData.get(level.getServer()).biz.get(k);
        return b != null && b.open;
    }

    /** 사무실 블록을 놓은 사람이 주인 */
    public static void place(ServerLevel level, BlockPos pos, ServerPlayer owner) {
        ProgressData d = ProgressData.get(level.getServer());
        ProgressData.Biz b = new ProgressData.Biz();
        b.owner = owner.getUUID();
        b.ownerName = owner.getName().getString();
        b.name = owner.getName().getString() + "의 카지노";
        d.biz.put(key(level, pos), b);
        d.setDirty();
    }
}
