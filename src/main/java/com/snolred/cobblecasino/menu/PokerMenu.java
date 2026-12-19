package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.game.PokerEval;
import com.snolred.cobblecasino.game.PokerTable;
import com.snolred.cobblecasino.registry.ModMenus;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** 텍사스 홀덤 화면 (딜러 없는 카드 테이블). 앉기 → 2명 이상이면 자동으로 판이 시작된다. 구경만 해도 된다 */
public class PokerMenu extends CasinoMenu {
    public static final int A_SIT = 1, A_STAND = 2, A_FOLD = 3, A_CALL = 4, A_RAISE = 5, A_ALLIN = 6, A_DEALER = 7;

    public PokerMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private PokerMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.POKER.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new PokerMenu(id, inv, pos), Component.translatable("container.cobblecasino.poker")),
                buf -> {});
        if (sp.containerMenu instanceof PokerMenu m) {
            m.ok("앉기를 누르면 자리에 앉아요. 2명 이상이면 판이 시작돼요");
            m.sync();
        }
    }

    public static boolean busy(ServerLevel level, BlockPos pos) {
        return PokerTable.busy(level, pos);
    }

    @Override
    public boolean live() {
        return true;
    }

    private PokerTable table() {
        return PokerTable.get((ServerLevel) player.level(), pos);
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        if (pos == null) return;
        PokerTable t = table();
        String r = switch (action) {
            case A_SIT -> t.sit(sp);
            case A_STAND -> {
                t.stand(sp.getUUID());
                yield "자리에서 일어났어요";
            }
            case A_FOLD -> t.act(sp, PokerTable.FOLD, 0);
            case A_CALL -> t.act(sp, PokerTable.CHECK_CALL, 0);
            case A_RAISE -> t.act(sp, PokerTable.RAISE, amount);
            case A_ALLIN -> t.act(sp, PokerTable.ALLIN, 0);
            case A_DEALER -> {
                if (t.seatOf(sp.getUUID()) >= 0 || PokerTable.busy((ServerLevel) sp.level(), pos)) yield "!판이 비어 있을 때 불러 주세요";
                String res = CardTables.callDealer(sp, pos);
                if (!res.startsWith("!")) sp.closeContainer();
                yield res;
            }
            default -> "!";
        };
        if (r.equals("!")) return;
        if (r.startsWith("!")) fail(r.substring(1));
        else ok(r);
        for (ServerPlayer o : sp.level().getServer().getPlayerList().getPlayers()) {
            if (o != sp && o.containerMenu instanceof PokerMenu m && pos.equals(m.pos)) m.sync();
        }
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        if (p instanceof ServerPlayer sp && pos != null) table().stand(sp.getUUID());
    }

    @Override
    protected void write(CompoundTag t) {
        if (pos == null) return;
        PokerTable tb = table();
        int me = tb.seatOf(player.getUUID());
        boolean reveal = tb.phase == PokerTable.SHOWDOWN;
        ListTag seats = new ListTag();
        for (int i = 0; i < PokerTable.SEATS; i++) {
            PokerTable.Seat s = tb.seats[i];
            CompoundTag st = new CompoundTag();
            if (s != null) {
                st.putString("name", s.name);
                st.putLong("chips", tb.chipsOf(s));
                st.putLong("street", s.street);
                st.putLong("in", s.contributed);
                st.putBoolean("folded", s.folded);
                st.putBoolean("allin", s.allIn);
                st.putBoolean("inhand", s.inHand);
                st.putBoolean("turn", i == tb.turn);
                st.putBoolean("button", i == tb.button);
                st.putLong("won", s.won);
                if (i == me || (reveal && s.show)) st.putIntArray("hole", s.hole.stream().mapToInt(Integer::intValue).toArray());
                else if (s.inHand && !s.hole.isEmpty()) st.putIntArray("hole", new int[]{-1, -1});
                if (reveal && s.show) st.putString("hand", PokerEval.category(s.score));
            }
            seats.add(st);
        }
        t.put("seats", seats);
        t.putIntArray("board", tb.board.stream().mapToInt(Integer::intValue).toArray());
        t.putInt("phase", tb.phase);
        t.putInt("me", me);
        t.putLong("pot", tb.pot());
        t.putLong("bet", tb.currentBet);
        t.putLong("bb", tb.bigBlind());
        t.putLong("min_raise", tb.minRaiseTo());
        t.putInt("secs", tb.secondsLeft());
        t.putString("result", tb.lastResult);
        t.putInt("hand_id", tb.handId);
        if (me >= 0) {
            PokerTable.Seat s = tb.seats[me];
            t.putLong("to_call", tb.toCall(s));
            t.putLong("my_street", s.street);
            if (s.hole.size() == 2) {
                List<Integer> all = new ArrayList<>(s.hole);
                all.addAll(tb.board);
                if (all.size() >= 5) t.putString("my_hand", PokerEval.category(PokerEval.best(all)));
            }
        }
        t.putLong("clean", Chips.cleanOn(player));
        t.putLong("dirty", Chips.dirtyOn(player));
    }
}
