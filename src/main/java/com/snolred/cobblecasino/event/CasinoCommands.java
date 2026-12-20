package com.snolred.cobblecasino.event;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.bank.GameTime;
import com.snolred.cobblecasino.bank.Rates;
import com.snolred.cobblecasino.item.BankCardItem;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** 관리자 명령어: /casino economy · /casino log [건수] · /bank unlock 이름 · /bank audit 이름, 누구나: /bank balance */
public final class CasinoCommands {
    private CasinoCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var dis = event.getDispatcher();
        dis.register(Commands.literal("casino")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("economy").executes(ctx -> {
                    CommandSourceStack src = ctx.getSource();
                    var server = src.getServer();
                    BankData d = BankData.get(server);
                    long day = GameTime.day(server);
                    say(src, "── 코블 카지노 경제 (게임 " + (day + 1) + "일째) ──", ChatFormatting.GOLD);
                    say(src, "서버 칩 총량 " + GameTime.fmt(d.circulating()) + " (만든 " + GameTime.fmt(d.minted) + " · 없앤 " + GameTime.fmt(d.burned) + ")", ChatFormatting.WHITE);
                    say(src, "은행 예금 합계 " + GameTime.fmt(d.totalDeposits()) + " · 계좌 " + d.accounts.size() + "개 · 카드 " + d.cards.size() + "장", ChatFormatting.WHITE);
                    long[] today = d.daily.getOrDefault(day, new long[2]);
                    say(src, "오늘 유입 " + GameTime.fmt(today[0]) + " · 유출 " + GameTime.fmt(today[1]), ChatFormatting.WHITE);
                    Rates.refresh(server);
                    StringBuilder sb = new StringBuilder("환율 ");
                    for (int k = 0; k < Rates.KEYS.length; k++) {
                        sb.append(Rates.NAMES[k]).append(' ').append(Math.round(Rates.mul(d, Rates.KEYS[k]) * 100)).append("% ");
                    }
                    say(src, sb.toString(), ChatFormatting.GRAY);
                    long washing = 0;
                    for (BankData.Laundry l : d.laundry.values()) washing += l.payout;
                    say(src, "세탁 중 " + d.laundry.size() + "명 · 찾아갈 칩 " + GameTime.fmt(washing), ChatFormatting.GRAY);
                    say(src, "공유 잭팟 " + GameTime.fmt(com.snolred.cobblecasino.game.Wager.jackpot(d)) + " · 잃은 칩 금고 "
                            + GameTime.fmt(d.lostVault100 / 100) + " · 게임 기록 " + d.games.size() + "건", ChatFormatting.GRAY);
                    return 1;
                }))
                .then(Commands.literal("rtp").executes(ctx -> rtp(ctx.getSource())))
                .then(Commands.literal("lotto").then(Commands.literal("draw").executes(ctx -> {
                    say(ctx.getSource(), "🎟 " + com.snolred.cobblecasino.game.Lotto.draw(ctx.getSource().getServer()), ChatFormatting.GOLD);
                    return 1;
                })))
                .then(Commands.literal("gamblemode")
                        .executes(ctx -> gambleMode(ctx.getSource(), null))
                        .then(Commands.literal("on").executes(ctx -> gambleMode(ctx.getSource(), true)))
                        .then(Commands.literal("off").executes(ctx -> gambleMode(ctx.getSource(), false))))
                .then(Commands.literal("build").executes(ctx -> {
                    var sp = ctx.getSource().getPlayerOrException();
                    String r = com.snolred.cobblecasino.game.CasinoBuilder.build((net.minecraft.server.level.ServerLevel) sp.level(), sp.blockPosition(),
                            sp.getDirection());
                    say(ctx.getSource(), "🏛 " + r, ChatFormatting.GOLD);
                    return 1;
                }))
                .then(Commands.literal("perf").executes(ctx -> perf(ctx.getSource())))
                .then(Commands.literal("log").executes(ctx -> log(ctx.getSource(), 10))
                        .then(Commands.argument("count", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 50))
                                .executes(ctx -> log(ctx.getSource(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "count")))))
                .then(Commands.literal("uitest").then(Commands.argument("what", StringArgumentType.word()).executes(ctx -> uitest(ctx.getSource(),
                        StringArgumentType.getString(ctx, "what"))))));
        dis.register(Commands.literal("duel")
                .then(Commands.literal("accept").executes(ctx -> duel(ctx.getSource(), true)))
                .then(Commands.literal("deny").executes(ctx -> duel(ctx.getSource(), false))));
        dis.register(Commands.literal("bank")
                .then(Commands.literal("balance").executes(ctx -> {
                    var p = ctx.getSource().getPlayerOrException();
                    BankData d = BankData.get(ctx.getSource().getServer());
                    Optional<BankData.Account> a = d.account(p.getUUID());
                    if (a.isEmpty()) {
                        say(ctx.getSource(), "계좌가 없어요. 은행 창구에서 열어 주세요", ChatFormatting.RED);
                        return 0;
                    }
                    say(ctx.getSource(), "🏦 " + a.get().no + " · 잔액 " + GameTime.fmt(a.get().balance) + "칩 · 손에 든 칩 "
                            + GameTime.fmt(Chips.cleanOn(p)) + " (더러운 칩 " + GameTime.fmt(Chips.dirtyOn(p)) + ")", ChatFormatting.GREEN);
                    return 1;
                }))
                .then(Commands.literal("unlock").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", StringArgumentType.word()).executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "player");
                            BankData d = BankData.get(ctx.getSource().getServer());
                            Optional<BankData.Account> a = d.byName(name);
                            if (a.isEmpty() || a.get().card.isEmpty() || !d.cards.containsKey(a.get().card)) {
                                say(ctx.getSource(), name + " 님의 카드를 찾지 못했어요", ChatFormatting.RED);
                                return 0;
                            }
                            BankData.Card c = d.cards.get(a.get().card);
                            c.locked = false;
                            c.fails = 0;
                            d.setDirty();
                            say(ctx.getSource(), name + " 님의 카드 " + BankCardItem.pretty(c.no) + " 잠금을 풀었어요", ChatFormatting.GREEN);
                            return 1;
                        })))
                .then(Commands.literal("audit").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", StringArgumentType.word()).executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "player");
                            BankData d = BankData.get(ctx.getSource().getServer());
                            Optional<BankData.Account> a = d.byName(name);
                            if (a.isEmpty()) {
                                say(ctx.getSource(), name + " 님의 계좌가 없어요", ChatFormatting.RED);
                                return 0;
                            }
                            BankData.Account acc = a.get();
                            say(ctx.getSource(), "── " + acc.name + " · " + acc.no + " · 잔액 " + GameTime.fmt(acc.balance) + " ──", ChatFormatting.GOLD);
                            for (BankData.Entry e : d.history(acc.owner, 20)) {
                                say(ctx.getSource(), (e.day() + 1) + "일 " + e.kind() + " " + (e.amount() > 0 ? "+" : "") + GameTime.fmt(e.amount())
                                        + " → " + GameTime.fmt(e.after()) + (e.memo().isEmpty() ? "" : " (" + e.memo() + ")"), ChatFormatting.GRAY);
                            }
                            return 1;
                        }))));
    }

    private static int duel(CommandSourceStack src, boolean accept) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var sp = src.getPlayerOrException();
        String r = accept ? com.snolred.cobblecasino.game.Duels.accept(sp) : com.snolred.cobblecasino.game.Duels.deny(sp);
        say(src, r.startsWith("!") ? r.substring(1) : r, r.startsWith("!") ? ChatFormatting.RED : ChatFormatting.GOLD);
        return r.startsWith("!") ? 0 : 1;
    }

    private static int gambleMode(CommandSourceStack src, @org.jspecify.annotations.Nullable Boolean on) {
        var cs = com.snolred.cobblecasino.world.CasinoState.get(src.getServer());
        if (on != null) {
            cs.gambleMode = on;
            cs.setDirty();
        }
        say(src, "도박 전용 모드 " + (cs.gambleMode ? "켜짐: 처음 들어오면 시작 칩 " + GameTime.fmt(com.snolred.cobblecasino.game.GambleMode.START)
                + "칩, 칩이 " + GameTime.fmt(com.snolred.cobblecasino.game.GambleMode.BROKE) + " 아래면 하루 한 번 " + GameTime.fmt(com.snolred.cobblecasino.game.GambleMode.DAILY) + "칩"
                : "꺼짐: 칩은 자원 환전으로만 들어와요") + " (GAMBLE_MODE_" + (cs.gambleMode ? "ON" : "OFF") + ")", cs.gambleMode ? ChatFormatting.GREEN : ChatFormatting.GRAY);
        if (on != null && on) for (var p : src.getServer().getPlayerList().getPlayers()) com.snolred.cobblecasino.game.GambleMode.tick(p);
        return 1;
    }

    /** 시험용: 화면을 바로 연다 (관리자). setup = 계좌 + 카드(비밀번호 1234) + 칩 · 수표 · 더러운 칩 */
    /** 성능 점검: 서버 틱 시간, 주변 엔티티 수, 구역 안 몬스터 스폰 차단 횟수 */
    private static int perf(CommandSourceStack src) {
        var server = src.getServer();
        double ms = server.getAverageTickTimeNanos() / 1_000_000.0;
        int near = 0;
        if (src.getEntity() != null) {
            near = src.getLevel().getEntities((net.minecraft.world.entity.Entity) null, src.getEntity().getBoundingBox().inflate(48), e -> true).size();
        }
        String msg = String.format("PERF tick=%.2fms entities48=%d placementDenied=%d finalizeCancelled=%d",
                ms, near, CasinoEvents.placementDenied, CasinoEvents.finalizeCancelled);
        com.snolred.cobblecasino.CobbleCasino.LOGGER.info(msg);
        say(src, msg, ChatFormatting.GRAY);
        return 1;
    }

    private static int uitest(CommandSourceStack src, String what) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var sp = src.getPlayerOrException();
        var server = src.getServer();
        BankData d = BankData.get(server);
        long day = GameTime.day(server);
        var pos = sp.blockPosition();
        switch (what) {
            case "setup" -> {
                BankData.Account a = d.open(sp.getUUID(), sp.getName().getString(), day);
                if (a.balance < 50_000) d.change(a, 50_000 - a.balance, day, "시험 입금", "");
                BankData.Card c = d.issueCard(a, 1, "1234");
                sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                        BankCardItem.create(com.snolred.cobblecasino.registry.ModItems.card(1), c.no, sp.getUUID(), a.name));
                Chips.give(sp, 3_456, false);
                Chips.give(sp, 777, true);
                com.snolred.cobblecasino.bank.BankOps.issueCheck(sp, d, a, 10_000);
                say(src, "시험 준비: 계좌 " + a.no + " · 카드 " + BankCardItem.pretty(c.no) + " (비밀번호 1234)", ChatFormatting.GREEN);
            }
            case "atm" -> com.snolred.cobblecasino.menu.AtmMenu.openDirect(sp, pos);
            case "bank" -> com.snolred.cobblecasino.menu.BankMenu.open(sp, pos);
            case "exchange" -> com.snolred.cobblecasino.menu.ExchangeMenu.open(sp, pos);
            case "laundry" -> com.snolred.cobblecasino.menu.LaundryMenu.openDirect(sp, pos, false);
            case "slot" -> com.snolred.cobblecasino.menu.SlotMenu.open(sp, pos);
            case "roulette" -> com.snolred.cobblecasino.menu.RouletteMenu.open(sp, pos);
            case "prize" -> com.snolred.cobblecasino.menu.PrizeMenu.open(sp, pos);
            case "vault" -> {
                var vp = pos.north(2);
                sp.level().setBlock(vp, com.snolred.cobblecasino.registry.ModBlocks.CHIP_VAULT.get().defaultBlockState(), 3);
                if (sp.level().getBlockEntity(vp) instanceof com.snolred.cobblecasino.block.ChipVaultBlockEntity be) {
                    be.setOwner(sp);
                    be.items().setItem(0, new net.minecraft.world.item.ItemStack(com.snolred.cobblecasino.registry.ModItems.CHIPS.get(0).get(), 40));
                    be.items().setItem(1, new net.minecraft.world.item.ItemStack(com.snolred.cobblecasino.registry.ModItems.CHIPS.get(1).get(), 30));
                    be.items().setItem(2, new net.minecraft.world.item.ItemStack(com.snolred.cobblecasino.registry.ModItems.CHIPS.get(5).get(), 3));
                    com.snolred.cobblecasino.menu.VaultMenu.open(sp, be);
                }
            }
            case "dice" -> com.snolred.cobblecasino.menu.DiceMenu.open(sp, pos);
            case "blackjack", "poker" -> {
                var tp = pos.north(3);
                var level = sp.level();
                var st = com.snolred.cobblecasino.registry.ModBlocks.CARD_TABLE.get().defaultBlockState()
                        .setValue(com.snolred.cobblecasino.block.TwoPartBlock.FACING, net.minecraft.core.Direction.SOUTH);
                level.setBlock(tp, st, 3);
                level.setBlock(tp.relative(net.minecraft.core.Direction.SOUTH.getCounterClockWise()), st.setValue(com.snolred.cobblecasino.block.TwoPartBlock.EXTRA, true), 3);
                var sl = (net.minecraft.server.level.ServerLevel) level;
                if (what.equals("blackjack")) {
                    if (com.snolred.cobblecasino.menu.CardTables.dealer(sl, tp) == null) com.snolred.cobblecasino.menu.CardTables.callDealer(sp, tp);
                    com.snolred.cobblecasino.menu.BlackjackMenu.open(sp, tp);
                } else {
                    var dealer = com.snolred.cobblecasino.menu.CardTables.dealer(sl, tp);
                    if (dealer != null) dealer.discard();
                    com.snolred.cobblecasino.menu.PokerMenu.open(sp, tp);
                }
            }
            case "coin" -> com.snolred.cobblecasino.menu.CoinDuelMenu.open(sp, pos);
            case "vaultdoor" -> {
                if (d.lostVault100 < 100 * 1000) d.lostVault100 = 100L * 123_456;
                com.snolred.cobblecasino.menu.VaultDoorMenu.open(sp, pos);
            }
            case "shark" -> com.snolred.cobblecasino.menu.LoanSharkMenu.open(sp, pos);
            case "arms" -> com.snolred.cobblecasino.menu.ArmsMenu.open(sp, pos);
            case "crash", "race", "arena" -> {
                // 앞 4칸에 블록을 놓고 그 블록으로 연다 (레이스 · 투기장은 월드에 동물 · 몹이 나온다)
                var bp = pos.east(3).north(3);
                var block = what.equals("crash") ? com.snolred.cobblecasino.registry.ModBlocks.CRASH_LAUNCHER.get()
                        : what.equals("race") ? com.snolred.cobblecasino.registry.ModBlocks.RACE_GATE.get() : com.snolred.cobblecasino.registry.ModBlocks.ARENA_CAGE.get();
                sp.level().setBlock(bp, block.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING,
                        net.minecraft.core.Direction.SOUTH), 3);
                switch (what) {
                    case "crash" -> com.snolred.cobblecasino.menu.CrashMenu.open(sp, bp);
                    case "race" -> com.snolred.cobblecasino.menu.RaceMenu.open(sp, bp);
                    default -> com.snolred.cobblecasino.menu.ArenaMenu.open(sp, bp);
                }
            }
            case "lotto" -> com.snolred.cobblecasino.menu.LottoMenu.open(sp, pos);
            case "gacha" -> com.snolred.cobblecasino.menu.GachaMenu.open(sp, pos);
            case "ore" -> com.snolred.cobblecasino.menu.OreShopMenu.open(sp, pos);
            case "house" -> com.snolred.cobblecasino.menu.HouseMenu.open(sp, pos, "룰렛");
            case "vip" -> {
                BankData.Account a = d.open(sp.getUUID(), sp.getName().getString(), day);
                a.totalBet = Math.max(a.totalBet, com.snolred.cobblecasino.bank.Tiers.NEED[9]);
                d.setDirty();
                say(src, "시험: 블랙 다이아몬드 등급 (은행 창구에서 카드 등급 올리기)", ChatFormatting.GREEN);
            }
            case "collector" -> {
                var cs = com.snolred.cobblecasino.world.CasinoState.get(server);
                var s0 = new com.snolred.cobblecasino.world.CasinoState.Shark();
                s0.owed = 1300;
                s0.takenDay = day - 5;
                s0.dueDay = day - 2;
                s0.name = sp.getName().getString();
                cs.sharks.put(sp.getUUID(), s0);
                cs.setDirty();
                var c = com.snolred.cobblecasino.registry.ModEntities.COLLECTOR.get().create((net.minecraft.server.level.ServerLevel) sp.level(),
                        net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                if (c != null) {
                    c.snapTo(sp.getX() + 4, sp.getY(), sp.getZ(), 0F, 0F);
                    c.setup(sp, 3);
                    sp.level().addFreshEntity(c);
                }
                say(src, "시험: 사채 1,300칩 연체 + 수금꾼 3단계", ChatFormatting.GREEN);
            }
            default -> {
                say(src, "setup · atm · bank · exchange · laundry · vault · slot · roulette · prize · dice · blackjack · poker · coin · vaultdoor · shark · arms · house · vip · collector · crash · race · arena · lotto · gacha · ore",
                        ChatFormatting.GRAY);
                return 0;
            }
        }
        return 1;
    }

    /** 확률 점검: 슬롯 200만 번 · 룰렛 100만 번을 돌려 실제 환수율을 계산한다 (칩은 안 움직임) */
    private static int rtp(CommandSourceStack src) {
        var rnd = net.minecraft.util.RandomSource.create(12345L);
        long bet = 0, back = 0, hits = 0, dia3 = 0;
        for (int i = 0; i < 2_000_000; i++) {
            int[] r = {com.snolred.cobblecasino.game.SlotGame.roll(rnd), com.snolred.cobblecasino.game.SlotGame.roll(rnd),
                    com.snolred.cobblecasino.game.SlotGame.roll(rnd)};
            var res = com.snolred.cobblecasino.game.SlotGame.evaluate(r);
            bet += 10;
            back += 10L * res.mult();
            if (res.mult() > 0) hits++;
            if (res.jackpot()) dia3++;
        }
        say(src, String.format("RTP_SLOT %.2f%% (잭팟 적립 1%% 별도) · 당첨 %.1f%% · 다이아 3개 %d번", back * 100.0 / bet, hits * 100.0 / 2_000_000, dia3),
                ChatFormatting.AQUA);
        long rb = 0, rk = 0;
        for (int i = 0; i < 1_000_000; i++) {
            int n = rnd.nextInt(37);
            rb += 20;
            rk += 10L * com.snolred.cobblecasino.game.RouletteGame.mult("red", n) + 10L * com.snolred.cobblecasino.game.RouletteGame.mult("n17", n);
        }
        say(src, String.format("RTP_ROULETTE %.2f%%", rk * 100.0 / rb), ChatFormatting.AQUA);
        say(src, String.format("RTP_BLACKJACK %.2f%% (간단한 기본 전략, 40만 판)", com.snolred.cobblecasino.game.Blackjack.simulate(400_000, rnd) * 100),
                ChatFormatting.AQUA);
        // 대소 주사위: 216가지 결과로 정확히
        String[] keys = {"big", "small", "odd", "even", "triple", "d4"};
        StringBuilder sic = new StringBuilder("RTP_SICBO");
        for (String k : keys) {
            long back0 = 0;
            for (int[] o : com.snolred.cobblecasino.game.SicBo.RULES.outcomes()) back0 += com.snolred.cobblecasino.game.SicBo.mult(k, o);
            sic.append(String.format(" %s %.2f%%", k, back0 * 100.0 / 216));
        }
        say(src, sic.toString(), ChatFormatting.AQUA);
        // 홀덤 족보 점검
        var E = new Object() {
            int s(int... c) {
                return com.snolred.cobblecasino.game.PokerEval.score5(c);
            }
        };
        int royal = E.s(12, 11, 10, 9, 8), quads = E.s(0, 13, 26, 39, 5), full = E.s(0, 13, 26, 1, 14), flush = E.s(0, 2, 4, 6, 9),
                wheel = E.s(12, 13 + 0, 26 + 1, 39 + 2, 3), six = E.s(4, 13 + 3, 26 + 2, 39 + 1, 0), pair = E.s(0, 13, 2, 3, 4), high = E.s(0, 2, 4, 6, 22);
        boolean pe = royal > quads && quads > full && full > flush && flush > six && six > wheel && wheel > pair && pair > high
                && com.snolred.cobblecasino.game.PokerEval.category(royal).equals("스트레이트 플러시")
                && com.snolred.cobblecasino.game.PokerEval.category(wheel).equals("스트레이트");
        say(src, (pe ? "POKER_EVAL_OK" : "POKER_EVAL_BAD") + " " + royal + " " + quads + " " + wheel, pe ? ChatFormatting.GREEN : ChatFormatting.RED);
        long[] a = com.snolred.cobblecasino.game.Wager.split(new com.snolred.cobblecasino.game.Wager.Stake(30, 70), 200);
        long[] b = com.snolred.cobblecasino.game.Wager.split(new com.snolred.cobblecasino.game.Wager.Stake(30, 70), 50);
        boolean ok = a[0] == 30 && a[1] == 170 && b[0] == 30 && b[1] == 20;
        say(src, (ok ? "WAGER_SPLIT_OK" : "WAGER_SPLIT_BAD") + " " + a[0] + "/" + a[1] + " " + b[0] + "/" + b[1], ok ? ChatFormatting.GREEN : ChatFormatting.RED);
        // 0.6.0 게임
        double c2 = com.snolred.cobblecasino.game.Crash.simulate(2.0, 1_000_000, rnd), c10 = com.snolred.cobblecasino.game.Crash.simulate(10.0, 1_000_000, rnd);
        say(src, String.format("RTP_CRASH 2배 %.2f%% · 10배 %.2f%%", c2 * 100, c10 * 100), ChatFormatting.AQUA);
        double race = com.snolred.cobblecasino.game.Race.simulateRtp(600, rnd);
        say(src, String.format("RTP_RACE %.2f%% (혼자 걸 때)", race * 100), ChatFormatting.AQUA);
        String arena = com.snolred.cobblecasino.game.Arena.check(200_000, rnd);
        String scratch = com.snolred.cobblecasino.game.Scratch.check(500_000, rnd);
        String gacha = com.snolred.cobblecasino.game.Gacha.check(500_000, rnd);
        String ore = com.snolred.cobblecasino.game.MysteryOre.check(500_000, rnd);
        say(src, arena + " · " + scratch, ChatFormatting.AQUA);
        say(src, gacha + " · " + ore, ChatFormatting.AQUA);
        boolean newOk = c2 > 0.95 && c2 < 0.99 && c10 > 0.93 && c10 < 1.01 && race > 0.70 && race < 0.95 && arena.contains("SCRIPT_BAD 0") && scratch.contains("CARD_BAD 0");
        say(src, newOk ? "NEWGAMES_OK" : "NEWGAMES_BAD", newOk ? ChatFormatting.GREEN : ChatFormatting.RED);
        return 1;
    }

    /** 최근 게임 결과 (서버가 정한 결과 기록) */
    private static int log(CommandSourceStack src, int n) {
        BankData d = BankData.get(src.getServer());
        say(src, "── 최근 게임 기록 " + Math.min(n, d.games.size()) + "건 ──", ChatFormatting.GOLD);
        int i = 0;
        for (BankData.GameRec g : d.games) {
            if (i++ >= n) break;
            long net = g.payout() - g.bet();
            say(src, (g.day() + 1) + "일 " + g.player() + " · " + g.game() + " " + GameTime.fmt(g.bet()) + " → " + GameTime.fmt(g.payout())
                    + (g.game().equals("경품") ? "" : " (" + (net >= 0 ? "+" : "") + GameTime.fmt(net) + ")") + " · " + g.detail(),
                    net > 0 && !g.game().equals("경품") ? ChatFormatting.GREEN : ChatFormatting.GRAY);
        }
        return 1;
    }

    private static void say(CommandSourceStack src, String s, ChatFormatting c) {
        src.sendSuccess(() -> Component.literal(s).withStyle(c), false);
    }
}
