package com.snolred.cobblecasino.net;

import com.snolred.cobblecasino.CobbleCasino;
import com.snolred.cobblecasino.menu.CasinoMenu;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** 화면 → 서버: 버튼 동작(금액·글자 포함) / 서버 → 화면: 지금 보여 줄 상태 */
public final class CasinoNet {
    private CasinoNet() {}

    public record Action(int menuId, int action, long amount, String text) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(CobbleCasino.id("action"));
        public static final StreamCodec<FriendlyByteBuf, Action> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.menuId);
            b.writeVarInt(p.action);
            b.writeVarLong(p.amount);
            b.writeUtf(p.text, 64);
        }, b -> new Action(b.readVarInt(), b.readVarInt(), b.readVarLong(), b.readUtf(64)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record State(int menuId, CompoundTag data) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(CobbleCasino.id("state"));
        public static final StreamCodec<FriendlyByteBuf, State> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.menuId);
            b.writeNbt(p.data);
        }, b -> {
            int id = b.readVarInt();
            CompoundTag t = b.readNbt();
            return new State(id, t == null ? new CompoundTag() : t);
        });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * 서버 → 화면 왼쪽 위 정보판: 계좌 잔액 (바뀔 때만 보냄).
     * 0.13.0: 엔드리스 챌린지 단계(0 = 도전 안 함) · 번 칩 · 목표 · 남은 틱 (남은 시간은 화면이 1초마다 줄여 그린다)
     */
    public record Hud(boolean hasAccount, long balance, int chStage, long chGot, long chGoal, long chLeft) implements CustomPacketPayload {
        public static final Type<Hud> TYPE = new Type<>(CobbleCasino.id("hud"));
        public static final StreamCodec<FriendlyByteBuf, Hud> CODEC = StreamCodec.of((b, p) -> {
            b.writeBoolean(p.hasAccount);
            b.writeVarLong(p.balance);
            b.writeVarInt(p.chStage);
            b.writeLong(p.chGot);
            b.writeVarLong(p.chGoal);
            b.writeVarLong(p.chLeft);
        }, b -> new Hud(b.readBoolean(), b.readVarLong(), b.readVarInt(), b.readLong(), b.readVarLong(), b.readVarLong()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var r = event.registrar("2");
        r.playToServer(Action.TYPE, Action.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer sp && sp.containerMenu instanceof CasinoMenu m && m.containerId == p.menuId()) {
                m.handle(sp, p.action(), p.amount(), p.text());
                m.sync();
            }
        });
        r.playToClient(State.TYPE, State.CODEC, (p, c) -> ClientBridge.state(p));
        r.playToClient(Hud.TYPE, Hud.CODEC, (p, c) -> ClientBridge.hud(p));
    }

    public static void send(ServerPlayer sp, State s) {
        PacketDistributor.sendToPlayer(sp, s);
    }

    public static void sendHud(ServerPlayer sp, Hud h) {
        PacketDistributor.sendToPlayer(sp, h);
    }

    static final class ClientBridge {
        static void state(State p) {
            com.snolred.cobblecasino.client.ClientUi.receive(p.menuId(), p.data());
        }

        static void hud(Hud p) {
            com.snolred.cobblecasino.client.CasinoHud.receive(p.hasAccount(), p.balance(), p.chStage(), p.chGot(), p.chGoal(), p.chLeft());
        }
    }
}
