package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.game.Lotto;
import com.snolred.cobblecasino.game.Scratch;
import com.snolred.cobblecasino.game.Wager;
import com.snolred.cobblecasino.registry.ModMenus;
import com.snolred.cobblecasino.world.CasinoState;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/** 복권 판매기: 주간 복권(숫자 5개) · 즉석 복권(긁기) 두 탭. */
public class LottoMenu extends CasinoMenu {
    public static final int A_BUY = 1, A_QUICK = 2, A_CLAIM = 3, A_SCRATCH = 4;
    private int[] card = new int[0];
    private long cardPrize;
    private int cardId;

    public LottoMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private LottoMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.LOTTO.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new LottoMenu(id, inv, pos), Component.translatable("container.cobblecasino.lotto")), buf -> {});
        if (sp.containerMenu instanceof LottoMenu m) {
            CasinoState cs = Lotto.state(sp.level().getServer());
            Long w = cs.lottoWin.get(sp.getUUID());
            if (w != null && w > 0) m.ok("당첨금 " + fmt(w) + "칩이 기다려요! '당첨금 받기'를 누르세요");
            else m.ok("숫자 5개를 골라 한 장 " + Lotto.PRICE + "칩. 추첨은 매주 일요일 0시예요");
            m.sync();
        }
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        switch (action) {
            case A_BUY, A_QUICK -> {
                int[] nums;
                if (action == A_QUICK) nums = Lotto.quickPick(Wager.RNG);
                else {
                    String[] parts = text.split(",");
                    nums = new int[parts.length];
                    try {
                        for (int i = 0; i < parts.length; i++) nums[i] = Integer.parseInt(parts[i].trim());
                    } catch (NumberFormatException e) {
                        return;
                    }
                }
                int n = Math.max(1, Math.min(5, (int) amount));
                int bought = 0;
                String err = null;
                for (int i = 0; i < n; i++) {
                    int[] pick = action == A_QUICK && i > 0 ? Lotto.quickPick(Wager.RNG) : nums;
                    err = Lotto.buy(sp, pick);
                    if (err != null) break;
                    bought++;
                }
                if (bought > 0) {
                    sound(SoundEvents.BOOK_PAGE_TURN, 1.2F);
                    ok("복권 " + bought + "장을 샀어요" + (err != null ? " (" + err + ")" : ""));
                } else if (err != null) fail(err);
            }
            case A_CLAIM -> {
                long w = Lotto.claim(sp);
                if (w > 0) {
                    ding();
                    ok("당첨금 " + fmt(w) + "칩을 받았어요 (더러운 칩)");
                } else fail("찾아갈 당첨금이 없어요");
            }
            case A_SCRATCH -> {
                Wager.Stake s = Wager.take(sp, Scratch.PRICE);
                if (s == null) {
                    fail("칩이 모자라요 (한 장 " + Scratch.PRICE + "칩)");
                    buzz();
                    return;
                }
                Scratch.Card c = Scratch.make(Wager.RNG);
                Wager.pay(sp, s, c.prize());
                Wager.settle(sp, "즉석 복권", Scratch.PRICE, c.prize(), java.util.Arrays.toString(c.cells()), false);
                card = c.cells();
                cardPrize = c.prize();
                cardId++;
                sound(SoundEvents.BOOK_PAGE_TURN, 1.4F);
                message = "";
            }
            default -> {
            }
        }
    }

    @Override
    protected void write(CompoundTag t) {
        CasinoState cs = Lotto.state(server());
        t.putLong("pool", cs.lottoPool);
        t.putInt("sold", cs.tickets.size());
        ListTag mine = new ListTag();
        for (CasinoState.Ticket tk : cs.tickets) {
            if (!tk.owner().equals(player.getUUID())) continue;
            CompoundTag x = new CompoundTag();
            x.putIntArray("n", tk.nums());
            mine.add(x);
        }
        t.put("mine", mine);
        t.putIntArray("draw", cs.lastDraw);
        t.putInt("draw_id", cs.drawId);
        t.putString("draw_text", cs.lastDrawText);
        t.putLong("win", cs.lottoWin.getOrDefault(player.getUUID(), 0L));
        t.putIntArray("card", card);
        t.putLong("card_prize", cardPrize);
        t.putInt("card_id", cardId);
        t.putLong("chips", Chips.cleanOn(player) + Chips.dirtyOn(player));
        t.putLong("week", cs.lottoWeek);
    }
}
