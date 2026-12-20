package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.CasinoConfig;
import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.bank.GameTime;
import com.snolred.cobblecasino.entity.CollectorEntity;
import com.snolred.cobblecasino.registry.ModEntities;
import com.snolred.cobblecasino.world.CasinoState;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;

/**
 * 사채 (뒷골목 사채 사무소). 심사 없이, 연체 중이어도 빌려준다. 최대 100,000칩, 게임 3일, 이자 30%.
 * 더러운 칩으로도 갚을 수 있고, 다른 사람이 대신 갚아 줄 수도 있다.
 * 기한을 넘기면 밤마다 수금꾼이 나타나 쫓아온다. 하루 더 밀릴 때마다 한 단계 세지고 수가 늘며, 3단계부터는 네더 · 엔드까지 따라온다.
 * 수금꾼을 잡으면 그날 밤은 넘기지만 빚에 위약금 10%가 붙고 다음에 더 센 수금꾼이 온다.
 * 수금꾼에게 죽으면 들고 있던 칩과 계좌에서 빚만큼 먼저 회수한다.
 */
public final class Sharks {
    private Sharks() {}

    public record Result(boolean ok, String msg) {}

    /** 사채업자 수표 발행인 (사람 계좌가 아니라 지급 정지를 할 수 없다) */
    public static final UUID SHARK_ID = new UUID(0L, 0x5A4C5A4CL);
    /** 빌린 돈 중 칩으로 주는 최대 (나머지는 수표) */
    public static final long CHIP_PART = 100_000;

    public static long daysLate(MinecraftServer server, CasinoState.Shark s) {
        return GameTime.day(server) - s.dueDay;
    }

    public static int stage(MinecraftServer server, CasinoState.Shark s) {
        long late = daysLate(server, s);
        if (late <= 0) return 0;
        // 0.10.0: 단계 제한 없음 (연체 하루 + 수금꾼을 쓰러뜨린 수만큼 계속 오른다)
        return (int) Math.min(1_000_000, late + s.kills);
    }

    public static Result borrow(ServerPlayer sp, long amount) {
        MinecraftServer server = sp.level().getServer();
        CasinoState cs = CasinoState.get(server);
        long day = GameTime.day(server);
        if (amount <= 0) return new Result(false, "얼마나 필요해?");
        CasinoState.Shark s = cs.sharks.get(sp.getUUID());
        long owedNow = s == null ? 0 : s.owed;
        // 0.10.0: 사채는 한도 없음 (숫자가 넘치지 않게만 막는다)
        if (amount > 1_000_000_000_000_000L) return new Result(false, "그런 숫자는 세지도 못해");
        long add = amount + Math.round(amount * CasinoConfig.SHARK_RATE.get());
        if (owedNow > Long.MAX_VALUE / 4 - add) return new Result(false, "이미 빚이 산더미야. 좀 갚고 와");
        if (s == null) {
            s = new CasinoState.Shark();
            s.takenDay = day;
            s.dueDay = day + CasinoConfig.SHARK_DAYS.get();
            cs.sharks.put(sp.getUUID(), s);
        }
        s.owed += add;
        s.name = sp.getName().getString();
        cs.setDirty();
        // 많이 빌리면 칩은 10만까지만 주고 나머지는 사채 명의 수표로 (가방이 칩으로 넘치지 않게)
        long chips = Math.min(amount, CHIP_PART);
        Chips.give(sp, chips, false);
        BankData bd = BankData.get(server);
        if (amount > chips) {
            BankData.Check c = bd.newCheck(SHARK_ID, "코블 사채", amount - chips, day);
            Chips.giveStack(sp, com.snolred.cobblecasino.item.CheckItem.create(com.snolred.cobblecasino.registry.ModItems.CHECK.get(), c.serial,
                    amount - chips, "코블 사채"));
        }
        bd.mint(day, amount);
        Progress.unlock(sp, "shark_borrow");
        if (amount >= 1_000_000) Progress.unlock(sp, "shark_big");
        return new Result(true, GameTime.fmt(amount) + "칩. 게임 " + (s.dueDay + 1) + "일까지 " + GameTime.fmt(s.owed) + "칩 가져와. 늦으면… 사람 보낸다");
    }

