package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.game.Arena;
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

/** 몹 투기장 (투기장 우리). 계산은 game.Arena. 화면은 두 몹 · 체력 막대 · 공격 대본을 그대로 재생한다. */
public class ArenaMenu extends CasinoMenu {
    public static final int A_BET = 1, A_CLEAR = 2, A_READY = 3;
    private @Nullable String seenMsg;

    public ArenaMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private ArenaMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.ARENA.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new ArenaMenu(id, inv, pos), Component.translatable("container.cobblecasino.arena")), buf -> {});
        if (sp.containerMenu instanceof ArenaMenu m) {
            m.ok("이길 것 같은 몹에 거세요. 능력치는 비밀, 전적만 보여요");
            m.sync();
        }
    }

    @Override
    public boolean live() {
        return true;
    }

    private Arena.Round round() {
        return Arena.get((ServerLevel) player.level(), pos);
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        if (pos == null) return;
        Arena.Round r = round();
        switch (action) {
            case A_BET -> {
                int side = "1".equals(text) ? 1 : "0".equals(text) ? 0 : -1;
                String err = r.bet(sp, side, amount);
                if (err == null && amount == com.snolred.cobblecasino.game.Wager.ALL_IN) {
                    sound(SoundEvents.ANVIL_PLACE, 0.7F);
                    ok("올인! " + r.pair[side].name() + "에 " + fmt(r.lastAllIn) + "칩 (합계 " + fmt(r.total(sp.getUUID())) + "칩)");
                } else if (err == null) {
                    sound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1.6F);
                    ok(r.pair[side].name() + "에 " + fmt(amount) + "칩 (합계 " + fmt(r.total(sp.getUUID())) + "칩)");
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
                } else if (r.phase == Arena.Phase.OPEN) ok("준비 완료. 다른 사람을 기다리는 중이에요");
                else ok("경기 시작!");
            }
            default -> {
            }
        }
        for (ServerPlayer o : sp.level().getServer().getPlayerList().getPlayers()) {
            if (o != sp && o.containerMenu instanceof ArenaMenu m && pos.equals(m.pos)) m.sync();
        }
    }

    @Override
    protected void write(CompoundTag t) {
        if (pos == null || !(player.level() instanceof ServerLevel)) return;
        Arena.Round r = round();
        var me = player.getUUID();
        t.putInt("phase", r.phase.ordinal());
        t.putInt("fight", r.fightId);
        t.putLong("ft", r.phase == Arena.Phase.OPEN ? -999 : r.fightTick());
        t.putInt("secs", r.secondsLeft());
        long[] mine = r.bets.get(me);
        ListTag sides = new ListTag();
        for (int i = 0; i < 2; i++) {
            CompoundTag s = new CompoundTag();
            s.putString("name", r.pair[i].name());
            s.putInt("kind", r.pair[i].kind());
            s.putInt("odds", (int) Math.round(r.odds[i] * 100));
            s.putLong("pool", r.side(i));
            s.putLong("mine", mine == null ? 0 : mine[i]);
            var form = Arena.FORM.get(r.pair[i].name());
            int[] f = new int[form == null ? 0 : form.size()];
            int k = 0;
            if (form != null) for (boolean v : form) f[k++] = v ? 1 : 0;
            s.putIntArray("form", f);
            sides.add(s);
        }
        t.put("sides", sides);
        if (r.phase != Arena.Phase.OPEN) {
            int[] who = new int[r.hits.size()], dmg = new int[r.hits.size()];
            for (int i = 0; i < who.length; i++) {
                who[i] = r.hits.get(i).who();
                dmg[i] = r.hits.get(i).dmg();
            }
            t.putIntArray("who", who);
            t.putIntArray("dmg", dmg);
        }
        if (r.phase == Arena.Phase.DONE) t.putInt("winner", r.winner);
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
        if (lm != null && lm != seenMsg && r.phase != Arena.Phase.FIGHT) {
            seenMsg = lm;
            message = lm;
            messageColor = last != null && last[1] > 0 ? 0 : 2;
        }
    }
}
