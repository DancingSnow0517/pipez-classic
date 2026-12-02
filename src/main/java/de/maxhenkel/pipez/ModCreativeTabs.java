package de.maxhenkel.pipez;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;

import de.maxhenkel.pipez.blocks.ModBlocks;

public class ModCreativeTabs {

    public static final CreativeTabs TAB_PIPEZ = new CreativeTabs(PipezMod.MODID) {

        @Override
        public Item getTabIconItem() {
            return Item.getItemFromBlock(ModBlocks.ITEM_PIPE);
        }
    };
}