    /** who 의 빚을 sp 가 칩으로 갚는다 (더러운 칩부터). who == null 이면 내 빚 */
    public static Result repay(ServerPlayer sp, UUID who, long amount) {
        MinecraftServer server = sp.level().getServer();
        CasinoState cs = CasinoState.get(server);
        CasinoState.Shark s = cs.sharks.get(who);
        if (s == null || s.owed <= 0) return new Result(false, who.equals(sp.getUUID()) ? "갚을 빚이 없잖아" : "그 사람은 빚이 없어");
        long pay = Math.min(amount <= 0 ? s.owed : amount, s.owed);
        long have = Wager.available(sp);
        if (have <= 0) return new Result(false, "칩을 가져와. 더러운 칩도 받아");
        pay = Math.min(pay, have);
        if (Wager.take(sp, pay) == null) return new Result(false, "칩이 모자라");
        long day = GameTime.day(server);
        BankData.get(server).burn(day, pay);
        s.owed -= pay;
        cs.setDirty();
        boolean self = who.equals(sp.getUUID());
        if (s.owed <= 0) {
            cs.sharks.remove(who);
            clearCollectors(server, who);
            ServerPlayer debtor = server.getPlayerList().getPlayer(who);
            if (!self && debtor != null) {
                debtor.sendSystemMessage(Component.literal("💼 " + sp.getName().getString() + " 님이 사채를 대신 다 갚아 줬어요. 수금꾼이 물러가요").withStyle(ChatFormatting.GREEN));
            }
            return new Result(true, "깔끔하네. 다 갚았어" + (self ? "" : " (" + s.name + " 님 몫)"));
        }
        ServerPlayer debtor = server.getPlayerList().getPlayer(who);
        if (!self && debtor != null) {
            debtor.sendSystemMessage(Component.literal("💼 " + sp.getName().getString() + " 님이 사채 " + GameTime.fmt(pay) + "칩을 대신 갚아 줬어요 (남은 빚 "
                    + GameTime.fmt(s.owed) + "칩)").withStyle(ChatFormatting.GREEN));
        }
        return new Result(true, GameTime.fmt(pay) + "칩 받았어. 남은 건 " + GameTime.fmt(s.owed) + "칩");
    }

    public static void clearCollectors(MinecraftServer server, UUID debtor) {
        for (ServerLevel level : server.getAllLevels()) {
            for (CollectorEntity c : level.getEntities(ModEntities.COLLECTOR.get(), e -> debtor.equals(e.debtor()))) c.discard();
        }
    }

    /** 수금꾼을 잡았을 때: 위약금 10%, 다음은 더 센 수금꾼 */
    public static void collectorKilled(MinecraftServer server, CollectorEntity c) {
        UUID d = c.debtor();
        if (d == null) return;
        CasinoState cs = CasinoState.get(server);
        CasinoState.Shark s = cs.sharks.get(d);
        if (s == null) return;
        long fine = Math.round(s.owed * CasinoConfig.SHARK_PENALTY.get());
        s.owed += fine;
        s.kills++;
        cs.setDirty();
        ServerPlayer p = server.getPlayerList().getPlayer(d);
        if (p != null) {
            p.sendSystemMessage(Component.literal("💼 수금꾼을 쓰러뜨렸지만 사채업자가 위약금 " + GameTime.fmt(fine) + "칩을 붙였어요 (빚 "
                    + GameTime.fmt(s.owed) + "칩). 다음엔 더 센 놈이 와요").withStyle(ChatFormatting.DARK_RED));
        }
    }

