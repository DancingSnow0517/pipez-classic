package de.maxhenkel.pipez;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import de.maxhenkel.pipez.blocks.ModBlocks;
import de.maxhenkel.pipez.blocks.PipeBlock;
import de.maxhenkel.pipez.items.ModItems;

public class ModCreativeTabs {

    public static final CreativeTabs TAB_PIPEZ = new CreativeTabs(PipezMod.MODID) {

        @Override
        public Item getTabIconItem() {
            return Item.getItemFromBlock(ModBlocks.PIPE);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public ItemStack getIconItemStack() {
            return ModBlocks.createPipeStack(PipeBlock.ITEM, 1);
        }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({ "unchecked", "rawtypes" })
        public void displayAllReleventItems(List list) {
            Item pipeItem = Item.getItemFromBlock(ModBlocks.PIPE);
            if (pipeItem != null) {
                ModBlocks.PIPE.getSubBlocks(pipeItem, this, list);
            }
            ModItems.UPGRADE.getSubItems(ModItems.UPGRADE, this, list);
            list.add(new ItemStack(ModItems.WRENCH));
            list.add(new ItemStack(ModItems.FILTER_DESTINATION_TOOL));
        }
    };
}
