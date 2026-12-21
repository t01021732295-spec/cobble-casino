package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.bank.Tiers;
import com.snolred.cobblecasino.game.House;
import com.snolred.cobblecasino.game.Perks;
import com.snolred.cobblecasino.game.TableGames;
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
 * 0.8.0 테이블 게임 화면 하나로 세 게임: 바카라 · 드래곤 타이거 · 빅 휠 (kind 는 화면을 열 때 함께 보낸다).
 * 여럿이 같이 걸고(game.TableRound), 딜러 로제가 진행한다. 바카라는 플래티넘(5등급)부터.
 */
public class TableGameMenu extends CasinoMenu {
    public static final int A_BET = 1, A_CLEAR = 2, A_SPIN = 3, A_REBET = 4;
    /** 바카라에 앉을 수 있는 등급 */
    public static final int BACCARAT_TIER = 5;
    public final int kind;
    private int seenSpin = -1;

    public TableGameMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, null, buf.readVarInt());
    }

    private TableGameMenu(int id, Inventory inv, @Nullable BlockPos pos, int kind) {
        super(ModMenus.TABLE_GAME.get(), id, inv, pos);
        this.kind = Math.max(0, Math.min(2, kind));
    }

    public static java.util.function.BiConsumer<ServerPlayer, BlockPos> opener(int kind) {
        return (sp, pos) -> open(sp, pos, kind);
    }

    public static void open(ServerPlayer sp, BlockPos pos, int kind) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new TableGameMenu(id, inv, pos, kind),
                Component.literal(TableGames.TITLE[kind])), buf -> buf.writeVarInt(kind));
        if (sp.containerMenu instanceof TableGameMenu m) {
            if (kind == TableGames.BACCARAT && !Perks.has(sp, BACCARAT_TIER)) {
                m.message = "바카라는 " + Tiers.NAME[BACCARAT_TIER - 1] + " 등급부터 앉을 수 있어요. 구경은 자유예요";
                m.messageColor = 1;
            } else m.ok(m.pierrette() ? "피에레트: 쇼 타임! 칸에 칩을 올리고 시작을 누르세요" : "로제: 어서 와요. 칸에 칩을 올리고 시작을 누르세요");
            m.sync();
        }
    }

    @Override
    public boolean live() {
        return true;
    }

    private TableRound round() {
        return TableRound.get((ServerLevel) player.level(), pos, TableGames.rules(kind));
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        if (pos == null) return;
        TableRound r = round();
        switch (action) {
            case A_BET -> {
                if (kind == TableGames.BACCARAT && !Perks.has(sp, BACCARAT_TIER)) {
                    fail("바카라는 " + Tiers.NAME[BACCARAT_TIER - 1] + " 등급부터예요");
                    return;
                }
                String err = r.bet(sp, text, amount);
                if (err == null && amount == com.snolred.cobblecasino.game.Wager.ALL_IN) {
                    sound(SoundEvents.ANVIL_PLACE, 0.7F);
                    ok("올인! " + r.rules.label(text) + "에 " + fmt(r.lastAllIn) + "칩 (합계 " + fmt(r.total(sp.getUUID())) + "칩)");
                } else if (err == null) {
                    sound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1.6F);
                    ok(r.rules.label(text) + "에 " + fmt(amount) + "칩 (합계 " + fmt(r.total(sp.getUUID())) + "칩)");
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
        for (ServerPlayer o : sp.level().getServer().getPlayerList().getPlayers()) {
            if (o != sp && o.containerMenu instanceof TableGameMenu m && pos.equals(m.pos) && m.kind == kind) m.sync();
        }
    }

    private int pierretteCheck = -1;
    private boolean pierrette;

    /** 이 테이블 뒤에 선 딜러가 피에레트인지 (2층 빅 휠). 1초에 한 번만 찾는다 */
    private boolean pierrette() {
        BlockPos at = pos;
        if (player == null || at == null) return false;
        if (pierretteCheck < 0 || player.tickCount - pierretteCheck >= 20) {
            pierretteCheck = player.tickCount;
            pierrette = !player.level().getEntitiesOfClass(com.snolred.cobblecasino.entity.PierretteEntity.class,
                    new net.minecraft.world.phys.AABB(at).inflate(3), e -> at.equals(e.table())).isEmpty();
        }
        return pierrette;
    }

    @Override
    protected void write(CompoundTag t) {
        if (pos == null || !(player.level() instanceof ServerLevel)) return;
        TableRound r = round();
        BankData d = bank();
        var me = player.getUUID();
        t.putInt("kind", kind);
        t.putBoolean("pierrette", pierrette());
        CompoundTag b = new CompoundTag();
        var mine = r.bets.get(me);
        if (mine != null) mine.forEach(b::putLong);
        t.put("bets", b);
        CompoundTag others = new CompoundTag();
        ListTag people = new ListTag();
        for (var e : r.bets.entrySet()) {
            CompoundTag pt = new CompoundTag();
            pt.putString("name", r.names.getOrDefault(e.getKey(), "?"));
            pt.putBoolean("ready", r.ready.contains(e.getKey()));
            people.add(pt);
            if (e.getKey().equals(me)) continue;
            e.getValue().forEach((k, v) -> others.putLong(k, others.getLongOr(k, 0L) + v));
        }
        t.put("others", others);
        t.put("people", people);
        t.putLong("total", r.total(me));
        t.putIntArray("result", r.result == null ? new int[0] : r.result);
        t.putInt("spin", r.spinId);
        long[] last = r.lastResult.get(me);
        t.putLong("payout", last == null ? 0 : last[1]);
        t.putLong("stake", last == null ? 0 : last[0]);
        t.putBoolean("has_last", r.lastBets.containsKey(me));
        t.putInt("secs", r.secondsLeft());
        t.putBoolean("ready", r.ready.contains(me));
        t.putLong("clean", Chips.cleanOn(player));
        t.putLong("dirty", Chips.dirtyOn(player));
        t.putLong("max", House.maxBetAt(d, player, r.house()));
        t.putBoolean("locked", kind == TableGames.BACCARAT && !Perks.has(player, BACCARAT_TIER));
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
