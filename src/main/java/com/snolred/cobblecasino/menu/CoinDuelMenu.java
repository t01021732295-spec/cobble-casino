package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.game.Duels;
import com.snolred.cobblecasino.game.Wager;
import com.snolred.cobblecasino.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/** 동전 결투대 (1×1): 근처(16칸) 사람을 골라 금액 · 앞뒤를 정해 신청하고, 받은 신청은 수락 · 거절한다 */
public class CoinDuelMenu extends CasinoMenu {
    public static final int A_PROPOSE = 1, A_ACCEPT = 2, A_DENY = 3;

    public CoinDuelMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private CoinDuelMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.COIN_DUEL.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new CoinDuelMenu(id, inv, pos), Component.translatable("container.cobblecasino.coin_duel")),
                buf -> {});
        if (sp.containerMenu instanceof CoinDuelMenu m) {
            m.ok("상대와 금액을 고르고 신청하세요. 수수료 2%");
            m.sync();
        }
    }

    @Override
    public boolean live() {
        return true;
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        String r = switch (action) {
            case A_PROPOSE -> {
                boolean heads = text.startsWith("H:");
                String name = text.length() > 2 ? text.substring(2) : "";
                yield Duels.propose(sp, sp.level().getServer().getPlayerList().getPlayerByName(name), amount, heads);
            }
            case A_ACCEPT -> Duels.accept(sp);
            case A_DENY -> Duels.deny(sp);
            default -> "!";
        };
        if (r.equals("!")) return;
        if (r.startsWith("!")) fail(r.substring(1));
        else ok(r);
    }

    @Override
    protected void write(CompoundTag t) {
        long now = player.level().getGameTime();
        ListTag near = new ListTag();
        for (ServerPlayer o : player.level().getServer().getPlayerList().getPlayers()) {
            if (o != player && o.level() == player.level() && o.distanceToSqr(player) < 16 * 16 && !o.isSpectator()) near.add(StringTag.valueOf(o.getName().getString()));
        }
        t.put("near", near);
        Duels.Offer in = Duels.incoming(player.getUUID(), now);
        if (in != null) {
            t.putString("in_from", in.fromName());
            t.putLong("in_amount", in.amount());
            t.putBoolean("in_heads", !in.heads());
            t.putInt("in_secs", (int) Math.max(0, (in.expires() - now) / 20));
        }
        Duels.Offer out = Duels.outgoing(player.getUUID(), now);
        if (out != null) {
            t.putString("out_to", out.toName());
            t.putLong("out_amount", out.amount());
        }
        Duels.Flip f = Duels.last(player.getUUID());
        if (f != null) {
            t.putInt("flip", f.id());
            t.putBoolean("flip_heads", f.heads());
            t.putString("flip_winner", f.winner());
            t.putString("flip_a", f.a());
            t.putString("flip_b", f.b());
            t.putLong("flip_pot", f.pot());
        }
        t.putLong("chips", Wager.available(player));
        t.putLong("dirty", Chips.dirtyOn(player));
    }
}
