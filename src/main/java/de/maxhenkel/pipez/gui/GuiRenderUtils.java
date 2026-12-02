package de.maxhenkel.pipez.gui;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class GuiRenderUtils {

    private static final RenderItem ITEM_RENDERER = new RenderItem();

    private GuiRenderUtils() {}

    public static void renderItemStack(Minecraft mc, ItemStack stack, int x, int y, @Nullable String overlayText) {
        if (stack == null) {
            return;
        }
        FontRenderer font = stack.getItem()
            .getFontRenderer(stack);
        if (font == null) {
            font = mc.fontRenderer;
        }
        GL11.glPushMatrix();
        RenderHelper.enableGUIStandardItemLighting();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        ITEM_RENDERER.zLevel = 100.0F;
        ITEM_RENDERER.renderItemAndEffectIntoGUI(font, mc.getTextureManager(), stack, x, y);
        if (overlayText != null) {
            ITEM_RENDERER.renderItemOverlayIntoGUI(font, mc.getTextureManager(), stack, x, y, overlayText);
        }
        ITEM_RENDERER.zLevel = 0.0F;
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        RenderHelper.disableStandardItemLighting();
        GL11.glPopMatrix();
    }

    public static void renderFluid(Minecraft mc, Fluid fluid, int x, int y) {
        if (fluid == null) {
            return;
        }
        IIcon icon = fluid.getIcon();
        if (icon == null) {
            return;
        }
        int color = fluid.getColor();
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;

        mc.getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);
        GL11.glColor4f(r, g, b, 1.0F);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);

        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(x, y + 16, 100.0D, icon.getMinU(), icon.getMaxV());
        t.addVertexWithUV(x + 16, y + 16, 100.0D, icon.getMaxU(), icon.getMaxV());
        t.addVertexWithUV(x + 16, y, 100.0D, icon.getMaxU(), icon.getMinV());
        t.addVertexWithUV(x, y, 100.0D, icon.getMinU(), icon.getMinV());
        t.draw();

        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Nullable
    public static FluidStack getFluidFromItemStack(@Nullable ItemStack stack) {
        if (stack == null) {
            return null;
        }
        if (stack.getItem() instanceof IFluidContainerItem) {
            FluidStack fs = ((IFluidContainerItem) stack.getItem()).getFluid(stack);
            if (fs != null && fs.getFluid() != null) {
                return fs;
            }
        }
        FluidStack fs = FluidContainerRegistry.getFluidForFilledItem(stack);
        if (fs != null && fs.getFluid() != null) {
            return fs;
        }
        return null;
    }
}
