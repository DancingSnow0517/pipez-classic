package de.maxhenkel.pipez.items;

import net.minecraft.item.Item;

import cpw.mods.fml.common.registry.GameRegistry;
import de.maxhenkel.pipez.Upgrade;

public final class ModItems {

    public static UpgradeItem BASIC_UPGRADE;
    public static UpgradeItem IMPROVED_UPGRADE;
    public static UpgradeItem ADVANCED_UPGRADE;
    public static UpgradeItem ULTIMATE_UPGRADE;
    public static UpgradeItem INFINITY_UPGRADE;
    public static WrenchItem WRENCH;
    public static FilterDestinationToolItem FILTER_DESTINATION_TOOL;

    public static UpgradeItem[] ALL_UPGRADES;

    private ModItems() {}

    public static void init() {
        BASIC_UPGRADE = register(new UpgradeItem(Upgrade.BASIC), "basic_upgrade");
        IMPROVED_UPGRADE = register(new UpgradeItem(Upgrade.IMPROVED), "improved_upgrade");
        ADVANCED_UPGRADE = register(new UpgradeItem(Upgrade.ADVANCED), "advanced_upgrade");
        ULTIMATE_UPGRADE = register(new UpgradeItem(Upgrade.ULTIMATE), "ultimate_upgrade");
        INFINITY_UPGRADE = register(new UpgradeItem(Upgrade.INFINITY), "infinity_upgrade");
        WRENCH = register(new WrenchItem(), "wrench");
        FILTER_DESTINATION_TOOL = register(new FilterDestinationToolItem(), "filter_destination_tool");

        ALL_UPGRADES = new UpgradeItem[] { BASIC_UPGRADE, IMPROVED_UPGRADE, ADVANCED_UPGRADE, ULTIMATE_UPGRADE,
            INFINITY_UPGRADE };
    }

    private static <T extends Item> T register(T item, String name) {
        GameRegistry.registerItem(item, name);
        return item;
    }
}
