package com.snolred.cobblecasino.game;

import com.snolred.cobblecasino.bank.BankData;
import com.snolred.cobblecasino.bank.Chips;
import com.snolred.cobblecasino.bank.GameTime;
import com.snolred.cobblecasino.bank.Zones;
import com.snolred.cobblecasino.entity.RobberEntity;
import com.snolred.cobblecasino.entity.RunnerEntity;
import com.snolred.cobblecasino.registry.ModEntities;
import com.snolred.cobblecasino.world.ProgressData;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

/**
 * 0.8.0 카지노 사건. 카지노 인장 구역 안에 사람이 있으면 20~40분(실제 시간)마다 하나가 저절로 일어난다.
 * <ul>
 * <li>강도 습격 (3분): 강도 4~6명이 쳐들어온다. 쓰러뜨리면 한 명당 300칩. 시간 안에 다 못 잡으면 잃은 칩 금고에서 10%를 털어 간다.</li>
 * <li>도망친 채무자 (2분): 빛나는 채무자가 카지노 안을 도망 다닌다. 잡으면 사채업자가 현상금 1,000칩.</li>
 * <li>금고 개방 타임 (2분): 금고 털기 확률 5배.</li>
 * <li>해피 아워 (3분): 음료 반값, 슬롯 잭팟이 두 배로 쌓인다.</li>
 * </ul>
 * 렉 방지: 1초에 한 번만 계산하고, 몹은 사건 하나에 6마리까지, 끝나면 남은 몹은 지운다. 위쪽 막대(보스바)로 남은 시간을 보여 준다.
 */
public final class Happenings {
    private Happenings() {}

    public static final int NONE = 0, RAID = 1, RUNNER = 2, VAULT = 3, HAPPY = 4;
    public static final String[] NAME = {"", "강도 습격", "도망친 채무자", "금고 개방 타임", "해피 아워"};
    private static final int[] SECONDS = {0, 180, 120, 120, 180};
    public static final String TAG = "cobblecasino_event";
    public static final long ROBBER_BOUNTY = 300, RUNNER_BOUNTY = 1000;

    private static int kind = NONE;
    private static long startTick, endTick, nextTick = -1;
    private static @Nullable ServerBossEvent bar;
    private static final List<UUID> mobs = new ArrayList<>();
    private static int spawned;
    private static @Nullable ServerLevel where;

    public static int kind() {
        return kind;
    }

    public static boolean happyHour(@Nullable MinecraftServer server) {
        return kind == HAPPY;
    }

    public static boolean vaultOpen() {
        return kind == VAULT;
    }

    /** 서버가 새로 켜지면 (싱글 월드를 바꾸면) 다 비운다 */
    public static void reset() {
        if (bar != null) bar.removeAllPlayers();
        bar = null;
        kind = NONE;
        mobs.clear();
        nextTick = -1;
        where = null;
    }

    private static long now(MinecraftServer s) {
        return s.getTickCount();
    }

