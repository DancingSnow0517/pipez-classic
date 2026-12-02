package de.maxhenkel.pipez.items;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import de.maxhenkel.pipez.ModCreativeTabs;
import de.maxhenkel.pipez.PipezMod;
import de.maxhenkel.pipez.Upgrade;
import de.maxhenkel.pipez.blocks.PipeBlock;
import de.maxhenkel.pipez.blocks.tileentity.types.EuPipeType;

public class UpgradeItem extends Item {

    public static final String[] CONFIG_KEYS = new String[] { "Item", "Fluid", "Energy", "Eu" };

    private final Upgrade tier;

    public UpgradeItem(Upgrade tier) {
        this.tier = tier;
        setUnlocalizedName(PipezMod.MODID + "." + tier.getName() + "_upgrade");
        setTextureName(PipezMod.MODID + ":" + tier.getName() + "_upgrade");
        setCreativeTab(ModCreativeTabs.TAB_PIPEZ);
    }

    public Upgrade getTier() {
        return tier;
    }

    @Override
    public boolean doesSneakBypassUse(World world, int x, int y, int z, EntityPlayer player) {
        return world.getBlock(x, y, z) instanceof PipeBlock;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean advanced) {
        super.addInformation(stack, player, tooltip, advanced);
        tooltip.add(EnumChatFormatting.GRAY + EuPipeType.INSTANCE.getTransferText(tier));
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
}
