package de.maxhenkel.pipez.recipes;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.RecipeSorter;
import net.minecraftforge.oredict.ShapedOreRecipe;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;
import de.maxhenkel.pipez.PipezMod;
import de.maxhenkel.pipez.blocks.ModBlocks;
import de.maxhenkel.pipez.items.ModItems;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;

public final class ModRecipes {

    private ModRecipes() {}

    public static void init() {
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ModBlocks.ITEM_PIPE, 16),
                "III",
                "DRD",
                "III",
                'I',
                "ingotIron",
                'D',
                Blocks.dropper,
                'R',
                "dustRedstone"));

        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ModBlocks.FLUID_PIPE, 16),
                "III",
                "BRB",
                "III",
                'I',
                "ingotIron",
                'B',
                Items.bucket,
                'R',
                "dustRedstone"));

        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ModBlocks.ENERGY_PIPE, 16),
                "III",
                "BRB",
                "III",
                'I',
                "ingotIron",
                'B',
                "blockRedstone",
                'R',
                "dustRedstone"));

        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ModBlocks.UNIVERSAL_PIPE, 6),
                "IEF",
                "MRM",
                "IEF",
                'I',
                ModBlocks.ITEM_PIPE,
                'E',
                ModBlocks.ENERGY_PIPE,
                'F',
                ModBlocks.FLUID_PIPE,
                'R',
                "blockRedstone",
                'M',
                "ingotIron"));

        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ModItems.WRENCH, 1),
                " F ",
                " SF",
                "S  ",
                'F',
                Items.flint,
                'S',
                "stickWood"));

        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ModItems.FILTER_DESTINATION_TOOL, 1),
                "III",
                "RGR",
                "IBI",
                'I',
                "ingotIron",
                'R',
                "dustRedstone",
                'G',
                "paneGlass",
                'B',
                Blocks.stone_button));

        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ModItems.BASIC_UPGRADE, 1),
                "INI",
                "NRN",
                "INI",
                'I',
                "ingotIron",
                'N',
                getIronNuggetIngredient(),
                'R',
                "dustRedstone"));

        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ModItems.IMPROVED_UPGRADE, 1),
                "GRG",
                "RUR",
                "GRG",
                'G',
                "ingotGold",
                'R',
                "dustRedstone",
                'U',
                ModItems.BASIC_UPGRADE));

        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ModItems.ADVANCED_UPGRADE, 1),
                "DRD",
                "RUR",
                "DRD",
                'D',
                "gemDiamond",
                'R',
                "blockRedstone",
                'U',
                ModItems.IMPROVED_UPGRADE));

        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ModItems.ULTIMATE_UPGRADE, 1),
                "NRN",
                "RUR",
                "NRN",
                'N',
                getNetheriteIngotIngredient(),
                'R',
                "blockRedstone",
                'U',
                ModItems.ADVANCED_UPGRADE));

        // Register OreDict entry for Pipez wrench
        OreDictionary.registerOre("craftingToolWrench", ModItems.WRENCH);

        // Custom NBT clear & copy recipes
        RecipeSorter.register(
            PipezMod.MODID + ":clear_nbt",
            ClearNbtRecipe.class,
            RecipeSorter.Category.SHAPELESS,
            "after:minecraft:shapeless");
        RecipeSorter.register(
            PipezMod.MODID + ":copy_nbt",
            CopyNbtRecipe.class,
            RecipeSorter.Category.SHAPELESS,
            "after:minecraft:shapeless");

        GameRegistry.addRecipe(new ClearNbtRecipe());
        CopyNbtRecipe copyRecipe = new CopyNbtRecipe();
        GameRegistry.addRecipe(copyRecipe);
        FMLCommonHandler.instance()
            .bus()
            .register(copyRecipe);
    }

    private static Object getIronNuggetIngredient() {
        if (Loader.isModLoaded("gregtech")) {
            return GregTechBridge.getIronNuggetOreDict();
        }
        return "nuggetIron";
    }

    private static Object getNetheriteIngotIngredient() {
        if (Loader.isModLoaded("etfuturum")) {
            Object efrNetherite = EtFuturumBridge.getNetheriteIngredient();
            if (efrNetherite != null) {
                return efrNetherite;
            }
        }
        if (OreDictionary.doesOreNameExist("ingotNetherite") && !OreDictionary.getOres("ingotNetherite", false)
            .isEmpty()) {
            return "ingotNetherite";
        }
        return Items.nether_star;
    }

    private static final class GregTechBridge {

        static String getIronNuggetOreDict() {
            return OrePrefixes.nugget.get(Materials.Iron)
                .toString();
        }
    }

    private static final class EtFuturumBridge {

        static Object getNetheriteIngredient() {
            if (ganymedes01.etfuturum.ModItems.NETHERITE_INGOT.isEnabled()) {
                return "ingotNetherite";
            }
            return null;
        }
    }
}
