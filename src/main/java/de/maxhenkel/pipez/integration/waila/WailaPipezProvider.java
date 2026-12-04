package de.maxhenkel.pipez.integration.waila;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import de.maxhenkel.pipez.blocks.PipeBlock;
import de.maxhenkel.pipez.blocks.tileentity.PipeLogicTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;
import de.maxhenkel.pipez.events.BlockEvents;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;

public class WailaPipezProvider implements IWailaDataProvider {

    public static final WailaPipezProvider INSTANCE = new WailaPipezProvider();

    public static void callbackRegister(IWailaRegistrar registrar) {
        registrar.registerStackProvider(INSTANCE, PipeBlock.class);
        registrar.registerBodyProvider(INSTANCE, PipeBlock.class);
        registrar.registerNBTProvider(INSTANCE, PipeBlock.class);
    }

    @Override
    public ItemStack getWailaStack(IWailaDataAccessor accessor, IWailaConfigHandler config) {
        return new ItemStack(accessor.getBlock(), 1, PipeBlock.getVariant(accessor.getMetadata()));
    }

    @Override
    public List<String> getWailaHead(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        return currenttip;
    }

    @Override
    public List<String> getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        NBTTagCompound data = accessor.getNBTData();
        if (data == null) {
            return currenttip;
        }
        if (data.hasKey("PipezUpgradeStack", 10)) {
            ItemStack upgradeStack = ItemStack.loadItemStackFromNBT(data.getCompoundTag("PipezUpgradeStack"));
            if (upgradeStack != null) {
                currenttip.add(upgradeStack.getDisplayName());
            }
        } else if (data.hasKey("PipezUpgradeKey")) {
            String key = data.getString("PipezUpgradeKey");
            currenttip.add(StatCollector.translateToLocal(key));
        } else if (data.hasKey("PipezUpgradeName")) {
            currenttip.add(data.getString("PipezUpgradeName"));
        }
        if (data.hasKey("PipezTransferTooltips", 9)) {
            NBTTagList list = data.getTagList("PipezTransferTooltips", 10);
            for (int i = 0; i < list.tagCount(); i++) {
                String line = PipeType.readTransferTooltip(list.getCompoundTagAt(i));
                if (line != null) {
                    currenttip.add(line);
                }
            }
        } else if (data.hasKey("PipezTooltips", 9)) {
            NBTTagList list = data.getTagList("PipezTooltips", 8);
            for (int i = 0; i < list.tagCount(); i++) {
                currenttip.add(list.getStringTagAt(i));
            }
        }
        return currenttip;
    }

    @Override
    public List<String> getWailaTail(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        return currenttip;
    }

    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity te, NBTTagCompound tag, World world, int x,
        int y, int z) {
        Block block = world.getBlock(x, y, z);
        if (!(block instanceof PipeBlock) || !(te instanceof PipeLogicTileEntity)) {
            return tag;
        }
        PipeBlock pipe = (PipeBlock) block;
        PipeLogicTileEntity pipeTe = (PipeLogicTileEntity) te;
        MovingObjectPosition hit = BlockEvents.rayTracePlayer(world, player, pipe, x, y, z);
        ForgeDirection selectedSide = pipe.getSelectionSideFromHit(world, x, y, z, hit);
        if (selectedSide == null || selectedSide == ForgeDirection.UNKNOWN || !pipeTe.isExtracting(selectedSide)) {
            return tag;
        }

        ItemStack upgrade = pipeTe.getUpgradeItem(selectedSide);
        if (upgrade == null) {
            tag.setString("PipezUpgradeKey", "tooltip.pipez.no_upgrade");
        } else {
            ItemStack displayStack = new ItemStack(upgrade.getItem(), 1, upgrade.getItemDamage());
            if (upgrade.hasDisplayName()) {
                displayStack.setStackDisplayName(upgrade.getDisplayName());
            }
            NBTTagCompound upgradeTag = new NBTTagCompound();
            displayStack.writeToNBT(upgradeTag);
            tag.setTag("PipezUpgradeStack", upgradeTag);
        }

        NBTTagList list = new NBTTagList();
        for (PipeType<?> pipeType : pipeTe.getPipeTypes()) {
            if (pipeTe.isEnabled(selectedSide, pipeType)) {
                list.appendTag(pipeType.writeTransferTooltip(pipeTe, pipeTe.getUpgrade(selectedSide)));
            }
        }
        tag.setTag("PipezTransferTooltips", list);
        return tag;
    }
}
