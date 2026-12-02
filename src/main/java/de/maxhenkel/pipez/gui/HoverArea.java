package de.maxhenkel.pipez.gui;

import java.util.List;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class HoverArea {

    private final int posX;
    private final int posY;
    private final int width;
    private final int height;
    @Nullable
    private final Supplier<List<String>> tooltip;

    public HoverArea(int posX, int posY, int width, int height) {
        this(posX, posY, width, height, null);
    }

    public HoverArea(int posX, int posY, int width, int height, @Nullable Supplier<List<String>> tooltip) {
        this.posX = posX;
        this.posY = posY;
        this.width = width;
        this.height = height;
        this.tooltip = tooltip;
    }

    public boolean isHovered(int guiLeft, int guiTop, int mouseX, int mouseY) {
        return mouseX >= guiLeft + posX && mouseX < guiLeft + posX + width
            && mouseY >= guiTop + posY
            && mouseY < guiTop + posY + height;
    }

    @Nullable
    public List<String> getTooltip() {
        return tooltip != null ? tooltip.get() : null;
    }
}
