package de.maxhenkel.pipez.tag;

import javax.annotation.Nullable;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.oredict.OreDictionary;

import cpw.mods.fml.common.registry.GameData;

public final class TagUtils {

    private TagUtils() {}

    @Nullable
    public static ITag<ItemStack> parseItem(String input, boolean nullIfNotFound) {
        if (input == null) {
            return null;
        }
        String text = input.trim();
        if (text.isEmpty()) {
            return null;
        }
        if (text.startsWith("#")) {
            String oreName = text.substring(1)
                .trim();
            if (oreName.isEmpty()) {
                return null;
            }
            if (nullIfNotFound && !OreDictionary.doesOreNameExist(oreName)) {
                return null;
            }
            return new OreDictItemTag(oreName);
        }

        int meta = OreDictionary.WILDCARD_VALUE;
        String itemName = text;
        int atIdx = text.lastIndexOf('@');
        if (atIdx > 0) {
            String metaStr = text.substring(atIdx + 1);
            itemName = text.substring(0, atIdx);
            try {
                meta = Integer.parseInt(metaStr);
            } catch (NumberFormatException e) {
                return null;
            }
        }

        Item item = GameData.getItemRegistry()
            .getObject(itemName);
        if (item == null && !itemName.contains(":")) {
            itemName = "minecraft:" + itemName;
            item = GameData.getItemRegistry()
                .getObject(itemName);
        }
        if (item == null) {
            return null;
        }
        String canonicalName = GameData.getItemRegistry()
            .getNameForObject(item);
        return new SingleItemTag(canonicalName != null ? canonicalName : itemName, item, meta);
    }

    @Nullable
    public static ITag<ItemStack> fromItemStack(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return null;
        }
        String name = GameData.getItemRegistry()
            .getNameForObject(stack.getItem());
        if (name == null) {
            return null;
        }
        int meta = OreDictionary.WILDCARD_VALUE;
        if (!stack.isItemStackDamageable() && (stack.getHasSubtypes() || stack.getItemDamage() != 0)) {
            meta = stack.getItemDamage();
        }
        return new SingleItemTag(name, stack.getItem(), meta);
    }

    @Nullable
    public static ITag<Fluid> parseFluid(String input, boolean nullIfNotFound) {
        if (input == null) {
            return null;
        }
        String text = input.trim();
        if (text.isEmpty()) {
            return null;
        }
        if (text.startsWith("#")) {
            text = text.substring(1)
                .trim();
        }
        Fluid fluid = FluidRegistry.getFluid(text);
        if (fluid == null && text.contains(":")) {
            fluid = FluidRegistry.getFluid(text.substring(text.indexOf(':') + 1));
        }
        if (fluid == null) {
            return null;
        }
        return new SingleFluidTag(fluid.getName(), fluid);
    }
}