    /** 수금꾼에게 죽었을 때: 들고 있던 칩, 그다음 계좌에서 빚만큼 회수 */
    public static void debtorKilled(ServerPlayer p) {
        MinecraftServer server = p.level().getServer();
        CasinoState cs = CasinoState.get(server);
        CasinoState.Shark s = cs.sharks.get(p.getUUID());
        if (s == null) return;
        long day = GameTime.day(server);
        long fromChips = Math.min(s.owed, Wager.available(p));
        if (fromChips > 0 && Wager.take(p, fromChips) != null) s.owed -= fromChips;
        else fromChips = 0;
        long fromBank = 0;
        BankData d = BankData.get(server);
        BankData.Account a = d.accounts.get(p.getUUID());
        if (s.owed > 0 && a != null && a.balance > 0) {
            fromBank = Math.min(s.owed, a.balance);
            d.change(a, -fromBank, day, "사채 회수", "수금꾼");
            s.owed -= fromBank;
        }
        d.burn(day, fromChips + fromBank);
        p.sendSystemMessage(Component.literal("💼 수금꾼이 칩 " + GameTime.fmt(fromChips) + "칩과 계좌 " + GameTime.fmt(fromBank) + "칩을 회수해 갔어요"
                + (s.owed > 0 ? " (남은 빚 " + GameTime.fmt(s.owed) + "칩)" : ". 빚이 끝났어요")).withStyle(ChatFormatting.DARK_RED));
        if (s.owed <= 0) {
            cs.sharks.remove(p.getUUID());
            clearCollectors(server, p.getUUID());
        }
        cs.setDirty();
    }

    /** 플레이어마다 가끔 불림: 연체자에게 수금꾼을 보낸다 */
    public static void tick(ServerPlayer p) {
        if (!CasinoConfig.COLLECTORS.get() || p.isCreative() || p.isSpectator()) return;
        MinecraftServer server = p.level().getServer();
        CasinoState cs = CasinoState.get(server);
        CasinoState.Shark s = cs.sharks.get(p.getUUID());
        if (s == null || s.owed <= 0) return;
        long day = GameTime.day(server);
        int stage = stage(server, s);
        if (stage <= 0 || s.lastSpawnDay == day) return;
        ServerLevel level = (ServerLevel) p.level();
        boolean overworld = level.dimension() == Level.OVERWORLD;
        if (overworld && !GameTime.night(server)) return;
        if (!overworld && stage < 3) return;
        // 로열 카드: 한 번의 빚에 1번 하루 늦게 온다
        if (!s.royalUsed && Perks.has(p, 9) && daysLate(server, s) == 1) {
            s.royalUsed = true;
            s.lastSpawnDay = day;
            cs.setDirty();
            p.sendSystemMessage(Component.literal("👑 로열 카드 덕에 사채업자가 하루 더 기다려 주기로 했어요").withStyle(ChatFormatting.GOLD));
            return;
        }
        int count = Math.min(4, 1 + (stage - 1) / 2);
        int made = 0;
        for (int i = 0; i < count; i++) if (spawnNear(level, p, stage)) made++;
        if (made == 0) return;
        s.lastSpawnDay = day;
        cs.setDirty();
        level.playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.2F, 1.2F);
        p.sendSystemMessage(Component.literal("💼 사채 기한이 " + daysLate(server, s) + "일 지났어요. 수금꾼 " + made + "명이 찾아왔어요 (" + stage
                + "단계). 빚 " + GameTime.fmt(s.owed) + "칩을 다 갚으면 물러가요").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
    }

    private static boolean spawnNear(ServerLevel level, ServerPlayer p, int stage) {
        var r = p.getRandom();
        for (int tries = 0; tries < 24; tries++) {
            double a = r.nextDouble() * Math.PI * 2;
            double dist = 10 + r.nextDouble() * 8;
            int x = (int) Math.floor(p.getX() + Math.cos(a) * dist), z = (int) Math.floor(p.getZ() + Math.sin(a) * dist);
            for (int dy = 4; dy >= -6; dy--) {
                BlockPos at = BlockPos.containing(x, p.getY() + dy, z);
                if (!level.isLoaded(at)) break;
                if (level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP) && level.getBlockState(at).isAir() && level.getBlockState(at.above()).isAir()) {
                    CollectorEntity c = ModEntities.COLLECTOR.get().create(level, EntitySpawnReason.EVENT);
                    if (c == null) return false;
                    c.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.nextFloat() * 360F, 0F);
                    c.setup(p, stage);
                    level.addFreshEntity(c);
                    return true;
                }
            }
        }
        return false;
    }
}
