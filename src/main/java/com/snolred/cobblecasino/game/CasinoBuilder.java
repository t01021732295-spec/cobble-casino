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
 * `/casino build`: 70×70 라스베가스 카지노 한 채를 플레이어 앞에 세운다.
 * 로컬 좌표: lx 0~69 (입구 밖에서 봤을 때 왼쪽 → 오른쪽), lz 0~69 (입구 → 안쪽), ly 0 = 바닥 위 첫 칸.
 * 구역: 입구 로비(은행 · ATM · 환전 · 경품 · 복권 · 뽑기 · 광석 상자 · 명예의 전당) · 왼쪽 앞 바 라운지(바 카운터 · 음료 자판기 · 커피 머신 · 칵테일 테이블) ·
 * 오른쪽 앞 무대(그랜드 피아노 · 무대 조명) · 왼쪽 슬롯 홀 · 가운데 광장(빅 휠 2 · 주사위 · 동전 결투 · 크래시) · 오른쪽 테이블 홀(룰렛 · 바카라 · 드래곤 타이거 · 블랙잭, 딜러 로제) ·
 * 왼쪽 뒤 동물 레이스 · 오른쪽 뒤 몹 투기장 · 맨 뒤 VIP 라운지 · VVIP 룸 · 금고 문 · 하이롤러 룸 · 뒷골목(사채 · 암시장 · 세탁).
 */
public final class CasinoBuilder {
    public static final int SIZE = 70, HEIGHT = 9;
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

    /** 플레이어 위치 · 바라보는 방향 기준: 입구가 플레이어 앞 3칸, 건물은 앞쪽으로 70칸 */
    public static String build(ServerLevel level, BlockPos feet, Direction facing) {
        Direction in = facing.getAxis().isHorizontal() ? facing : Direction.NORTH;
        BlockPos o = feet.relative(in, 3).relative(in.getCounterClockWise(), SIZE / 2);
        CasinoBuilder b = new CasinoBuilder(level, o, in);
        b.clearStaff();
        b.shell();
        b.interior();
        b.lights();
        b.upper();
        b.lower();
        b.dealers();
        return "카지노를 세웠어요 (" + o.getX() + ", " + o.getY() + ", " + o.getZ() + " 부터 70×70 · 2층 · 지하, 딜러 로제 " + b.roses
                + "명 · 피에레트 " + b.pierrettes + "명 · 손님 " + b.gamblers + "명)";
    }

    // ───────── 좌표 · 방향 ─────────
    /** 지금 짓는 층의 바닥 높이 (1층 0, 2층 UP, 지하 DOWN). 모든 좌표 도우미가 이 값을 더한다 */
    private int yb = 0;
    public static final int UP = 11, DOWN = -11;

    private BlockPos at(int lx, int ly, int lz) {
        return origin.relative(right, lx).relative(in, lz).above(ly + yb);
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

    /** 딜러 로제가 설 테이블 (짓고 나서 한꺼번에 세운다) */
    private final java.util.List<BlockPos> roseTables = new java.util.ArrayList<>();
    private int roses;

    private void rose(BlockPos table) {
        roseTables.add(table);
    }

    private void dealers() {
        for (BlockPos t : roseTables) {
            com.snolred.cobblecasino.entity.RoseEntity.spawn(level, t);
            roses++;
        }
        for (BlockPos t : pierretteTables) {
            com.snolred.cobblecasino.entity.PierretteEntity.spawn(level, t);
            pierrettes++;
        }
        for (Object[] g : gamblerSpots) {
            BlockPos m = (BlockPos) g[0], at = (BlockPos) g[1];
            com.snolred.cobblecasino.entity.GamblerEntity.spawn(level, m, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, (Float) g[2]);
            gamblers++;
        }
    }

    // ───────── 0.11.0: 피에레트 · 도박하는 손님 (짓고 나서 한꺼번에 세운다) ─────────
    private final java.util.List<BlockPos> pierretteTables = new java.util.ArrayList<>();
    private final java.util.List<Object[]> gamblerSpots = new java.util.ArrayList<>();
    private int pierrettes, gamblers;

    /** 손님이 기계(lx, lz) 앞 칸(로컬 방향 k 쪽)에 서서 기계를 본다 */
    private void gambler(BlockPos machine, int lx, int lz, int k) {
        BlockPos spot = at(lx, 0, lz).relative(dir(k));
        gamblerSpots.add(new Object[]{machine, spot, dir(k).getOpposite().toYRot()});
    }

    /** 색 블록 (26.x 이름표가 바뀌어도 되게 아이디로 찾는다) */
    private static Block mc(String id) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft", id));
    }

    /** 벨벳 로프 한 줄: 양 끝과 두 칸마다 기둥, 그 사이는 로프만. 다 놓은 뒤 이웃끼리 잇는다. */
    private void ropeLine(int x0, int z0, int x1, int z1) {
        ropeLine(x0, z0, x1, z1, 0);
    }

    private void ropeLine(int x0, int z0, int x1, int z1, int y) {
        int n = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
        int dx = Integer.signum(x1 - x0), dz = Integer.signum(z1 - z0);
        for (int i = 0; i <= n; i++) {
            boolean post = i == 0 || i == n || i % 2 == 0;
            set(x0 + dx * i, y, z0 + dz * i, ModBlocks.VELVET_ROPE.get().defaultBlockState()
                    .setValue(com.snolred.cobblecasino.block.VelvetRopeBlock.POST, post));
        }
        for (int i = 0; i <= n; i++)
            com.snolred.cobblecasino.block.VelvetRopeBlock.reconnect(level, at(x0 + dx * i, y, z0 + dz * i), FLAGS);
    }

