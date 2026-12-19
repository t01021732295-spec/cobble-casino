package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.game.Sharks;
import com.snolred.cobblecasino.game.Wager;
import com.snolred.cobblecasino.registry.ModMenus;
import com.snolred.cobblecasino.world.CasinoState;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/** 뒷골목 사채 사무소: 빌리기 · 갚기(더러운 칩도 받음) · 남의 빚 대신 갚기 */
public class LoanSharkMenu extends CasinoMenu {
    public static final int A_BORROW = 1, A_REPAY = 2, A_REPAY_FOR = 3;

    public LoanSharkMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private LoanSharkMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.LOAN_SHARK.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new LoanSharkMenu(id, inv, pos), Component.translatable("container.cobblecasino.loan_shark")),
                buf -> {});
        if (sp.containerMenu instanceof LoanSharkMenu m) {
            CasinoState.Shark s = CasinoState.get(sp.level().getServer()).sharks.get(sp.getUUID());
            m.ok(s == null ? "급하지? 심사 같은 건 없어. 대신 늦으면… 알지?" : "돈 가져왔어?");
            m.sync();
        }
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        Sharks.Result r = switch (action) {
            case A_BORROW -> Sharks.borrow(sp, amount);
            case A_REPAY -> Sharks.repay(sp, sp.getUUID(), amount);
            case A_REPAY_FOR -> {
                UUID who = null;
                for (var e : CasinoState.get(sp.level().getServer()).sharks.entrySet()) {
                    if (e.getValue().name.equalsIgnoreCase(text.trim())) who = e.getKey();
                }
                yield who == null ? new Sharks.Result(false, "그런 이름으로 빚진 사람은 없어") : Sharks.repay(sp, who, amount);
            }
            default -> null;
        };
        if (r == null) return;
        if (r.ok()) {
            ding();
            ok(r.msg());
        } else {
            buzz();
            fail(r.msg());
        }
    }

    @Override
    protected void write(CompoundTag t) {
        var server = player.level().getServer();
        CasinoState.Shark s = CasinoState.get(server).sharks.get(player.getUUID());
        t.putLong("max", CasinoConfig.SHARK_MAX.get());
        t.putInt("rate", (int) Math.round(CasinoConfig.SHARK_RATE.get() * 100));
        t.putInt("days", CasinoConfig.SHARK_DAYS.get());
        t.putLong("chips", Wager.available(player));
        t.putLong("dirty", Chips.dirtyOn(player));
        t.putLong("today", com.snolred.cobblecasino.bank.GameTime.day(server));
        if (s != null) {
            t.putLong("owed", s.owed);
            t.putLong("due", s.dueDay);
            t.putLong("late", Sharks.daysLate(server, s));
            t.putInt("stage", Sharks.stage(server, s));
            t.putInt("kills", s.kills);
        }
    }
}
