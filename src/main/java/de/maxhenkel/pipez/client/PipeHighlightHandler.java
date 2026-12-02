package de.maxhenkel.pipez.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import de.maxhenkel.pipez.blocks.PipeBlock;
import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;
import de.maxhenkel.pipez.items.WrenchItem;

@SideOnly(Side.CLIENT)
public class PipeHighlightHandler {

    @SubscribeEvent
    public void onDrawBlockHighlight(DrawBlockHighlightEvent event) {
        if (event.target == null || event.target.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
            return;
        }
        EntityPlayer player = event.player;
        World world = player.worldObj;
        int x = event.target.blockX;
        int y = event.target.blockY;
        int z = event.target.blockZ;

        Block block = world.getBlock(x, y, z);
        if (!(block instanceof PipeBlock)) {
            return;
        }
        PipeBlock pipe = (PipeBlock) block;
        ForgeDirection selected = pipe.getSelectionSideFromHit(world, x, y, z, event.target);

        List<AxisAlignedBB> boxesToDraw = new ArrayList<>();
        if (selected != null && selected != ForgeDirection.UNKNOWN
            && (!pipe.isPipe(world, x, y, z, selected) || WrenchItem.isHoldingWrench(player))) {
            boxesToDraw.add(PipeBlock.BOX_ARMS[selected.ordinal()]);
            PipeTileEntity te = pipe.getTileEntity(world, x, y, z);
            if (te != null && te.isExtracting(selected)) {
                boxesToDraw.add(PipeBlock.BOX_EXTRACTS[selected.ordinal()]);
            }
        } else {
            boxesToDraw.addAll(pipe.getActiveBoxes(world, x, y, z));
        }

        double px = player.lastTickPosX + (player.posX - player.lastTickPosX) * event.partialTicks;
        double py = player.lastTickPosY + (player.posY - player.lastTickPosY) * event.partialTicks;
        double pz = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * event.partialTicks;

        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(770, 771, 1, 0);
        GL11.glColor4f(0.0F, 0.0F, 0.0F, 0.4F);
        GL11.glLineWidth(2.0F);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDepthMask(false);

        for (AxisAlignedBB localBox : boxesToDraw) {
            AxisAlignedBB worldBox = localBox.getOffsetBoundingBox(x, y, z)
                .expand(0.002D, 0.002D, 0.002D)
                .getOffsetBoundingBox(-px, -py, -pz);
            RenderGlobal.drawOutlinedBoundingBox(worldBox, -1);
        }

        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_BLEND);

        event.setCanceled(true);
    }
}
