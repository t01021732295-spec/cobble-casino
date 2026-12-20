package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.game.Race;
import com.snolred.cobblecasino.game.Wager;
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

/** 동물 레이스 (레이스 출발대). 계산은 game.Race. 화면은 출전표 · 배당 · 트랙 위 동물을 그린다. */
public class RaceMenu extends CasinoMenu {
    public static final int A_BET = 1, A_CLEAR = 2, A_READY = 3;
    private @Nullable String seenMsg;

    public RaceMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private RaceMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.RACE.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new RaceMenu(id, inv, pos), Component.translatable("container.cobblecasino.race")), buf -> {});
        if (sp.containerMenu instanceof RaceMenu m) {
            m.ok("우승할 동물을 골라 칩을 거세요. 배당은 건 금액에 따라 바뀌어요");
            m.sync();
        }
    }

    @Override
    public boolean live() {
        return true;
    }

    private Race.Round round() {
        return Race.get((ServerLevel) player.level(), pos);
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        if (pos == null) return;
        Race.Round r = round();
        switch (action) {
            case A_BET -> {
                int lane;
                try {
                    lane = Integer.parseInt(text);
                } catch (NumberFormatException e) {
                    return;
                }
                String err = r.bet(sp, lane, amount);
                if (err == null && amount == com.snolred.cobblecasino.game.Wager.ALL_IN) {
                    sound(SoundEvents.ANVIL_PLACE, 0.7F);
                    ok("올인! " + r.runners[lane].name() + "에 " + fmt(r.lastAllIn) + "칩 (합계 " + fmt(r.total(sp.getUUID())) + "칩)");
                } else if (err == null) {
                    sound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1.6F);
                    ok(r.runners[lane].name() + "에 " + fmt(amount) + "칩 (합계 " + fmt(r.total(sp.getUUID())) + "칩)");
                } else if (!err.isEmpty()) fail(err);
            }
            case A_CLEAR -> {
                r.clear(sp.getUUID());
                ok("칩을 거뒀어요");
            }
            case A_READY -> {
                String err = r.ready(sp);
                if (err != null) {
                    if (!err.isEmpty()) fail(err);
                } else if (r.phase == Race.Phase.OPEN) ok("준비 완료. 다른 사람을 기다리는 중이에요");
                else ok("출발합니다!");
            }
            default -> {
            }
        }
        for (ServerPlayer o : sp.level().getServer().getPlayerList().getPlayers()) {
            if (o != sp && o.containerMenu instanceof RaceMenu m && pos.equals(m.pos)) m.sync();
        }
    }

    @Override
    protected void write(CompoundTag t) {
        if (pos == null || !(player.level() instanceof ServerLevel)) return;
        Race.Round r = round();
        var me = player.getUUID();
        t.putInt("phase", r.phase.ordinal());
        t.putInt("race", r.raceId);
        t.putLong("rt", r.phase == Race.Phase.OPEN ? -999 : r.raceTick());
        t.putInt("secs", r.secondsLeft());
        long[] mine = r.bets.get(me);
        ListTag lanes = new ListTag();
        for (int i = 0; i < r.runners.length; i++) {
            Race.Runner ru = r.runners[i];
            CompoundTag l = new CompoundTag();
            l.putString("name", ru.name());
            l.putInt("kind", ru.kind());
            l.putInt("color", ru.color());
            double odds = r.phase == Race.Phase.OPEN ? r.odds(i) : r.frozen[i];
            l.putInt("odds", (int) Math.floor(odds * 100));
            l.putLong("pool", r.lane(i));
            l.putLong("mine", mine == null ? 0 : mine[i]);
            var form = Race.FORM.get(ru.name());
            int[] f = new int[form == null ? 0 : form.size()];
            int k = 0;
            if (form != null) for (int v : form) f[k++] = v;
            l.putIntArray("form", f);
            if (r.path != null && r.phase != Race.Phase.OPEN) {
                double[] p = r.path[i];
                int[] s = new int[(p.length + 3) / 4 + 1];
                for (int j = 0; j < s.length; j++) s[j] = (int) Math.round(p[Math.min(p.length - 1, j * 4)] * 1000);
                l.putIntArray("path", s);
            }
            lanes.add(l);
        }
        t.put("lanes", lanes);
        if (r.phase == Race.Phase.DONE) t.putIntArray("order", r.order);
        t.putLong("total", r.total(me));
        t.putBoolean("ready", Boolean.TRUE.equals(r.ready.get(me)));
        ListTag people = new ListTag();
        for (var e : r.bets.entrySet()) {
            CompoundTag p = new CompoundTag();
            p.putString("name", r.names.getOrDefault(e.getKey(), "?"));
            p.putLong("total", r.total(e.getKey()));
            p.putBoolean("ready", Boolean.TRUE.equals(r.ready.get(e.getKey())));
            people.add(p);
        }
        t.put("people", people);
        long[] last = r.lastResult.get(me);
        t.putLong("payout", last == null ? 0 : last[1]);
        t.putLong("stake", last == null ? 0 : last[0]);
        t.putLong("max", Wager.maxBet(bank(), player));
        t.putLong("clean", Chips.cleanOn(player));
        t.putLong("dirty", Chips.dirtyOn(player));
        String lm = r.lastMsg.get(me);
        if (lm != null && lm != seenMsg && r.phase != Race.Phase.RUNNING) {
            seenMsg = lm;
            message = lm;
            messageColor = last != null && last[1] > 0 ? 0 : 2;
        }
    }
}
