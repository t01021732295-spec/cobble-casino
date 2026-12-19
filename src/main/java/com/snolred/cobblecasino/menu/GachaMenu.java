package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.game.Gacha;
import com.snolred.cobblecasino.game.Wager;
import com.snolred.cobblecasino.registry.ModMenus;
import com.snolred.cobblecasino.world.CasinoState;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/** 뽑기 머신: 1회 · 10회. 깨끗한 칩으로만. 결과 경품은 바로 가방에. */
public class GachaMenu extends CasinoMenu {
    public static final int A_PULL = 1;
    private int[] results = new int[0];
    private int pullId;

    public GachaMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private GachaMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.GACHA.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new GachaMenu(id, inv, pos), Component.translatable("container.cobblecasino.gacha")), buf -> {});
        if (sp.containerMenu instanceof GachaMenu m) {
            m.ok("한 번 " + Gacha.PRICE + "칩 · 깨끗한 칩만 받아요. " + Gacha.PITY + "번 안에 전설 확정");
            m.sync();
        }
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        if (action != A_PULL || (amount != 1 && amount != 10)) return;
        int n = (int) amount;
        long cost = Gacha.PRICE * n;
        if (Chips.cleanOn(sp) < cost) {
            fail("깨끗한 칩이 " + fmt(cost) + "칩 있어야 해요 (더러운 칩은 세탁소에서)");
            buzz();
            return;
        }
        if (!Chips.take(sp, cost, false)) return;
        CasinoState cs = CasinoState.get(server());
        results = new int[n];
        int best = 3;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            int idx = Gacha.pull(cs, sp, Wager.RNG);
            results[i] = idx;
            Gacha.Prize p = Gacha.ALL.get(idx);
            best = Math.min(best, p.grade());
            for (var s : Gacha.stacks(idx)) Chips.giveStack(sp, s);
            if (i < 3) sb.append(i > 0 ? ", " : "").append(p.name());
        }
        Wager.spend(sp, "경품 뽑기", cost, n + "회 " + sb + (n > 3 ? " 외" : ""));
        pullId++;
        sound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.8F);
        if (best == 0) {
            sp.level().getServer().getPlayerList().broadcastSystemMessage(Component.literal("🎁 " + sp.getName().getString() + " 님이 경품 뽑기에서 전설 등급을 뽑았어요!")
                    .withStyle(ChatFormatting.GOLD), false);
        }
        message = "";
    }

    @Override
    protected void write(CompoundTag t) {
        CasinoState cs = CasinoState.get(server());
        t.putInt("pity", Gacha.pity(cs, player));
        t.putInt("pull", pullId);
        ListTag list = new ListTag();
        for (int idx : results) {
            Gacha.Prize p = Gacha.ALL.get(idx);
            CompoundTag x = new CompoundTag();
            x.putInt("grade", p.grade());
            x.putString("name", p.name());
            x.putString("item", BuiltInRegistries.ITEM.getKey(p.item().get()).toString());
            x.putInt("count", p.count());
            list.add(x);
        }
        t.put("results", list);
        t.putLong("clean", Chips.cleanOn(player));
        t.putLong("dirty", Chips.dirtyOn(player));
    }
}
