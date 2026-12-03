package de.maxhenkel.pipez.items;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import de.maxhenkel.pipez.ModCreativeTabs;
import de.maxhenkel.pipez.PipezMod;
import de.maxhenkel.pipez.Upgrade;
import de.maxhenkel.pipez.blocks.PipeBlock;
import de.maxhenkel.pipez.blocks.tileentity.types.EnergyPipeType;
import de.maxhenkel.pipez.blocks.tileentity.types.EuPipeType;
import de.maxhenkel.pipez.blocks.tileentity.types.FluidPipeType;
import de.maxhenkel.pipez.blocks.tileentity.types.ItemPipeType;

public class UpgradeItem extends Item {

    public static final String[] CONFIG_KEYS = new String[] { "Item", "Fluid", "Energy", "Eu" };

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public UpgradeItem() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setUnlocalizedName(PipezMod.MODID + ".upgrade");
        setCreativeTab(ModCreativeTabs.TAB_PIPEZ);
    }

    public static Upgrade getTier(int damage) {
        Upgrade[] values = Upgrade.values();
        return damage >= 0 && damage < values.length ? values[damage] : Upgrade.BASIC;
    }

    @Nullable
    public static Upgrade getTier(@Nullable ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof UpgradeItem)) {
            return null;
        }
        return getTier(stack.getItemDamage());
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return "item." + PipezMod.MODID + "." + getTier(stack.getItemDamage()).getName() + "_upgrade";
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        Upgrade[] values = Upgrade.values();
        icons = new IIcon[values.length];
        for (int i = 0; i < values.length; i++) {
            icons[i] = reg.registerIcon(PipezMod.MODID + ":" + values[i].getName() + "_upgrade");
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        if (icons == null) {
            return null;
        }
        return icons[getTier(damage).ordinal()];
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (Upgrade upgrade : Upgrade.values()) {
            list.add(new ItemStack(item, 1, upgrade.ordinal()));
        }
    }

    @Override
    public boolean doesSneakBypassUse(World world, int x, int y, int z, EntityPlayer player) {
        return world.getBlock(x, y, z) instanceof PipeBlock;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean advanced) {
        super.addInformation(stack, player, tooltip, advanced);
        addRateTooltips(getTier(stack.getItemDamage()), tooltip);
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            return;
        }
        List<String> configured = new ArrayList<>();
        if (tag.hasKey("Item")) {
            configured.add(StatCollector.translateToLocal("tooltip.pipez.upgrade.configured.item"));
        }
        if (tag.hasKey("Energy")) {
            configured.add(StatCollector.translateToLocal("tooltip.pipez.upgrade.configured.energy"));
        }
        if (tag.hasKey("Fluid")) {
            configured.add(StatCollector.translateToLocal("tooltip.pipez.upgrade.configured.fluid"));
        }
        if (tag.hasKey("Eu")) {
            configured.add(StatCollector.translateToLocal("tooltip.pipez.upgrade.configured.eu"));
        }
        if (!configured.isEmpty()) {
            String joined = String.join(", ", configured);
            tooltip.add(
                EnumChatFormatting.YELLOW + StatCollector
                    .translateToLocalFormatted("tooltip.pipez.upgrade.configured", EnumChatFormatting.WHITE + joined));
        }
    }

    @SideOnly(Side.CLIENT)
    private void addRateTooltips(Upgrade tier, List<String> tooltip) {
        String unlimited = StatCollector.translateToLocal("tooltip.pipez.rate.infinity");
        boolean isInfinity = tier == Upgrade.INFINITY;
        EnumChatFormatting itemColor = isInfinity ? EnumChatFormatting.LIGHT_PURPLE : EnumChatFormatting.YELLOW;
        EnumChatFormatting fluidColor = isInfinity ? EnumChatFormatting.LIGHT_PURPLE : EnumChatFormatting.AQUA;
        EnumChatFormatting energyColor = isInfinity ? EnumChatFormatting.LIGHT_PURPLE : EnumChatFormatting.RED;
        EnumChatFormatting euColor = isInfinity ? EnumChatFormatting.LIGHT_PURPLE : EnumChatFormatting.GREEN;

        int itemSpeed = ItemPipeType.INSTANCE.getSpeed(tier);
        String itemAmount = isInfinity ? unlimited : String.format("%,d", ItemPipeType.INSTANCE.getRate(tier));
        if (itemSpeed <= 1) {
            tooltip.add(
                EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                    "tooltip.pipez.upgrade.item.single_tick",
                    itemColor + itemAmount + EnumChatFormatting.GRAY));
        } else {
            tooltip.add(
                EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                    "tooltip.pipez.upgrade.item",
                    itemColor + itemAmount + EnumChatFormatting.GRAY,
                    itemColor + String.valueOf(itemSpeed) + EnumChatFormatting.GRAY));
        }

        String fluidAmount = isInfinity ? unlimited : String.format("%,d", FluidPipeType.INSTANCE.getRate(tier));
        tooltip.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                "tooltip.pipez.upgrade.fluid",
                fluidColor + fluidAmount + EnumChatFormatting.GRAY));

        String energyAmount = isInfinity ? unlimited : String.format("%,d", EnergyPipeType.INSTANCE.getRate(tier));
        tooltip.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                "tooltip.pipez.upgrade.energy",
                energyColor + energyAmount + EnumChatFormatting.GRAY));

        String euAmps = isInfinity ? unlimited : String.format("%,d", EuPipeType.INSTANCE.getRate(tier));
        tooltip.add(
            EnumChatFormatting.GRAY + StatCollector
                .translateToLocalFormatted("tooltip.pipez.upgrade.eu", euColor + euAmps + EnumChatFormatting.GRAY));
    }
}
