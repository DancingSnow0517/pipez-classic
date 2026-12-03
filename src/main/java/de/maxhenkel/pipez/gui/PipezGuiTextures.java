package de.maxhenkel.pipez.gui;

import net.minecraft.util.ResourceLocation;

import com.cleanroommc.modularui.drawable.UITexture;

import de.maxhenkel.pipez.PipezMod;

public final class PipezGuiTextures {

    private static final ResourceLocation ICONS_TEX = new ResourceLocation(PipezMod.MODID, "textures/gui/icons.png");

    public static final UITexture[] DISTRIBUTION_ICONS = new UITexture[] { icon(0, 0, 16, 16), icon(16, 0, 16, 16),
        icon(32, 0, 16, 16), icon(48, 0, 16, 16) };

    public static final UITexture[] REDSTONE_ICONS = new UITexture[] { icon(0, 16, 16, 16), icon(16, 16, 16, 16),
        icon(32, 16, 16, 16), icon(48, 16, 16, 16) };

    public static final UITexture[] FILTER_MODE_ICONS = new UITexture[] { icon(0, 32, 16, 16), icon(16, 32, 16, 16) };

    public static final UITexture[] EXACT_NBT_ICONS = new UITexture[] { icon(32, 32, 16, 16), icon(48, 32, 16, 16) };

    public static final UITexture[] INVERT_ICONS = new UITexture[] { icon(0, 48, 16, 16), icon(16, 48, 16, 16) };

    public static final UITexture TAB_ACTIVE = icon(0, 64, 26, 24);
    public static final UITexture TAB_INACTIVE = icon(32, 64, 26, 24);

    private PipezGuiTextures() {}

    private static UITexture icon(int x, int y, int w, int h) {
        return UITexture.builder()
            .location(ICONS_TEX)
            .imageSize(64, 128)
            .subAreaXYWH(x, y, w, h)
            .build();
    }
}
