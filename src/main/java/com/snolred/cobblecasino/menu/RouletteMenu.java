package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.game.RouletteGame;
import com.snolred.cobblecasino.game.Wager;
import com.snolred.cobblecasino.registry.ModMenus;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/**
 * 룰렛 테이블 (2×2 블록). 칸을 눌러 칩을 올리고(칩은 돌릴 때 가져감) SPIN 으로 공을 굴린다.
 * 한 판에 거는 칩 합계는 VIP 등급의 한 판 최대 베팅까지.
 */
public class RouletteMenu extends CasinoMenu {
    public static final int A_BET = 1, A_CLEAR = 2, A_SPIN = 3, A_REBET = 4;
    /** 휠 연출(약 3.5초)이 끝나기 전에 다시 돌리지 못하게 */
    private static final int COOLDOWN = 70;

    private final Map<String, Long> bets = new LinkedHashMap<>();
    private final Map<String, Long> lastBets = new LinkedHashMap<>();
    private int result = -1, spinId;
    private long payout, lastStake;
    private long lastSpin = -1000;

    public RouletteMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private RouletteMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.ROULETTE.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new RouletteMenu(id, inv, pos), Component.translatable("container.cobblecasino.roulette")),
                buf -> {});
        if (sp.containerMenu instanceof RouletteMenu m) {
            m.ok("칸을 눌러 칩을 올리고 SPIN을 누르세요");
            m.sync();
        }
    }

    private long total() {
        long t = 0;
        for (long v : bets.values()) t += v;
        return t;
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        BankData d = bank();
        long max = Wager.maxBet(d, sp);
        switch (action) {
            case A_BET -> {
                if (!RouletteGame.validKey(text)) return;
                boolean unitOk = false;
                for (long u : RouletteGame.UNITS) unitOk |= u == amount;
                if (!unitOk) return;
                long t = total() + amount;
                if (t > max) {
                    fail("지금 등급은 한 판에 " + fmt(max) + "칩까지 걸 수 있어요");
                    return;
                }
                if (t > Wager.available(sp)) {
                    fail("가진 칩이 모자라요");
                    return;
                }
                bets.merge(text, amount, Long::sum);
                sound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1.6F);
                ok(RouletteGame.label(text) + "에 " + fmt(amount) + "칩 (합계 " + fmt(t) + "칩)");
            }
            case A_CLEAR -> {
                bets.clear();
                ok("칩을 거뒀어요");
            }
            case A_REBET -> {
                if (lastBets.isEmpty()) return;
                long t = 0;
                for (long v : lastBets.values()) t += v;
                if (t > max || t > Wager.available(sp)) {
                    fail("지난 판만큼 걸 칩이 없어요");
                    return;
                }
                bets.clear();
                bets.putAll(lastBets);
                ok("지난 판과 똑같이 걸었어요 (" + fmt(t) + "칩)");
            }
            case A_SPIN -> {
                long now = sp.level().getGameTime();
                if (now - lastSpin < COOLDOWN) return;
                long t = total();
                if (t <= 0) {
                    fail("먼저 칸에 칩을 걸어 주세요");
                    return;
                }
                Wager.Stake stake = Wager.take(sp, t);
                if (stake == null) {
                    fail("가진 칩이 모자라요");
                    buzz();
                    return;
                }
                lastSpin = now;
                int n = sp.level().getRandom().nextInt(37);
                long back = 0;
                for (var e : bets.entrySet()) back += e.getValue() * RouletteGame.mult(e.getKey(), n);
                Wager.pay(sp, stake, back);
                StringBuilder sb = new StringBuilder(n + "번:");
                for (var e : bets.entrySet()) sb.append(' ').append(RouletteGame.label(e.getKey())).append(' ').append(e.getValue());
                Wager.settle(sp, "룰렛", t, back, sb.toString());
                result = n;
                payout = back;
                lastStake = t;
                spinId++;
                lastBets.clear();
                lastBets.putAll(bets);
                bets.clear();
                sound(SoundEvents.UI_BUTTON_CLICK.value(), 0.7F);
                if (back > t) ok(RouletteGame.describe(n) + "! " + fmt(back) + "칩을 받았어요 (이익 " + fmt(back - t) + "칩은 더러운 칩)");
                else if (back > 0) ok(RouletteGame.describe(n) + ". " + fmt(back) + "칩을 돌려받았어요");
                else {
                    message = RouletteGame.describe(n) + ". 하우스가 가져갔어요";
                    messageColor = 2;
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void write(CompoundTag t) {
        BankData d = bank();
        CompoundTag b = new CompoundTag();
        bets.forEach(b::putLong);
        t.put("bets", b);
        t.putLong("total", total());
        t.putInt("result", result);
        t.putInt("spin", spinId);
        t.putLong("payout", payout);
        t.putLong("stake", lastStake);
        t.putBoolean("has_last", !lastBets.isEmpty());
        t.putLong("clean", Chips.cleanOn(player));
        t.putLong("dirty", Chips.dirtyOn(player));
        t.putLong("max", Wager.maxBet(d, player));
    }
}
