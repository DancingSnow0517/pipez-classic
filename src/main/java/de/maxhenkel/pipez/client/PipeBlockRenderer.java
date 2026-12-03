package de.maxhenkel.pipez.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import de.maxhenkel.pipez.CommonProxy;
import de.maxhenkel.pipez.blocks.PipeBlock;
import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;

@SideOnly(Side.CLIENT)
public class PipeBlockRenderer implements ISimpleBlockRenderingHandler {

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {
        IIcon icon = block.getIcon(0, metadata);
        if (icon == null) {
            return;
        }
        GL11.glPushMatrix();
        GL11.glScalef(1.4F, 1.4F, 1.4F);
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);

        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        renderBoxInventory(
            t,
            icon,
            5.0D / 16.0D,
            5.0D / 16.0D,
            5.0D / 16.0D,
            11.0D / 16.0D,
            11.0D / 16.0D,
            11.0D / 16.0D,
            10,
            0,
            16,
            6);
        t.draw();

        GL11.glPopMatrix();
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        if (!(block instanceof PipeBlock)) {
            return false;
        }
        PipeBlock pipeBlock = (PipeBlock) block;
        IIcon icon = renderer.hasOverrideBlockTexture() ? renderer.overrideBlockTexture
            : block.getIcon(0, world.getBlockMetadata(x, y, z));
        if (icon == null) {
            return false;
        }

        Tessellator t = Tessellator.instance;
        int brightness = block.getMixedBrightnessForBlock(world, x, y, z);
        t.setBrightness(brightness);
        t.setColorOpaque_F(1.0F, 1.0F, 1.0F);

