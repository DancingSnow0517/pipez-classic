package de.maxhenkel.pipez;

import java.util.Objects;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;

import de.maxhenkel.pipez.tag.ITag;

public abstract class Filter<F extends Filter<F, T>, T> {

    protected UUID id;
    @Nullable
    protected ITag<T> tag;
    @Nullable
    protected NBTTagCompound metadata;
    protected boolean exactMetadata;
    @Nullable
    protected DirectionalPosition destination;
    protected boolean invert;

    public Filter(UUID id, @Nullable ITag<T> tag, @Nullable NBTTagCompound metadata, boolean exactMetadata,
        @Nullable DirectionalPosition destination, boolean invert) {
        this.id = id;
        this.tag = tag;
        this.metadata = metadata;
        this.exactMetadata = exactMetadata;
        this.destination = destination;
        this.invert = invert;
    }

    public UUID getId() {
        return id;
    }

    @Nullable
    public ITag<T> getTag() {
        return tag;
    }

    public void setTag(@Nullable ITag<T> tag) {
        this.tag = tag;
    }

    @Nullable
    public NBTTagCompound getMetadata() {
        return metadata;
    }

    public void setMetadata(@Nullable NBTTagCompound metadata) {
        this.metadata = metadata;
    }

    @Nullable
    public DirectionalPosition getDestination() {
        return destination;
    }

    public void setDestination(@Nullable DirectionalPosition destination) {
        this.destination = destination;
    }

    public boolean isInvert() {
        return invert;
    }

    public void setInvert(boolean invert) {
        this.invert = invert;
    }

    public boolean isExactMetadata() {
        return exactMetadata;
    }

    public void setExactMetadata(boolean exactMetadata) {
        this.exactMetadata = exactMetadata;
    }

    public abstract F copy();

    @Nullable
    protected abstract ITag<T> readTag(boolean single, String name);

    public NBTTagCompound writeToNBT() {
        NBTTagCompound compound = new NBTTagCompound();
        compound.setLong("IDMost", id.getMostSignificantBits());
        compound.setLong("IDLeast", id.getLeastSignificantBits());
        if (tag != null) {
            compound.setBoolean("TagSingle", tag.isSingle());
            compound.setString("TagName", tag.getName());
        }
        if (metadata != null) {
            compound.setTag("Metadata", metadata.copy());
        }
        compound.setBoolean("ExactMetadata", exactMetadata);
        if (destination != null) {
            compound.setTag("Destination", destination.writeToNBT());
        }
        compound.setBoolean("Invert", invert);
        return compound;
    }

    public void readFromNBT(NBTTagCompound compound) {
        if (compound.hasKey("IDMost") && compound.hasKey("IDLeast")) {
            this.id = new UUID(compound.getLong("IDMost"), compound.getLong("IDLeast"));
        } else {
            this.id = UUID.randomUUID();
        }
        if (compound.hasKey("TagName")) {
            boolean single = compound.getBoolean("TagSingle");
            String name = compound.getString("TagName");
            this.tag = readTag(single, name);
        } else {
            this.tag = null;
        }
        if (compound.hasKey("Metadata", 10)) {
            this.metadata = (NBTTagCompound) compound.getCompoundTag("Metadata")
                .copy();
        } else {
            this.metadata = null;
        }
        this.exactMetadata = compound.getBoolean("ExactMetadata");
        if (compound.hasKey("Destination", 10)) {
            this.destination = DirectionalPosition.readFromNBT(compound.getCompoundTag("Destination"));
        } else {
            this.destination = null;
        }
        this.invert = compound.getBoolean("Invert");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Filter<?, ?> filter = (Filter<?, ?>) o;
        return Objects.equals(id, filter.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
