package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.Tiers;
import com.snolred.cobblecasino.game.Progress;
import com.snolred.cobblecasino.registry.ModMenus;
import com.snolred.cobblecasino.world.ProgressData;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/**
 * 카지노 수첩 (명예의 전당 블록 · /cc): 랭킹(이번 주 순이익 · 최고 한 판 · 누적 베팅) · 업적 · 등급 보상.
 */
public class PassportMenu extends CasinoMenu {
    public static final int A_TAB = 1, A_RANK = 2, A_CLAIM = 3, A_PAGE = 4;
    private int tab, rank, page;

    public PassportMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, null, buf.readVarInt());
    }

    private PassportMenu(int id, Inventory inv, @Nullable BlockPos pos, int tab) {
        super(ModMenus.PASSPORT.get(), id, inv, pos);
        this.tab = tab;
    }

    public static void open(ServerPlayer sp, @Nullable BlockPos pos, int tab) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new PassportMenu(id, inv, pos, tab), Component.translatable("container.cobblecasino.passport")),
                buf -> buf.writeVarInt(tab));
        if (sp.containerMenu instanceof PassportMenu m) {
            m.ok("");
            m.sync();
        }
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        switch (action) {
            case A_TAB -> {
                tab = (int) Math.max(0, Math.min(2, amount));
                page = 0;
                ok("");
            }
            case A_RANK -> {
                rank = (int) Math.max(0, Math.min(2, amount));
                ok("");
            }
            case A_PAGE -> page = (int) Math.max(0, Math.min((com.snolred.cobblecasino.game.Progress.ACH.size() - 1) / 8, amount));
            case A_CLAIM -> {
                String r = Progress.claimTier(sp);
                if (r.startsWith("!")) fail(r.substring(1));
                else ok("🎁 " + r);
            }
            default -> {
            }
        }
    }

    @Override
    protected void write(CompoundTag t) {
        var server = player.level().getServer();
        t.putInt("tab", tab);
        t.putInt("rank", rank);
        t.putInt("page", page);
        ProgressData.P me = Progress.me(player);
        ListTag rows = new ListTag();
        for (Progress.Row r : Progress.ranking(server, rank, player.getUUID(), 10)) {
            CompoundTag c = new CompoundTag();
            c.putString("n", r.name());
            c.putLong("v", r.value());
            c.putBoolean("me", r.me());
            rows.add(c);
        }
        t.put("rows", rows);
        t.putInt("my_rank", Progress.rankOf(server, rank, player.getUUID()));
        ListTag ach = new ListTag();
        List<Progress.Ach> all = Progress.ACH;
        for (Progress.Ach a : all) {
            CompoundTag c = new CompoundTag();
            c.putString("n", a.name());
            c.putString("d", a.desc());
            c.putLong("r", a.reward());
            c.putBoolean("ok", me.ach.contains(a.id()));
            ach.add(c);
        }
        t.put("ach", ach);
        t.putInt("ach_done", me.ach.size());
        t.putInt("tier", bank().tierOf(player.getUUID()));
        t.putInt("claimed", me.tierClaimed);
        t.putLong("total_bet", bank().totalBet(player.getUUID()));
        t.putLong("best", me.bestWin);
        t.putString("best_game", me.bestGame);
        t.putLong("rounds", me.rounds);
        t.putLong("wins", me.wins);
        t.putInt("games", me.games.size());
        long[] chips = Progress.TIER_CHIPS;
        ListTag rew = new ListTag();
        for (int i = 1; i < Tiers.NAME.length; i++) {
            CompoundTag c = new CompoundTag();
            c.putString("n", Tiers.NAME[i]);
            c.putLong("need", Tiers.NEED[i]);
            c.putLong("chips", chips[i]);
            c.putString("extra", Progress.TIER_EXTRA[i]);
            rew.add(c);
        }
        t.put("rewards", rew);
    }
}
