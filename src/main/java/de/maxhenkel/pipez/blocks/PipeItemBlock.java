package de.maxhenkel.pipez.blocks;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import de.maxhenkel.pipez.EuTier;
import de.maxhenkel.pipez.PipezMod;
import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;
import de.maxhenkel.pipez.utils.GregTechUtils;

public class PipeItemBlock extends ItemBlock {

    public PipeItemBlock(Block block) {
        super(block);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public int getMetadata(int damage) {
        return PipeBlock.getVariant(damage);
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ, int metadata) {
        if (!super.placeBlockAt(stack, player, world, x, y, z, side, hitX, hitY, hitZ, metadata)) {
            return false;
        }
        if (!world.isRemote) {
            EuTier pipeTier = PipeBlock.getEuTier(metadata);
            ForgeDirection clickedSide = ForgeDirection.getOrientation(side);
            if (pipeTier != null && clickedSide != ForgeDirection.UNKNOWN) {
                ForgeDirection towardClicked = clickedSide.getOpposite();
                int cx = x + towardClicked.offsetX;
                int cy = y + towardClicked.offsetY;
                int cz = z + towardClicked.offsetZ;
                if (world.blockExists(cx, cy, cz)) {
                    TileEntity clickedTe = world.getTileEntity(cx, cy, cz);
                    if (clickedTe != null
                        && GregTechUtils.tryConnectCable(clickedTe, clickedSide, pipeTier.getVoltage())) {
                        PipeTileEntity.markPipesDirty(world, x, y, z);
                        world.markBlockForUpdate(x, y, z);
                    }
                }
            }
        }
        return true;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return "tile." + PipezMod.MODID + "." + PipeBlock.getVariantName(stack.getItemDamage());
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        super.addInformation(stack, player, tooltip, advanced);
        EuTier tier = PipeBlock.getEuTier(stack.getItemDamage());
        if (tier != null) {
            tooltip.add(
                EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                    "tooltip.pipez.eu.voltage",
                    EnumChatFormatting.YELLOW + String.format("%,d", tier.getVoltage()) + EnumChatFormatting.GRAY));
            tooltip.add(
                EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                    "tooltip.pipez.eu.amperage",
                    EnumChatFormatting.AQUA + String.valueOf(PipezMod.SERVER_CONFIG.euPipeAmperage)
                        + EnumChatFormatting.GRAY));
        }
    }
}
