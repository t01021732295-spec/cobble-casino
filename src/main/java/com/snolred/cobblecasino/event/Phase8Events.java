package com.snolred.cobblecasino.event;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.snolred.cobblecasino.game.Business;
import com.snolred.cobblecasino.game.Happenings;
import com.snolred.cobblecasino.game.Progress;
import com.snolred.cobblecasino.registry.ModItems;
import com.snolred.cobblecasino.world.ProgressData;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** 0.8.0 이벤트: 랜덤 사건 시계 · 내 카지노 장부 · 사건 몹 처치 · 음료 업적 · 명령어 (/casino event, /cc) */
public final class Phase8Events {
    private Phase8Events() {}

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent event) {
        Happenings.reset();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        var server = event.getServer();
        int t = server.getTickCount();
        if (t % 20 == 11) Happenings.tick(server);
        if (t % 1200 == 613) Business.tick(server);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (event.getSource().getEntity() instanceof ServerPlayer sp) Happenings.onKilled(event.getEntity(), sp);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel && Happenings.stale(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDrink(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        var item = event.getItem().getItem();
        boolean drink = false;
        for (var d : ModItems.DRINKS.values()) if (d.get() == item) drink = true;
        if (!drink) return;
        ProgressData.P r = Progress.me(sp);
        r.drinks++;
        ProgressData.get(sp.level().getServer()).setDirty();
        if (r.drinks >= 10) Progress.unlock(sp, "drinks10");
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        var dis = event.getDispatcher();
        dis.register(Commands.literal("casino")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("event")
                        .then(Commands.literal("raid").executes(ctx -> ev(ctx.getSource(), Happenings.RAID)))
                        .then(Commands.literal("runner").executes(ctx -> ev(ctx.getSource(), Happenings.RUNNER)))
                        .then(Commands.literal("vault").executes(ctx -> ev(ctx.getSource(), Happenings.VAULT)))
                        .then(Commands.literal("happy").executes(ctx -> ev(ctx.getSource(), Happenings.HAPPY)))
                        .then(Commands.literal("stop").executes(ctx -> {
                            Happenings.end(ctx.getSource().getServer());
                            say(ctx.getSource(), "사건을 끝냈어요 (EVENT_STOP_OK)", ChatFormatting.GRAY);
                            return 1;
                        }))
                        .then(Commands.literal("auto")
                                .then(Commands.literal("on").executes(ctx -> auto(ctx.getSource(), true)))
                                .then(Commands.literal("off").executes(ctx -> auto(ctx.getSource(), false)))))
                .then(Commands.literal("ui8").then(Commands.argument("what", StringArgumentType.word())
                        .executes(ctx -> ui8(ctx.getSource(), StringArgumentType.getString(ctx, "what"))))));
        dis.register(Commands.literal("challenge")
                .executes(ctx -> {
                    var sp = ctx.getSource().getPlayerOrException();
                    com.snolred.cobblecasino.menu.ChallengeMenu.open(sp);
                    return 1;
                })
                .then(Commands.literal("start").executes(ctx -> challenge(ctx.getSource(), true)))
                .then(Commands.literal("giveup").executes(ctx -> challenge(ctx.getSource(), false))));
        dis.register(Commands.literal("cc").executes(ctx -> {
            com.snolred.cobblecasino.menu.PassportMenu.open(ctx.getSource().getPlayerOrException(), null, 0);
            return 1;
        }));
    }

    /** /challenge start · giveup (누구나) */
    private static int challenge(CommandSourceStack src, boolean start) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var sp = src.getPlayerOrException();
        String r = start ? com.snolred.cobblecasino.game.Challenge.start(sp) : com.snolred.cobblecasino.game.Challenge.giveUp(sp);
        boolean bad = r.startsWith("!");
        say(src, (bad ? r.substring(1) : "🏁 " + r) + (bad ? "" : start ? " (CHALLENGE_START_OK)" : " (CHALLENGE_END_OK)"), bad ? ChatFormatting.RED : ChatFormatting.GOLD);
        return bad ? 0 : 1;
    }

    private static int ev(CommandSourceStack src, int k) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        String r = Happenings.start(src.getServer(), k, src.getPlayerOrException());
        boolean bad = r.startsWith("!");
        say(src, (bad ? r.substring(1) : r) + (bad ? "" : " (EVENT_OK)"), bad ? ChatFormatting.RED : ChatFormatting.GOLD);
        return bad ? 0 : 1;
    }

    private static int auto(CommandSourceStack src, boolean on) {
        var d = ProgressData.get(src.getServer());
        d.eventsAuto = on;
        d.setDirty();
        say(src, "랜덤 사건 자동 발생 " + (on ? "켜짐" : "꺼짐"), ChatFormatting.GRAY);
        return 1;
    }

    /** 시험용: 0.8.0 새 화면을 바로 연다 */
    private static int ui8(CommandSourceStack src, String what) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var sp = src.getPlayerOrException();
        var pos = sp.blockPosition();
        switch (what) {
            case "baccarat" -> com.snolred.cobblecasino.menu.TableGameMenu.open(sp, pos, com.snolred.cobblecasino.game.TableGames.BACCARAT);
            case "dragon" -> com.snolred.cobblecasino.menu.TableGameMenu.open(sp, pos, com.snolred.cobblecasino.game.TableGames.DRAGON_TIGER);
            case "wheel" -> com.snolred.cobblecasino.menu.TableGameMenu.open(sp, pos, com.snolred.cobblecasino.game.TableGames.BIG_WHEEL);
            case "wheel2" -> {
                // 2층처럼 피에레트가 맡은 빅 휠: 발밑 한 칸 앞에 빅 휠을 놓고 피에레트를 세운 뒤 연다
                var at = pos.relative(sp.getDirection());
                sp.level().setBlockAndUpdate(at, com.snolred.cobblecasino.registry.ModBlocks.BIG_WHEEL.get().defaultBlockState());
                com.snolred.cobblecasino.entity.PierretteEntity.spawn(sp.level(), at);
                com.snolred.cobblecasino.menu.TableGameMenu.open(sp, at, com.snolred.cobblecasino.game.TableGames.BIG_WHEEL);
            }
            case "drink" -> com.snolred.cobblecasino.menu.DrinkMenu.opener(com.snolred.cobblecasino.game.Drinks.MACHINE).accept(sp, pos);
            case "bar" -> com.snolred.cobblecasino.menu.DrinkMenu.opener(com.snolred.cobblecasino.game.Drinks.BAR).accept(sp, pos);
            case "pass" -> com.snolred.cobblecasino.menu.PassportMenu.open(sp, pos, 0);
            case "ach" -> com.snolred.cobblecasino.menu.PassportMenu.open(sp, pos, 1);
            case "tier" -> com.snolred.cobblecasino.menu.PassportMenu.open(sp, pos, 2);
            case "office" -> {
                var op = pos.north(2);
                sp.level().setBlock(op, com.snolred.cobblecasino.registry.ModBlocks.CASINO_OFFICE.get().defaultBlockState(), 3);
                Business.place((ServerLevel) sp.level(), op, sp);
                com.snolred.cobblecasino.menu.OfficeMenu.open(sp, op);
            }
            case "spin" -> {
                // 시험: 주변 슬롯 · 룰렛 · 빅 휠을 10초 동안 돌려 본다
                int n = 0;
                for (BlockPos p : BlockPos.betweenClosed(pos.offset(-8, -2, -8), pos.offset(8, 3, 8))) {
                    var st = sp.level().getBlockState(p);
                    if (st.hasProperty(com.snolred.cobblecasino.block.Spinning.SPIN) && !st.getValue(com.snolred.cobblecasino.block.Spinning.SPIN)) {
                        com.snolred.cobblecasino.block.Spinning.spin((ServerLevel) sp.level(), p.immutable(), 200);
                        n++;
                    }
                }
                say(src, "SPIN_OK " + n, ChatFormatting.GRAY);
            }
            case "rose" -> {
                var tp = pos.north(3);
                var st = com.snolred.cobblecasino.registry.ModBlocks.BACCARAT_TABLE.get().defaultBlockState()
                        .setValue(com.snolred.cobblecasino.block.TwoPartBlock.FACING, net.minecraft.core.Direction.SOUTH);
                sp.level().setBlock(tp, st, 3);
                com.snolred.cobblecasino.entity.RoseEntity.spawn((ServerLevel) sp.level(), tp);
                say(src, "ROSE_SPAWN_OK", ChatFormatting.GRAY);
            }
            case "hilo" -> com.snolred.cobblecasino.menu.StreakMenu.open(sp, pos, com.snolred.cobblecasino.menu.StreakMenu.HILO);
            case "double" -> com.snolred.cobblecasino.menu.StreakMenu.open(sp, pos, com.snolred.cobblecasino.menu.StreakMenu.DOUBLE);
            case "endless" -> com.snolred.cobblecasino.menu.EndlessMenu.open(sp, pos);
            case "challenge" -> com.snolred.cobblecasino.menu.ChallengeMenu.open(sp);
            case "giant" -> {
                // 시험: 가까운 큰 룰렛 기둥을 찾아 바닥 휠 공을 돌린다
                for (BlockPos p : BlockPos.betweenClosed(pos.offset(-14, -4, -14), pos.offset(14, 4, 14))) {
                    if (sp.level().getBlockState(p).is(com.snolred.cobblecasino.registry.ModBlocks.GIANT_ROULETTE_HUB.get())) {
                        com.snolred.cobblecasino.game.GiantWheel.spin((ServerLevel) sp.level(), p.immutable(), 17);
                        say(src, "GIANT_OK", ChatFormatting.GRAY);
                        return 1;
                    }
                }
                say(src, "GIANT_NONE", ChatFormatting.RED);
                return 0;
            }
            case "beasts" -> {
                // 시험: 투기장 몹 10종 + 끌려온 채무자를 앞에 한 줄로 세운다
                var level = (ServerLevel) sp.level();
                int n = com.snolred.cobblecasino.registry.ModEntities.BEASTS.size();
                for (int i = 0; i <= n; i++) {
                    var type = i < n ? com.snolred.cobblecasino.registry.ModEntities.BEASTS.get(i).get() : com.snolred.cobblecasino.registry.ModEntities.RUNNER.get();
                    String name = i < n ? com.snolred.cobblecasino.game.Beasts.ALL.get(i).ko() : "끌려온 채무자";
                    double x = pos.getX() + 0.5 + (i - n / 2.0) * 1.8, z = pos.getZ() - 5.5;
                    com.snolred.cobblecasino.game.Shows.spawn(level, type, x, pos.getY(), z, 0F, name);
                }
                say(src, "BEASTS_OK", ChatFormatting.GRAY);
            }
            default -> {
                say(src, "baccarat · dragon · wheel · drink · bar · pass · ach · tier · office · rose · hilo · double · endless · challenge · giant · beasts", ChatFormatting.GRAY);
                return 0;
            }
        }
        return 1;
    }

    private static void say(CommandSourceStack src, String msg, ChatFormatting c) {
        src.sendSuccess(() -> Component.literal(msg).withStyle(c), true);
    }

    /** 새 블록 · 음료를 바닐라 크리에이티브 탭에도 넣는다 */
    public static void onCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        var key = event.getTabKey();
        if (key == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            for (var it : new net.minecraft.world.level.ItemLike[]{ModItems.BACCARAT_TABLE.get(), ModItems.DRAGON_TIGER_TABLE.get(), ModItems.BIG_WHEEL.get(),
                    ModItems.DRINK_MACHINE.get(), ModItems.COFFEE_MACHINE.get(), ModItems.BAR_COUNTER.get(), ModItems.HALL_OF_FAME.get(),
                    ModItems.CASINO_OFFICE.get()}) event.accept(it);
        } else if (key == CreativeModeTabs.BUILDING_BLOCKS) {
            for (var it : new net.minecraft.world.level.ItemLike[]{ModItems.HIGHROLLER_CURTAIN.get(), ModItems.VELVET_ROPE.get(), ModItems.POTTED_PALM.get(),
                    ModItems.SECURITY_CAMERA.get(), ModItems.CHIP_STACK.get(), ModItems.COCKTAIL_TABLE.get(), ModItems.GRAND_PIANO.get(),
                    ModItems.STAGE_LIGHT.get(), ModItems.CHAMPAGNE_TOWER.get(), ModItems.BLACK_DIAMOND_TROPHY.get()}) event.accept(it);
        } else if (key == CreativeModeTabs.FOOD_AND_DRINKS) {
            ModItems.DRINKS.values().forEach(d -> event.accept(d.get()));
        }
    }
}
