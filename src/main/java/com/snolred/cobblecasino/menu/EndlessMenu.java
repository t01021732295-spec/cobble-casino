package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.block.Spinning;
import com.snolred.cobblecasino.game.Progress;
import com.snolred.cobblecasino.game.Wager;
import com.snolred.cobblecasino.registry.ModMenus;
import com.snolred.cobblecasino.world.ProgressData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * 0.12.0 무한의 탑 (0.13.0에서 이름 바꿈, 처음 이름은 엔드리스 챌린지): 한 판 걸고 끝없는 탑을 오른다.
 * 플레이 방식 모드 '엔드리스 챌린지'는 game.Challenge.
 * 층마다 문 · 카드 · 컵 · 상자 중 하나를 고른다. 몇 개는 안전(다음 층), 나머지는 함정(판돈 전부 잃음).
 * 높이 오를수록 안전한 것이 줄고(어려워지고) 그만큼 배당이 커진다. 10층마다 보스 금고(안전 1개).
 * 한 층을 깰 때마다 판돈 × (0.97 × 선택지 수 ÷ 안전 수). 언제든 챙기면 끝 (닫아도 챙김).
 * 판돈은 1억 칩에서 더 안 오르지만 층은 끝없이 올라가고, 깬 층은 무한의 탑 랭킹(카지노 수첩)에 남는다.
 */
public class EndlessMenu extends CasinoMenu {
    public static final int A_UNIT = 1, A_START = 2, A_PICK = 3, A_CASH = 4;
    public static final long[] UNITS = {100, 1_000, 5_000, 10_000};
    public static final double RTP = 0.97;
    public static final long POT_CAP = 100_000_000L;
    public static final String GAME = "무한의 탑";
    /** 테마: 0 문 · 1 카드 · 2 컵 · 3 상자 · 4 보스 금고 */
    public static final String[] THEME = {"문", "카드", "컵", "상자", "보스 금고"};
    public static final int BOSS = 4;

    private int unit;
    private boolean playing;
    private long bet, pot;
    /** 지금 도전할 층 (1부터) */
    private int floor = 1;
    private int result; // 0 없음 · 1 챙김 · 2 함정
    private Wager.@Nullable Stake stake;
    /** 마지막으로 고른 층의 공개 (화면 연출용) */
    private int seq, lastK, lastMask, lastPick = -1, lastTheme, lastFloor;
    private boolean lastOk;

