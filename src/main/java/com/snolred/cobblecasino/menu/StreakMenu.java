package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.game.Progress;
import com.snolred.cobblecasino.game.Wager;
import com.snolred.cobblecasino.registry.ModMenus;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * 0.11.0 연승 게임 두 가지 (한 판 걸고 계속 이어 가다가 원할 때 챙긴다).
 * KIND 0 하이로우 (2층, 딜러 피에레트): 다음 카드가 높을지 낮을지. 같은 숫자면 판돈 그대로.
 * KIND 1 더블 오어 낫싱 (비밀 방): 동전 한 번에 판돈 두 배 아니면 전부 잃음. 큰 판만.
 * 화면을 닫으면 그때까지 판돈을 자동으로 챙긴다.
 */
public class StreakMenu extends CasinoMenu {
    public static final int HILO = 0, DOUBLE = 1;
    public static final int A_UNIT = 1, A_START = 2, A_HIGH = 3, A_LOW = 4, A_FLIP = 5, A_CASH = 6;
    public static final long[][] UNITS = {{100, 500, 1_000, 5_000}, {10_000, 50_000, 100_000, 500_000}};
    public static final double RTP = 0.97, DOUBLE_WIN = 0.485;
    public static final int HILO_MAX_STEPS = 12, DOUBLE_MAX_STEPS = 10;
    public static final String[] NAME = {"하이로우", "더블 오어 낫싱"};

    private final int kind;
    private int unit;
    private boolean playing;
    private long bet, pot;
    private int card, steps, result; // result 0 없음 · 1 챙김 · 2 잃음
    private Wager.@Nullable Stake stake;
    private final List<Integer> history = new ArrayList<>();

