package de.maxhenkel.pipez.blocks;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import de.maxhenkel.pipez.EuTier;
import de.maxhenkel.pipez.PipezMod;

public class EuPipeItemBlock extends ItemBlock {

    public EuPipeItemBlock(Block block) {
        super(block);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        super.addInformation(stack, player, tooltip, advanced);
        if (field_150939_a instanceof EuPipeBlock) {
            EuTier tier = ((EuPipeBlock) field_150939_a).getTier();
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
