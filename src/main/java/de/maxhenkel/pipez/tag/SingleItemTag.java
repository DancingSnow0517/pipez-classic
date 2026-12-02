package de.maxhenkel.pipez.tag;

import java.util.Collections;
import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

public class SingleItemTag implements ITag<ItemStack> {

    private final String name;
    private final Item item;
    private final int meta;
    private final ItemStack displayStack;

    public SingleItemTag(String registryName, Item item, int meta) {
        this.item = item;
        this.meta = meta;
        this.name = meta == OreDictionary.WILDCARD_VALUE ? registryName : registryName + "@" + meta;
        this.displayStack = new ItemStack(item, 1, meta == OreDictionary.WILDCARD_VALUE ? 0 : meta);
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public boolean isSingle() {
        return true;
    }

    public Item getItem() {
        return item;
    }

    public int getMeta() {
        return meta;
    }

    @Override
    public boolean contains(ItemStack element) {
        if (element == null || element.getItem() != item) {
            return false;
        }
        return meta == OreDictionary.WILDCARD_VALUE || element.getItemDamage() == meta;
    }

    @Override
    public List<ItemStack> getAll() {
        return Collections.singletonList(displayStack);
    }
}
