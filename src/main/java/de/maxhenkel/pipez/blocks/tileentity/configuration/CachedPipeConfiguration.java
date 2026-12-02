package de.maxhenkel.pipez.blocks.tileentity.configuration;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;

import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;

public abstract class CachedPipeConfiguration<T> {

    private final Map<PipeType<?>, T>[] cachedValues;
    protected final Supplier<ItemStack[]> upgradeInventory;
    protected final Function<PipeType<?>, T> defaultValue;
    protected final Runnable onDirty;

    @SuppressWarnings("unchecked")
    public CachedPipeConfiguration(Supplier<ItemStack[]> upgradeInventory, Function<PipeType<?>, T> defaultValue,
        Runnable onDirty) {
        this.upgradeInventory = upgradeInventory;
        this.defaultValue = defaultValue;
        this.onDirty = onDirty;
        this.cachedValues = new HashMap[6];
    }

    public T getValue(ForgeDirection side, PipeType<?> pipeType) {
        int idx = side.ordinal();
        if (idx < 0 || idx >= 6) {
            return defaultValue.apply(pipeType);
        }
        Map<PipeType<?>, T> map = cachedValues[idx];
        if (map == null) {
            map = new HashMap<>();
            cachedValues[idx] = map;
        }
        if (map.containsKey(pipeType)) {
            return map.get(pipeType);
        }
        ItemStack stack = upgradeInventory.get()[idx];
        T value = stack != null ? get(pipeType, stack) : null;
        if (stack == null || value == null) {
            return putDefault(pipeType, map);
        }
        map.put(pipeType, value);
        return value;
    }

    public T putDefault(PipeType<?> pipeType, Map<PipeType<?>, T> map) {
        T def = defaultValue.apply(pipeType);
        map.put(pipeType, def);
        return def;
    }

    public void setValue(ForgeDirection side, PipeType<?> pipeType, T value) {
        int idx = side.ordinal();
        if (idx < 0 || idx >= 6) {
            return;
        }
        Map<PipeType<?>, T> map = cachedValues[idx];
        if (map == null) {
            map = new HashMap<>();
            cachedValues[idx] = map;
        }
        ItemStack stack = upgradeInventory.get()[idx];
        if (stack == null) {
            return;
        }
        map.put(pipeType, value);
        set(pipeType, stack, value);
        onDirty.run();
    }

    public void invalidate() {
        for (Map<PipeType<?>, T> map : cachedValues) {
            if (map != null) {
                map.clear();
            }
        }
    }

    public abstract T get(PipeType<?> pipeType, ItemStack stack);

    public abstract void set(PipeType<?> pipeType, ItemStack stack, T value);
}
