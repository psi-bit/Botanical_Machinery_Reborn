package com.reborn.botanicalmachinery.client;

import net.minecraft.client.gui.Gui;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The mana gauge shared by the machines that store mana.
 *
 * <p>None of the panel textures contains a mana gauge — the mod ships a {@code misc/}
 * folder for one, but {@code mana_bar.png} is a solid black placeholder, so it is not used.
 * The gauge is therefore drawn: a dark track with a blue fill, sized per screen. It is a
 * single horizontal bar placed in empty panel space, never on top of a gauge that is already
 * painted in the texture (that is the apothecary's water column, which is filled in place).
 */
@SideOnly(Side.CLIENT)
public final class GuiManaBar {

    private static final int TRACK = 0xFF3B3B3B;
    private static final int FILL = 0xFF2FA8D8;

    private GuiManaBar() {
    }

    public static void draw(int x, int y, int width, int height, int mana, int capacity) {
        Gui.drawRect(x, y, x + width, y + height, TRACK);
        float pct = Math.min(1.0F, mana / (float) Math.max(1, capacity));
        int filled = Math.round(width * pct);
        if (filled > 0) {
            Gui.drawRect(x, y, x + filled, y + height, FILL);
        }
    }

    public static boolean isMouseOver(int mouseX, int mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