    private void deco(Block b, int lx, int ly, int lz, int k) {
        set(lx, ly, lz, face(b.defaultBlockState(), dir(k)));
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
                Math.min(a.getX(), b.getX()) - 1, a.getY() + DOWN - 2, Math.min(a.getZ(), b.getZ()) - 1,
                Math.max(a.getX(), b.getX()) + 2, a.getY() + UP + HEIGHT + 2, Math.max(a.getZ(), b.getZ()) + 2);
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
        for (int z = 0; z < 66; z++) for (int x = 32; x <= 37; x++) set(x, -1, z, (x == 32 || x == 37) ? Blocks.GOLD_BLOCK : Blocks.CRIMSON_PLANKS);
        // 칩 무늬 원형 광장 (가운데)
        for (int x = 25; x <= 44; x++) for (int z = 25; z <= 44; z++) {
            double d = Math.hypot(x - 34.5, z - 34.5);
            if (d < 9) set(x, -1, z, d < 8 ? ModBlocks.CHIP_TILE.get() : Blocks.GOLD_BLOCK);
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
        // 입구: 가운데 6칸 · 4칸 높이, 위에 네온 간판 줄 · 잭팟 전광판
        fill(32, 0, 0, 37, 3, 0, Blocks.AIR.defaultBlockState());
        for (int x = 26; x <= 43; x++) set(x, 5, -1, face(ModBlocks.NEON_SIGN.get().defaultBlockState(), dir(2)));
        for (int x = 29; x <= 41; x += 3) set(x, 7, -1, face(ModBlocks.JACKPOT_BOARD.get().defaultBlockState(), dir(2)));
        set(31, 0, -1, face(ModBlocks.RABBIT_STATUE.get().defaultBlockState(), dir(2)));
        set(38, 0, -1, face(ModBlocks.RABBIT_STATUE.get().defaultBlockState(), dir(2)));
        set(29, 0, -2, face(ModBlocks.POTTED_PALM.get().defaultBlockState(), dir(2)));
        set(40, 0, -2, face(ModBlocks.POTTED_PALM.get().defaultBlockState(), dir(2)));
        // 바깥 카펫 + 벨벳 로프 줄
        for (int z = -8; z < 0; z++) {
            for (int x = 32; x <= 37; x++) set(x, -1, z, (x == 32 || x == 37) ? Blocks.GOLD_BLOCK : Blocks.CRIMSON_PLANKS);
        }
        ropeLine(31, -8, 31, -1);
        ropeLine(38, -8, 38, -1);
        // 카지노 인장 4개 (바닥 아래, 건물 전체가 구역 안)
        for (int[] q : new int[][]{{17, 17}, {52, 17}, {17, 52}, {52, 52}}) {
            set(q[0], -2, q[1], ModBlocks.CASINO_SEAL.get());
            Zones.add(level, at(q[0], -2, q[1]));
        }
        // 샹들리에
        for (int x = 6; x < SIZE; x += 12) for (int z = 8; z < SIZE; z += 12) set(x, HEIGHT, z, face(ModBlocks.CHANDELIER.get().defaultBlockState(), dir(0)));
        // 보안 카메라 (천장 모서리 · 금고 · 테이블 홀)
        for (int[] c : new int[][]{{2, 2, 0}, {67, 2, 0}, {2, 56, 1}, {67, 56, 3}, {35, 60, 2}, {58, 26, 0}, {12, 26, 0}}) {
            set(c[0], HEIGHT - 1, c[1], face(ModBlocks.SECURITY_CAMERA.get().defaultBlockState(), dir(c[2])));
        }
    }

    // ───────── 안쪽 ─────────
    private void interior() {
        lobby();
        barLounge();
        stage();
        // 왼쪽 슬롯 홀: 3줄 × 7대, 앞에 금빛 의자, 위에 미니 슬롯 장식
        for (int row = 0; row < 3; row++) {
            int z = 29 + row * 6;
            for (int i = 0; i < 7; i++) {
                int x = 3 + i * 3;
                two(ModBlocks.SLOT_MACHINE.get(), x, z, 2, true);
                one(ModBlocks.GOLD_STOOL.get(), x, z - 1, 0);
                set(x, 2, z, face(ModBlocks.MINI_SLOT.get().defaultBlockState(), dir(2)));
            }
        }
        for (int z = 29; z <= 41; z += 6) set(1, 4, z, face(ModBlocks.JACKPOT_BOARD.get().defaultBlockState(), dir(1)));
        deco(ModBlocks.POTTED_PALM.get(), 23, 0, 27, 2);
        deco(ModBlocks.POTTED_PALM.get(), 23, 0, 44, 2);

        plaza();
        giantRoulette();
        tableHall();
        floorGamblers();

        // 왼쪽 뒤: 동물 레이스 트랙 · 오른쪽 뒤: 몹 투기장
        raceTrack(20, 56);
        arenaCage(62, 47);
        // 가운데 뒤: 카드 테이블 2대 (블랙잭 딜러)
        for (int x : new int[]{40, 45}) {
            BlockPos t = two(ModBlocks.CARD_TABLE.get(), x, 49, 2, false);
            dealer(t, x, 50, 2);
            one(ModBlocks.GOLD_STOOL.get(), x, 48, 0);
            one(ModBlocks.GOLD_STOOL.get(), x + 1, 48, 0);
        }
        backRow();
    }

    private void lobby() {
        // 왼쪽: 은행 창구 3 · 은행원 · ATM 4
        BlockPos bank1 = two(ModBlocks.BANK_COUNTER.get(), 4, 7, 2, false);
        two(ModBlocks.BANK_COUNTER.get(), 8, 7, 2, false);
        two(ModBlocks.BANK_COUNTER.get(), 12, 7, 2, false);
        staff(ModEntities.BANKER.get(), bank1, 4, 8, 2);
        for (int x = 17; x <= 26; x += 3) two(ModBlocks.ATM.get(), x, 2, 0, true);
        // 오른쪽: 환전소 2 · 환전원 · 경품 진열대 2 · 복권 · 뽑기 · 광석 상자
        one(ModBlocks.EXCHANGE_COUNTER.get(), 50, 7, 2);
        one(ModBlocks.EXCHANGE_COUNTER.get(), 53, 7, 2);
        staff(ModEntities.EXCHANGER.get(), at(50, 0, 7), 50, 8, 2);
        two(ModBlocks.PRIZE_SHELF.get(), 64, 3, 3, false);
        two(ModBlocks.PRIZE_SHELF.get(), 64, 7, 3, false);
        one(ModBlocks.LOTTO_MACHINE.get(), 43, 1, 0);
        one(ModBlocks.LOTTO_MACHINE.get(), 44, 1, 0);
        one(ModBlocks.GACHA_MACHINE.get(), 46, 1, 0);
        one(ModBlocks.GACHA_MACHINE.get(), 47, 1, 0);
        one(ModBlocks.ORE_CRATE.get(), 49, 1, 0);
        // 입구 안쪽 벽: 명예의 전당 2 · 잭팟 전광판 2
        set(29, 1, 1, face(ModBlocks.HALL_OF_FAME.get().defaultBlockState(), dir(0)));
        set(40, 1, 1, face(ModBlocks.HALL_OF_FAME.get().defaultBlockState(), dir(0)));
        set(29, 3, 1, face(ModBlocks.JACKPOT_BOARD.get().defaultBlockState(), dir(0)));
        set(40, 3, 1, face(ModBlocks.JACKPOT_BOARD.get().defaultBlockState(), dir(0)));
        // 통로 양옆 벨벳 로프 · 야자수
        ropeLine(31, 3, 31, 9);
        ropeLine(38, 3, 38, 9);
        deco(ModBlocks.POTTED_PALM.get(), 1, 0, 1, 0);
        deco(ModBlocks.POTTED_PALM.get(), 68, 0, 1, 0);
        deco(ModBlocks.POTTED_PALM.get(), 31, 0, 11, 0);
        deco(ModBlocks.POTTED_PALM.get(), 38, 0, 11, 0);
    }

