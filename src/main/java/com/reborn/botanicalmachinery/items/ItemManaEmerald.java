package com.reborn.botanicalmachinery.items;

import net.minecraft.item.Item;

/**
 * Mana Emerald — the mod's crafting material (upstream registers a plain
 * {@code new Item(itemProps)}, i.e. max stack size 64 and no special behaviour).
 */
public class ItemManaEmerald extends Item {

    public ItemManaEmerald() {
        this.setMaxStackSize(64);
    }
}
