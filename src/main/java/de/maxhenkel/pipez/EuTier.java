package de.maxhenkel.pipez;

import net.minecraft.util.EnumChatFormatting;

public enum EuTier {

    LV(1, "lv", "LV", 32L, EnumChatFormatting.GRAY.toString()),
    MV(2, "mv", "MV", 128L, EnumChatFormatting.AQUA.toString()),
    HV(3, "hv", "HV", 512L, EnumChatFormatting.GOLD.toString()),
    EV(4, "ev", "EV", 2048L, EnumChatFormatting.DARK_PURPLE.toString()),
    IV(5, "iv", "IV", 8192L, EnumChatFormatting.BLUE.toString()),
    LUV(6, "luv", "LuV", 32768L, EnumChatFormatting.LIGHT_PURPLE.toString()),
    ZPM(7, "zpm", "ZPM", 131072L, EnumChatFormatting.AQUA.toString()),
    UV(8, "uv", "UV", 524288L, EnumChatFormatting.DARK_GREEN.toString()),
    UHV(9, "uhv", "UHV", 2097152L, EnumChatFormatting.DARK_RED.toString()),
    UEV(10, "uev", "UEV", 8388608L, EnumChatFormatting.DARK_GRAY.toString()),
    UIV(11, "uiv", "UIV", 33554432L, EnumChatFormatting.RED.toString()),
    UMV(12, "umv", "UMV", 134217728L, EnumChatFormatting.DARK_PURPLE.toString() + EnumChatFormatting.BOLD),
    UXV(13, "uxv", "UXV", 536870912L, EnumChatFormatting.GOLD.toString() + EnumChatFormatting.BOLD),
    MAX(14, "max", "MAX", Integer.MAX_VALUE - 7L, EnumChatFormatting.YELLOW.toString() + EnumChatFormatting.BOLD);

    private final int tierIndex;
    private final String id;
    private final String shortName;
    private final long voltage;
    private final String colorPrefix;

    EuTier(int tierIndex, String id, String shortName, long voltage, String colorPrefix) {
        this.tierIndex = tierIndex;
        this.id = id;
        this.shortName = shortName;
        this.voltage = voltage;
        this.colorPrefix = colorPrefix;
    }

    public int getTierIndex() {
        return tierIndex;
    }

    public String getId() {
        return id;
    }

    public String getBlockName() {
        return id + "_eu_pipe";
    }

    public String getShortName() {
        return shortName;
    }

    public long getVoltage() {
        return voltage;
    }

    public String getColoredName() {
        return colorPrefix + shortName + EnumChatFormatting.RESET;
    }
}