    /** 왼쪽 앞: 바 라운지 (x 1~21, z 12~25) */
    private void barLounge() {
        for (int x = 1; x <= 21; x++) for (int z = 12; z <= 25; z++) set(x, -1, z, (x + z) % 2 == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS);
        // 바 카운터 한 줄 (손님은 입구 쪽에 앉는다) + 끝에 커피 머신 2
        for (int x = 4; x <= 15; x++) one(ModBlocks.BAR_COUNTER.get(), x, 23, 2);
        one(ModBlocks.COFFEE_MACHINE.get(), 16, 23, 2);
        one(ModBlocks.COFFEE_MACHINE.get(), 17, 23, 2);
        for (int x = 4; x <= 16; x += 2) one(ModBlocks.GOLD_STOOL.get(), x, 22, 0);
        // 카운터 뒤 벽 쪽: 샴페인 타워 · 술 진열(네온)
        deco(ModBlocks.CHAMPAGNE_TOWER.get(), 9, 0, 24, 2);
        for (int x = 3; x <= 18; x += 5) set(x, 3, 25, face(ModBlocks.NEON_SIGN.get().defaultBlockState(), dir(2)));
        // 바 뒷벽 (술장): 나무 벽 + 금 띠
        for (int x = 1; x <= 20; x++) for (int y = 0; y <= 4; y++) set(x, y, 26, y == 4 ? Blocks.GOLD_BLOCK : Blocks.DARK_OAK_PLANKS);
        // 왼쪽 벽: 음료 자판기 3대
        for (int z = 13; z <= 19; z += 3) two(ModBlocks.DRINK_MACHINE.get(), 1, z, 1, true);
        // 칵테일 테이블과 의자
        for (int[] t : new int[][]{{6, 15}, {11, 18}, {16, 14}, {6, 19}}) {
            deco(ModBlocks.COCKTAIL_TABLE.get(), t[0], 0, t[1], 0);
            one(ModBlocks.GOLD_STOOL.get(), t[0] - 1, t[1], 1);
            one(ModBlocks.GOLD_STOOL.get(), t[0] + 1, t[1], 3);
        }
        deco(ModBlocks.POTTED_PALM.get(), 20, 0, 12, 0);
        deco(ModBlocks.CHIP_STACK.get(), 12, 1, 23, 2);
        // 라운지 경계 로프 (입구 쪽 x 22 줄, 가운데 틈으로 들어간다)
        ropeLine(22, 12, 22, 16);
        ropeLine(22, 20, 22, 24);
    }

    /** 오른쪽 앞: 무대 (x 49~68, z 12~24) */
    private void stage() {
        for (int x = 49; x <= 68; x++) for (int z = 16; z <= 24; z++) {
            boolean edge = x == 49 || z == 16;
            set(x, -1, z, edge ? Blocks.GOLD_BLOCK : (x + z) % 2 == 0 ? mc("red_concrete") : mc("red_terracotta"));
        }
        deco(ModBlocks.GRAND_PIANO.get(), 58, 0, 20, 2);
        one(ModBlocks.GOLD_STOOL.get(), 58, 19, 0);
        deco(ModBlocks.STAGE_LIGHT.get(), 51, 0, 17, 1);
        deco(ModBlocks.STAGE_LIGHT.get(), 66, 0, 17, 3);
        deco(ModBlocks.STAGE_LIGHT.get(), 53, 0, 23, 2);
        deco(ModBlocks.STAGE_LIGHT.get(), 64, 0, 23, 2);
        deco(ModBlocks.CHAMPAGNE_TOWER.get(), 51, 0, 23, 2);
        deco(ModBlocks.CHAMPAGNE_TOWER.get(), 66, 0, 23, 2);
        deco(ModBlocks.CHIP_STACK.get(), 55, 0, 23, 2);
        deco(ModBlocks.CHIP_STACK.get(), 62, 0, 23, 2);
        for (int x = 52; x <= 66; x += 2) set(x, 4, 25, face(ModBlocks.NEON_SIGN.get().defaultBlockState(), dir(2)));
        // 무대 뒷벽
        for (int x = 49; x <= 68; x++) for (int y = 0; y <= 5; y++) set(x, y, 26, y == 5 ? Blocks.GOLD_BLOCK : mc("black_concrete"));
        set(68, 4, 20, face(ModBlocks.JACKPOT_BOARD.get().defaultBlockState(), dir(3)));
        // 관객석: 칵테일 테이블
        for (int x = 51; x <= 66; x += 5) {
            deco(ModBlocks.COCKTAIL_TABLE.get(), x, 0, 13, 0);
            one(ModBlocks.GOLD_STOOL.get(), x, 12, 0);
        }
    }

    /** 가운데 광장: 빅 휠 2 (딜러 로제) · 주사위 2 · 동전 결투 2 · 크래시 발사대 2 */
    private void plaza() {
        for (int x : new int[]{28, 41}) {
            BlockPos w = two(ModBlocks.BIG_WHEEL.get(), x, 26, 2, true);
            rose(w);
            deco(ModBlocks.VELVET_ROPE.get(), x - 1, 0, 25, 0);
            deco(ModBlocks.VELVET_ROPE.get(), x + 1, 0, 25, 0);
        }
        two(ModBlocks.DICE_TABLE.get(), 27, 32, 2, false);
        two(ModBlocks.DICE_TABLE.get(), 41, 37, 0, false);
        one(ModBlocks.COIN_DUEL.get(), 28, 39, 1);
        one(ModBlocks.COIN_DUEL.get(), 41, 30, 3);
        one(ModBlocks.CRASH_LAUNCHER.get(), 30, 42, 2);
        one(ModBlocks.CRASH_LAUNCHER.get(), 39, 42, 2);
    }