        PipeTileEntity pipeTe = pipeBlock.getTileEntity(world, x, y, z);
        boolean[] connected = new boolean[6];
        boolean[] extracting = new boolean[6];
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            int ord = dir.ordinal();
            connected[ord] = pipeBlock.isConnected(world, x, y, z, dir);
            extracting[ord] = pipeTe != null && pipeTe.isExtracting(dir);
        }

        // Core: [5,5,5] -> [11,11,11], UV [10,0,16,6]
        renderCore(t, icon, x, y, z, connected);

        // Connected arms & extracting plates
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            int ord = dir.ordinal();
            if (connected[ord]) {
                renderArm(t, icon, x, y, z, dir);
            }
            if (extracting[ord]) {
                renderExtract(t, icon, x, y, z, dir);
            }
        }

        return true;
    }

    private void renderCore(Tessellator t, IIcon icon, double x, double y, double z, boolean[] connected) {
        double min = 5.0D / 16.0D;
        double max = 11.0D / 16.0D;
        double u0 = icon.getInterpolatedU(10);
        double v0 = icon.getInterpolatedV(0);
        double u1 = icon.getInterpolatedU(16);
        double v1 = icon.getInterpolatedV(6);

        if (!connected[ForgeDirection.DOWN.ordinal()]) {
            t.setColorOpaque_F(0.6F, 0.6F, 0.6F);
            quadDown(t, x + min, y + min, z + min, x + max, z + max, u0, v0, u1, v1, false);
        }
        if (!connected[ForgeDirection.UP.ordinal()]) {
            t.setColorOpaque_F(1.0F, 1.0F, 1.0F);
            quadUp(t, x + min, y + max, z + min, x + max, z + max, u0, v0, u1, v1, false);
        }
        if (!connected[ForgeDirection.NORTH.ordinal()]) {
            t.setColorOpaque_F(0.8F, 0.8F, 0.8F);
            quadNorth(t, x + min, y + min, z + min, x + max, y + max, u0, v0, u1, v1, false);
        }
        if (!connected[ForgeDirection.SOUTH.ordinal()]) {
            t.setColorOpaque_F(0.8F, 0.8F, 0.8F);
            quadSouth(t, x + min, y + min, z + max, x + max, y + max, u0, v0, u1, v1, false);
        }
        if (!connected[ForgeDirection.WEST.ordinal()]) {
            t.setColorOpaque_F(0.7F, 0.7F, 0.7F);
            quadWest(t, x + min, y + min, z + min, y + max, z + max, u0, v0, u1, v1, false);
        }
        if (!connected[ForgeDirection.EAST.ordinal()]) {
            t.setColorOpaque_F(0.7F, 0.7F, 0.7F);
            quadEast(t, x + max, y + min, z + min, y + max, z + max, u0, v0, u1, v1, false);
        }
    }

    private void renderArm(Tessellator t, IIcon icon, double x, double y, double z, ForgeDirection dir) {
        double c0 = 5.0D / 16.0D;
        double c1 = 11.0D / 16.0D;

        double endU0 = icon.getInterpolatedU(10);
        double endV0 = icon.getInterpolatedV(0);
        double endU1 = icon.getInterpolatedU(16);
        double endV1 = icon.getInterpolatedV(6);

        double sideU0 = icon.getInterpolatedU(0);
        double sideV0 = icon.getInterpolatedV(0);
        double sideU1 = icon.getInterpolatedU(5);
        double sideV1 = icon.getInterpolatedV(6);

        switch (dir) {
            case NORTH: // z: 0..5/16
                t.setColorOpaque_F(0.8F, 0.8F, 0.8F);
                quadNorth(t, x + c0, y + c0, z, x + c1, y + c1, endU0, endV0, endU1, endV1, false);
                t.setColorOpaque_F(0.7F, 0.7F, 0.7F);
                quadWest(t, x + c0, y + c0, z, y + c1, z + c0, sideU0, sideV0, sideU1, sideV1, false);
                quadEast(t, x + c1, y + c0, z, y + c1, z + c0, sideU0, sideV0, sideU1, sideV1, false);
                t.setColorOpaque_F(1.0F, 1.0F, 1.0F);
                quadUp(t, x + c0, y + c1, z, x + c1, z + c0, sideU0, sideV0, sideU1, sideV1, true);
                t.setColorOpaque_F(0.6F, 0.6F, 0.6F);
                quadDown(t, x + c0, y + c0, z, x + c1, z + c0, sideU0, sideV0, sideU1, sideV1, true);
                break;
            case SOUTH: // z: 11/16..1
                t.setColorOpaque_F(0.8F, 0.8F, 0.8F);
                quadSouth(t, x + c0, y + c0, z + 1.0D, x + c1, y + c1, endU0, endV0, endU1, endV1, false);
                t.setColorOpaque_F(0.7F, 0.7F, 0.7F);
                quadWest(t, x + c0, y + c0, z + c1, y + c1, z + 1.0D, sideU0, sideV0, sideU1, sideV1, false);
                quadEast(t, x + c1, y + c0, z + c1, y + c1, z + 1.0D, sideU0, sideV0, sideU1, sideV1, false);
                t.setColorOpaque_F(1.0F, 1.0F, 1.0F);
                quadUp(t, x + c0, y + c1, z + c1, x + c1, z + 1.0D, sideU0, sideV0, sideU1, sideV1, true);
                t.setColorOpaque_F(0.6F, 0.6F, 0.6F);
                quadDown(t, x + c0, y + c0, z + c1, x + c1, z + 1.0D, sideU0, sideV0, sideU1, sideV1, true);
                break;
            case WEST: // x: 0..5/16
                t.setColorOpaque_F(0.7F, 0.7F, 0.7F);
                quadWest(t, x, y + c0, z + c0, y + c1, z + c1, endU0, endV0, endU1, endV1, false);
                t.setColorOpaque_F(0.8F, 0.8F, 0.8F);
                quadNorth(t, x, y + c0, z + c0, x + c0, y + c1, sideU0, sideV0, sideU1, sideV1, false);
                quadSouth(t, x, y + c0, z + c1, x + c0, y + c1, sideU0, sideV0, sideU1, sideV1, false);
                t.setColorOpaque_F(1.0F, 1.0F, 1.0F);
                quadUp(t, x, y + c1, z + c0, x + c0, z + c1, sideU0, sideV0, sideU1, sideV1, false);
                t.setColorOpaque_F(0.6F, 0.6F, 0.6F);
                quadDown(t, x, y + c0, z + c0, x + c0, z + c1, sideU0, sideV0, sideU1, sideV1, false);
                break;
            case EAST: // x: 11/16..1
                t.setColorOpaque_F(0.7F, 0.7F, 0.7F);
                quadEast(t, x + 1.0D, y + c0, z + c0, y + c1, z + c1, endU0, endV0, endU1, endV1, false);
                t.setColorOpaque_F(0.8F, 0.8F, 0.8F);
                quadNorth(t, x + c1, y + c0, z + c0, x + 1.0D, y + c1, sideU0, sideV0, sideU1, sideV1, false);
                quadSouth(t, x + c1, y + c0, z + c1, x + 1.0D, y + c1, sideU0, sideV0, sideU1, sideV1, false);
                t.setColorOpaque_F(1.0F, 1.0F, 1.0F);
                quadUp(t, x + c1, y + c1, z + c0, x + 1.0D, z + c1, sideU0, sideV0, sideU1, sideV1, false);
                t.setColorOpaque_F(0.6F, 0.6F, 0.6F);
                quadDown(t, x + c1, y + c0, z + c0, x + 1.0D, z + c1, sideU0, sideV0, sideU1, sideV1, false);
                break;
            case DOWN: // y: 0..5/16
                t.setColorOpaque_F(0.6F, 0.6F, 0.6F);
                quadDown(t, x + c0, y, z + c0, x + c1, z + c1, endU0, endV0, endU1, endV1, false);
                t.setColorOpaque_F(0.8F, 0.8F, 0.8F);
                quadNorth(t, x + c0, y, z + c0, x + c1, y + c0, sideU0, sideV0, sideU1, sideV1, true);
                quadSouth(t, x + c0, y, z + c1, x + c1, y + c0, sideU0, sideV0, sideU1, sideV1, true);
                t.setColorOpaque_F(0.7F, 0.7F, 0.7F);
                quadWest(t, x + c0, y, z + c0, y + c0, z + c1, sideU0, sideV0, sideU1, sideV1, true);
                quadEast(t, x + c1, y, z + c0, y + c0, z + c1, sideU0, sideV0, sideU1, sideV1, true);
                break;
            case UP: // y: 11/16..1
                t.setColorOpaque_F(1.0F, 1.0F, 1.0F);
                quadUp(t, x + c0, y + 1.0D, z + c0, x + c1, z + c1, endU0, endV0, endU1, endV1, false);
                t.setColorOpaque_F(0.8F, 0.8F, 0.8F);
                quadNorth(t, x + c0, y + c1, z + c0, x + c1, y + 1.0D, sideU0, sideV0, sideU1, sideV1, true);
                quadSouth(t, x + c0, y + c1, z + c1, x + c1, y + 1.0D, sideU0, sideV0, sideU1, sideV1, true);
                t.setColorOpaque_F(0.7F, 0.7F, 0.7F);
                quadWest(t, x + c0, y + c1, z + c0, y + 1.0D, z + c1, sideU0, sideV0, sideU1, sideV1, true);
                quadEast(t, x + c1, y + c1, z + c0, y + 1.0D, z + c1, sideU0, sideV0, sideU1, sideV1, true);
                break;
            default:
                break;
        }
    }

    private void renderExtract(Tessellator t, IIcon icon, double x, double y, double z, ForgeDirection dir) {
        double e0 = 4.0D / 16.0D;
        double e1 = 12.0D / 16.0D;
        double th = 1.0D / 16.0D;

        double faceU0 = icon.getInterpolatedU(8);
        double faceV0 = icon.getInterpolatedV(6);
        double faceU1 = icon.getInterpolatedU(16);
        double faceV1 = icon.getInterpolatedV(14);

        double rimU0 = icon.getInterpolatedU(0);
        double rimV0 = icon.getInterpolatedV(6);
        double rimU1 = icon.getInterpolatedU(1);
        double rimV1 = icon.getInterpolatedV(14);

        switch (dir) {
            case NORTH:
                t.setColorOpaque_F(0.8F, 0.8F, 0.8F);
                quadNorth(t, x + e0, y + e0, z, x + e1, y + e1, faceU0, faceV0, faceU1, faceV1, false);
                quadSouth(t, x + e0, y + e0, z + th, x + e1, y + e1, faceU0, faceV0, faceU1, faceV1, false);
                t.setColorOpaque_F(0.7F, 0.7F, 0.7F);
                quadWest(t, x + e0, y + e0, z, y + e1, z + th, rimU0, rimV0, rimU1, rimV1, false);
                quadEast(t, x + e1, y + e0, z, y + e1, z + th, rimU0, rimV0, rimU1, rimV1, false);
                t.setColorOpaque_F(1.0F, 1.0F, 1.0F);
                quadUp(t, x + e0, y + e1, z, x + e1, z + th, rimU0, rimV0, rimU1, rimV1, true);
                t.setColorOpaque_F(0.6F, 0.6F, 0.6F);
                quadDown(t, x + e0, y + e0, z, x + e1, z + th, rimU0, rimV0, rimU1, rimV1, true);
                break;
            case SOUTH:
                t.setColorOpaque_F(0.8F, 0.8F, 0.8F);
                quadNorth(t, x + e0, y + e0, z + 1.0D - th, x + e1, y + e1, faceU0, faceV0, faceU1, faceV1, false);
                quadSouth(t, x + e0, y + e0, z + 1.0D, x + e1, y + e1, faceU0, faceV0, faceU1, faceV1, false);
                t.setColorOpaque_F(0.7F, 0.7F, 0.7F);
                quadWest(t, x + e0, y + e0, z + 1.0D - th, y + e1, z + 1.0D, rimU0, rimV0, rimU1, rimV1, false);
                quadEast(t, x + e1, y + e0, z + 1.0D - th, y + e1, z + 1.0D, rimU0, rimV0, rimU1, rimV1, false);
                t.setColorOpaque_F(1.0F, 1.0F, 1.0F);
                quadUp(t, x + e0, y + e1, z + 1.0D - th, x + e1, z + 1.0D, rimU0, rimV0, rimU1, rimV1, true);
                t.setColorOpaque_F(0.6F, 0.6F, 0.6F);
                quadDown(t, x + e0, y + e0, z + 1.0D - th, x + e1, z + 1.0D, rimU0, rimV0, rimU1, rimV1, true);
                break;
            case WEST:
                t.setColorOpaque_F(0.7F, 0.7F, 0.7F);
                quadWest(t, x, y + e0, z + e0, y + e1, z + e1, faceU0, faceV0, faceU1, faceV1, false);
                quadEast(t, x + th, y + e0, z + e0, y + e1, z + e1, faceU0, faceV0, faceU1, faceV1, false);
                t.setColorOpaque_F(0.8F, 0.8F, 0.8F);
                quadNorth(t, x, y + e0, z + e0, x + th, y + e1, rimU0, rimV0, rimU1, rimV1, false);
                quadSouth(t, x, y + e0, z + e1, x + th, y + e1, rimU0, rimV0, rimU1, rimV1, false);
                t.setColorOpaque_F(1.0F, 1.0F, 1.0F);
                quadUp(t, x, y + e1, z + e0, x + th, z + e1, rimU0, rimV0, rimU1, rimV1, false);
                t.setColorOpaque_F(0.6F, 0.6F, 0.6F);
                quadDown(t, x, y + e0, z + e0, x + th, z + e1, rimU0, rimV0, rimU1, rimV1, false);
                break;
            case EAST:
                t.setColorOpaque_F(0.7F, 0.7F, 0.7F);
                quadWest(t, x + 1.0D - th, y + e0, z + e0, y + e1, z + e1, faceU0, faceV0, faceU1, faceV1, false);
                quadEast(t, x + 1.0D, y + e0, z + e0, y + e1, z + e1, faceU0, faceV0, faceU1, faceV1, false);
                t.setColorOpaque_F(0.8F, 0.8F, 0.8F);
                quadNorth(t, x + 1.0D - th, y + e0, z + e0, x + 1.0D, y + e1, rimU0, rimV0, rimU1, rimV1, false);
                quadSouth(t, x + 1.0D - th, y + e0, z + e1, x + 1.0D, y + e1, rimU0, rimV0, rimU1, rimV1, false);
                t.setColorOpaque_F(1.0F, 1.0F, 1.0F);
                quadUp(t, x + 1.0D - th, y + e1, z + e0, x + 1.0D, z + e1, rimU0, rimV0, rimU1, rimV1, false);
                t.setColorOpaque_F(0.6F, 0.6F, 0.6F);
                quadDown(t, x + 1.0D - th, y + e0, z + e0, x + 1.0D, z + e1, rimU0, rimV0, rimU1, rimV1, false);
                break;
            case DOWN:
                t.setColorOpaque_F(0.6F, 0.6F, 0.6F);
                quadDown(t, x + e0, y, z + e0, x + e1, z + e1, faceU0, faceV0, faceU1, faceV1, false);
                t.setColorOpaque_F(1.0F, 1.0F, 1.0F);
                quadUp(t, x + e0, y + th, z + e0, x + e1, z + e1, faceU0, faceV0, faceU1, faceV1, false);
                t.setColorOpaque_F(0.8F, 0.8F, 0.8F);
                quadNorth(t, x + e0, y, z + e0, x + e1, y + th, rimU0, rimV0, rimU1, rimV1, true);
                quadSouth(t, x + e0, y, z + e1, x + e1, y + th, rimU0, rimV0, rimU1, rimV1, true);
                t.setColorOpaque_F(0.7F, 0.7F, 0.7F);
                quadWest(t, x + e0, y, z + e0, y + th, z + e1, rimU0, rimV0, rimU1, rimV1, true);
                quadEast(t, x + e1, y, z + e0, y + th, z + e1, rimU0, rimV0, rimU1, rimV1, true);
                break;
            case UP:
                t.setColorOpaque_F(0.6F, 0.6F, 0.6F);
                quadDown(t, x + e0, y + 1.0D - th, z + e0, x + e1, z + e1, faceU0, faceV0, faceU1, faceV1, false);
                t.setColorOpaque_F(1.0F, 1.0F, 1.0F);
                quadUp(t, x + e0, y + 1.0D, z + e0, x + e1, z + e1, faceU0, faceV0, faceU1, faceV1, false);
                t.setColorOpaque_F(0.8F, 0.8F, 0.8F);
                quadNorth(t, x + e0, y + 1.0D - th, z + e0, x + e1, y + 1.0D, rimU0, rimV0, rimU1, rimV1, true);
                quadSouth(t, x + e0, y + 1.0D - th, z + e1, x + e1, y + 1.0D, rimU0, rimV0, rimU1, rimV1, true);
                t.setColorOpaque_F(0.7F, 0.7F, 0.7F);
                quadWest(t, x + e0, y + 1.0D - th, z + e0, y + 1.0D, z + e1, rimU0, rimV0, rimU1, rimV1, true);
                quadEast(t, x + e1, y + 1.0D - th, z + e0, y + 1.0D, z + e1, rimU0, rimV0, rimU1, rimV1, true);
                break;
            default:
                break;
        }
    }

    private void renderBoxInventory(Tessellator t, IIcon icon, double x0, double y0, double z0, double x1, double y1,
        double z1, double pxU0, double pxV0, double pxU1, double pxV1) {
        double u0 = icon.getInterpolatedU(pxU0);
        double v0 = icon.getInterpolatedV(pxV0);
        double u1 = icon.getInterpolatedU(pxU1);
        double v1 = icon.getInterpolatedV(pxV1);

        t.setNormal(0.0F, -1.0F, 0.0F);
        quadDown(t, x0, y0, z0, x1, z1, u0, v0, u1, v1, false);
        t.setNormal(0.0F, 1.0F, 0.0F);
        quadUp(t, x0, y1, z0, x1, z1, u0, v0, u1, v1, false);
        t.setNormal(0.0F, 0.0F, -1.0F);
        quadNorth(t, x0, y0, z0, x1, y1, u0, v0, u1, v1, false);
        t.setNormal(0.0F, 0.0F, 1.0F);
        quadSouth(t, x0, y0, z1, x1, y1, u0, v0, u1, v1, false);
        t.setNormal(-1.0F, 0.0F, 0.0F);
        quadWest(t, x0, y0, z0, y1, z1, u0, v0, u1, v1, false);
        t.setNormal(1.0F, 0.0F, 0.0F);
        quadEast(t, x1, y0, z0, y1, z1, u0, v0, u1, v1, false);
    }

    private static void quadDown(Tessellator t, double x0, double y, double z0, double x1, double z1, double u0,
        double v0, double u1, double v1, boolean rotate90) {
        if (!rotate90) {
            t.addVertexWithUV(x0, y, z1, u0, v1);
            t.addVertexWithUV(x0, y, z0, u0, v0);
            t.addVertexWithUV(x1, y, z0, u1, v0);
            t.addVertexWithUV(x1, y, z1, u1, v1);
        } else {
            t.addVertexWithUV(x0, y, z1, u1, v0);
            t.addVertexWithUV(x0, y, z0, u0, v0);
            t.addVertexWithUV(x1, y, z0, u0, v1);
            t.addVertexWithUV(x1, y, z1, u1, v1);
        }
    }

    private static void quadUp(Tessellator t, double x0, double y, double z0, double x1, double z1, double u0,
        double v0, double u1, double v1, boolean rotate90) {
        if (!rotate90) {
            t.addVertexWithUV(x1, y, z1, u1, v1);
            t.addVertexWithUV(x1, y, z0, u1, v0);
            t.addVertexWithUV(x0, y, z0, u0, v0);
            t.addVertexWithUV(x0, y, z1, u0, v1);
        } else {
            t.addVertexWithUV(x1, y, z1, u1, v1);
            t.addVertexWithUV(x1, y, z0, u0, v1);
            t.addVertexWithUV(x0, y, z0, u0, v0);
            t.addVertexWithUV(x0, y, z1, u1, v0);
        }
    }

    private static void quadNorth(Tessellator t, double x0, double y0, double z, double x1, double y1, double u0,
        double v0, double u1, double v1, boolean rotate90) {
        if (!rotate90) {
            t.addVertexWithUV(x0, y1, z, u1, v0);
            t.addVertexWithUV(x1, y1, z, u0, v0);
            t.addVertexWithUV(x1, y0, z, u0, v1);
            t.addVertexWithUV(x0, y0, z, u1, v1);
        } else {
            t.addVertexWithUV(x0, y1, z, u1, v1);
            t.addVertexWithUV(x1, y1, z, u1, v0);
            t.addVertexWithUV(x1, y0, z, u0, v0);
            t.addVertexWithUV(x0, y0, z, u0, v1);
        }
    }

    private static void quadSouth(Tessellator t, double x0, double y0, double z, double x1, double y1, double u0,
        double v0, double u1, double v1, boolean rotate90) {
        if (!rotate90) {
            t.addVertexWithUV(x0, y1, z, u0, v0);
            t.addVertexWithUV(x0, y0, z, u0, v1);
            t.addVertexWithUV(x1, y0, z, u1, v1);
            t.addVertexWithUV(x1, y1, z, u1, v0);
        } else {
            t.addVertexWithUV(x0, y1, z, u1, v0);
            t.addVertexWithUV(x0, y0, z, u0, v0);
            t.addVertexWithUV(x1, y0, z, u0, v1);
            t.addVertexWithUV(x1, y1, z, u1, v1);
        }
    }

    private static void quadWest(Tessellator t, double x, double y0, double z0, double y1, double z1, double u0,
        double v0, double u1, double v1, boolean rotate90) {
        if (!rotate90) {
            t.addVertexWithUV(x, y1, z1, u1, v0);
            t.addVertexWithUV(x, y1, z0, u0, v0);
            t.addVertexWithUV(x, y0, z0, u0, v1);
            t.addVertexWithUV(x, y0, z1, u1, v1);
        } else {
            t.addVertexWithUV(x, y1, z1, u1, v1);
            t.addVertexWithUV(x, y1, z0, u1, v0);
            t.addVertexWithUV(x, y0, z0, u0, v0);
            t.addVertexWithUV(x, y0, z1, u0, v1);
        }
    }

    private static void quadEast(Tessellator t, double x, double y0, double z0, double y1, double z1, double u0,
        double v0, double u1, double v1, boolean rotate90) {
        if (!rotate90) {
            t.addVertexWithUV(x, y0, z1, u0, v1);
            t.addVertexWithUV(x, y0, z0, u1, v1);
            t.addVertexWithUV(x, y1, z0, u1, v0);
            t.addVertexWithUV(x, y1, z1, u0, v0);
        } else {
            t.addVertexWithUV(x, y0, z1, u0, v0);
            t.addVertexWithUV(x, y0, z0, u0, v1);
            t.addVertexWithUV(x, y1, z0, u1, v1);
            t.addVertexWithUV(x, y1, z1, u1, v0);
        }
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return true;
    }

    @Override
    public int getRenderId() {
        return CommonProxy.pipeRenderId;
    }
}
