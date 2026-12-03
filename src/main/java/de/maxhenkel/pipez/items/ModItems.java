package de.maxhenkel.pipez.items;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.registry.GameRegistry;
import de.maxhenkel.pipez.Upgrade;

public final class ModItems {

    public static UpgradeItem UPGRADE;
    public static WrenchItem WRENCH;
    public static FilterDestinationToolItem FILTER_DESTINATION_TOOL;

    private ModItems() {}

    public static void init() {
        UPGRADE = register(new UpgradeItem(), "upgrade");
        WRENCH = register(new WrenchItem(), "wrench");
        FILTER_DESTINATION_TOOL = register(new FilterDestinationToolItem(), "filter_destination_tool");
    }

    public static ItemStack createUpgradeStack(Upgrade tier, int count) {
        return new ItemStack(UPGRADE, count, tier.ordinal());
    }

    private static <T extends Item> T register(T item, String name) {
        GameRegistry.registerItem(item, name);
        return item;
    }
}
