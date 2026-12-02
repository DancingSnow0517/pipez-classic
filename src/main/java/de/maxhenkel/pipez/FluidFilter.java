package de.maxhenkel.pipez;

import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;

import de.maxhenkel.pipez.tag.ITag;
import de.maxhenkel.pipez.tag.TagUtils;

public class FluidFilter extends Filter<FluidFilter, Fluid> {

    public FluidFilter(UUID id, @Nullable ITag<Fluid> tag, @Nullable NBTTagCompound metadata, boolean exactMetadata,
        @Nullable DirectionalPosition destination, boolean invert) {
        super(id, tag, metadata, exactMetadata, destination, invert);
    }

    public FluidFilter() {
        this(UUID.randomUUID(), null, null, false, null, false);
    }

    @Override
    public FluidFilter copy() {
        return new FluidFilter(
            id,
            tag,
            metadata != null ? (NBTTagCompound) metadata.copy() : null,
            exactMetadata,
            destination,
            invert);
    }

    @Override
    @Nullable
    protected ITag<Fluid> readTag(boolean single, String name) {
        return TagUtils.parseFluid(name, false);
    }
}
