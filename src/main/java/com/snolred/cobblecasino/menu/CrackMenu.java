package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.block.ChipVaultBlockEntity;
import com.snolred.cobblecasino.game.Progress;
import com.snolred.cobblecasino.game.VaultCrack;
import com.snolred.cobblecasino.game.Wager;
import com.snolred.cobblecasino.registry.ModMenus;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** 금고 비밀번호 맞히기 화면 (남의 칩 금고 · 카지노 사장 금고를 우클릭) */
public class CrackMenu extends CasinoMenu {
    public static final int A_START = 1, A_GUESS = 2;
    private final @Nullable ChipVaultBlockEntity be;
    private boolean playing;
    private int left;
    private final List<String> history = new ArrayList<>();
    private int result; // 0 진행 · 1 성공 · 2 실패

    public CrackMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, null, null);
    }

    private CrackMenu(int id, Inventory inv, @Nullable BlockPos pos, @Nullable ChipVaultBlockEntity be) {
        super(ModMenus.CRACK.get(), id, inv, pos);
        this.be = be;
    }

    public static void open(ServerPlayer sp, ChipVaultBlockEntity be) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new CrackMenu(id, inv, be.getBlockPos(), be), Component.literal("금고 털기")), buf -> {});
        if (sp.containerMenu instanceof CrackMenu m) {
            m.ok(be.house() ? "카지노 사장의 금고예요. 500칩을 내고 비밀번호 4자리를 맞혀 보세요" : be.ownerName() + " 님의 금고예요. 500칩을 내고 비밀번호 4자리를 맞혀 보세요");
            m.sync();
        }
    }

    @Override
    public boolean live() {
        return true;
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        if (be == null || be.isRemoved()) return;
        if (action == A_START) {
            if (playing) return;
            int cd = VaultCrack.cooldown(sp, be);
            if (cd > 0) {
                fail("경보가 아직 울려요. " + cd + "초 뒤에 다시 해 보세요");
                return;
            }
            if (!be.house() && VaultCrack.value(be) < VaultCrack.MIN_VALUE) {
                fail("털 만한 칩이 없어요 (" + fmt(VaultCrack.MIN_VALUE) + "칩 이상 든 금고만)");
                return;
            }
            if (Wager.take(sp, VaultCrack.COST) == null) {
                fail("500칩이 있어야 해요");
                buzz();
                return;
            }
            playing = true;
            left = VaultCrack.TRIES;
            result = 0;
            history.clear();
            be.code(); // 비밀번호가 없으면 지금 정해진다
            sound(SoundEvents.IRON_TRAPDOOR_OPEN, 0.7F);
            ok("다이얼을 돌려 보세요. 기회 " + left + "번");
            return;
        }
        if (action != A_GUESS || !playing) return;
        if (!VaultCrack.validCode(text)) {
            fail("서로 다른 숫자 4개를 넣어 주세요");
            return;
        }
        String code = be.code();
        int[] sb = VaultCrack.judge(code, text);
        left--;
        history.add(text + " " + sb[0] + "S " + sb[1] + "B");
        if (sb[0] == 4) {
            playing = false;
            result = 1;
            VaultCrack.used(sp, be);
            long got;
            if (be.house()) {
                got = VaultCrack.HOUSE_PRIZE;
                com.snolred.cobblecasino.bank.Chips.give(sp, got, true);
                Wager.settle(sp, "금고 털기", VaultCrack.COST, VaultCrack.COST + got, "사장 금고 " + (VaultCrack.TRIES - left) + "번째");
                Progress.unlock(sp, "safe_house");
            } else {
                got = VaultCrack.steal(sp, be, VaultCrack.prize(be));
                com.snolred.cobblecasino.bank.Chips.give(sp, VaultCrack.COST, false); // 낸 500칩은 돌려받는다
                Wager.recordPvp(sp, "금고 털기", VaultCrack.COST, VaultCrack.COST + got, be.ownerName() + " 금고");
                VaultCrack.notifyOwner(sp, be, got);
            }
            Progress.unlock(sp, "safe_cracker");
            be.randomizeCode();
            sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F);
            ok("철컥! 금고가 열렸어요. " + fmt(got) + "칩을 챙겼어요");
            return;
        }
        if (left <= 0) {
            playing = false;
            result = 2;
            VaultCrack.used(sp, be);
            if (be.house()) Wager.settle(sp, "금고 털기", VaultCrack.COST, 0, "사장 금고 실패");
            else {
                VaultCrack.fee(be, VaultCrack.COST);
                Wager.recordPvp(sp, "금고 털기", VaultCrack.COST, 0, be.ownerName() + " 금고 실패");
            }
            sound(SoundEvents.BELL_BLOCK, 0.6F);
            fail("경보가 울렸어요! 비밀번호는 " + code + " 였어요" + (be.house() ? "" : ". 낸 500칩은 금고 주인에게 갔어요"));
            return;
        }
        sound(SoundEvents.LEVER_CLICK, sb[0] > 0 ? 1.4F : 0.9F);
        ok(sb[0] + " 스트라이크 · " + sb[1] + " 볼 (남은 기회 " + left + "번)");
    }

    @Override
    protected void write(CompoundTag t) {
        if (be == null) return;
        t.putString("owner", be.ownerName());
        t.putBoolean("house", be.house());
        t.putBoolean("playing", playing);
        t.putInt("left", left);
        t.putInt("result", result);
        t.putLong("prize", VaultCrack.prize(be));
        t.putLong("chips", Wager.available(player));
        t.putInt("cooldown", VaultCrack.cooldown(player, be));
        ListTag h = new ListTag();
        for (String s : history) h.add(StringTag.valueOf(s));
        t.put("history", h);
    }

    @Override
    public boolean stillValid(Player p) {
        return be == null ? super.stillValid(p) : !be.isRemoved() && super.stillValid(p);
    }
}
