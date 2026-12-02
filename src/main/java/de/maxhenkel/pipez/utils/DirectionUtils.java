package de.maxhenkel.pipez.utils;

import java.util.Locale;

import net.minecraftforge.common.util.ForgeDirection;

public final class DirectionUtils {

    private DirectionUtils() {}

    public static String getDirectionName(ForgeDirection dir) {
        return dir.name()
            .toLowerCase(Locale.ROOT);
    }

    public static char getDirectionInitial(ForgeDirection dir) {
        return dir.name()
            .charAt(0);
    }
}
