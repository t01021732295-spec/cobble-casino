package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.game.House;
import com.snolred.cobblecasino.game.RouletteGame;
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
 * 룰렛 테이블 (2×2 블록). 2단계부터 여럿이 한 테이블에 같이 건다 (game.TableRound).
 * 칸을 눌러 칩을 올리면 카운트다운이 시작되고, 시간이 다 되거나 건 사람이 모두 SPIN을 누르면 같이 돈다. 혼자면 SPIN 즉시.
 * 한 판에 거는 칩 합계는 VIP 등급의 한 판 최대 베팅(플레이어 하우스 테이블이면 금고의 10%)까지.
 */
public class RouletteMenu extends CasinoMenu {
    public static final int A_BET = 1, A_CLEAR = 2, A_SPIN = 3, A_REBET = 4;
    private int seenSpin = -1;
    /** VVIP 룸 안의 테이블이면 하이리밋 규칙 (서버에서만 정함) */
    private @Nullable Boolean vvip;

    public RouletteMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private RouletteMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.ROULETTE.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        if (sp.isShiftKeyDown()) {
            HouseMenu.open(sp, pos, "룰렛");
            return;
        }
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new RouletteMenu(id, inv, pos), Component.translatable("container.cobblecasino.roulette")),
                buf -> {});
        if (sp.containerMenu instanceof RouletteMenu m) {
            m.ok("칸을 눌러 칩을 올리고 SPIN을 누르세요. 여럿이 같이 걸 수 있어요");
            m.sync();
        }
    }

    @Override
    public boolean live() {
        return true;
    }

    private boolean vvip() {
        if (vvip == null) vvip = com.snolred.cobblecasino.game.Vvip.inRoom(player.level(), pos);
        return vvip;
    }

    /** 0.11.0: 카지노 가운데 큰 룰렛 (가운데 기둥 블록 위치를 판으로 쓴다) */
    private boolean giant() {
        return pos != null && player.level().getBlockState(pos).is(com.snolred.cobblecasino.registry.ModBlocks.GIANT_ROULETTE_HUB.get());
    }

    private TableRound round() {
        return TableRound.get((ServerLevel) player.level(), pos,
                giant() ? RouletteGame.GIANT_RULES : vvip() ? RouletteGame.VVIP_RULES : RouletteGame.RULES);
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        if (pos == null) return;
        TableRound r = round();
        switch (action) {
            case A_BET -> {
                String vb = vvip() ? com.snolred.cobblecasino.game.Vvip.blocked(sp) : null;
                if (vb != null) {
                    fail(vb);
                    return;
                }
                String err = r.bet(sp, text, amount);
                if (err == null && amount == com.snolred.cobblecasino.game.Wager.ALL_IN) {
                    sound(SoundEvents.ANVIL_PLACE, 0.7F);
                    ok("올인! " + RouletteGame.label(text) + "에 " + fmt(r.lastAllIn) + "칩 (합계 " + fmt(r.total(sp.getUUID())) + "칩)");
                } else if (err == null) {
                    sound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1.6F);
                    ok(RouletteGame.label(text) + "에 " + fmt(amount) + "칩 (합계 " + fmt(r.total(sp.getUUID())) + "칩)");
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
            if (o != sp && o.containerMenu instanceof RouletteMenu m && pos.equals(m.pos)) m.sync();
        }
    }

    @Override
    protected void write(CompoundTag t) {
        t.putBoolean("giant", giant());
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
        t.putInt("result", r.result == null ? -1 : r.result[0]);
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
        t.putBoolean("vvip", vvip());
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
