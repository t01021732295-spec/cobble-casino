package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.bank.Zones;
import com.snolred.cobblecasino.block.BigBlock;
import com.snolred.cobblecasino.block.QuadBlock;
import com.snolred.cobblecasino.block.TwoPartBlock;
import com.snolred.cobblecasino.entity.DealerEntity;
import com.snolred.cobblecasino.entity.StaffEntity;
import com.snolred.cobblecasino.registry.ModBlocks;
import com.snolred.cobblecasino.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * `/casino build`: 50×50 라스베가스 카지노 한 채를 플레이어 앞에 세운다.
 * 로컬 좌표: lx 0~49 (입구 밖에서 봤을 때 왼쪽 → 오른쪽), lz 0~49 (입구 → 안쪽), ly 0 = 바닥 위 첫 칸.
 * 구역: 입구 로비(환전 · 은행 · ATM · 경품 · 복권 · 뽑기 · 광석 상자) · 왼쪽 슬롯 홀 · 오른쪽 룰렛 · 가운데 카드 · 주사위 · 동전 · 뒤쪽 VIP 라운지 · VVIP 룸 · 금고 문 · 오른쪽 뒤 뒷골목(사채 · 암시장 · 세탁),
 * 광장 크래시 발사대 2대 · 왼쪽 가운데 동물 레이스 트랙 · 오른쪽 가운데 몹 투기장.
 */
public final class CasinoBuilder {
    public static final int SIZE = 50, HEIGHT = 9;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private final ServerLevel level;
    private final BlockPos origin;
    private final Direction in, right;

    private CasinoBuilder(ServerLevel level, BlockPos origin, Direction in) {
        this.level = level;
        this.origin = origin;
        this.in = in;
        this.right = in.getClockWise();
    }

    /** 플레이어 위치 · 바라보는 방향 기준: 입구가 플레이어 앞 3칸, 건물은 앞쪽으로 50칸 */
    public static String build(ServerLevel level, BlockPos feet, Direction facing) {
        Direction in = facing.getAxis().isHorizontal() ? facing : Direction.NORTH;
        BlockPos o = feet.relative(in, 3).relative(in.getCounterClockWise(), SIZE / 2);
        CasinoBuilder b = new CasinoBuilder(level, o, in);
        b.clearStaff();
        b.shell();
        b.interior();
        b.lights();
        return "카지노를 세웠어요 (" + o.getX() + ", " + o.getY() + ", " + o.getZ() + " 부터 50×50)";
    }

    // ───────── 좌표 · 방향 ─────────
    private BlockPos at(int lx, int ly, int lz) {
        return origin.relative(right, lx).relative(in, lz).above(ly);
    }

    /** 로컬 방향: 0 = 안쪽(입구에서 멀어짐), 1 = 오른쪽, 2 = 입구 쪽, 3 = 왼쪽 */
    private Direction dir(int k) {
        return switch (k & 3) {
            case 0 -> in;
            case 1 -> right;
            case 2 -> in.getOpposite();
            default -> right.getOpposite();
        };
    }

    private void set(int lx, int ly, int lz, BlockState s) {
        level.setBlock(at(lx, ly, lz), s, FLAGS);
    }

