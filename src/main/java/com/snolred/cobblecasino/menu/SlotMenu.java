package com.snolred.cobblecasino.menu;

import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.game.SlotGame;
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
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/**
 * 슬롯머신 (1×2 블록). 판돈 10·50·100·500 중 하나를 고르고 레버(또는 SPIN)로 돌린다. 자동 스핀은 없다.
 * 결과는 서버가 정하고, 화면은 받은 릴을 차례로 멈추는 연출만 한다.
 */
public class SlotMenu extends CasinoMenu {
    public static final int A_BET = 1, A_SPIN = 2, A_FREE = 3, A_ALLIN = 4;
    /** 화면 연출(약 1.4초)이 끝나기 전에 다시 돌리지 못하게 */
    private static final int COOLDOWN = 28;

    private long bet = SlotGame.BETS[0];
    private int[] reels = {SlotGame.DIA, SlotGame.GOLD, SlotGame.EME};
    private int spinId, mult;
    private long payout, jackpotWon;
    private boolean creeper, jackpot;
    private long lastSpin = -1000;
    /** 올인 모드: 다음 한 판에 가방의 칩을 몽땅 (한 판 최대까지) */
    private boolean allIn;
    /** VVIP 룸 하이리밋 슬롯 (서버에서만 정함) */
    private @Nullable Boolean vvip;

