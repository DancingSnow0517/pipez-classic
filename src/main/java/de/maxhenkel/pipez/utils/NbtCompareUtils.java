package de.maxhenkel.pipez.utils;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

public final class NbtCompareUtils {

    private NbtCompareUtils() {}

    public static boolean deepExactCompare(NBTBase meta, NBTBase item) {
        if (meta instanceof NBTTagCompound) {
            if (!(item instanceof NBTTagCompound)) {
                return false;
            }
            NBTTagCompound c = (NBTTagCompound) meta;
            NBTTagCompound i = (NBTTagCompound) item;
            Set<String> allKeys = new HashSet<>();
            allKeys.addAll(c.func_150296_c());
            allKeys.addAll(i.func_150296_c());
            for (String key : allKeys) {
                if (c.hasKey(key) && i.hasKey(key)) {
                    NBTBase cTag = c.getTag(key);
                    NBTBase iTag = i.getTag(key);
                    if (cTag == null || iTag == null || !deepExactCompare(cTag, iTag)) {
                        return false;
                    }
                } else {
                    return false;
                }
            }
            return true;
        } else if (meta instanceof NBTTagList) {
            if (!(item instanceof NBTTagList)) {
                return false;
            }
            NBTTagList l = (NBTTagList) meta;
            NBTTagList il = (NBTTagList) item;
            if (l.tagCount() != il.tagCount()) {
                return false;
            }
            for (int a = 0; a < l.tagCount(); a++) {
                boolean matched = false;
                for (int b = 0; b < il.tagCount(); b++) {
                    if (deepExactCompare(getListElement(l, a), getListElement(il, b))) {
                        matched = true;
                        break;
                    }
                }
                if (!matched) {
                    return false;
                }
            }
            return true;
        } else {
            return meta.equals(item);
        }
    }

    public static boolean deepFuzzyCompare(NBTBase meta, NBTBase item) {
        if (meta instanceof NBTTagCompound) {
            if (!(item instanceof NBTTagCompound)) {
                return false;
            }
            NBTTagCompound c = (NBTTagCompound) meta;
            NBTTagCompound i = (NBTTagCompound) item;
            Set<String> keys = c.func_150296_c();
            for (String key : keys) {
                NBTBase nbt = c.getTag(key);
                NBTBase iNbt = i.getTag(key);
                if (nbt != null && iNbt != null && iNbt.getId() == nbt.getId()) {
                    if (!deepFuzzyCompare(nbt, iNbt)) {
                        return false;
                    }
                } else {
                    return false;
                }
            }
            return true;
        } else if (meta instanceof NBTTagList) {
            if (!(item instanceof NBTTagList)) {
                return false;
            }
            NBTTagList l = (NBTTagList) meta;
            NBTTagList il = (NBTTagList) item;
            for (int a = 0; a < l.tagCount(); a++) {
                boolean matched = false;
                for (int b = 0; b < il.tagCount(); b++) {
                    if (deepFuzzyCompare(getListElement(l, a), getListElement(il, b))) {
                        matched = true;
                        break;
                    }
                }
                if (!matched) {
                    return false;
                }
            }
            return true;
        } else {
            return meta.equals(item);
        }
    }

    private static NBTBase getListElement(NBTTagList list, int index) {
        // NBTTagList.tagList is private, use getCompoundTagAt for compounds (type 10) or fallback to string
        // representation
        if (list.func_150303_d() == 10) {
            return list.getCompoundTagAt(index);
        }
        return new net.minecraft.nbt.NBTTagString(list.getStringTagAt(index));
    }
}
