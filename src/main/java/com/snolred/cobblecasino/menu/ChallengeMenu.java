package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.game.Challenge;
import com.snolred.cobblecasino.game.Progress;
import com.snolred.cobblecasino.registry.ModMenus;
import com.snolred.cobblecasino.world.ProgressData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/**
 * 0.13.0 챌린지 기록지: 엔드리스 챌린지 모드의 지금 도전 · 단계 기록 · 지난 도전과 랭킹.
 * 기록지 아이템 우클릭 또는 /challenge 로 연다. 시작 · 포기도 여기서 한다 (포기는 두 번 눌러야).
 */
public class ChallengeMenu extends CasinoMenu {
    public static final int A_TAB = 1, A_START = 2, A_GIVEUP = 3, A_PAGE = 4;
    public static final int PER_PAGE = 8;

    private int tab, page;
    private long giveUpArmedAt = -1;

    public ChallengeMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private ChallengeMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.CHALLENGE.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new ChallengeMenu(id, inv, (BlockPos) null), Component.literal("챌린지 기록지")), buf -> {});
        if (sp.containerMenu instanceof ChallengeMenu m) {
            ProgressData.Ch c = Challenge.of(sp);
            m.ok(c.active ? c.stage + "단계 도전 중이에요" : "기한 안에 목표 칩을 모으면 통과, 못 모으면 실패예요");
            m.sync();
        }
    }

    @Override
    public boolean live() {
        return true;
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        switch (action) {
            case A_TAB -> {
                tab = (int) Math.max(0, Math.min(2, amount));
                page = 0;
            }
            case A_PAGE -> page = (int) Math.max(0, Math.min(99, amount));
            case A_START -> {
                String r = Challenge.start(sp);
                if (r.startsWith("!")) fail(r.substring(1));
                else ok(r);
                tab = 0;
            }
            case A_GIVEUP -> {
                long t = sp.level().getGameTime();
                if (giveUpArmedAt < 0 || t - giveUpArmedAt > 100) {
                    giveUpArmedAt = t;
                    message = "정말 그만둘까요? 5초 안에 한 번 더 누르면 포기해요";
                    messageColor = 1;
                    sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.8F);
                    return;
                }
                giveUpArmedAt = -1;
                String r = Challenge.giveUp(sp);
                if (r.startsWith("!")) fail(r.substring(1));
                else ok(r);
            }
            default -> {
            }
        }
    }

    @Override
    protected void write(CompoundTag t) {
        t.putInt("tab", tab);
        t.putInt("page", page);
        t.putBoolean("armed", giveUpArmedAt >= 0 && player != null && player.level().getGameTime() - giveUpArmedAt <= 100);
        if (player == null) return;
        var server = player.level().getServer();
        ProgressData.Ch c = Challenge.of(player);
        long now = Challenge.now(server), w = Challenge.wealth(player);
        t.putBoolean("active", c.active);
        t.putInt("stage", c.stage);
        t.putLong("goal", c.active ? c.goal : Challenge.goal(1));
        t.putLong("got", c.active ? w - c.base : 0);
        t.putLong("wealth", w);
        t.putLong("base", c.base);
        t.putLong("left", c.active ? Math.max(0, c.deadline - now) : Challenge.DEADLINE);
        t.putLong("span", Challenge.DEADLINE);
        t.putLong("run_ms", c.runStartMs);
        t.putLong("run_ticks", c.active ? now - c.runStart : 0);
        t.putLong("run_profit", c.active ? w - c.runWealth : 0);
        t.putInt("best", c.best);
        t.putLong("best_profit", c.bestProfit);
        t.putLong("runs", c.runs);
        long[] log = new long[c.log.size() * 5];
        for (int i = 0; i < c.log.size(); i++) System.arraycopy(c.log.get(i), 0, log, i * 5, 5);
        t.putLongArray("log", log);
        long[] hist = new long[c.hist.size() * 5];
        for (int i = 0; i < c.hist.size(); i++) System.arraycopy(c.hist.get(i), 0, hist, i * 5, 5);
        t.putLongArray("hist", hist);
        // 앞으로 몇 단계 목표 미리 보기
        long[] next = new long[5];
        int from = c.active ? c.stage : 1;
        for (int i = 0; i < 5; i++) next[i] = Challenge.goal(from + i);
        t.putLongArray("next", next);
        t.putInt("next_from", from);
        ListTag rows = new ListTag();
        for (Progress.Row r : Progress.ranking(server, 4, player.getUUID(), 5)) {
            CompoundTag x = new CompoundTag();
            x.putString("n", r.name());
            x.putLong("v", r.value());
            x.putBoolean("me", r.me());
            rows.add(x);
        }
        t.put("board", rows);
        t.putInt("my_rank", Progress.rankOf(server, 4, player.getUUID()));
    }
}
