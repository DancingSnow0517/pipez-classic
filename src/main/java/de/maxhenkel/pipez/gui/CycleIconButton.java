package de.maxhenkel.pipez.gui;

import java.util.List;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class CycleIconButton extends GuiButton {

    private final List<Icon> icons;
    private final Supplier<Integer> indexSupplier;

    public CycleIconButton(int id, int x, int y, List<Icon> icons, Supplier<Integer> indexSupplier) {
        super(id, x, y, 20, 20, "");
        this.icons = icons;
        this.indexSupplier = indexSupplier;
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY) {
        super.drawButton(mc, mouseX, mouseY);
        if (!visible) {
            return;
        }
        int idx = indexSupplier.get();
        if (idx < 0 || idx >= icons.size()) {
            idx = 0;
        }
        Icon icon = icons.get(idx);
        mc.getTextureManager()
            .bindTexture(icon.texture);
        if (enabled) {
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            GL11.glColor4f(0.5F, 0.5F, 0.5F, 1.0F);
        }
        drawTexturedModalRect(xPosition + 2, yPosition + 2, icon.offsetX, icon.offsetY, 16, 16);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    public static class Icon {

        private final ResourceLocation texture;
        private final int offsetX;
        private final int offsetY;

        public Icon(ResourceLocation texture, int offsetX, int offsetY) {
            this.texture = texture;
            this.offsetX = offsetX;
            this.offsetY = offsetY;
        }
    }
}
