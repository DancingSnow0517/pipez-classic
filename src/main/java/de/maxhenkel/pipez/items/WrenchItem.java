package de.maxhenkel.pipez.items;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

import buildcraft.api.tools.IToolWrench;
import cofh.api.item.IToolHammer;
import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import de.maxhenkel.pipez.ModCreativeTabs;
import de.maxhenkel.pipez.PipezMod;
import de.maxhenkel.pipez.blocks.PipeBlock;

@Optional.InterfaceList({
    @Optional.Interface(iface = "buildcraft.api.tools.IToolWrench", modid = "BuildCraftAPI|tools"),
    @Optional.Interface(iface = "cofh.api.item.IToolHammer", modid = "CoFHAPI|item") })
public class WrenchItem extends Item implements IToolWrench, IToolHammer {

    private static int wrenchOreId = -1;

    public WrenchItem() {
        setMaxStackSize(1);
        setUnlocalizedName(PipezMod.MODID + ".wrench");
        setTextureName(PipezMod.MODID + ":wrench");
        setCreativeTab(ModCreativeTabs.TAB_PIPEZ);
    }

    @Override
    public boolean doesSneakBypassUse(World world, int x, int y, int z, EntityPlayer player) {
        return world.getBlock(x, y, z) instanceof PipeBlock;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean advanced) {
        tooltip.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("tooltip.pipez.wrench"));
        super.addInformation(stack, player, tooltip, advanced);
    }

    @Override
    @Optional.Method(modid = "BuildCraftAPI|tools")
    public boolean canWrench(EntityPlayer player, int x, int y, int z) {
        return true;
    }

    @Override
    @Optional.Method(modid = "BuildCraftAPI|tools")
    public void wrenchUsed(EntityPlayer player, int x, int y, int z) {
        player.swingItem();
    }

    @Override
    @Optional.Method(modid = "CoFHAPI|item")
    public boolean isUsable(ItemStack item, EntityLivingBase user, int x, int y, int z) {
        return true;
    }

    @Override
    @Optional.Method(modid = "CoFHAPI|item")
    public void toolUsed(ItemStack item, EntityLivingBase user, int x, int y, int z) {
        if (user instanceof EntityPlayer) {
            user.swingItem();
        }
    }

    public static boolean isWrench(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return false;
        }
        Item item = stack.getItem();
        if (item instanceof WrenchItem) {
            return true;
        }
        if (isModWrenchInterface(item)) {
            return true;
        }
        if (wrenchOreId < 0) {
            wrenchOreId = OreDictionary.getOreID("craftingToolWrench");
        }
        for (int id : OreDictionary.getOreIDs(stack)) {
            if (id == wrenchOreId) {
                return true;
            }
        }
        return false;
    }

    private static boolean isModWrenchInterface(Item item) {
        for (Class<?> c = item.getClass(); c != null; c = c.getSuperclass()) {
            for (Class<?> iface : c.getInterfaces()) {
                String name = iface.getName();
                if ("buildcraft.api.tools.IToolWrench".equals(name) || "cofh.api.item.IToolHammer".equals(name)
                    || "crazypants.enderio.api.tool.ITool".equals(name)
                    || "ic2.api.tile.IWrenchable".equals(name)
                    || "appeng.api.implementations.items.IAEWrench".equals(name)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isHoldingWrench(EntityPlayer player) {
        if (player == null) {
            return false;
        }
        return isWrench(player.getHeldItem());
    }
}