    private void set(int lx, int ly, int lz, Block b) {
        set(lx, ly, lz, b.defaultBlockState());
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++)
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++)
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) set(x, y, z, s);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState face(BlockState s, Direction d) {
        Property p = s.getBlock().getStateDefinition().getProperty("facing");
        if (p instanceof EnumProperty ep && ep.getPossibleValues().contains(d)) return s.setValue(ep, d);
        return s;
    }

    /** 앞면이 로컬 방향 k 를 보는 1칸 블록 */
    private void one(Block b, int lx, int lz, int k) {
        set(lx, 0, lz, face(b.defaultBlockState(), dir(k)));
    }

    /** 2칸 블록 (가로: 추가 칸은 앞에서 봐서 오른쪽, 세로: 위) */
    private BlockPos two(Block b, int lx, int lz, int k, boolean vertical) {
        Direction f = dir(k);
        BlockState s = face(b.defaultBlockState(), f).setValue(TwoPartBlock.EXTRA, false);
        BlockPos main = at(lx, 0, lz);
        BlockPos extra = vertical ? main.above() : main.relative(f.getCounterClockWise());
        level.setBlock(main, s, FLAGS);
        level.setBlock(extra, s.setValue(TwoPartBlock.EXTRA, true), FLAGS);
        return main;
    }

    private void roulette(int lx, int lz, int k) {
        Direction f = dir(k);
        BlockState s = face(ModBlocks.ROULETTE_TABLE.get().defaultBlockState(), f);
        BlockPos main = at(lx, 0, lz);
        for (int p = 0; p < 4; p++) level.setBlock(QuadBlock.partPos(main, f, p), s.setValue(QuadBlock.PART, p), FLAGS);
    }

    private void vaultDoor(int lx, int lz, int k) {
        Direction f = dir(k);
        BlockState s = face(ModBlocks.VAULT_DOOR.get().defaultBlockState(), f);
        BlockPos main = at(lx, 0, lz);
        for (int p = 0; p < 9; p++) level.setBlock(main.relative(f.getCounterClockWise(), p % 3).above(p / 3), s.setValue(BigBlock.PART, p), FLAGS);
    }

    private void dealer(BlockPos table, int lx, int lz, int faceK) {
        DealerEntity e = ModEntities.DEALER.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (e == null) return;
        BlockPos p = at(lx, 0, lz);
        float yaw = dir(faceK).toYRot();
        e.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw, 0F);
        e.setYHeadRot(yaw);
        e.bind(table);
        level.addFreshEntity(e);
    }

    private void staff(EntityType<StaffEntity> type, BlockPos counter, int lx, int lz, int faceK) {
        StaffEntity e = type.create(level, EntitySpawnReason.MOB_SUMMONED);
        if (e == null) return;
        BlockPos p = at(lx, 0, lz);
        float yaw = dir(faceK).toYRot();
        e.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw, 0F);
        e.setYHeadRot(yaw);
        e.bind(counter);
        level.addFreshEntity(e);
    }

    /** 같은 자리에 다시 지을 때 전에 세운 딜러 · 직원이 겹겹이 쌓이지 않게 먼저 내보낸다 */
    private void clearStaff() {
        BlockPos a = at(0, 0, 0), b = at(SIZE - 1, HEIGHT, SIZE - 1);
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(
                Math.min(a.getX(), b.getX()) - 1, a.getY() - 2, Math.min(a.getZ(), b.getZ()) - 1,
                Math.max(a.getX(), b.getX()) + 2, a.getY() + HEIGHT + 2, Math.max(a.getZ(), b.getZ()) + 2);
        for (DealerEntity e : level.getEntitiesOfClass(DealerEntity.class, box)) e.discard();
    }

    /**
     * 실내 조명: 보이지 않는 빛 블록(밝기 15)을 4칸 간격으로 3층 높이에 깐다.
     * 그리는 비용이 없고, 바닥이 어디든 밝기 8 이상이라 몬스터가 생길 자리를 찾지 않는다.
     */
    private void lights() {
        BlockState light = Blocks.LIGHT.defaultBlockState();
        for (int x = 2; x < SIZE - 1; x += 4) {
            for (int z = 2; z < SIZE - 1; z += 4) {
                for (int y : new int[]{3, 2}) {
                    BlockPos p = at(x, y, z);
                    if (level.getBlockState(p).isAir()) {
                        level.setBlock(p, light, FLAGS);
                        break;
                    }
                }
            }
        }
    }

    // ───────── 겉모양 ─────────
    private void shell() {
        BlockState air = Blocks.AIR.defaultBlockState();
        fill(0, 0, 0, SIZE - 1, HEIGHT + 2, SIZE - 1, air);
        // 바닥: 검은 돌 + 5칸마다 금줄, 아래 한 겹 받침
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                set(x, -2, z, Blocks.STONE);
                boolean line = x % 5 == 0 || z % 5 == 0;
                set(x, -1, z, line ? Blocks.GOLD_BLOCK : Blocks.POLISHED_BLACKSTONE_BRICKS);
            }
        }
        // 가운데 빨간 카펫 통로 (입구 → 금고 문)
        for (int z = 0; z < 44; z++) for (int x = 23; x <= 26; x++) set(x, -1, z, (x == 23 || x == 26) ? Blocks.GOLD_BLOCK : Blocks.CRIMSON_PLANKS);
        // 칩 무늬 원형 광장 (가운데)
        for (int x = 18; x <= 31; x++) for (int z = 18; z <= 31; z++) {
            double d = Math.hypot(x - 24.5, z - 24.5);
            if (d < 7) set(x, -1, z, d < 6 ? ModBlocks.CHIP_TILE.get() : Blocks.GOLD_BLOCK);
        }
        // 벽: 석영 + 금 띠 + 창
        for (int i = 0; i < SIZE; i++) {
            for (int y = 0; y <= HEIGHT; y++) {
                Block wall = y == 0 || y == HEIGHT ? Blocks.GOLD_BLOCK : (y >= 3 && y <= 5 && i % 6 >= 2 && i % 6 <= 3) ? Blocks.GLASS : Blocks.QUARTZ_BLOCK;
                set(i, y, 0, wall);
                set(i, y, SIZE - 1, wall);
                set(0, y, i, wall);
                set(SIZE - 1, y, i, wall);
            }
        }
        // 지붕: 검은 판 + 조명 격자
        for (int x = 0; x < SIZE; x++) for (int z = 0; z < SIZE; z++) {
            boolean lamp = x % 4 == 2 && z % 4 == 2;
            set(x, HEIGHT + 1, z, lamp ? Blocks.SEA_LANTERN : Blocks.POLISHED_BLACKSTONE_BRICKS);
        }
        // 입구: 가운데 6칸 · 4칸 높이, 위에 네온 간판 줄
        fill(22, 0, 0, 27, 3, 0, Blocks.AIR.defaultBlockState());
        for (int x = 18; x <= 31; x++) set(x, 5, -1, face(ModBlocks.NEON_SIGN.get().defaultBlockState(), dir(2)));
        for (int x = 20; x <= 29; x += 3) set(x, 7, -1, face(ModBlocks.JACKPOT_BOARD.get().defaultBlockState(), dir(2)));
        set(21, 0, -1, face(ModBlocks.RABBIT_STATUE.get().defaultBlockState(), dir(2)));
        set(28, 0, -1, face(ModBlocks.RABBIT_STATUE.get().defaultBlockState(), dir(2)));
        // 바깥 카펫
        for (int z = -6; z < 0; z++) for (int x = 22; x <= 27; x++) set(x, -1, z, (x == 22 || x == 27) ? Blocks.GOLD_BLOCK : Blocks.CRIMSON_PLANKS);
        // 카지노 인장 4개 (바닥 아래, 건물 전체가 구역 안)
        for (int[] q : new int[][]{{12, 12}, {37, 12}, {12, 37}, {37, 37}}) {
            set(q[0], -2, q[1], ModBlocks.CASINO_SEAL.get());
            Zones.add(level, at(q[0], -2, q[1]));
        }
        // 샹들리에
        for (int x = 6; x < SIZE; x += 12) for (int z = 8; z < SIZE; z += 12) set(x, HEIGHT, z, face(ModBlocks.CHANDELIER.get().defaultBlockState(), dir(0)));
    }

    // ───────── 안쪽 ─────────
    private void interior() {
        // 로비 왼쪽: 은행 창구 2 · ATM 3 · 은행원
        BlockPos bank1 = two(ModBlocks.BANK_COUNTER.get(), 4, 6, 2, false);
        two(ModBlocks.BANK_COUNTER.get(), 8, 6, 2, false);
        staff(ModEntities.BANKER.get(), bank1, 4, 7, 2);
        for (int x = 12; x <= 18; x += 3) two(ModBlocks.ATM.get(), x, 2, 0, true);
        // 로비 오른쪽: 환전소 2 · 환전원 · 경품 진열대 2
        one(ModBlocks.EXCHANGE_COUNTER.get(), 37, 6, 2);
        one(ModBlocks.EXCHANGE_COUNTER.get(), 40, 6, 2);
        staff(ModEntities.EXCHANGER.get(), at(37, 0, 6), 37, 7, 2);
        two(ModBlocks.PRIZE_SHELF.get(), 44, 3, 3, false);
        two(ModBlocks.PRIZE_SHELF.get(), 44, 6, 3, false);
        set(31, 3, 1, face(ModBlocks.JACKPOT_BOARD.get().defaultBlockState(), dir(0)));
        set(18, 3, 1, face(ModBlocks.JACKPOT_BOARD.get().defaultBlockState(), dir(0)));

        // 왼쪽 슬롯 홀: 3줄 × 6대, 앞에 금빛 의자
        for (int row = 0; row < 3; row++) {
            int z = 13 + row * 6;
            for (int i = 0; i < 6; i++) {
                int x = 3 + i * 3;
                two(ModBlocks.SLOT_MACHINE.get(), x, z, 2, true);
                one(ModBlocks.GOLD_STOOL.get(), x, z - 1, 0);
            }
            for (int i = 0; i < 6; i++) set(3 + i * 3, 2, z, face(ModBlocks.MINI_SLOT.get().defaultBlockState(), dir(2)));
        }
        // 왼쪽 벽 잭팟 전광판
        for (int z = 13; z <= 25; z += 6) set(1, 4, z, face(ModBlocks.JACKPOT_BOARD.get().defaultBlockState(), dir(1)));

        // 오른쪽: 룰렛 테이블 3대
        for (int i = 0; i < 3; i++) roulette(36 + (i % 2) * 6, 13 + i * 6, 2);
        // 가운데 아래: 카드 테이블 3대 (블랙잭 딜러 2명, 홀덤 1대)
        for (int i = 0; i < 3; i++) {
            int x = 30 + i * 5, z = 33;
            BlockPos t = two(ModBlocks.CARD_TABLE.get(), x, z, 2, false);
            if (i < 2) dealer(t, x, z + 1, 2);
            one(ModBlocks.GOLD_STOOL.get(), x, z - 1, 0);
            one(ModBlocks.GOLD_STOOL.get(), x - 1, z - 1, 0);
        }
        // 가운데 광장: 주사위 테이블 2 · 동전 결투대 2
        two(ModBlocks.DICE_TABLE.get(), 20, 21, 2, false);
        two(ModBlocks.DICE_TABLE.get(), 31, 27, 0, false);
        one(ModBlocks.COIN_DUEL.get(), 20, 28, 1);
        one(ModBlocks.COIN_DUEL.get(), 29, 21, 3);

        // 뒤쪽 가운데: 금고 문 (3×3) 이 통로 끝에서 입구를 본다
        vaultDoor(26, 47, 2);

        // 뒤 왼쪽: VIP 라운지 (벽 + VIP 커튼 문)
        room(1, 38, 17, 48, ModBlocks.VIP_CURTAIN.get(), 9);
        roulette(6, 42, 2);
        BlockPos vt = two(ModBlocks.CARD_TABLE.get(), 12, 44, 2, false);
        dealer(vt, 12, 45, 2);
        one(ModBlocks.RABBIT_STATUE.get(), 15, 40, 2);
        // VIP 안쪽: VVIP 룸
        room(1, 44, 5, 48, ModBlocks.VVIP_CURTAIN.get(), 3);
        one(ModBlocks.GOLD_STOOL.get(), 3, 46, 0);
        set(3, 3, 47, face(ModBlocks.JACKPOT_BOARD.get().defaultBlockState(), dir(2)));

        // 뒤 오른쪽: 뒷골목 (어두운 벽 + 쇠창살 문): 사채 · 암시장 · 세탁소
        alley(36, 40, 48, 48);
        one(ModBlocks.LOAN_SHARK_DESK.get(), 40, 46, 2);
        one(ModBlocks.BLACK_MARKET.get(), 44, 46, 2);
        one(ModBlocks.LAUNDRY_COUNTER.get(), 47, 43, 3);

        // ───────── 0.6.0 게임 ─────────
        // 로비 입구 벽: 복권 판매기 · 뽑기 머신 · 광석 상자
        one(ModBlocks.LOTTO_MACHINE.get(), 32, 1, 0);
        one(ModBlocks.LOTTO_MACHINE.get(), 33, 1, 0);
        one(ModBlocks.GACHA_MACHINE.get(), 35, 1, 0);
        one(ModBlocks.GACHA_MACHINE.get(), 36, 1, 0);
        one(ModBlocks.ORE_CRATE.get(), 38, 1, 0);
        // 가운데 광장: 크래시 발사대 2대 (통로 양옆)
        one(ModBlocks.CRASH_LAUNCHER.get(), 21, 30, 2);
        one(ModBlocks.CRASH_LAUNCHER.get(), 28, 30, 2);
        // 왼쪽 가운데: 동물 레이스 트랙 (출발대가 오른쪽 끝, 레인 5개가 왼쪽으로 13칸)
        raceTrack();
        // 오른쪽 가운데: 몹 투기장 우리
        arenaCage();
    }

    /** 출발대 (17, 36) 은 안쪽을 보고, 레인은 그 뒤(입구 쪽) 5줄 z 35~31, 동물은 x 16 → 3 으로 달린다 */
    private void raceTrack() {
        for (int x = 2; x <= 17; x++) {
            for (int z = 31; z <= 35; z++) set(x, -1, z, x == 3 ? Blocks.SNOW_BLOCK : (z % 2 == 0 ? Blocks.COARSE_DIRT : Blocks.DIRT_PATH));
            set(x, 0, 30, Blocks.DARK_OAK_FENCE);
            if (x < 17) set(x, 0, 36, Blocks.DARK_OAK_FENCE);
        }
        for (int z = 30; z <= 36; z++) set(1, 0, z, Blocks.DARK_OAK_FENCE);
        one(ModBlocks.RACE_GATE.get(), 17, 36, 0);
        for (int x = 4; x <= 16; x += 4) one(ModBlocks.GOLD_STOOL.get(), x, 37, 2);
        set(2, 3, 33, face(ModBlocks.NEON_SIGN.get().defaultBlockState(), dir(1)));
    }

    /** 투기장 블록 (45, 27) 이 입구를 보고, 우리는 그 뒤 x 42~48 · z 28~32 (몹은 가운데 z 30 에서 싸움) */
    private void arenaCage() {
        for (int x = 42; x <= 48; x++) {
            for (int z = 28; z <= 32; z++) set(x, -1, z, Blocks.SAND);
            for (int y = 0; y <= 2; y++) {
                set(x, y, 32, Blocks.IRON_BARS);
                if (x != 45) set(x, y, 28, Blocks.IRON_BARS);
            }
        }
        for (int z = 28; z <= 32; z++) for (int y = 0; y <= 2; y++) {
            set(42, y, z, Blocks.IRON_BARS);
            set(48, y, z, Blocks.IRON_BARS);
        }
        for (int x = 42; x <= 48; x++) for (int z = 28; z <= 32; z++) set(x, 3, z, Blocks.IRON_BARS);
        set(45, 1, 28, Blocks.IRON_BARS);
        set(45, 2, 28, Blocks.IRON_BARS);
        one(ModBlocks.ARENA_CAGE.get(), 45, 27, 2);
    }

    /** 벽으로 둘러싼 방. 입구 쪽(lz0) 벽의 가운데(doorX)에 커튼 2칸 문 */
    private void room(int x0, int z0, int x1, int z1, Block curtain, int doorX) {
        for (int x = x0; x <= x1; x++) for (int y = 0; y <= 4; y++) {
            set(x, y, z0, y == 4 ? Blocks.GOLD_BLOCK : Blocks.QUARTZ_BLOCK);
        }
        for (int z = z0; z <= z1; z++) for (int y = 0; y <= 4; y++) {
            set(x1, y, z, y == 4 ? Blocks.GOLD_BLOCK : Blocks.QUARTZ_BLOCK);
        }
        set(doorX, 0, z0, curtain);
        set(doorX, 1, z0, curtain);
        set(doorX + 1, 0, z0, curtain);
        set(doorX + 1, 1, z0, curtain);
        for (int x = x0; x < x1; x++) for (int z = z0 + 1; z <= z1; z++) set(x, -1, z, Blocks.CRIMSON_PLANKS);
    }

    private void alley(int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) for (int y = 0; y <= 4; y++) set(x, y, z0, Blocks.DEEPSLATE_BRICKS);
        for (int z = z0; z <= z1; z++) for (int y = 0; y <= 4; y++) set(x0, y, z, Blocks.DEEPSLATE_BRICKS);
        set(40, 0, z0, Blocks.AIR);
        set(40, 1, z0, Blocks.AIR);
        set(41, 0, z0, Blocks.IRON_BARS);
        set(41, 1, z0, Blocks.IRON_BARS);
        for (int x = x0 + 1; x <= x1; x++) for (int z = z0 + 1; z <= z1; z++) set(x, -1, z, Blocks.DEEPSLATE_BRICKS);
    }
}