    /** 오른쪽 가운데: 테이블 홀 (x 47~68, z 27~45). 룰렛 3 · 바카라 2 · 드래곤 타이거 2 · 블랙잭 · 홀덤 */
    private void tableHall() {
        for (int x = 47; x <= 68; x++) for (int z = 27; z <= 45; z++) if ((x + z) % 7 == 0) set(x, -1, z, mc("red_wool"));
        for (int x = 47; x <= 68; x++) for (int z = 27; z <= 45; z++) if ((x + z) % 7 != 0) set(x, -1, z, mc("green_terracotta"));
        for (int i = 0; i < 3; i++) roulette(49 + i * 6, 28, 2);
        // 바카라 · 드래곤 타이거: 딜러 로제가 테이블 뒤에 선다
        int[][] rt = {{49, 34, 0}, {55, 34, 0}, {61, 34, 1}, {49, 40, 1}};
        for (int[] t : rt) {
            Block b = t[2] == 0 ? ModBlocks.BACCARAT_TABLE.get() : ModBlocks.DRAGON_TIGER_TABLE.get();
            BlockPos main = two(b, t[0], t[1], 2, false);
            rose(main);
            one(ModBlocks.GOLD_STOOL.get(), t[0], t[1] - 1, 0);
            one(ModBlocks.GOLD_STOOL.get(), t[0] + 1, t[1] - 1, 0);
        }
        // 블랙잭 · 홀덤 (기존 딜러)
        for (int x : new int[]{55, 61}) {
            BlockPos t = two(ModBlocks.CARD_TABLE.get(), x, 40, 2, false);
            if (x == 55) dealer(t, x, 41, 2);
            one(ModBlocks.GOLD_STOOL.get(), x, 39, 0);
            one(ModBlocks.GOLD_STOOL.get(), x + 1, 39, 0);
        }
        for (int z = 29; z <= 41; z += 6) set(68, 4, z, face(ModBlocks.JACKPOT_BOARD.get().defaultBlockState(), dir(3)));
        deco(ModBlocks.CHIP_STACK.get(), 67, 0, 45, 2);
        deco(ModBlocks.POTTED_PALM.get(), 46, 0, 27, 0);
        deco(ModBlocks.POTTED_PALM.get(), 46, 0, 45, 0);
    }

    /** 맨 뒤 줄 (z 58~68): VIP 라운지 · VVIP 룸 · 금고 문 · 하이롤러 룸 · 뒷골목 */
    private void backRow() {
        // 왼쪽: VIP 라운지 (x 1~22) + 안쪽 VVIP 룸 (x 1~6, z 64~68)
        room(1, 58, 22, 68, ModBlocks.VIP_CURTAIN.get(), 10, Blocks.QUARTZ_BLOCK, Blocks.CRIMSON_PLANKS);
        roulette(5, 61, 2);
        BlockPos vt = two(ModBlocks.CARD_TABLE.get(), 13, 63, 2, false);
        dealer(vt, 13, 64, 2);
        one(ModBlocks.RABBIT_STATUE.get(), 20, 60, 2);
        for (int x = 15; x <= 20; x++) one(ModBlocks.BAR_COUNTER.get(), x, 67, 2);
        one(ModBlocks.COFFEE_MACHINE.get(), 21, 67, 2);
        for (int x = 15; x <= 20; x += 2) one(ModBlocks.GOLD_STOOL.get(), x, 66, 0);
        deco(ModBlocks.POTTED_PALM.get(), 21, 0, 59, 0);
        vvipRoom();

        // 가운데: 금고 문 (3×3) 이 통로 끝에서 입구를 본다 + 양옆 야자수
        vaultDoor(34, 67, 2);
        deco(ModBlocks.POTTED_PALM.get(), 31, 0, 67, 2);
        deco(ModBlocks.POTTED_PALM.get(), 38, 0, 67, 2);
        // 금고 앞 라운지 (x 24~30 · x 39~43)
        for (int[] t : new int[][]{{26, 61}, {28, 65}, {41, 62}}) {
            deco(ModBlocks.COCKTAIL_TABLE.get(), t[0], 0, t[1], 0);
            one(ModBlocks.GOLD_STOOL.get(), t[0] - 1, t[1], 1);
        }

        // 오른쪽 가운데: 하이롤러 룸 (x 44~55, 로열 카드부터)
        room(44, 58, 55, 68, ModBlocks.HIGHROLLER_CURTAIN.get(), 49, mc("black_concrete"), mc("black_carpet"));
        for (int x = 45; x <= 54; x++) {
            set(x, -1, 63, Blocks.GOLD_BLOCK);
            set(x, 0, 63, Blocks.AIR); // 금줄이 보이게 카펫을 걷는다
        }
        BlockPos hb = two(ModBlocks.BACCARAT_TABLE.get(), 47, 62, 2, false);
        rose(hb);
        one(ModBlocks.GOLD_STOOL.get(), 47, 61, 0);
        one(ModBlocks.GOLD_STOOL.get(), 48, 61, 0);
        BlockPos hd = two(ModBlocks.DRAGON_TIGER_TABLE.get(), 51, 62, 2, false);
        rose(hd);
        one(ModBlocks.GOLD_STOOL.get(), 51, 61, 0);
        one(ModBlocks.GOLD_STOOL.get(), 52, 61, 0);
        deco(ModBlocks.CHAMPAGNE_TOWER.get(), 45, 0, 67, 2);
        deco(ModBlocks.BLACK_DIAMOND_TROPHY.get(), 49, 0, 67, 2);
        deco(ModBlocks.BLACK_DIAMOND_TROPHY.get(), 50, 0, 67, 2);
        deco(ModBlocks.GRAND_PIANO.get(), 53, 0, 66, 2);
        deco(ModBlocks.STAGE_LIGHT.get(), 45, 0, 59, 0);
        deco(ModBlocks.STAGE_LIGHT.get(), 54, 0, 59, 0);

        // 오른쪽 뒤: 뒷골목 (x 57~68): 사채 · 암시장 · 세탁소
        alley(57, 58, 68, 68);
        one(ModBlocks.LOAN_SHARK_DESK.get(), 61, 66, 2);
        one(ModBlocks.BLACK_MARKET.get(), 65, 66, 2);
        one(ModBlocks.LAUNDRY_COUNTER.get(), 68, 62, 3);
    }

