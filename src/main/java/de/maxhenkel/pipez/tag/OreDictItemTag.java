package de.maxhenkel.pipez.tag;

import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

public class OreDictItemTag implements ITag<ItemStack> {

    private final String oreName;
    private final int oreId;

    public OreDictItemTag(String oreName) {
        this.oreName = oreName;
        this.oreId = OreDictionary.getOreID(oreName);
    }

    @Override
    public String getName() {
        return oreName;
    }

    @Override
    public boolean isSingle() {
        return false;
    }

    @Override
    public boolean contains(ItemStack element) {
        if (element == null) {
            return false;
        }
        int[] ids = OreDictionary.getOreIDs(element);
        for (int id : ids) {
            if (id == oreId) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<ItemStack> getAll() {
        List<ItemStack> ores = OreDictionary.getOres(oreName, false);
        return ores != null ? ores : Collections.emptyList();
    }
}