    public SlotMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (BlockPos) null);
    }

    private SlotMenu(int id, Inventory inv, @Nullable BlockPos pos) {
        super(ModMenus.SLOT.get(), id, inv, pos);
    }

    public static void open(ServerPlayer sp, BlockPos pos) {
        sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new SlotMenu(id, inv, pos), Component.translatable("container.cobblecasino.slot")),
                buf -> {});
        if (sp.containerMenu instanceof SlotMenu m) {
            m.ok("판돈을 고르고 레버를 당기세요");
            m.sync();
        }
    }

    @Override
    private boolean vvip() {
        if (vvip == null) {
            vvip = com.snolred.cobblecasino.game.Vvip.inRoom(player.level(), pos);
            if (vvip) bet = SlotGame.VVIP_BETS[0];
        }
        return vvip;
    }

    private long[] bets() {
        return SlotGame.bets(vvip());
    }

    @Override
    public void handle(ServerPlayer sp, int action, long amount, String text) {
        BankData d = bank();
        long max = Wager.maxBet(d, sp);
        boolean vv = vvip();
        if (vv && action != A_FREE) {
            String vb = com.snolred.cobblecasino.game.Vvip.blocked(sp);
            if (vb != null) {
                fail(vb);
                return;
            }
        }
        if (action == A_BET) {
            boolean valid = false;
            for (long b : bets()) valid |= b == amount;
            if (!valid) return;
            if (amount > max) {
                fail("지금 등급은 한 판에 " + fmt(max) + "칩까지예요");
                return;
            }
            bet = amount;
            allIn = false;
            ok("판돈 " + fmt(bet) + "칩");
            return;
        }
        if (action == A_ALLIN) {
            allIn = !allIn;
            if (allIn) {
                long room = Wager.allInRoom(sp, max, 0);
                if (room <= 0) {
                    allIn = false;
                    fail(Wager.allInBlocked(sp, max, 0));
                    return;
                }
                sound(SoundEvents.ANVIL_PLACE, 0.7F);
                ok("올인 준비! 다음 한 판에 " + fmt(room) + "칩을 걸어요" + (room < Wager.available(sp) ? " (한 판 최대)" : ""));
            } else ok("올인을 풀었어요. 판돈 " + fmt(bet) + "칩");
            return;
        }
        if (action != A_SPIN && action != A_FREE) return;
        long now = sp.level().getGameTime();
        if (now - lastSpin < COOLDOWN) return;
        boolean free = action == A_FREE;
        if (free && com.snolred.cobblecasino.game.Perks.freeSpinsLeft(sp) <= 0) {
            fail("오늘 무료 스핀을 다 썼어요");
            return;
        }
        long saveBet = bet;
        boolean goAll = allIn && !free;
        if (goAll) {
            long room = Wager.allInRoom(sp, max, 0);
            if (room <= 0) {
                allIn = false;
                fail(Wager.allInBlocked(sp, max, 0));
                buzz();
                return;
            }
            bet = room;
            com.snolred.cobblecasino.game.AllIn.intend(sp);
        }
        if (free) bet = SlotGame.BETS[0];
        if (bet > max) bet = bets()[0];
        Wager.Stake stake = free ? new Wager.Stake(0, 0) : Wager.take(sp, bet);
        if (stake == null) {
            fail("칩이 모자라요. 판돈을 줄이거나 환전소에서 칩을 바꿔 오세요");
            buzz();
            return;
        }
        if (free) com.snolred.cobblecasino.game.Perks.use(sp, com.snolred.cobblecasino.game.Perks.FREE_SPIN);
        lastSpin = now;
        if (!free) Wager.feedJackpot(d, bet);
        var rnd = Wager.RNG;
        int[] r = {SlotGame.roll(rnd), SlotGame.roll(rnd), SlotGame.roll(rnd)};
        SlotGame.Result res = SlotGame.evaluate(r);
        long pay = bet * res.mult();
        long jp = 0;
        if (res.jackpot()) {
            jp = Wager.hitJackpot(d, (double) bet / SlotGame.JACKPOT_FULL_BET);
            pay += jp;
        }
        Wager.pay(sp, stake, pay);
        if (jp > 0) com.snolred.cobblecasino.game.Progress.unlock(sp, "jackpot");
        String detail = SlotGame.NAME[r[0]] + "/" + SlotGame.NAME[r[1]] + "/" + SlotGame.NAME[r[2]] + (jp > 0 ? " 잭팟 " + jp : "");
        if (free) {
            // 무료 스핀: 판돈 없이 돌리고, 나온 칩은 하우스가 새로 내준다 (경제 로그에 유입으로)
            BankData bd = BankData.get(sp.level().getServer());
            if (pay > 0) bd.mint(day(), pay);
            bd.record(day(), sp.getName().getString(), "슬롯 무료 스핀", 0, pay, detail);
        } else {
            Wager.settle(sp, vv ? "VVIP 슬롯" : "슬롯", bet, pay, detail);
        }
        reels = r;
        mult = res.mult();
        payout = pay;
        jackpotWon = jp;
        creeper = res.creeper();
        jackpot = res.jackpot();
        spinId++;
        if (pos != null && sp.level() instanceof ServerLevel slv) com.snolred.cobblecasino.block.Spinning.spin(slv, pos, 46);
        sound(SoundEvents.LEVER_CLICK, 0.8F);
        if (creeper) sound(SoundEvents.CREEPER_PRIMED, 1.0F);
        if (jackpot && sp.level() instanceof ServerLevel sl) {
            BlockPos at = pos != null ? pos.above() : sp.blockPosition().above();
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 60, 0.6, 0.8, 0.6, 0.4);
            sl.sendParticles(ParticleTypes.FIREWORK, at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5, 40, 0.5, 0.5, 0.5, 0.2);
            sl.getServer().getPlayerList().broadcastSystemMessage(Component.literal("🎰 " + sp.getName().getString() + " 님이 슬롯 잭팟 " + fmt(jp)
                    + "칩을 터뜨렸어요!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        }
        long spent = free ? 0 : bet;
        if (free || goAll) bet = saveBet;
        if (goAll) allIn = false;
        if (vv && !free) com.snolred.cobblecasino.game.Progress.unlock(sp, "vvip_room");
        if (free && pay > 0) {
            ok("무료 스핀 " + res.label() + " → " + fmt(pay) + "칩 (더러운 칩)");
        } else if (free) {
            message = "무료 스핀: " + res.label();
            messageColor = 2;
        } else if (pay > spent) {
            ok(res.label() + " → " + fmt(pay) + "칩 (이익 " + fmt(pay - spent) + "칩은 더러운 칩)");
        } else if (pay == spent) {
            ok(res.label() + " → " + fmt(pay) + "칩");
        } else {
            message = res.label();
            messageColor = creeper ? 1 : 2;
        }
    }

    @Override
    protected void write(CompoundTag t) {
        BankData d = bank();
        t.putBoolean("vvip", vvip());
        t.putBoolean("allin", allIn);
        t.putLong("bet", bet);
        for (int i = 0; i < 3; i++) t.putInt("r" + i, reels[i]);
        t.putInt("spin", spinId);
        t.putInt("mult", mult);
        t.putLong("payout", payout);
        t.putLong("jp_won", jackpotWon);
        t.putBoolean("creeper", creeper);
        t.putBoolean("jackpot", jackpot);
        t.putLong("pot", Wager.jackpot(d));
        t.putLong("clean", Chips.cleanOn(player));
        t.putLong("dirty", Chips.dirtyOn(player));
        t.putLong("max", Wager.maxBet(d, player));
        t.putInt("free", com.snolred.cobblecasino.game.Perks.freeSpinsLeft(player));
    }
}
