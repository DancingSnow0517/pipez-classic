package de.maxhenkel.pipez;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

public class ServerConfig {

    public int itemPipeSpeed = 20;
    public int itemPipeAmount = 4;
    public int itemPipeSpeedBasic = 15;
    public int itemPipeAmountBasic = 8;
    public int itemPipeSpeedImproved = 10;
    public int itemPipeAmountImproved = 16;
    public int itemPipeSpeedAdvanced = 5;
    public int itemPipeAmountAdvanced = 32;
    public int itemPipeSpeedUltimate = 1;
    public int itemPipeAmountUltimate = 64;

    public int fluidPipeAmount = 50;
    public int fluidPipeAmountBasic = 100;
    public int fluidPipeAmountImproved = 500;
    public int fluidPipeAmountAdvanced = 2000;
    public int fluidPipeAmountUltimate = 10000;

    public int energyPipeAmount = 256;
    public int energyPipeAmountBasic = 1024;
    public int energyPipeAmountImproved = 8192;
    public int energyPipeAmountAdvanced = 32768;
    public int energyPipeAmountUltimate = 131072;

    public int euPipeAmperage = 1;
    public int euPipeAmperageBasic = 4;
    public int euPipeAmperageImproved = 16;
    public int euPipeAmperageAdvanced = 64;
    public int euPipeAmperageUltimate = 256;

    public void load(File configFile) {
        Configuration config = new Configuration(configFile);
        config.load();

        String itemCat = "item_pipe";
        itemPipeSpeed = config.getInt(
            "speed_no_upgrade",
            itemCat,
            20,
            1,
            Integer.MAX_VALUE,
            "The speed at which items are transferred (1 = every tick)");
        itemPipeAmount = config
            .getInt("amount_no_upgrade", itemCat, 4, 1, Integer.MAX_VALUE, "The amount of items transferred");
        itemPipeSpeedBasic = config.getInt(
            "speed_basic",
            itemCat,
            15,
            1,
            Integer.MAX_VALUE,
            "The speed at which items are transferred with basic upgrade");
        itemPipeAmountBasic = config.getInt(
            "amount_basic",
            itemCat,
            8,
            1,
            Integer.MAX_VALUE,
            "The amount of items transferred with basic upgrade");
        itemPipeSpeedImproved = config.getInt(
            "speed_improved",
            itemCat,
            10,
            1,
            Integer.MAX_VALUE,
            "The speed at which items are transferred with improved upgrade");
        itemPipeAmountImproved = config.getInt(
            "amount_improved",
            itemCat,
            16,
            1,
            Integer.MAX_VALUE,
            "The amount of items transferred with improved upgrade");
        itemPipeSpeedAdvanced = config.getInt(
            "speed_advanced",
            itemCat,
            5,
            1,
            Integer.MAX_VALUE,
            "The speed at which items are transferred with advanced upgrade");
        itemPipeAmountAdvanced = config.getInt(
            "amount_advanced",
            itemCat,
            32,
            1,
            Integer.MAX_VALUE,
            "The amount of items transferred with advanced upgrade");
        itemPipeSpeedUltimate = config.getInt(
            "speed_ultimate",
            itemCat,
            1,
            1,
            Integer.MAX_VALUE,
            "The speed at which items are transferred with ultimate upgrade");
        itemPipeAmountUltimate = config.getInt(
            "amount_ultimate",
            itemCat,
            64,
            1,
            Integer.MAX_VALUE,
            "The amount of items transferred with ultimate upgrade");

        String fluidCat = "fluid_pipe";
        fluidPipeAmount = config
            .getInt("amount_no_upgrade", fluidCat, 50, 1, Integer.MAX_VALUE, "The amount of mB transferred each tick");
        fluidPipeAmountBasic = config.getInt(
            "amount_basic",
            fluidCat,
            100,
            1,
            Integer.MAX_VALUE,
            "The amount of mB transferred each tick with basic upgrade");
        fluidPipeAmountImproved = config.getInt(
            "amount_improved",
            fluidCat,
            500,
            1,
            Integer.MAX_VALUE,
            "The amount of mB transferred each tick with improved upgrade");
        fluidPipeAmountAdvanced = config.getInt(
            "amount_advanced",
            fluidCat,
            2000,
            1,
            Integer.MAX_VALUE,
            "The amount of mB transferred each tick with advanced upgrade");
        fluidPipeAmountUltimate = config.getInt(
            "amount_ultimate",
            fluidCat,
            10000,
            1,
            Integer.MAX_VALUE,
            "The amount of mB transferred each tick with ultimate upgrade");

        String energyCat = "energy_pipe";
        energyPipeAmount = config.getInt(
            "amount_no_upgrade",
            energyCat,
            256,
            1,
            Integer.MAX_VALUE,
            "The amount of RF transferred each tick");
        energyPipeAmountBasic = config.getInt(
            "amount_basic",
            energyCat,
            1024,
            1,
            Integer.MAX_VALUE,
            "The amount of RF transferred each tick with basic upgrade");
        energyPipeAmountImproved = config.getInt(
            "amount_improved",
            energyCat,
            8192,
            1,
            Integer.MAX_VALUE,
            "The amount of RF transferred each tick with improved upgrade");
        energyPipeAmountAdvanced = config.getInt(
            "amount_advanced",
            energyCat,
            32768,
            1,
            Integer.MAX_VALUE,
            "The amount of RF transferred each tick with advanced upgrade");
        energyPipeAmountUltimate = config.getInt(
            "amount_ultimate",
            energyCat,
            131072,
            1,
            Integer.MAX_VALUE,
            "The amount of RF transferred each tick with ultimate upgrade");

        String euCat = "eu_pipe";
        euPipeAmperage = config.getInt(
            "amperage_no_upgrade",
            euCat,
            1,
            1,
            Integer.MAX_VALUE,
            "The maximum EU amperage transferred each tick without an upgrade");
        euPipeAmperageBasic = config.getInt(
            "amperage_basic",
            euCat,
            4,
            1,
            Integer.MAX_VALUE,
            "The maximum EU amperage transferred each tick with basic upgrade");
        euPipeAmperageImproved = config.getInt(
            "amperage_improved",
            euCat,
            16,
            1,
            Integer.MAX_VALUE,
            "The maximum EU amperage transferred each tick with improved upgrade");
        euPipeAmperageAdvanced = config.getInt(
            "amperage_advanced",
            euCat,
            64,
            1,
            Integer.MAX_VALUE,
            "The maximum EU amperage transferred each tick with advanced upgrade");
        euPipeAmperageUltimate = config.getInt(
            "amperage_ultimate",
            euCat,
            256,
            1,
            Integer.MAX_VALUE,
            "The maximum EU amperage transferred each tick with ultimate upgrade");

        if (config.hasChanged()) {
            config.save();
        }
    }
}
