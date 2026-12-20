package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.game.House;
import com.snolred.cobblecasino.game.SicBo;
import com.snolred.cobblecasino.game.TableRound;
import com.snolred.cobblecasino.registry.ModMenus;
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
import org.jspecify.annotations.Nullable;

/**
 * 주사위 테이블 (2×1 블록): 대·소 주사위. 룰렛처럼 여럿이 같이 걸고(game.TableRound), 유리 덮개 속 주사위 3개를 흔든다.
 * 대 · 소 · 홀 · 짝 2배 (트리플이면 하우스 승), 아무 트리플 31배, 숫자 하나는 나온 주사위 수만큼.
 */
public class DiceMenu extends CasinoMenu {
    public static final int A_BET = 1, A_CLEAR = 2, A_SPIN = 3, A_REBET = 4;
    private int seenSpin = -1;

    public DiceMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private DiceMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.DICE.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        if (sp.isShiftKeyDown()) {
            HouseMenu.open(sp, pos, "주사위");
            return;
        }
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new DiceMenu(id, inv, pos), Component.translatable("container.cobblecasino.dice")),
                buf -> {});
        if (sp.containerMenu instanceof DiceMenu m) {
            m.ok("칸을 눌러 칩을 올리고 흔들기를 누르세요. 여럿이 같이 걸 수 있어요");
            m.sync();
        }
    }

    @Override
    public boolean live() {
        return true;
    }

    private TableRound round() {
        return TableRound.get((ServerLevel) player.level(), pos, SicBo.RULES);
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        if (pos == null) return;
        TableRound r = round();
        switch (action) {
            case A_BET -> {
                String err = r.bet(sp, text, amount);
                if (err == null && amount == com.snolred.cobblecasino.game.Wager.ALL_IN) {
                    sound(SoundEvents.ANVIL_PLACE, 0.7F);
                    ok("올인! " + SicBo.label(text) + "에 " + fmt(r.lastAllIn) + "칩 (합계 " + fmt(r.total(sp.getUUID())) + "칩)");
                } else if (err == null) {
                    sound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1.6F);
                    ok(SicBo.label(text) + "에 " + fmt(amount) + "칩 (합계 " + fmt(r.total(sp.getUUID())) + "칩)");
                } else if (!err.isEmpty()) fail(err);
            }
            case A_CLEAR -> {
                r.clear(sp.getUUID());
                ok("칩을 거뒀어요");
            }
            case A_REBET -> {
                String err = r.rebet(sp);
                if (err == null) ok("지난 판과 똑같이 걸었어요 (" + fmt(r.total(sp.getUUID())) + "칩)");
                else fail(err);
            }
            case A_SPIN -> {
                int before = r.spinId;
                String err = r.ready(sp);
                if (err != null) {
                    if (!err.isEmpty()) fail(err);
                    return;
                }
                if (r.spinId == before) ok("준비 완료. 다른 사람을 기다리는 중이에요");
            }
            default -> {
            }
        }
        // 같은 테이블의 다른 사람 화면도 바로 갱신
        for (ServerPlayer o : sp.level().getServer().getPlayerList().getPlayers()) {
            if (o != sp && o.containerMenu instanceof DiceMenu m && pos.equals(m.pos)) m.sync();
        }
    }

    @Override
    protected void write(CompoundTag t) {
        if (pos == null || !(player.level() instanceof ServerLevel)) return;
        TableRound r = round();
        BankData d = bank();
        var me = player.getUUID();
        CompoundTag b = new CompoundTag();
        var mine = r.bets.get(me);
        if (mine != null) mine.forEach(b::putLong);
        t.put("bets", b);
        // 남들이 건 칸 (내 것 제외)
        CompoundTag others = new CompoundTag();
        ListTag people = new ListTag();
        for (var e : r.bets.entrySet()) {
            CompoundTag pt = new CompoundTag();
            pt.putString("name", r.names.getOrDefault(e.getKey(), "?"));
            pt.putLong("total", r.total(e.getKey()));
            pt.putBoolean("ready", r.ready.contains(e.getKey()));
            pt.putBoolean("me", e.getKey().equals(me));
            people.add(pt);
            if (e.getKey().equals(me)) continue;
            e.getValue().forEach((k, v) -> others.putLong(k, others.getLongOr(k, 0L) + v));
        }
        t.put("others", others);
        t.put("people", people);
        t.putLong("total", r.total(me));
        t.putIntArray("dice", r.result == null ? new int[0] : r.result);
        t.putInt("spin", r.spinId);
        long[] last = r.lastResult.get(me);
        t.putLong("payout", last == null ? 0 : last[1]);
        t.putLong("stake", last == null ? 0 : last[0]);
        t.putBoolean("has_last", r.lastBets.containsKey(me));
        t.putInt("secs", r.secondsLeft());
        t.putBoolean("ready", r.ready.contains(me));
        t.putLong("clean", Chips.cleanOn(player));
        t.putLong("dirty", Chips.dirtyOn(player));
        var h = r.house();
        t.putLong("max", House.maxBetAt(d, player, h));
        t.putString("house", h == null ? "" : h.ownerName);
        if (seenSpin < 0) seenSpin = r.spinId;
        else if (seenSpin != r.spinId) {
            seenSpin = r.spinId;
            String lm = r.lastMsg.get(me);
            if (lm != null) {
                message = lm;
                messageColor = last != null && last[1] > 0 ? 0 : 2;
            }
        }
    }
}
