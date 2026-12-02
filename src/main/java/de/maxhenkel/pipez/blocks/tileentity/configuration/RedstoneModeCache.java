package de.maxhenkel.pipez.blocks.tileentity.configuration;

import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.item.ItemStack;

import de.maxhenkel.pipez.blocks.tileentity.UpgradeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;

public class RedstoneModeCache extends CachedPipeConfiguration<UpgradeTileEntity.RedstoneMode> {

    public RedstoneModeCache(Supplier<ItemStack[]> upgradeInventory,
        Function<PipeType<?>, UpgradeTileEntity.RedstoneMode> defaultValue, Runnable onDirty) {
        super(upgradeInventory, defaultValue, onDirty);
    }

    @Override
    public UpgradeTileEntity.RedstoneMode get(PipeType<?> pipeType, ItemStack stack) {
        return pipeType.getRedstoneMode(stack);
    }

    @Override
    public void set(PipeType<?> pipeType, ItemStack stack, UpgradeTileEntity.RedstoneMode value) {
        pipeType.setRedstoneMode(stack, value);
    }
}