    /**
     * VVIP 룸 (x 1~10 · z 63~68, 안쪽 x 1~9 · z 64~68, VVIP 카드부터).
     * 하이리밋 슬롯 3대 · 하이리밋 룰렛 · VVIP 바(무료 음료) · 전용 ATM · 샹들리에 천장. 커튼을 우클릭하면 컨시어지 선물.
     * 안쪽 상자를 Vvip.addRoom 으로 적어 두면 그 안의 슬롯 · 룰렛 · 음료가 VVIP 규칙으로 돈다.
     */
    private void vvipRoom() {
        room(1, 63, 10, 68, ModBlocks.VVIP_CURTAIN.get(), 4, mc("purple_concrete"), mc("purple_carpet"));
        // 벽 안쪽 금 띠 · 천장(금 + 자수정) · 샹들리에
        for (int x = 1; x <= 9; x++) for (int z = 64; z <= 68; z++) {
            boolean edge = x == 1 || x == 9 || z == 64 || z == 68;
            set(x, 5, z, edge ? Blocks.GOLD_BLOCK : mc("amethyst_block"));
        }
        for (int x = 1; x <= 10; x++) set(x, 5, 63, Blocks.GOLD_BLOCK);
        for (int z = 63; z <= 68; z++) set(10, 5, z, Blocks.GOLD_BLOCK);
        set(5, 4, 66, face(ModBlocks.CHANDELIER.get().defaultBlockState(), dir(0)));
        // 밖에서 보이는 간판
        for (int x = 3; x <= 6; x++) set(x, 3, 62, face(ModBlocks.NEON_SIGN.get().defaultBlockState(), dir(2)));
        // 하이리밋 슬롯 3대 (뒤 벽)
        for (int x = 1; x <= 3; x++) two(ModBlocks.SLOT_MACHINE.get(), x, 68, 2, true);
        set(2, 3, 68, face(ModBlocks.JACKPOT_BOARD.get().defaultBlockState(), dir(2)));
        // 하이리밋 룰렛 (x 6~7 · z 66~67)
        roulette(6, 66, 2);
        one(ModBlocks.GOLD_STOOL.get(), 6, 65, 0);
        // VVIP 바 (오른쪽 뒤) + 샴페인 타워
        one(ModBlocks.BAR_COUNTER.get(), 8, 68, 2);
        one(ModBlocks.BAR_COUNTER.get(), 9, 68, 2);
        deco(ModBlocks.CHAMPAGNE_TOWER.get(), 9, 0, 67, 3);
        // 전용 ATM (오른쪽 벽)
        two(ModBlocks.ATM.get(), 9, 64, 3, true);
        // 장식: 그랜드 피아노 · 트로피 · 칩 더미 · 화분
        deco(ModBlocks.GRAND_PIANO.get(), 1, 0, 64, 1);
        deco(ModBlocks.BLACK_DIAMOND_TROPHY.get(), 4, 0, 68, 2);
        deco(ModBlocks.CHIP_STACK.get(), 5, 0, 68, 2);
        deco(ModBlocks.POTTED_PALM.get(), 7, 0, 64, 0);
        Vvip.addRoom(level, at(1, -1, 64), at(9, 5, 68));
    }

    /** 출발대 (gx, gz) 는 안쪽을 보고, 레인은 그 뒤(입구 쪽) 5줄 gz-5~gz-1, 동물은 x gx-1 → gx-14 로 달린다 (game.Race 와 같은 모양) */
    private void raceTrack(int gx, int gz) {
        for (int x = gx - 15; x <= gx; x++) {
            for (int z = gz - 5; z <= gz - 1; z++) set(x, -1, z, x == gx - 14 ? Blocks.SNOW_BLOCK : (z % 2 == 0 ? Blocks.COARSE_DIRT : Blocks.DIRT_PATH));
            set(x, 0, gz - 6, Blocks.DARK_OAK_FENCE);
            if (x < gx) set(x, 0, gz, Blocks.DARK_OAK_FENCE);
        }
        for (int z = gz - 6; z <= gz; z++) set(gx - 16, 0, z, Blocks.DARK_OAK_FENCE);
        one(ModBlocks.RACE_GATE.get(), gx, gz, 0);
        for (int x = gx - 13; x <= gx - 1; x += 4) one(ModBlocks.GOLD_STOOL.get(), x, gz + 1, 2);
        set(gx - 15, 3, gz - 3, face(ModBlocks.NEON_SIGN.get().defaultBlockState(), dir(1)));
    }

    /** 투기장 블록 (ax, az) 이 입구를 보고, 우리는 그 뒤 x ax-3~ax+3 · z az+1~az+5 (몹은 가운데 az+3 에서 싸움) */
    private void arenaCage(int ax, int az) {
        for (int x = ax - 3; x <= ax + 3; x++) {
            for (int z = az + 1; z <= az + 5; z++) set(x, -1, z, Blocks.SAND);
            for (int y = 0; y <= 2; y++) {
                set(x, y, az + 5, Blocks.IRON_BARS);
                if (x != ax) set(x, y, az + 1, Blocks.IRON_BARS);
            }
        }
        for (int z = az + 1; z <= az + 5; z++) for (int y = 0; y <= 2; y++) {
            set(ax - 3, y, z, Blocks.IRON_BARS);
            set(ax + 3, y, z, Blocks.IRON_BARS);
        }
        for (int x = ax - 3; x <= ax + 3; x++) for (int z = az + 1; z <= az + 5; z++) set(x, 3, z, Blocks.IRON_BARS);
        set(ax, 1, az + 1, Blocks.IRON_BARS);
        set(ax, 2, az + 1, Blocks.IRON_BARS);
        one(ModBlocks.ARENA_CAGE.get(), ax, az, 2);
    }

    /** 벽으로 둘러싼 방 (왼쪽 · 오른쪽 · 입구 쪽 벽, 뒤는 건물 벽). 입구 쪽 벽의 doorX 에 커튼 2칸 문 */
    // ═════════ 0.11.0: 카지노 가운데 큰 룰렛 ═════════
    /** 광장 한가운데 (34, 35): 금 기둥 + 둘레 반지름 5칸 바닥 휠 + 베팅석 4개 */
    private void giantRoulette() {
        int cx = 34, cz = 35, R = GiantWheel.RING;
        for (int x = cx - R - 1; x <= cx + R + 1; x++) {
            for (int z = cz - R - 1; z <= cz + R + 1; z++) {
                double d = Math.hypot(x - cx, z - cz);
                int ring = (int) Math.round(d);
                if (ring < R) set(x, -1, z, d < 1.5 ? Blocks.GOLD_BLOCK : (x + z) % 2 == 0 ? mc("green_concrete") : mc("lime_concrete"));
                else if (ring == R + 1) set(x, -1, z, Blocks.GOLD_BLOCK);
                set(x, 0, z, Blocks.AIR);
            }
        }
        BlockPos hub = at(cx, 0, cz);
        java.util.List<BlockPos> cells = GiantWheel.ring(hub);
        for (int i = 0; i < cells.size(); i++) level.setBlock(cells.get(i).below(), GiantWheel.color(i).defaultBlockState(), FLAGS);
        set(cx, 0, cz, face(ModBlocks.GIANT_ROULETTE_HUB.get().defaultBlockState(), dir(2)));
        int[][] seats = {{cx, cz - 7, 0}, {cx, cz + 7, 2}, {cx + 7, cz, 3}, {cx - 7, cz, 1}};
        for (int[] q : seats) one(ModBlocks.GIANT_ROULETTE_SEAT.get(), q[0], q[1], q[2]);
    }

