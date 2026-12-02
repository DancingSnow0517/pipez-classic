package de.maxhenkel.pipez.integration.nei;

import net.minecraft.client.gui.inventory.GuiContainer;

import codechicken.nei.api.API;
import codechicken.nei.api.INEIGuiAdapter;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import de.maxhenkel.pipez.gui.ExtractScreen;

@SideOnly(Side.CLIENT)
public class NEIPipezHandler extends INEIGuiAdapter {

    public static void register() {
        API.registerNEIGuiHandler(new NEIPipezHandler());
    }

    @Override
    public boolean hideItemPanelSlot(GuiContainer gui, int x, int y, int w, int h) {
        if (gui instanceof ExtractScreen) {
            ExtractScreen screen = (ExtractScreen) gui;
            if (screen.hasTabs()) {
                int tx = screen.getTabsX();
                int ty = screen.getTabsY();
                int tw = screen.getTabsWidth();
                int th = screen.getTabsHeight();
                return x < tx + tw && x + w > tx && y < ty + th && y + h > ty;
            }
        }
        return false;
    }
}
