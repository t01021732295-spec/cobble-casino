package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.game.Crash;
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

/** 엘리트라 크래시 (크래시 발사대). 계산은 game.Crash, 화면은 받은 경과 틱으로 배수 곡선을 그린다. */
public class CrashMenu extends CasinoMenu {
    public static final int A_BET = 1, A_CLEAR = 2, A_AUTO = 3, A_READY = 4, A_CASH = 5;
    private @Nullable String seenMsg;

    public CrashMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private CrashMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.CRASH.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new CrashMenu(id, inv, pos), Component.translatable("container.cobblecasino.crash")), buf -> {});
        if (sp.containerMenu instanceof CrashMenu m) {
            m.ok("칩을 걸고 이륙! 폭죽이 터지기 전에 착지하세요");
            m.sync();
        }
    }

    @Override
    public boolean live() {
        return true;
    }

    private Crash.Round round() {
        return Crash.get((ServerLevel) player.level(), pos);
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        if (pos == null) return;
        Crash.Round r = round();
        switch (action) {
            case A_BET -> {
                String err = r.bet(sp, amount);
                if (err == null) {
                    sound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1.6F);
                    ok("판돈 " + fmt(r.seats.get(sp.getUUID()).bet) + "칩");
                } else if (!err.isEmpty()) fail(err);
            }
            case A_CLEAR -> {
                r.clear(sp.getUUID());
                ok("칩을 거뒀어요");
            }
            case A_AUTO -> {
                int i = (int) amount;
                if (i >= 0 && i < Crash.AUTO.length) {
                    r.setAuto(sp.getUUID(), Crash.AUTO[i]);
                    ok(i == 0 ? "자동 착지 끔" : "자동 착지 " + Crash.AUTO[i] + "배");
                }
            }
            case A_READY -> {
                String err = r.ready(sp);
                if (err != null) {
                    if (!err.isEmpty()) fail(err);
                } else if (r.phase != Crash.Phase.FLYING) ok("준비 완료. 다른 사람을 기다리는 중이에요");
            }
            case A_CASH -> {
                String err = r.cashout(sp);
                if (err != null && !err.isEmpty()) fail(err);
            }
            default -> {
            }
        }
        for (ServerPlayer o : sp.level().getServer().getPlayerList().getPlayers()) {
            if (o != sp && o.containerMenu instanceof CrashMenu m && pos.equals(m.pos)) m.sync();
        }
    }

    @Override
    protected void write(CompoundTag t) {
        if (pos == null || !(player.level() instanceof ServerLevel)) return;
        Crash.Round r = round();
        var me = player.getUUID();
        t.putInt("phase", r.phase.ordinal());
        t.putLong("el", r.phase == Crash.Phase.FLYING ? r.elapsed() : 0);
        t.putInt("cur", (int) Math.round(r.current() * 100));
        t.putInt("crash", r.phase == Crash.Phase.CRASHED ? (int) Math.round(r.crashAt * 100) : 0);
        t.putInt("round", r.roundId);
        t.putInt("secs", r.secondsLeft());
        Crash.Seat mine = r.seats.get(me);
        t.putLong("bet", mine == null ? 0 : mine.bet);
        t.putInt("auto", mine == null ? 0 : (int) Math.round(mine.auto * 100));
        t.putInt("cashed", mine == null ? 0 : (int) Math.round(mine.cashed * 100));
        t.putBoolean("riding", mine != null && mine.stake != null && r.phase == Crash.Phase.FLYING);
        t.putBoolean("ready", mine != null && mine.ready);
        ListTag people = new ListTag();
        var show = r.phase == Crash.Phase.CRASHED && r.seats.isEmpty() ? r.last : r.seats;
        for (var e : show.entrySet()) {
            CompoundTag p = new CompoundTag();
            p.putString("name", e.getValue().name);
            p.putLong("bet", e.getValue().bet);
            p.putInt("cashed", (int) Math.round(e.getValue().cashed * 100));
            p.putBoolean("me", e.getKey().equals(me));
            people.add(p);
        }
        t.put("people", people);
        int[] hist = new int[r.history.size()];
        int i = 0;
        for (double h : r.history) hist[i++] = (int) Math.round(h * 100);
        t.putIntArray("hist", hist);
        t.putLong("max", Wager.maxBet(bank(), player));
        t.putLong("clean", Chips.cleanOn(player));
        t.putLong("dirty", Chips.dirtyOn(player));
        String lm = r.lastMsg.get(me);
        if (lm != null && lm != seenMsg) {
            seenMsg = lm;
            message = lm;
            messageColor = lm.contains("착지!") ? 0 : 2;
        }
    }
}