    // ═════════ 0.11.0: 계단 ═════════
    /** 1층 → 2층: 오른쪽 앞 (x 54~63, z 1~2) 오른쪽으로 올라간다 / 1층 → 지하: 왼쪽 앞 (x 4~14, z 1~2) 왼쪽으로 내려간다 */
    private void stairs() {
        BlockState up = face(Blocks.QUARTZ_STAIRS.defaultBlockState(), dir(1));
        for (int i = 0; i <= 9; i++) {
            for (int z = 1; z <= 2; z++) {
                set(54 + i, i, z, up);
                for (int y = 0; y < i; y++) set(54 + i, y, z, Blocks.QUARTZ_BLOCK);
                set(54 + i, HEIGHT + 1, z, Blocks.AIR);   // 2층 바닥에 계단 구멍
            }
        }
        for (int z = 1; z <= 2; z++) set(64, HEIGHT + 1, z, Blocks.QUARTZ_BLOCK);
        set(59, 3, 3, face(ModBlocks.NEON_SIGN.get().defaultBlockState(), dir(2)));
    }

    /** 지하를 판 뒤에 놓는다 (지하 파기가 계단 자리를 비우므로) */
    private void stairsDown() {
        yb = 0;
        BlockState down = face(Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState(), dir(1));
        for (int i = 0; i <= 10; i++) {
            int x = 14 - i;
            for (int z = 1; z <= 2; z++) {
                for (int y = -1 - i; y <= -1; y++) set(x, y, z, Blocks.AIR);
                set(x, -1 - i, z, down);
                for (int y = DOWN - 1; y < -1 - i; y++) set(x, y, z, Blocks.DEEPSLATE_TILES);
            }
        }
        // 1층 구멍 둘레 로프 · 표지 네온
        ropeLine(4, 3, 14, 3);
        set(9, 3, 1, face(ModBlocks.NEON_SIGN.get().defaultBlockState(), dir(0)));
    }

    // ═════════ 0.11.0: 2층 「피에레트의 서커스 홀」 ═════════
    private void upper() {
        yb = 0;
        BlockState air = Blocks.AIR.defaultBlockState();
        fill(0, HEIGHT + 2, 0, SIZE - 1, HEIGHT + 12, SIZE - 1, air);
        // 벽 (1층과 같은 무늬) · 지붕
        for (int i = 0; i < SIZE; i++) {
            for (int y = HEIGHT + 2; y <= HEIGHT + 10; y++) {
                int ry = y - (HEIGHT + 2);
                Block wall = ry == 0 || ry == 8 ? Blocks.GOLD_BLOCK : (ry >= 2 && ry <= 4 && i % 6 >= 2 && i % 6 <= 3) ? Blocks.GLASS : mc("purple_concrete");
                set(i, y, 0, wall);
                set(i, y, SIZE - 1, wall);
                set(0, y, i, wall);
                set(SIZE - 1, y, i, wall);
            }
        }
        for (int x = 0; x < SIZE; x++) for (int z = 0; z < SIZE; z++) {
            boolean lamp = x % 4 == 2 && z % 4 == 2;
            set(x, HEIGHT + 11, z, lamp ? Blocks.SEA_LANTERN : Blocks.POLISHED_BLACKSTONE_BRICKS);
        }
        stairs();
        yb = UP;
        // 바닥: 보라 · 검정 카펫 마름모 (계단 구멍은 비운다)
        for (int x = 1; x < SIZE - 1; x++) for (int z = 1; z < SIZE - 1; z++) {
            if (x >= 54 && x <= 63 && z <= 2) continue;
            boolean line = (x + z) % 8 == 0 || (x - z + 80) % 8 == 0;
            set(x, 0, z, line ? mc("red_carpet") : (x + z) % 2 == 0 ? mc("purple_carpet") : mc("black_carpet"));
        }
        ropeLine(54, 3, 63, 3);
        // 가운데: 빅 휠 2 (딜러 피에레트)
        for (int x : new int[]{28, 41}) {
            BlockPos w = two(ModBlocks.BIG_WHEEL.get(), x, 30, 2, true);
            pierretteTables.add(w);
        }
        // 하이로우 테이블 4 (딜러 피에레트) + 의자
        for (int x : new int[]{22, 30, 38, 46}) {
            one(ModBlocks.HILO_TABLE.get(), x, 40, 2);
            pierretteTables.add(at(x, 0, 40));
            one(ModBlocks.GOLD_STOOL.get(), x, 39, 0);
        }
        endlessZone();
        // 왼쪽: 슬롯 2줄 × 7대 + 손님
        for (int row = 0; row < 2; row++) {
            int z = 14 + row * 8;
            for (int i = 0; i < 7; i++) {
                int x = 3 + i * 3;
                BlockPos m = two(ModBlocks.SLOT_MACHINE.get(), x, z, 2, true);
                one(ModBlocks.GOLD_STOOL.get(), x, z - 1, 0);
                if ((i + row) % 3 == 0) gambler(m, x, z, 2);
            }
        }
        // 오른쪽 뒤: 서커스 바 + 칵테일 테이블
        for (int x = 50; x <= 62; x++) one(ModBlocks.BAR_COUNTER.get(), x, 60, 2);
        for (int x = 50; x <= 62; x += 3) one(ModBlocks.GOLD_STOOL.get(), x, 59, 0);
        two(ModBlocks.DRINK_MACHINE.get(), 66, 55, 3, true);
        for (int[] t : new int[][]{{52, 50}, {58, 50}, {64, 46}, {52, 44}}) {
            deco(ModBlocks.COCKTAIL_TABLE.get(), t[0], 0, t[1], 0);
            one(ModBlocks.GOLD_STOOL.get(), t[0] - 1, t[1], 1);
        }
        // 왼쪽 뒤: 무대 + 피아노
        for (int x = 3; x <= 20; x++) for (int z = 52; z <= 66; z++) set(x, 0, z, (x + z) % 2 == 0 ? mc("red_carpet") : mc("yellow_carpet"));
        deco(ModBlocks.GRAND_PIANO.get(), 11, 0, 60, 2);
        deco(ModBlocks.STAGE_LIGHT.get(), 4, 0, 53, 1);
        deco(ModBlocks.STAGE_LIGHT.get(), 19, 0, 53, 3);
        deco(ModBlocks.CHAMPAGNE_TOWER.get(), 6, 0, 65, 2);
        deco(ModBlocks.CHAMPAGNE_TOWER.get(), 17, 0, 65, 2);
        // 장식: 네온 · 샹들리에 · 화분 · 잭팟 전광판
        for (int x = 24; x <= 45; x += 3) set(x, 4, 68, face(ModBlocks.NEON_SIGN.get().defaultBlockState(), dir(2)));
        for (int x = 8; x < SIZE; x += 14) for (int z = 10; z < SIZE; z += 14) set(x, 8, z, face(ModBlocks.CHANDELIER.get().defaultBlockState(), dir(0)));
        for (int z = 14; z <= 54; z += 20) set(68, 4, z, face(ModBlocks.JACKPOT_BOARD.get().defaultBlockState(), dir(3)));
        for (int[] q : new int[][]{{1, 1}, {1, 68}, {68, 68}, {48, 3}, {25, 3}}) deco(ModBlocks.POTTED_PALM.get(), q[0], 0, q[1], 0);
        // 빛 (보이지 않는 빛 블록, 4칸 간격)
        floorLights();
        yb = 0;
    }

