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
        b.dealers();
        return "카지노를 세웠어요 (" + o.getX() + ", " + o.getY() + ", " + o.getZ() + " 부터 70×70, 딜러 로제 " + b.roses + "명)";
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
    }

    /** 색 블록 (26.x 이름표가 바뀌어도 되게 아이디로 찾는다) */
    private static Block mc(String id) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft", id));
    }

    /** 벨벳 로프 한 줄: 양 끝과 두 칸마다 기둥, 그 사이는 로프만. 다 놓은 뒤 이웃끼리 잇는다. */
    private void ropeLine(int x0, int z0, int x1, int z1) {
        int n = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
        int dx = Integer.signum(x1 - x0), dz = Integer.signum(z1 - z0);
        for (int i = 0; i <= n; i++) {
            boolean post = i == 0 || i == n || i % 2 == 0;
            set(x0 + dx * i, 0, z0 + dz * i, ModBlocks.VELVET_ROPE.get().defaultBlockState()
                    .setValue(com.snolred.cobblecasino.block.VelvetRopeBlock.POST, post));
        }
        for (int i = 0; i <= n; i++)
            com.snolred.cobblecasino.block.VelvetRopeBlock.reconnect(level, at(x0 + dx * i, 0, z0 + dz * i), FLAGS);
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
        tableHall();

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
