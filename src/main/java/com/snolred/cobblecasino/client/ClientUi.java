package com.snolred.cobblecasino.client;

import net.minecraft.nbt.CompoundTag;

/** 서버가 마지막으로 보내 준 화면 상태 */
public final class ClientUi {
    private ClientUi() {}

    private static int menuId = -1;
    private static CompoundTag tag = new CompoundTag();
    private static int version;

    public static void receive(int id, CompoundTag t) {
        menuId = id;
        tag = t;
        version++;
    }

    public static CompoundTag get(int id) {
        return id == menuId ? tag : new CompoundTag();
    }

    public static int version() {
        return version;
    }
}