    /** 0.12.0 2층 오른쪽 앞 「엔드리스 챌린지 존」 (x 50~66 · z 8~30): 기계 4대 + 의자 · 도전의 탑 기둥 · 명예의 전당 */
    private void endlessZone() {
        for (int x = 50; x <= 66; x++) for (int z = 8; z <= 30; z++) {
            boolean edge = x == 50 || x == 66 || z == 8 || z == 30;
            set(x, 0, z, edge ? mc("yellow_carpet") : (x + z) % 2 == 0 ? mc("black_carpet") : mc("purple_carpet"));
        }
        for (int i = 0; i < 4; i++) {
            int x = 52 + i * 4;
            BlockPos m = two(ModBlocks.ENDLESS_TOWER.get(), x, 22, 2, true);
            one(ModBlocks.GOLD_STOOL.get(), x, 21, 0);
            if (i == 3) gambler(m, x, 22, 2);
        }
        // 도전의 탑: 금 · 보라 · 바다 랜턴이 번갈아 쌓인 2×2 기둥 (바닥 ~ 천장 아래)
        for (int y = 0; y <= 8; y++) {
            Block b = y % 3 == 2 ? Blocks.SEA_LANTERN : y % 3 == 0 ? Blocks.GOLD_BLOCK : mc("purple_concrete");
            for (int x = 57; x <= 58; x++) for (int z = 26; z <= 27; z++) set(x, y, z, b);
        }
        set(57, 4, 25, face(ModBlocks.NEON_SIGN.get().defaultBlockState(), dir(2)));
        set(58, 4, 25, face(ModBlocks.NEON_SIGN.get().defaultBlockState(), dir(2)));
        one(ModBlocks.HALL_OF_FAME.get(), 53, 27, 2);
        deco(ModBlocks.POTTED_PALM.get(), 51, 0, 29, 0);
        deco(ModBlocks.POTTED_PALM.get(), 65, 0, 29, 0);
    }

    private void floorLights() {
        BlockState light = Blocks.LIGHT.defaultBlockState();
        for (int x = 2; x < SIZE - 1; x += 4) for (int z = 2; z < SIZE - 1; z += 4) {
            BlockPos p = at(x, 3, z);
            if (level.getBlockState(p).isAir()) level.setBlock(p, light, FLAGS);
        }
    }

    // ═════════ 0.11.0: 지하 「코블 언더그라운드」 + 비밀 방 ═════════
    /** 지하 본층: x 0~69 · z 0~45 (바닥 = 지하 기준 y -1, 천장 = 1층 바닥 아래 돌). 비밀 방: x 0~14 · z 45~56 (VVIP 룸 책장에서만) */
    private void lower() {
        yb = DOWN;
        // 본층 파기
        for (int x = 0; x < SIZE; x++) for (int z = 0; z <= 45; z++) {
            boolean wall = x == 0 || x == SIZE - 1 || z == 0 || z == 45;
            for (int y = -1; y <= 8; y++) {
                if (y == -1) set(x, y, z, (x % 5 == 0 || z % 5 == 0) ? Blocks.GOLD_BLOCK : Blocks.POLISHED_DEEPSLATE);
                else set(x, y, z, wall ? (y == 0 || y == 8 ? Blocks.GOLD_BLOCK : Blocks.DEEPSLATE_TILES) : Blocks.AIR);
            }
        }
        // 금고실 (x 2~12, z 14~22): 쇠 벽, 가운데 카지노 사장 금고 (500칩 내고 비밀번호 맞히기)
        for (int x = 2; x <= 12; x++) for (int z = 14; z <= 22; z++) {
            boolean edge = x == 2 || x == 12 || z == 14 || z == 22;
            set(x, -1, z, edge ? Blocks.IRON_BLOCK : Blocks.GOLD_BLOCK);
            if (edge) for (int y = 0; y <= 4; y++) set(x, y, z, y == 4 ? Blocks.GOLD_BLOCK : Blocks.IRON_BLOCK);
        }
        set(7, 0, 14, Blocks.AIR);
        set(7, 1, 14, Blocks.AIR);
        set(7, 0, 20, face(ModBlocks.CHIP_VAULT.get().defaultBlockState(), dir(2)));
        if (level.getBlockEntity(at(7, 0, 20)) instanceof com.snolred.cobblecasino.block.ChipVaultBlockEntity v) {
            v.makeHouse();
            v.setChanged();
        }
        ropeLine(5, 18, 9, 18);
        set(7, 3, 13, face(ModBlocks.NEON_SIGN.get().defaultBlockState(), dir(2)));
        deco(ModBlocks.SECURITY_CAMERA.get(), 3, 3, 15, 1);
        deco(ModBlocks.SECURITY_CAMERA.get(), 11, 3, 15, 3);
        // 지하 시장 (x 20~34, z 8~18): 사채업자 · 암시장 무기상 · 음료
        for (int x = 20; x <= 34; x++) for (int z = 8; z <= 18; z++) set(x, -1, z, (x + z) % 3 == 0 ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.DEEPSLATE_BRICKS);
        one(ModBlocks.LOAN_SHARK_DESK.get(), 22, 17, 2);
        one(ModBlocks.BLACK_MARKET.get(), 26, 17, 2);
        one(ModBlocks.BLACK_MARKET.get(), 28, 17, 2);
        two(ModBlocks.DRINK_MACHINE.get(), 33, 12, 3, true);
        for (int x = 21; x <= 33; x += 4) set(x, 3, 18, face(ModBlocks.NEON_SIGN.get().defaultBlockState(), dir(2)));
        // 지하 주사위 소굴 (x 40~60, z 8~24): 대소 주사위 · 동전 결투 · 슬롯 + 손님
        for (int x : new int[]{42, 48}) {
            BlockPos t = two(ModBlocks.DICE_TABLE.get(), x, 12, 2, false);
            gambler(t, x, 12, 2);
        }
        one(ModBlocks.COIN_DUEL.get(), 54, 12, 2);
        for (int i = 0; i < 5; i++) {
            BlockPos m = two(ModBlocks.SLOT_MACHINE.get(), 42 + i * 3, 22, 2, true);
            one(ModBlocks.GOLD_STOOL.get(), 42 + i * 3, 21, 0);
            if (i % 2 == 0) gambler(m, 42 + i * 3, 22, 2);
        }
        // 지하 가운데: 바 · 칵테일 테이블
        for (int x = 20; x <= 30; x++) one(ModBlocks.BAR_COUNTER.get(), x, 32, 2);
        for (int[] t : new int[][]{{24, 26}, {30, 26}, {36, 30}}) deco(ModBlocks.COCKTAIL_TABLE.get(), t[0], 0, t[1], 0);
        for (int x = 8; x < SIZE; x += 14) for (int z = 8; z < 45; z += 12) set(x, 7, z, face(ModBlocks.CHANDELIER.get().defaultBlockState(), dir(0)));
        // 빛
        BlockState light = Blocks.LIGHT.defaultBlockState();
        for (int x = 2; x < SIZE - 1; x += 4) for (int z = 2; z < 45; z += 4) {
            BlockPos p = at(x, 3, z);
            if (level.getBlockState(p).isAir()) level.setBlock(p, light, FLAGS);
        }
        secretRoom();
        stairsDown();
        yb = 0;
    }

