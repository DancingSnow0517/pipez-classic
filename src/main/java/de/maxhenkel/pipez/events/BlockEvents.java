package de.maxhenkel.pipez.events;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import de.maxhenkel.pipez.BlockPos;
import de.maxhenkel.pipez.DirectionalPosition;
import de.maxhenkel.pipez.blocks.PipeBlock;
import de.maxhenkel.pipez.items.FilterDestinationToolItem;
import de.maxhenkel.pipez.items.UpgradeItem;
import de.maxhenkel.pipez.items.WrenchItem;

public class BlockEvents {

    @SubscribeEvent
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        // Never cancel on client, otherwise PlayerControllerMP will not send C08PacketPlayerBlockPlacement to the
        // server
        if (event.world.isRemote) {
            return;
        }
        if (handleDestinationTool(event)) {
            return;
        }
        handleSneakPipeInteract(event);
    }

    private boolean handleDestinationTool(PlayerInteractEvent event) {
        EntityPlayer player = event.entityPlayer;
        ItemStack heldItem = player.getHeldItem();
        if (heldItem == null || !(heldItem.getItem() instanceof FilterDestinationToolItem)) {
            return false;
        }
        World world = event.world;
        TileEntity te = world.getTileEntity(event.x, event.y, event.z);
        if (te == null) {
            return false;
        }
        Block block = world.getBlock(event.x, event.y, event.z);
        if (block instanceof PipeBlock) {
            return false;
        }
        ForgeDirection face = ForgeDirection.getOrientation(event.face);
        FilterDestinationToolItem
            .setDestination(heldItem, new DirectionalPosition(new BlockPos(event.x, event.y, event.z), face));
        player.addChatComponentMessage(
            new ChatComponentTranslation("message.pipez.filter_destination_tool.destination.set"));
        event.useBlock = Event.Result.DENY;
        event.useItem = Event.Result.DENY;
        event.setCanceled(true);
        return true;
    }

    private void handleSneakPipeInteract(PlayerInteractEvent event) {
        EntityPlayer player = event.entityPlayer;
        if (!player.isSneaking()) {
            return;
        }
        ItemStack heldItem = player.getHeldItem();
        if (heldItem == null || (!WrenchItem.isWrench(heldItem) && !(heldItem.getItem() instanceof UpgradeItem))) {
            return;
        }
        World world = event.world;
        Block block = world.getBlock(event.x, event.y, event.z);
        if (!(block instanceof PipeBlock)) {
            return;
        }
        // Items with doesSneakBypassUse (Pipez Wrench & Upgrades) reach PipeBlock.onBlockActivated directly with exact
        // hitX/hitY/hitZ
        if (heldItem.getItem()
            .doesSneakBypassUse(world, event.x, event.y, event.z, player)) {
            return;
        }
        PipeBlock pipe = (PipeBlock) block;
        MovingObjectPosition hit = rayTracePlayer(world, player, pipe, event.x, event.y, event.z);
        ForgeDirection selectedSide = pipe.getSelectionSideFromHit(world, event.x, event.y, event.z, hit);
        if (pipe.onPipeSideForceActivated(world, event.x, event.y, event.z, player, event.face, selectedSide)) {
            event.useBlock = Event.Result.DENY;
            event.useItem = Event.Result.DENY;
            event.setCanceled(true);
        }
    }

    public static MovingObjectPosition rayTracePlayer(World world, EntityPlayer player, PipeBlock pipe, int x, int y,
        int z) {
        double reach = 5.0D;
        if (player instanceof EntityPlayerMP) {
            reach = ((EntityPlayerMP) player).theItemInWorldManager.getBlockReachDistance();
        }
        double eyeY = player.posY + (world.isRemote ? player.getEyeHeight() - player.getDefaultEyeHeight()
            : player.getEyeHeight() - (player.isSneaking() ? 0.08D : 0.0D));
        Vec3 start = Vec3.createVectorHelper(player.posX, eyeY, player.posZ);
        Vec3 look = player.getLook(1.0F);
        Vec3 end = start.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);
        return pipe.collisionRayTrace(world, x, y, z, start, end);
    }
}
