package de.maxhenkel.pipez.gui;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.cleanroommc.modularui.api.MCHelper;
import com.cleanroommc.modularui.utils.fluid.FluidInteractions;
import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

import de.maxhenkel.pipez.DirectionalPosition;
import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.FluidFilter;
import de.maxhenkel.pipez.ItemFilter;
import de.maxhenkel.pipez.tag.ITag;
import de.maxhenkel.pipez.utils.DirectionUtils;

public final class FilterDisplayHelper {

    private FilterDisplayHelper() {}

    @Nullable
    public static FluidStack extractFluid(@Nullable ItemStack stack) {
        if (stack == null) {
            return null;
        }
        ItemStack single = stack.copy();
        single.stackSize = 1;
        FluidStack fs = FluidInteractions.getFluidForItem(single);
        return fs != null && fs.getFluid() != null ? fs : null;
    }

    @Nullable
    public static ItemStack getDisplayItemStack(@Nullable ItemFilter filter, long worldTime) {
        if (filter == null) {
            return null;
        }
        ITag<ItemStack> tag = filter.getTag();
        if (tag == null) {
            return null;
        }
        List<ItemStack> all = tag.getAll();
        if (all.isEmpty()) {
            return null;
        }
        ItemStack base = all.get((int) ((worldTime / 20L) % all.size()));
        if (base == null || base.getItem() == null) {
            return null;
        }
        ItemStack copy = base.copy();
        if (copy.getItemDamage() == OreDictionary.WILDCARD_VALUE) {
            copy.setItemDamage(0);
        }
        if (filter.getMetadata() != null) {
            copy.setTagCompound(
                (NBTTagCompound) filter.getMetadata()
                    .copy());
        }
        return copy;
    }

    @Nullable
    public static FluidStack getDisplayFluidStack(@Nullable FluidFilter filter, long worldTime) {
        if (filter == null) {
            return null;
        }
        ITag<Fluid> tag = filter.getTag();
        if (tag == null) {
            return null;
        }
        List<Fluid> all = tag.getAll();
        if (all.isEmpty()) {
            return null;
        }
        Fluid fluid = all.get((int) ((worldTime / 20L) % all.size()));
        if (fluid == null) {
            return null;
        }
        FluidStack fs = new FluidStack(fluid, 1000);
        if (filter.getMetadata() != null) {
            fs.tag = (NBTTagCompound) filter.getMetadata()
                .copy();
        }
        return fs;
    }

    @Nullable
    public static String getFilterDisplayName(@Nullable Filter<?, ?> filter, long worldTime) {
        if (filter == null || filter.getTag() == null) {
            return null;
        }
        if (filter instanceof ItemFilter itemFilter) {
            ItemStack stack = getDisplayItemStack(itemFilter, worldTime);
            return stack != null ? stack.getDisplayName() : null;
        }
        if (filter instanceof FluidFilter fluidFilter) {
            FluidStack fs = getDisplayFluidStack(fluidFilter, worldTime);
            return fs != null ? fs.getLocalizedName() : null;
        }
        return null;
    }

    public static List<String> getFilterTooltip(@Nullable Filter<?, ?> filter, @Nullable EntityPlayer player,
        long worldTime, boolean includeInvertPrefix) {
        List<String> tooltip = new ArrayList<>();
        if (filter == null || filter.getTag() == null) {
            return tooltip;
        }
        if (filter instanceof ItemFilter itemFilter) {
            ItemStack stack = getDisplayItemStack(itemFilter, worldTime);
            if (stack != null) {
                tooltip.addAll(MCHelper.getItemToolTip(stack));
            }
        } else if (filter instanceof FluidFilter fluidFilter) {
            FluidStack fs = getDisplayFluidStack(fluidFilter, worldTime);
            if (fs != null) {
                tooltip.add(fs.getLocalizedName());
            }
        }
        if (!tooltip.isEmpty()) {
            if (includeInvertPrefix && filter.isInvert()) {
                tooltip.set(
                    0,
                    EnumChatFormatting.DARK_RED + StatCollector.translateToLocal("tooltip.pipez.filter.not")
                        + " "
                        + EnumChatFormatting.RESET
                        + tooltip.get(0));
            }
            if (!filter.getTag()
                .isSingle()) {
                tooltip.add(
                    EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                        "tooltip.pipez.filter.accepts_tag",
                        EnumChatFormatting.BLUE + filter.getTag()
                            .getName()));
            }
        }
        return tooltip;
    }

    public static ItemStack getDestinationBlockStack(@Nullable World world, DirectionalPosition destination) {
        BlockPos pos = destination.getPos();
        if (world != null && world.blockExists(pos.getX(), pos.getY(), pos.getZ())) {
            Block block = world.getBlock(pos.getX(), pos.getY(), pos.getZ());
            int meta = world.getBlockMetadata(pos.getX(), pos.getY(), pos.getZ());
            Item item = Item.getItemFromBlock(block);
            if (item != null) {
                return new ItemStack(item, 1, block.damageDropped(meta));
            }
        }
        return new ItemStack(Blocks.wool);
    }

    public static List<String> getDestinationTooltip(@Nullable World world, DirectionalPosition dst, BlockPos pipePos) {
        List<String> tooltip = new ArrayList<>();
        BlockPos pos = dst.getPos();
        Block block = world != null && world.blockExists(pos.getX(), pos.getY(), pos.getZ())
            ? world.getBlock(pos.getX(), pos.getY(), pos.getZ())
            : null;
        if (block == null || block == Blocks.air) {
            tooltip.add(
                EnumChatFormatting.DARK_RED + "["
                    + StatCollector.translateToLocal("tooltip.pipez.filter.unknown_block")
                    + "]");
        } else {
            tooltip.add(EnumChatFormatting.BLUE + block.getLocalizedName());
        }
        tooltip.add(
            StatCollector.translateToLocalFormatted(
                "tooltip.pipez.filter.destination_location",
                EnumChatFormatting.DARK_GREEN + String.valueOf(pos.getX()) + EnumChatFormatting.RESET,
                EnumChatFormatting.DARK_GREEN + String.valueOf(pos.getY()) + EnumChatFormatting.RESET,
                EnumChatFormatting.DARK_GREEN + String.valueOf(pos.getZ()) + EnumChatFormatting.RESET));
        tooltip.add(
            StatCollector.translateToLocalFormatted(
                "tooltip.pipez.filter.destination_distance",
                EnumChatFormatting.DARK_GREEN + String.valueOf(pos.gridDistance(pipePos)) + EnumChatFormatting.RESET));
        tooltip.add(
            StatCollector.translateToLocalFormatted(
                "tooltip.pipez.filter.destination_side",
                EnumChatFormatting.DARK_GREEN + StatCollector.translateToLocal(
                    "message.pipez.direction." + DirectionUtils.getDirectionName(dst.getDirection()))));
        return tooltip;
    }
}