    /** VVIP 룸 책장 (x 2~3, z 64~66) 뒤 계단 → 지하 비밀 방 (x 1~13, z 46~55): 더블 오어 낫싱 테이블 */
    private void secretRoom() {
        yb = DOWN;
        for (int x = 0; x <= 14; x++) for (int z = 45; z <= 56; z++) {
            boolean wall = x == 0 || x == 14 || z == 45 || z == 56;
            for (int y = -1; y <= 8; y++) {
                if (y == -1) set(x, y, z, (x + z) % 2 == 0 ? mc("black_concrete") : Blocks.GOLD_BLOCK);
                else set(x, y, z, wall ? (y == 0 || y == 8 ? Blocks.GOLD_BLOCK : mc("black_concrete")) : Blocks.AIR);
            }
        }
        for (int x = 3; x <= 11; x++) for (int z = 47; z <= 54; z++) set(x, 0, z, mc("red_carpet"));
        for (int x : new int[]{5, 9}) {
            one(ModBlocks.DOUBLE_TABLE.get(), x, 50, 2);
            one(ModBlocks.GOLD_STOOL.get(), x, 49, 0);
        }
        one(ModBlocks.DOUBLE_TABLE.get(), 7, 53, 2);
        one(ModBlocks.GOLD_STOOL.get(), 7, 52, 0);
        deco(ModBlocks.BLACK_DIAMOND_TROPHY.get(), 12, 0, 46, 0);
        deco(ModBlocks.CHAMPAGNE_TOWER.get(), 1, 0, 46, 0);
        set(7, 7, 50, face(ModBlocks.CHANDELIER.get().defaultBlockState(), dir(0)));
        for (int x = 4; x <= 10; x += 3) set(x, 4, 45, face(ModBlocks.NEON_SIGN.get().defaultBlockState(), dir(0)));
        BlockState light = Blocks.LIGHT.defaultBlockState();
        for (int x = 2; x <= 12; x += 4) for (int z = 47; z <= 55; z += 4) level.setBlock(at(x, 3, z), light, FLAGS);
        // 비밀 계단: 1층 VVIP 룸 바닥(z 66)에서 -z 쪽으로 11칸 내려와 비밀 방 뒷벽(z 56) 구멍으로
        yb = 0;
        BlockState st = face(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState(), dir(2));
        for (int k = 0; k <= 10; k++) {
            int z = 66 - k, y = -1 - k;
            for (int x = 2; x <= 3; x++) {
                for (int h = 1; h <= 3; h++) if (y + h <= -1) set(x, y + h, z, Blocks.AIR);
                set(x, y, z, st);
            }
        }
        // 입구: VVIP 룸 안 책장 (VVIP 카드를 가진 사람만 지나간다)
        for (int x = 2; x <= 3; x++) for (int z = 64; z <= 66; z++) for (int y = 0; y <= 2; y++) set(x, y, z, ModBlocks.SECRET_SHELF.get());
    }

    /** 1층 슬롯 홀 · 바카라 테이블 앞 손님 */
    private void floorGamblers() {
        for (int row = 0; row < 3; row++) {
            int z = 29 + row * 6;
            for (int i = 0; i < 7; i++) if ((i + row) % 3 == 1) gambler(at(3 + i * 3, 0, z), 3 + i * 3, z, 2);
        }
    }

    private void room(int x0, int z0, int x1, int z1, Block curtain, int doorX, Block wall, Block floor) {
        for (int x = x0; x <= x1; x++) for (int y = 0; y <= 4; y++) set(x, y, z0, y == 4 ? Blocks.GOLD_BLOCK : wall);
        for (int z = z0; z <= z1; z++) for (int y = 0; y <= 4; y++) {
            if (x0 > 1) set(x0, y, z, y == 4 ? Blocks.GOLD_BLOCK : wall);
            set(x1, y, z, y == 4 ? Blocks.GOLD_BLOCK : wall);
        }
        set(doorX, 0, z0, curtain);
        set(doorX, 1, z0, curtain);
        set(doorX + 1, 0, z0, curtain);
        set(doorX + 1, 1, z0, curtain);
        // 카펫은 1/16칸 높이라 바닥 칸(y -1)에 깔면 한 칸 꺼져 보인다 → 같은 색 콘크리트를 깔고 카펫은 그 위(y 0)에
        String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(floor).getPath();
        boolean carpet = id.endsWith("_carpet");
        Block base = carpet ? mc(id.replace("_carpet", "_concrete")) : floor;
        for (int x = x0 + (x0 > 1 ? 1 : 0); x < x1; x++) for (int z = z0 + 1; z <= z1; z++) {
            set(x, -1, z, base);
            if (carpet) set(x, 0, z, floor);
        }
    }

    private void alley(int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) for (int y = 0; y <= 4; y++) set(x, y, z0, Blocks.DEEPSLATE_BRICKS);
        for (int z = z0; z <= z1; z++) for (int y = 0; y <= 4; y++) set(x0, y, z, Blocks.DEEPSLATE_BRICKS);
        set(x0 + 4, 0, z0, Blocks.AIR);
        set(x0 + 4, 1, z0, Blocks.AIR);
        set(x0 + 5, 0, z0, Blocks.IRON_BARS);
        set(x0 + 5, 1, z0, Blocks.IRON_BARS);
        for (int x = x0 + 1; x <= x1; x++) for (int z = z0 + 1; z <= z1; z++) set(x, -1, z, Blocks.DEEPSLATE_BRICKS);
    }
}