    public StreakMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, null, buf.readVarInt());
    }

    private StreakMenu(int id, Inventory inv, @Nullable BlockPos pos, int kind) {
        super(ModMenus.STREAK.get(), id, inv, pos);
        this.kind = kind;
    }

    public static void open(ServerPlayer sp, BlockPos pos, int kind) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new StreakMenu(id, inv, pos, kind), Component.literal(NAME[kind])), buf -> buf.writeVarInt(kind));
        if (sp.containerMenu instanceof StreakMenu m) {
            m.ok(kind == HILO ? "피에레트: 다음 카드는 높을까요, 낮을까요? 맞힐수록 판돈이 커져요" : "비밀 방에 온 걸 환영해요. 한 번에 두 배, 아니면 전부예요");
            m.sync();
        }
    }

    public int kind() {
        return kind;
    }

    @Override
    public boolean live() {
        return true;
    }

    /** 하이로우: 지금 카드에서 높게(true) · 낮게(false)를 맞혔을 때 판돈 배수 */
    public static double hiloMult(int card, boolean high) {
        int better = high ? 13 - card : card - 1;
        if (better <= 0) return 0;
        return RTP * 12.0 / better;
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        long[] units = UNITS[kind];
        if (action == A_UNIT) {
            if (!playing && amount >= 0 && amount < units.length) unit = (int) amount;
            return;
        }
        if (action == A_START) {
            if (playing) return;
            long b = units[unit];
            Wager.Stake s = Wager.take(sp, b);
            if (s == null) {
                fail(fmt(b) + "칩이 모자라요");
                buzz();
                return;
            }
            stake = s;
            bet = b;
            pot = b;
            steps = 0;
            result = 0;
            playing = true;
            history.clear();
            if (kind == HILO) {
                card = 1 + Wager.RNG.nextInt(13);
                history.add(card);
                sound(SoundEvents.BOOK_PAGE_TURN, 1.2F);
                ok("첫 카드는 " + face(card) + ". 높게? 낮게?");
            } else {
                sound(SoundEvents.CHAIN_PLACE, 0.8F);
                ok(fmt(b) + "칩을 걸었어요. 동전을 던져 보세요");
            }
            return;
        }
        if (!playing) return;
        if (action == A_CASH) {
            cash(sp, false);
            return;
        }
        if (kind == HILO && (action == A_HIGH || action == A_LOW)) {
            boolean high = action == A_HIGH;
            double m = hiloMult(card, high);
            if (m <= 0) {
                fail(high ? "K보다 높은 카드는 없어요" : "A보다 낮은 카드는 없어요");
                return;
            }
            int next = 1 + Wager.RNG.nextInt(13);
            history.add(next);
            int was = card;
            card = next;
            if (next == was) {
                sound(SoundEvents.NOTE_BLOCK_BASS.value(), 1.0F);
                ok("같은 " + face(next) + "! 판돈은 그대로예요");
                return;
            }
            if ((next > was) == high) {
                steps++;
                pot = (long) Math.floor(pot * m);
                sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8F + Math.min(steps, 10) * 0.08F);
                if (steps >= 5) Progress.unlock(sp, "hilo_5");
                if (steps >= HILO_MAX_STEPS) {
                    ok(face(next) + "! " + HILO_MAX_STEPS + "연속 성공, 자동으로 챙겼어요");
                    cash(sp, true);
                    return;
                }
                ok(face(next) + "! 판돈 " + fmt(pot) + "칩 (" + steps + "연속)");
            } else {
                lose(sp, face(next) + "… 아쉬워요. " + fmt(pot) + "칩을 잃었어요");
            }
            return;
        }
        if (kind == DOUBLE && action == A_FLIP) {
            boolean win = Wager.RNG.nextDouble() < DOUBLE_WIN;
            history.add(win ? 1 : 0);
            if (win) {
                steps++;
                pot *= 2;
                sound(SoundEvents.PLAYER_LEVELUP, 0.9F + steps * 0.05F);
                if (steps >= 5) Progress.unlock(sp, "double_5");
                if (steps >= DOUBLE_MAX_STEPS) {
                    ok("앞면! " + DOUBLE_MAX_STEPS + "연속 두 배, 자동으로 챙겼어요");
                    cash(sp, true);
                    return;
                }
                ok("앞면! 판돈 " + fmt(pot) + "칩 (" + steps + "번 두 배)");
            } else {
                lose(sp, "뒷면… " + fmt(pot) + "칩이 사라졌어요");
            }
        }
    }

    private void cash(ServerPlayer sp, boolean auto) {
        if (!playing || stake == null) return;
        playing = false;
        result = 1;
        Wager.pay(sp, stake, pot);
        Wager.settle(sp, NAME[kind], bet, pot, steps + "연속 · " + fmt(pot) + "칩 챙김");
        if (kind == DOUBLE && pot >= 1_000_000) Progress.unlock(sp, "double_million");
        stake = null;
        sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F);
        if (!auto) ok(fmt(pot) + "칩을 챙겼어요 (이익 " + fmt(Math.max(0, pot - bet)) + "칩은 더러운 칩)");
    }

    private void lose(ServerPlayer sp, String msg) {
        playing = false;
        result = 2;
        Wager.settle(sp, NAME[kind], bet, 0, steps + "연속에서 실패");
        stake = null;
        sound(SoundEvents.ANVIL_LAND, 0.6F);
        fail(msg);
    }

    static String face(int c) {
        return switch (c) {
            case 1 -> "A";
            case 11 -> "J";
            case 12 -> "Q";
            case 13 -> "K";
            default -> String.valueOf(c);
        };
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        if (p instanceof ServerPlayer sp && playing) cash(sp, true);
    }

    @Override
    protected void write(CompoundTag t) {
        t.putInt("kind", kind);
        t.putInt("unit", unit);
        t.putBoolean("playing", playing);
        t.putLong("bet", playing ? bet : UNITS[kind][unit]);
        t.putLong("pot", pot);
        t.putInt("card", card);
        t.putInt("steps", steps);
        t.putInt("result", result);
        t.putLong("chips", player == null ? 0 : Wager.available(player));
        if (kind == HILO && playing) {
            t.putDouble("hi", hiloMult(card, true));
            t.putDouble("lo", hiloMult(card, false));
        }
        int[] h = new int[Math.min(history.size(), 14)];
        for (int i = 0; i < h.length; i++) h[i] = history.get(history.size() - h.length + i);
        t.put("history", new IntArrayTag(h));
    }
}