    /** 1초에 한 번 */
    public static void tick(MinecraftServer server) {
        long now = now(server);
        if (nextTick < 0) nextTick = now + 20L * 60 * (20 + Wager.RNG.nextInt(21));
        List<ServerPlayer> inside = new ArrayList<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!p.isSpectator() && p.level() instanceof ServerLevel lv && Zones.inside(lv, p.blockPosition())) inside.add(p);
        }
        if (kind == NONE) {
            if (now >= nextTick && !inside.isEmpty() && ProgressData.get(server).eventsAuto) {
                int k = 1 + Wager.RNG.nextInt(4);
                start(server, k, inside.get(Wager.RNG.nextInt(inside.size())));
            }
            return;
        }
        // 보스바: 구역 안 사람에게만
        if (bar != null) {
            Set<ServerPlayer> want = new HashSet<>(inside);
            for (ServerPlayer p : new ArrayList<>(bar.getPlayers())) if (!want.contains(p)) bar.removePlayer(p);
            for (ServerPlayer p : want) if (!bar.getPlayers().contains(p)) bar.addPlayer(p);
            float left = Math.max(0F, (endTick - now) / (float) (endTick - startTick));
            bar.setProgress(left);
        }
        if (kind == RAID || kind == RUNNER) {
            int alive = 0;
            if (where != null) {
                for (UUID u : mobs) {
                    Entity e = where.getEntity(u);
                    if (e != null && e.isAlive()) alive++;
                }
            }
            if (bar != null) {
                bar.setName(Component.literal(kind == RAID ? "🚨 강도 습격 · 남은 강도 " + alive + "/" + spawned : "💰 도망친 채무자를 잡아라! 현상금 " + RUNNER_BOUNTY + "칩")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            }
            if (alive == 0) {
                broadcast(server, kind == RAID ? "🛡 강도를 모두 물리쳤어요! 카지노가 안전해졌어요" : "🎯 도망친 채무자를 잡았어요!", ChatFormatting.GREEN);
                end(server);
                return;
            }
        }
        if (now >= endTick) {
            if (kind == RAID) {
                BankData d = BankData.get(server);
                long lost = d.lostVault100 / 1000;
                d.lostVault100 -= lost * 100;
                d.setDirty();
                broadcast(server, "💸 강도들이 잃은 칩 금고에서 " + GameTime.fmt(lost) + "칩을 털어 달아났어요", ChatFormatting.RED);
            } else if (kind == RUNNER) {
                broadcast(server, "🏃 채무자가 카지노 밖으로 달아났어요", ChatFormatting.GRAY);
            } else {
                broadcast(server, "⏰ " + NAME[kind] + "이(가) 끝났어요", ChatFormatting.GRAY);
            }
            end(server);
        }
    }

    /** 사건 시작. 결과 한 줄 */
    public static String start(MinecraftServer server, int k, ServerPlayer anchor) {
        if (kind != NONE) end(server);
        if (!(anchor.level() instanceof ServerLevel lv)) return "월드를 찾지 못했어요";
        kind = k;
        startTick = now(server);
        endTick = startTick + SECONDS[k] * 20L;
        where = lv;
        mobs.clear();
        spawned = 0;
        BossEvent.BossBarColor color = switch (k) {
            case RAID -> BossEvent.BossBarColor.RED;
            case RUNNER -> BossEvent.BossBarColor.YELLOW;
            case VAULT -> BossEvent.BossBarColor.BLUE;
            default -> BossEvent.BossBarColor.PINK;
        };
        String title = switch (k) {
            case RAID -> "🚨 강도 습격!";
            case RUNNER -> "💰 도망친 채무자를 잡아라!";
            case VAULT -> "🔓 금고 개방 타임 · 금고 털기 확률 5배";
            default -> "🍹 해피 아워 · 음료 반값 · 잭팟 두 배로 쌓임";
        };
        bar = new ServerBossEvent(UUID.randomUUID(), Component.literal(title).withStyle(ChatFormatting.BOLD), color, BossEvent.BossBarOverlay.NOTCHED_10);
        bar.setProgress(1F);
        BlockPos at = anchor.blockPosition();
        if (k == RAID) {
            int n = Math.min(6, 4 + server.getPlayerList().getPlayerCount() / 2);
            for (int i = 0; i < n; i++) {
                RobberEntity r = ModEntities.ROBBER.get().create(lv, EntitySpawnReason.MOB_SUMMONED);
                if (r == null) continue;
                place(lv, r, spot(lv, at, 9, 15));
                r.setup();
                mobs.add(r.getUUID());
                if (lv.addFreshEntity(r)) spawned++;
                else mobs.remove(r.getUUID());
            }
        } else if (k == RUNNER) {
            RunnerEntity r = ModEntities.RUNNER.get().create(lv, EntitySpawnReason.MOB_SUMMONED);
            if (r != null) {
                place(lv, r, spot(lv, at, 6, 10));
                r.setup();
                mobs.add(r.getUUID());
                if (lv.addFreshEntity(r)) spawned++;
                else mobs.remove(r.getUUID());
            }
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.level() == lv && Zones.inside(lv, p.blockPosition())) {
                bar.addPlayer(p);
                p.level().playSound(null, p.blockPosition(), k == RAID ? SoundEvents.RAID_HORN.value() : SoundEvents.NOTE_BLOCK_BELL.value(),
                        SoundSource.MASTER, k == RAID ? 0.6F : 1.0F, k == RAID ? 1.0F : 1.4F);
            }
        }
        String msg = switch (k) {
            case RAID -> "🚨 카지노 강도 " + spawned + "명이 쳐들어왔어요! 쓰러뜨리면 한 명당 " + ROBBER_BOUNTY + "칩 (3분)";
            case RUNNER -> "💰 사채업자: 빚진 놈이 카지노 안으로 도망쳤어! 잡아 오면 " + RUNNER_BOUNTY + "칩 (2분)";
            case VAULT -> "🔓 금고 경비가 교대하는 중이에요! 2분 동안 금고 털기 확률이 5배";
            default -> "🍹 해피 아워! 3분 동안 음료 반값, 슬롯 잭팟이 두 배로 쌓여요";
        };
        broadcast(server, msg, k == RAID ? ChatFormatting.RED : ChatFormatting.GOLD);
        com.snolred.cobblecasino.CobbleCasino.LOGGER.info("CASINO_EVENT {} spawned={}", NAME[k], spawned);
        return NAME[k] + " 시작 (몹 " + spawned + ")";
    }

    public static void end(MinecraftServer server) {
        if (where != null) {
            for (UUID u : mobs) {
                Entity e = where.getEntity(u);
                if (e != null) e.discard();
            }
        }
        mobs.clear();
        if (bar != null) bar.removeAllPlayers();
        bar = null;
        kind = NONE;
        where = null;
        nextTick = now(server) + 20L * 60 * (20 + Wager.RNG.nextInt(21));
    }

    private static void broadcast(MinecraftServer server, String msg, ChatFormatting c) {
        server.getPlayerList().broadcastSystemMessage(Component.literal(msg).withStyle(c), false);
    }

    private static void place(ServerLevel lv, Mob m, BlockPos p) {
        m.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, Wager.RNG.nextFloat() * 360F, 0F);
        m.getPersistentData().putBoolean(TAG, true);
    }

    /** 구역 안에서 서 있을 수 있는 빈 자리 (사람에게서 min~max 칸) */
    private static BlockPos spot(ServerLevel lv, BlockPos at, int min, int max) {
        for (int i = 0; i < 40; i++) {
            double a = Wager.RNG.nextDouble() * Math.PI * 2;
            int r = min + Wager.RNG.nextInt(max - min + 1);
            int x = at.getX() + (int) Math.round(Math.cos(a) * r), z = at.getZ() + (int) Math.round(Math.sin(a) * r);
            for (int dy = 3; dy >= -3; dy--) {
                BlockPos p = new BlockPos(x, at.getY() + dy, z);
                if (ok(lv, p)) return p;
            }
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos p = at.relative(d, 2);
            if (ok(lv, p)) return p;
        }
        return at;
    }

    private static boolean ok(ServerLevel lv, BlockPos p) {
        return lv.isLoaded(p) && Zones.inside(lv, p)
                && lv.getBlockState(p).getCollisionShape(lv, p).isEmpty() && lv.getBlockState(p.above()).getCollisionShape(lv, p.above()).isEmpty()
                && lv.getBlockState(p.below()).isFaceSturdy(lv, p.below(), Direction.UP);
    }

    /** 사건 몹이 플레이어에게 쓰러졌을 때 (event.Phase8Events) */
    public static void onKilled(Entity dead, ServerPlayer killer) {
        if (!dead.getPersistentData().getBooleanOr(TAG, false)) return;
        MinecraftServer server = killer.level().getServer();
        ProgressData.P r = Progress.me(killer);
        long bounty;
        if (dead instanceof RobberEntity) {
            bounty = ROBBER_BOUNTY;
            r.robbers++;
            Progress.unlock(killer, "robber");
        } else if (dead instanceof RunnerEntity) {
            bounty = RUNNER_BOUNTY;
            r.runners++;
            Progress.unlock(killer, "runner");
        } else return;
        ProgressData.get(server).setDirty();
        Chips.give(killer, bounty, false);
        BankData.get(server).mint(GameTime.day(server), bounty);
        killer.sendOverlayMessage(Component.literal("💰 현상금 " + GameTime.fmt(bounty) + "칩!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
    }

    /** 서버를 다시 켜서 남은 사건 몹은 불러올 때 지운다 */
    public static boolean stale(Entity e) {
        return e.getPersistentData().getBooleanOr(TAG, false) && !mobs.contains(e.getUUID());
    }
}