    public EndlessMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private EndlessMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.ENDLESS.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new EndlessMenu(id, inv, pos), Component.literal(GAME)), buf -> {});
        if (sp.containerMenu instanceof EndlessMenu m) {
            int best = Progress.me(sp).endlessBest;
            m.ok(best > 0 ? "끝없는 탑에 다시 오셨네요. 최고 기록은 " + best + "층이에요" : "끝없는 탑에 오신 걸 환영해요. 층마다 안전한 것 하나를 골라 올라가세요");
            m.sync();
        }
    }

    // ───────── 층 규칙 ─────────
    /** {선택지 수, 안전한 수} — 오를수록 어려워진다 */
    public static int[] spec(int floor) {
        if (floor % 10 == 0) return floor == 10 ? new int[]{3, 1} : floor == 20 ? new int[]{4, 1} : new int[]{5, 1};
        if (floor <= 4) return new int[]{4, 3};
        if (floor <= 9) return new int[]{3, 2};
        if (floor <= 19) return new int[]{2, 1};
        if (floor <= 29) return new int[]{5, 2};
        return new int[]{3, 1};
    }

    public static boolean boss(int floor) {
        return floor % 10 == 0;
    }

    public static int theme(int floor) {
        return boss(floor) ? BOSS : (floor - 1) % 4;
    }

    /** 이 층을 깨면 판돈에 곱하는 값 */
    public static double mult(int floor) {
        int[] s = spec(floor);
        return RTP * s[0] / s[1];
    }

    @Override
    public boolean live() {
        return false;
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        if (action == A_UNIT) {
            if (!playing && amount >= 0 && amount < UNITS.length) unit = (int) amount;
            return;
        }
        if (action == A_START) {
            if (playing) return;
            long b = UNITS[unit];
            long max = Wager.maxBet(bank(), sp);
            if (b > max) {
                fail("지금 등급은 한 판에 " + fmt(max) + "칩까지 걸 수 있어요");
                buzz();
                return;
            }
            Wager.Stake s = Wager.take(sp, b);
            if (s == null) {
                fail(fmt(b) + "칩이 모자라요");
                buzz();
                return;
            }
            stake = s;
            bet = b;
            pot = b;
            floor = 1;
            result = 0;
            playing = true;
            lastPick = -1;
            lastK = 0;
            ProgressData.P me = Progress.me(sp);
            me.endlessRuns++;
            ProgressData.get(sp.level().getServer()).setDirty();
            sound(SoundEvents.IRON_DOOR_OPEN, 1.1F);
            ok("1층이에요. " + prompt(1));
            return;
        }
        if (!playing) return;
        if (action == A_CASH) {
            cash(sp, false);
            return;
        }
        if (action == A_PICK) {
            int[] sp2 = spec(floor);
            int k = sp2[0], safe = sp2[1];
            if (amount < 0 || amount >= k) return;
            int pick = (int) amount;
            // 안전한 자리 safe 개를 섞어서 고른다
            int mask = 0;
            while (Integer.bitCount(mask) < safe) mask |= 1 << Wager.RNG.nextInt(k);
            boolean win = (mask & (1 << pick)) != 0;
            seq++;
            lastK = k;
            lastMask = mask;
            lastPick = pick;
            lastTheme = theme(floor);
            lastFloor = floor;
            lastOk = win;
            if (pos != null && sp.level() instanceof ServerLevel level) Spinning.spin(level, pos, 40);
            if (!win) {
                lose(sp);
                return;
            }
            int cleared = floor;
            pot = Math.min(POT_CAP, (long) Math.floor(pot * mult(cleared)));
            floor++;
            record(sp, cleared, 0);
            if (boss(cleared)) {
                sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F);
                sound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.0F);
                if (cleared >= 20) {
                    sp.level().getServer().getPlayerList().broadcastSystemMessage(Component.literal("🗼 " + sp.getName().getString() + " 님이 무한의 탑 "
                            + cleared + "층 보스 금고를 깼어요! (판돈 " + fmt(pot) + "칩)").withStyle(ChatFormatting.LIGHT_PURPLE), false);
                }
            } else {
                sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8F + Math.min(cleared, 15) * 0.05F);
            }
            if (cleared >= 5) Progress.unlock(sp, "endless_5");
            if (cleared >= 10) Progress.unlock(sp, "endless_10");
            if (cleared >= 20) Progress.unlock(sp, "endless_20");
            if (cleared >= 30) Progress.unlock(sp, "endless_30");
            String head = boss(cleared) ? "🔥 " + cleared + "층 보스 금고 돌파!" : cleared + "층 통과!";
            ok(head + " 판돈 " + fmt(pot) + "칩 · " + floor + "층: " + prompt(floor) + (pot >= POT_CAP ? " (판돈 상한, 이제 기록만 올라가요)" : ""));
        }
    }

    /** 한 층 안내: "문 3개 중 2개가 안전해요 (×1.46)" */
    static String prompt(int floor) {
        int[] s = spec(floor);
        String what = THEME[theme(floor)];
        String safe = s[1] == 1 ? "하나만" : s[1] + "개가";
        return (boss(floor) ? "보스 금고! " : "") + what + " " + s[0] + "개 중 " + safe + " 안전해요 (×" + String.format("%.2f", mult(floor)) + ")";
    }

    /** 최고 기록 갱신 (층 · 챙긴 칩) */
    private void record(ServerPlayer sp, int cleared, long cashed) {
        ProgressData d = ProgressData.get(sp.level().getServer());
        ProgressData.P me = d.of(sp.getUUID(), sp.getName().getString());
        boolean changed = false;
        if (cleared > me.endlessBest) {
            me.endlessBest = cleared;
            changed = true;
        }
        if (cashed > me.endlessCash) {
            me.endlessCash = cashed;
            changed = true;
        }
        if (changed) d.setDirty();
    }

    private int cleared() {
        return Math.max(0, floor - 1);
    }

    private void cash(ServerPlayer sp, boolean auto) {
        if (!playing || stake == null) return;
        playing = false;
        result = 1;
        int c = cleared();
        Wager.pay(sp, stake, pot);
        Wager.settle(sp, GAME, bet, pot, c + "층에서 " + fmt(pot) + "칩 챙김");
        stake = null;
        record(sp, c, c > 0 ? pot : 0);
        if (c >= 5) Progress.unlock(sp, "endless_home");
        sound(SoundEvents.PLAYER_LEVELUP, 1.0F);
        if (!auto) ok(c + "층에서 " + fmt(pot) + "칩을 챙겼어요 (이익 " + fmt(Math.max(0, pot - bet)) + "칩은 더러운 칩)");
    }

    private void lose(ServerPlayer sp) {
        playing = false;
        result = 2;
        int c = cleared();
        Wager.settle(sp, GAME, bet, 0, (c + 1) + "층 함정");
        stake = null;
        sound(SoundEvents.ANVIL_LAND, 0.6F);
        sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.5F);
        // fail() 은 화면 아래 알림줄에도 바로 띄워 연출보다 결과가 먼저 보이므로, 화면 안 안내만 붉게 바꾼다
        message = (c + 1) + "층 " + THEME[lastTheme] + "… 함정이었어요. " + fmt(pot) + "칩을 잃었어요 (기록 " + c + "층)";
        messageColor = 1;
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        if (p instanceof ServerPlayer sp && playing) cash(sp, true);
    }

    @Override
    protected void write(CompoundTag t) {
        t.putInt("unit", unit);
        t.putBoolean("playing", playing);
        t.putLong("bet", playing ? bet : UNITS[unit]);
        t.putLong("pot", pot);
        t.putInt("floor", floor);
        t.putInt("cleared", cleared());
        int[] s = spec(floor);
        t.putInt("k", s[0]);
        t.putInt("safe", s[1]);
        t.putInt("theme", theme(floor));
        t.putDouble("mult", mult(floor));
        t.putLong("next", Math.min(POT_CAP, (long) Math.floor(pot * mult(floor))));
        t.putInt("result", result);
        t.putInt("seq", seq);
        t.putInt("last_k", lastK);
        t.putInt("last_mask", lastMask);
        t.putInt("last_pick", lastPick);
        t.putInt("last_theme", lastTheme);
        t.putInt("last_floor", lastFloor);
        t.putBoolean("last_ok", lastOk);
        if (player == null) return;
        t.putLong("chips", Wager.available(player));
        t.putLong("max", Wager.maxBet(bank(), player));
        ProgressData.P me = Progress.me(player);
        t.putInt("best", me.endlessBest);
        t.putLong("best_cash", me.endlessCash);
        var server = player.level().getServer();
        ListTag rows = new ListTag();
        for (Progress.Row r : Progress.ranking(server, 3, player.getUUID(), 5)) {
            CompoundTag c = new CompoundTag();
            c.putString("n", r.name());
            c.putLong("v", r.value());
            c.putBoolean("me", r.me());
            rows.add(c);
        }
        t.put("board", rows);
        t.putInt("my_rank", Progress.rankOf(server, 3, player.getUUID()));
    }
}
