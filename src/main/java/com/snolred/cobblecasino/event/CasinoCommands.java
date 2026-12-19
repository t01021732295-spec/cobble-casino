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

/** 관리자 명령어: /casino economy · /bank unlock 이름 · /bank audit 이름, 누구나: /bank balance */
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
                    return 1;
                }))
                .then(Commands.literal("uitest").then(Commands.argument("what", StringArgumentType.word()).executes(ctx -> uitest(ctx.getSource(),
                        StringArgumentType.getString(ctx, "what"))))));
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

    /** 시험용: 화면을 바로 연다 (관리자). setup = 계좌 + 카드(비밀번호 1234) + 칩 · 수표 · 더러운 칩 */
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
            default -> {
                say(src, "setup · atm · bank · exchange · laundry · vault", ChatFormatting.GRAY);
                return 0;
            }
        }
        return 1;
    }

    private static void say(CommandSourceStack src, String s, ChatFormatting c) {
        src.sendSuccess(() -> Component.literal(s).withStyle(c), false);
    }
}
