package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.game.Perks;
import com.snolred.cobblecasino.game.Wager;
import com.snolred.cobblecasino.registry.ModMenus;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/**
 * 금고 털기 (3×3 금고 문): 다이얼 3개(각 0~9)를 맞춘다. 한 번에 100칩, 맞을 확률 1,000분의 1.
 * 틀리면 맞은 자리 수만큼 딸깍 소리, 번호는 도전마다 새로 바뀐다. 도전비는 전액 금고로 들어간다.
 * 터지면 금고 전체가 더러운 칩으로 나오고 서버 전체에 사이렌이 울린다. 블랙 다이아몬드 카드는 하루 1번 무료.
 */
public class VaultDoorMenu extends CasinoMenu {
    public static final int A_TRY = 1;
    private int clicks = -1, tryId;
    private int[] lastCode = new int[0];

    public VaultDoorMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private VaultDoorMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.VAULT_DOOR.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new VaultDoorMenu(id, inv, pos), Component.translatable("container.cobblecasino.vault_door")),
                buf -> {});
        if (sp.containerMenu instanceof VaultDoorMenu m) {
            m.ok("다이얼 세 개를 맞춰 보세요. 운 게임이라 힌트로는 안 풀려요");
            m.sync();
        }
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        if (action != A_TRY || text.length() != 3 || !text.chars().allMatch(Character::isDigit)) return;
        BankData d = bank();
        long vault = d.lostVault100 / 100;
        if (vault <= 0) {
            fail("금고가 비어 있어요");
            return;
        }
        boolean free = Perks.has(sp, 10) && Perks.left(sp, Perks.VAULT, 1) > 0;
        long cost = free ? 0 : CasinoConfig.VAULT_TRY.get();
        if (cost > 0) {
            if (Wager.take(sp, cost) == null) {
                fail("도전비 " + fmt(cost) + "칩이 모자라요");
                buzz();
                return;
            }
            d.burn(day(), cost);
            d.lostVault100 = Math.min(CasinoConfig.LOST_VAULT_CAP.get() * 100L, d.lostVault100 + cost * 100);
            d.addBet(sp.getUUID(), cost);
        } else {
            Perks.use(sp, Perks.VAULT);
        }
        int[] code = {Wager.RNG.nextInt(10), Wager.RNG.nextInt(10), Wager.RNG.nextInt(10)};
        // 금고 개방 사건 중에는 번호가 우연히 맞을 확률이 5배 (1,000분의 1 → 200분의 1)
        if (com.snolred.cobblecasino.game.Happenings.vaultOpen() && Wager.RNG.nextInt(250) == 0) {
            for (int i = 0; i < 3; i++) code[i] = text.charAt(i) - '0';
        }
        int hit = 0;
        for (int i = 0; i < 3; i++) if (text.charAt(i) - '0' == code[i]) hit++;
        clicks = hit;
        lastCode = code;
        tryId++;
        String detail = text + " → " + code[0] + code[1] + code[2];
        if (hit == 3) {
            long win = d.lostVault100 / 100;
            d.lostVault100 = 0;
            d.mint(day(), win);
            Chips.give(sp, win, true);
            d.record(day(), sp.getName().getString(), "금고 털기", cost, win, detail);
            d.setDirty();
            ServerLevel level = (ServerLevel) sp.level();
            BlockPos at = pos != null ? pos : sp.blockPosition();
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, at.getX() + 0.5, at.getY() + 1.5, at.getZ() + 0.5, 120, 1.2, 1.2, 1.2, 0.5);
            for (ServerPlayer o : level.getServer().getPlayerList().getPlayers()) {
                o.level().playSound(null, o.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.MASTER, 1.0F, 1.4F);
            }
            level.getServer().getPlayerList().broadcastSystemMessage(Component.literal("🚨 " + sp.getName().getString() + " 님이 잃은 칩 금고를 털었어요! "
                    + fmt(win) + "칩 (전부 더러운 칩)").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), false);
            ok("금고가 열렸어요! " + fmt(win) + "칩을 쓸어 담았어요 (더러운 칩)");
            com.snolred.cobblecasino.game.Progress.unlock(sp, "vault");
        } else {
            d.record(day(), sp.getName().getString(), "금고 털기", cost, 0, detail);
            for (int i = 0; i < hit; i++) sound(SoundEvents.TRIPWIRE_CLICK_ON, 1.4F + i * 0.2F);
            sound(SoundEvents.IRON_DOOR_CLOSE, 0.6F);
            message = "딸깍 " + hit + "번: " + (hit == 0 ? "하나도 안 맞았어요" : hit + "자리가 맞았어요") + ". 번호는 " + code[0] + code[1] + code[2] + "였어요"
                    + (free ? " (오늘 무료 도전)" : "");
            messageColor = 2;
        }
    }

    @Override
    protected void write(CompoundTag t) {
        BankData d = bank();
        t.putLong("vault", d.lostVault100 / 100);
        t.putLong("cap", CasinoConfig.LOST_VAULT_CAP.get());
        t.putLong("cost", CasinoConfig.VAULT_TRY.get());
        t.putBoolean("free", Perks.has(player, 10) && Perks.left(player, Perks.VAULT, 1) > 0);
        t.putInt("clicks", clicks);
        t.putInt("try", tryId);
        t.putIntArray("code", lastCode);
        t.putLong("chips", Wager.available(player));
    }
}
