package de.maxhenkel.pipez;

import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import de.maxhenkel.pipez.tag.ITag;
import de.maxhenkel.pipez.tag.OreDictItemTag;
import de.maxhenkel.pipez.tag.TagUtils;

public class ItemFilter extends Filter<ItemFilter, ItemStack> {

    public ItemFilter(UUID id, @Nullable ITag<ItemStack> tag, @Nullable NBTTagCompound metadata, boolean exactMetadata,
        @Nullable DirectionalPosition destination, boolean invert) {
        super(id, tag, metadata, exactMetadata, destination, invert);
    }

    public ItemFilter() {
        this(UUID.randomUUID(), null, null, false, null, false);
    }

    @Override
    public ItemFilter copy() {
        return new ItemFilter(
            id,
            tag,
            metadata != null ? (NBTTagCompound) metadata.copy() : null,
            exactMetadata,
            destination,
            invert);
    }

    @Override
    @Nullable
    protected ITag<ItemStack> readTag(boolean single, String name) {
        if (single) {
            return TagUtils.parseItem(name, false);
        }
        return new OreDictItemTag(name);
    }
}
