package com.reborn.botanicalmachinery.core;

import net.minecraft.item.ItemStack;
import vazkii.botania.api.BotaniaAPI;
import vazkii.botania.api.subtile.SubTileEntity;
import vazkii.botania.api.subtile.SubTileGenerating;
import vazkii.botania.common.item.block.ItemBlockSpecialFlower;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.Map;

/**
 * Tells functional flowers apart from generating ones, so the mechanical apothecary can
 * prefer "功能花 &gt; 产能花" when several petal recipes match the same petals.
 *
 * <p>Botania 1.12.2 has no public lookup from a flower's NBT type to its
 * {@code SubTileEntity} class — {@code BotaniaAPI.subTiles} is private. It is read once by
 * reflection and cached; if that ever fails the priority simply degrades to "all equal"
 * instead of breaking the machine.
 */
public final class FlowerKind {

    public static final int FUNCTIONAL = 0;
    public static final int GENERATING = 1;
    public static final int UNKNOWN = 2;

    private static Map<String, Class<? extends SubTileEntity>> subTiles;
    private static boolean looked;

    private FlowerKind() {
    }

    /** Lower wins: functional flowers, then generating, then anything we cannot classify. */
    public static int priority(ItemStack flower) {
        Class<? extends SubTileEntity> clazz = classOf(flower);
        if (clazz == null) {
            return UNKNOWN;
        }
        return SubTileGenerating.class.isAssignableFrom(clazz) ? GENERATING : FUNCTIONAL;
    }

    @Nullable
    @SuppressWarnings("unchecked")
    private static Class<? extends SubTileEntity> classOf(ItemStack flower) {
        if (flower.isEmpty()) {
            return null;
        }
        String type = ItemBlockSpecialFlower.getType(flower);
        if (type == null || type.isEmpty()) {
            return null;
        }
        return registry().get(type);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Class<? extends SubTileEntity>> registry() {
        if (!looked) {
            looked = true;
            try {
                Field field = BotaniaAPI.class.getDeclaredField("subTiles");
                field.setAccessible(true);
                subTiles = (Map<String, Class<? extends SubTileEntity>>) field.get(null);
            } catch (Throwable ignored) {
                subTiles = null;
            }
        }
        return subTiles == null ? java.util.Collections.emptyMap() : subTiles;
    }
}
