package com.snolred.cobblecasino.item;

import net.minecraft.world.item.Item;

/** 카지노 칩. 깨끗한 칩 6종과 더러운 칩 6종이 있고, 값은 1·5·25·100·500·1,000칩. */
public class ChipItem extends Item {
    public final int tier;
    public final long value;
    public final boolean dirty;

    public ChipItem(Properties properties, int tier, long value, boolean dirty) {
        super(properties);
        this.tier = tier;
        this.value = value;
        this.dirty = dirty;
    }
}
