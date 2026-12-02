package de.maxhenkel.pipez.items;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import de.maxhenkel.pipez.DirectionalPosition;
import de.maxhenkel.pipez.ModCreativeTabs;
import de.maxhenkel.pipez.PipezMod;
import de.maxhenkel.pipez.utils.DirectionUtils;

public class FilterDestinationToolItem extends Item {

    private static final String DESTINATION_KEY = "Destination";

    public FilterDestinationToolItem() {
        setMaxStackSize(1);
        setUnlocalizedName(PipezMod.MODID + ".filter_destination_tool");
        setTextureName(PipezMod.MODID + ":filter_destination_tool");
        setCreativeTab(ModCreativeTabs.TAB_PIPEZ);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean advanced) {
        tooltip.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("tooltip.pipez.filter_destination_tool"));
        DirectionalPosition dst = getDestination(stack);
        if (dst != null) {
            String dirName = StatCollector
                .translateToLocal("message.pipez.direction." + DirectionUtils.getDirectionName(dst.getDirection()));
            tooltip.add(
                EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                    "tooltip.pipez.filter_destination_tool.destination",
                    EnumChatFormatting.GREEN + String.valueOf(
                        dst.getPos()
                            .getX())
                        + EnumChatFormatting.GRAY,
                    EnumChatFormatting.GREEN + String.valueOf(
                        dst.getPos()
                            .getY())
                        + EnumChatFormatting.GRAY,
                    EnumChatFormatting.GREEN + String.valueOf(
                        dst.getPos()
                            .getZ())
                        + EnumChatFormatting.GRAY,
                    EnumChatFormatting.GREEN + dirName + EnumChatFormatting.GRAY));
        }
        super.addInformation(stack, player, tooltip, advanced);
    }

    @Nullable
    public static DirectionalPosition getDestination(ItemStack stack) {
        if (stack == null || stack.getTagCompound() == null
            || !stack.getTagCompound()
                .hasKey(DESTINATION_KEY, 10)) {
            return null;
        }
        return DirectionalPosition.readFromNBT(
            stack.getTagCompound()
                .getCompoundTag(DESTINATION_KEY));
    }

    public static void setDestination(ItemStack stack, @Nullable DirectionalPosition dest) {
        if (stack == null) {
            return;
        }
        if (dest == null) {
            if (stack.getTagCompound() != null) {
                stack.getTagCompound()
                    .removeTag(DESTINATION_KEY);
            }
            return;
        }
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        tag.setTag(DESTINATION_KEY, dest.writeToNBT());
    }
}
