package de.maxhenkel.pipez.events;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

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

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import de.maxhenkel.pipez.DirectionalPosition;
import de.maxhenkel.pipez.blocks.PipeBlock;
import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;
import de.maxhenkel.pipez.items.FilterDestinationToolItem;
import de.maxhenkel.pipez.items.UpgradeItem;
import de.maxhenkel.pipez.items.WrenchItem;
import de.maxhenkel.pipez.utils.GregTechUtils;

public class BlockEvents {

    private final List<PendingCableRefresh> pendingCableRefreshes = new ArrayList<>();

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
        if (!event.isCanceled()) {
            scheduleCableRefreshIfNeeded(event.world, event.x, event.y, event.z);
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || pendingCableRefreshes.isEmpty()) {
            return;
        }
        for (int i = 0; i < pendingCableRefreshes.size(); i++) {
            PendingCableRefresh entry = pendingCableRefreshes.get(i);
            World world = entry.world.get();
            if (world == null || world.isRemote || !world.blockExists(entry.x, entry.y, entry.z)) {
                continue;
            }
            GregTechUtils.syncGtCableConnections(world, entry.x, entry.y, entry.z);
            PipeTileEntity.markPipesDirtyAround(world, entry.x, entry.y, entry.z);
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                int nx = entry.x + dir.offsetX;
                int ny = entry.y + dir.offsetY;
                int nz = entry.z + dir.offsetZ;
                if (world.blockExists(nx, ny, nz) && world.getBlock(nx, ny, nz) instanceof PipeBlock) {
                    world.markBlockForUpdate(nx, ny, nz);
                }
            }
        }
        pendingCableRefreshes.clear();
    }

    private void scheduleCableRefreshIfNeeded(World world, int x, int y, int z) {
        if (!GregTechUtils.isGregTechLoaded() || !world.blockExists(x, y, z)) {
            return;
        }
        TileEntity te = world.getTileEntity(x, y, z);
        if (te != null && GregTechUtils.isGtCable(te)) {
            pendingCableRefreshes.add(new PendingCableRefresh(world, x, y, z));
        }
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
        if (!(block instanceof PipeBlock pipe)) {
            return;
        }
        // Items with doesSneakBypassUse (Pipez Wrench & Upgrades) reach PipeBlock.onBlockActivated directly with exact
        // hitX/hitY/hitZ
        if (heldItem.getItem()
            .doesSneakBypassUse(world, event.x, event.y, event.z, player)) {
            return;
        }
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
        if (player instanceof EntityPlayerMP mp) {
            reach = mp.theItemInWorldManager.getBlockReachDistance();
        }
        double eyeY = player.posY + (world.isRemote ? player.getEyeHeight() - player.getDefaultEyeHeight()
            : player.getEyeHeight() - (player.isSneaking() ? 0.08D : 0.0D));
        Vec3 start = Vec3.createVectorHelper(player.posX, eyeY, player.posZ);
        Vec3 look = player.getLook(1.0F);
        Vec3 end = start.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);
        return pipe.collisionRayTrace(world, x, y, z, start, end);
    }

    private static final class PendingCableRefresh {

        final WeakReference<World> world;
        final int x;
        final int y;
        final int z;

        PendingCableRefresh(World world, int x, int y, int z) {
            this.world = new WeakReference<>(world);
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }
}
