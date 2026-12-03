package de.maxhenkel.pipez.recipes;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.RecipeSorter;
import net.minecraftforge.oredict.ShapedOreRecipe;

import bartworks.system.material.WerkstoffLoader;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;
import de.maxhenkel.pipez.EuTier;
import de.maxhenkel.pipez.PipezMod;
import de.maxhenkel.pipez.Upgrade;
import de.maxhenkel.pipez.blocks.ModBlocks;
import de.maxhenkel.pipez.blocks.PipeBlock;
import de.maxhenkel.pipez.items.ModItems;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipeBuilder;

public final class ModRecipes {

    private ModRecipes() {}

    public static void init() {
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                ModBlocks.createPipeStack(PipeBlock.ITEM, 16),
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
                ModBlocks.createPipeStack(PipeBlock.FLUID, 16),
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
                ModBlocks.createPipeStack(PipeBlock.ENERGY, 16),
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
                ModBlocks.createPipeStack(PipeBlock.UNIVERSAL, 6),
                "IEF",
                "MRM",
                "IEF",
                'I',
                ModBlocks.createPipeStack(PipeBlock.ITEM, 1),
                'E',
                ModBlocks.createPipeStack(PipeBlock.ENERGY, 1),
                'F',
                ModBlocks.createPipeStack(PipeBlock.FLUID, 1),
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
                ModItems.createUpgradeStack(Upgrade.BASIC, 1),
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
                ModItems.createUpgradeStack(Upgrade.IMPROVED, 1),
                "GRG",
                "RUR",
                "GRG",
                'G',
                "ingotGold",
                'R',
                "dustRedstone",
                'U',
                ModItems.createUpgradeStack(Upgrade.BASIC, 1)));

        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                ModItems.createUpgradeStack(Upgrade.ADVANCED, 1),
                "DRD",
                "RUR",
                "DRD",
                'D',
                "gemDiamond",
                'R',
                "blockRedstone",
                'U',
                ModItems.createUpgradeStack(Upgrade.IMPROVED, 1)));

        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                ModItems.createUpgradeStack(Upgrade.ULTIMATE, 1),
                "NRN",
                "RUR",
                "NRN",
                'N',
                getNetheriteIngotIngredient(),
                'R',
                "blockRedstone",
                'U',
                ModItems.createUpgradeStack(Upgrade.ADVANCED, 1)));

        if (Loader.isModLoaded("gregtech")) {
            GregTechBridge.registerEuPipeRecipes();
        }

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

        static void registerEuPipeRecipes() {
            int registered = 0;
            for (EuTier tier : EuTier.values()) {
                ItemStack plate = getPlateForTier(tier, 6);
                ItemStack cable = getCableForTier(tier, 2);
                if (plate == null || cable == null) {
                    PipezMod.LOGGER.warn(
                        "Skipping EU pipe assembler recipe for {}: plate={}, cable={}",
                        tier.getShortName(),
                        plate,
                        cable);
                    continue;
                }
                GTValues.RA.stdBuilder()
                    .itemInputs(plate, cable)
                    .itemOutputs(ModBlocks.createEuPipeStack(tier, 16))
                    .duration(10 * GTRecipeBuilder.SECONDS)
                    .eut(GTValues.VP[tier.getTierIndex()])
                    .addTo(RecipeMaps.assemblerRecipes);
                registered++;
            }
            PipezMod.LOGGER.info("Registered {} GregTech assembler recipes for EU pipes", registered);
        }

        private static ItemStack getPlateForTier(EuTier tier, int amount) {
            switch (tier) {
                case LV:
                    return GTOreDictUnificator.get(OrePrefixes.plate, Materials.Steel, amount);
                case MV:
                    return GTOreDictUnificator.get(OrePrefixes.plate, Materials.Aluminium, amount);
                case HV:
                    return GTOreDictUnificator.get(OrePrefixes.plate, Materials.StainlessSteel, amount);
                case EV:
                    return GTOreDictUnificator.get(OrePrefixes.plate, Materials.Titanium, amount);
                case IV:
                    return GTOreDictUnificator.get(OrePrefixes.plate, Materials.TungstenSteel, amount);
                case LUV: {
                    ItemStack rpp = WerkstoffLoader.RhodiumPlatedPalladium.get(OrePrefixes.plate, amount);
                    return rpp != null ? rpp : GTOreDictUnificator.get(OrePrefixes.plate, Materials.Chrome, amount);
                }
                case ZPM:
                    return GTOreDictUnificator.get(OrePrefixes.plate, Materials.Iridium, amount);
                case UV:
                    return GTOreDictUnificator.get(OrePrefixes.plate, Materials.Osmium, amount);
                case UHV:
                    return GTOreDictUnificator.get(OrePrefixes.plate, Materials.Neutronium, amount);
                case UEV:
                    return GTOreDictUnificator.get(OrePrefixes.plate, Materials.Bedrockium, amount);
                case UIV:
                    return GTOreDictUnificator.get(OrePrefixes.plate, Materials.BlackPlutonium, amount);
                case UMV:
                    return GTOreDictUnificator.get(OrePrefixes.plate, Materials.Infinity, amount);
                case UXV:
                    return GTOreDictUnificator.get(OrePrefixes.plate, Materials.SpaceTime, amount);
                case MAX: {
                    ItemStack eternity = GTOreDictUnificator.get(OrePrefixes.plate, Materials.Eternity, amount);
                    return eternity != null ? eternity
                        : GTOreDictUnificator.get(OrePrefixes.plate, Materials.Universium, amount);
                }
                default:
                    return null;
            }
        }

        private static ItemStack getCableForTier(EuTier tier, int amount) {
            switch (tier) {
                case LV:
                    return GTOreDictUnificator.get(OrePrefixes.cableGt01, Materials.Tin, amount);
                case MV:
                    return GTOreDictUnificator.get(OrePrefixes.cableGt01, Materials.Copper, amount);
                case HV:
                    return GTOreDictUnificator.get(OrePrefixes.cableGt01, Materials.Gold, amount);
                case EV:
                    return GTOreDictUnificator.get(OrePrefixes.cableGt01, Materials.Aluminium, amount);
                case IV:
                    return GTOreDictUnificator.get(OrePrefixes.cableGt01, Materials.Tungsten, amount);
                case LUV:
                    return GTOreDictUnificator.get(OrePrefixes.cableGt01, Materials.VanadiumGallium, amount);
                case ZPM:
                    return GTOreDictUnificator.get(OrePrefixes.cableGt01, Materials.Naquadah, amount);
                case UV:
                    return GTOreDictUnificator.get(OrePrefixes.cableGt01, Materials.NaquadahAlloy, amount);
                case UHV:
                    return firstCableOrWire(Materials.Bedrockium, Materials.SuperconductorUHV, amount);
                case UEV:
                    return firstCableOrWire(Materials.Draconium, Materials.SuperconductorUEV, amount);
                case UIV:
                    return firstCableOrWire(Materials.DraconiumAwakened, Materials.SuperconductorUIV, amount);
                case UMV:
                    return firstCableOrWire(Materials.Infinity, Materials.SuperconductorUMV, amount);
                case UXV:
                    return GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SpaceTime, amount);
                case MAX:
                    return GTOreDictUnificator.get(OrePrefixes.wireGt01, Materials.SpaceTime, amount);
                default:
                    return null;
            }
        }

        private static ItemStack firstCableOrWire(Materials cableMat, Materials fallbackSuperconductor, int amount) {
            ItemStack cable = GTOreDictUnificator.get(OrePrefixes.cableGt01, cableMat, amount);
            if (cable != null) {
                return cable;
            }
            return GTOreDictUnificator.get(OrePrefixes.wireGt01, fallbackSuperconductor, amount);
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
