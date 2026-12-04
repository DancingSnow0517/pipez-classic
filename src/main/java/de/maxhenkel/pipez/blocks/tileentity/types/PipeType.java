package de.maxhenkel.pipez.blocks.tileentity.types;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import de.maxhenkel.pipez.DirectionalPosition;
import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.Upgrade;
import de.maxhenkel.pipez.blocks.tileentity.PipeLogicTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.UpgradeTileEntity;
import de.maxhenkel.pipez.items.UpgradeItem;

public abstract class PipeType<T> {

    public abstract String getKey();

    public abstract void tick(PipeLogicTileEntity tileEntity);

    public abstract int getRate(@Nullable Upgrade upgrade);

    public abstract boolean canInsert(PipeTileEntity.Connection connection);

    @Nullable
    public abstract Filter<?, T> createFilter();

    public abstract String getTranslationKey();

    public abstract ItemStack getIcon();

    public abstract String getTransferText(@Nullable Upgrade upgrade);

    public String getTransferText(PipeLogicTileEntity tileEntity, @Nullable Upgrade upgrade) {
        return getTransferText(upgrade);
    }

    public NBTTagCompound writeTransferTooltip(PipeLogicTileEntity tileEntity, @Nullable Upgrade upgrade) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Raw", getTransferText(tileEntity, upgrade));
        return tag;
    }

    protected static NBTTagCompound createLocalizedTooltip(String key, TooltipArg... args) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Key", key);
        if (args.length > 0) {
            NBTTagList argList = new NBTTagList();
            for (TooltipArg arg : args) {
                NBTTagCompound argTag = new NBTTagCompound();
                argTag.setString("Value", arg.value);
                if (arg.translate) {
                    argTag.setBoolean("Translate", true);
                }
                argList.appendTag(argTag);
            }
            tag.setTag("Args", argList);
        }
        return tag;
    }

    @Nullable
    public static String readTransferTooltip(NBTTagCompound tag) {
        if (tag.hasKey("Key", 8)) {
            String key = tag.getString("Key");
            if (!tag.hasKey("Args", 9)) {
                return StatCollector.translateToLocal(key);
            }
            NBTTagList argList = tag.getTagList("Args", 10);
            Object[] resolved = new Object[argList.tagCount()];
            for (int i = 0; i < argList.tagCount(); i++) {
                NBTTagCompound argTag = argList.getCompoundTagAt(i);
                String value = argTag.getString("Value");
                resolved[i] = argTag.getBoolean("Translate") ? StatCollector.translateToLocal(value) : value;
            }
            return StatCollector.translateToLocalFormatted(key, resolved);
        }
        if (tag.hasKey("Raw", 8)) {
            return tag.getString("Raw");
        }
        return null;
    }

    protected static final class TooltipArg {

        final String value;
        final boolean translate;

        private TooltipArg(String value, boolean translate) {
            this.value = value;
            this.translate = translate;
        }

        public static TooltipArg literal(Object value) {
            return new TooltipArg(String.valueOf(value), false);
        }

        public static TooltipArg translated(String key) {
            return new TooltipArg(key, true);
        }
    }

    public boolean hasFilter() {
        return true;
    }

    public UpgradeTileEntity.Distribution getDefaultDistribution() {
        return UpgradeTileEntity.Distribution.ROUND_ROBIN;
    }

    public UpgradeTileEntity.RedstoneMode getDefaultRedstoneMode() {
        return UpgradeTileEntity.RedstoneMode.IGNORED;
    }

    public UpgradeTileEntity.FilterMode getDefaultFilterMode() {
        return UpgradeTileEntity.FilterMode.WHITELIST;
    }

    public int getRate(PipeLogicTileEntity tileEntity, ForgeDirection direction) {
        return getRate(tileEntity.getUpgrade(direction));
    }

    public boolean matchesConnection(PipeTileEntity.Connection connection, Filter<?, T> filter) {
        if (filter.getDestination() == null) {
            return true;
        }
        return filter.getDestination()
            .equals(new DirectionalPosition(connection.getPos(), connection.getDirection()));
    }

    public static int getConnectionsNotFullCount(boolean[] connections) {
        int count = 0;
        for (boolean connection : connections) {
            if (!connection) {
                count++;
            }
        }
        return count;
    }

    @Nullable
    protected Upgrade getUpgrade(@Nullable ItemStack stack) {
        return UpgradeItem.getTier(stack);
    }

    protected NBTTagCompound getOrCreateTypeTag(ItemStack stack) {
        NBTTagCompound root = stack.getTagCompound();
        if (root == null) {
            root = new NBTTagCompound();
            stack.setTagCompound(root);
        }
        if (!root.hasKey(getKey(), 10)) {
            root.setTag(getKey(), new NBTTagCompound());
        }
        return root.getCompoundTag(getKey());
    }

    @Nullable
    protected NBTTagCompound getTypeTag(@Nullable ItemStack stack) {
        if (stack == null || stack.getTagCompound() == null
            || !stack.getTagCompound()
                .hasKey(getKey(), 10)) {
            return null;
        }
        return stack.getTagCompound()
            .getCompoundTag(getKey());
    }

    public List<Filter<?, ?>> getFilters(ItemStack stack) {
        Upgrade upgrade = getUpgrade(stack);
        if (!Upgrade.canChangeFilter(upgrade)) {
            return new ArrayList<>();
        }
        NBTTagCompound tag = getTypeTag(stack);
        if (tag == null || !tag.hasKey("Filters", 9)) {
            return new ArrayList<>();
        }
        NBTTagList list = tag.getTagList("Filters", 10);
        List<Filter<?, ?>> filters = new ArrayList<>(list.tagCount());
        for (int i = 0; i < list.tagCount(); i++) {
            Filter<?, T> filter = createFilter();
            if (filter != null) {
                filter.readFromNBT(list.getCompoundTagAt(i));
                filters.add(filter);
            }
        }
        return filters;
    }

    public void setFilters(ItemStack stack, List<Filter<?, ?>> value) {
        Upgrade upgrade = getUpgrade(stack);
        if (!Upgrade.canChangeFilter(upgrade)) {
            return;
        }
        NBTTagCompound tag = getOrCreateTypeTag(stack);
        NBTTagList list = new NBTTagList();
        for (Filter<?, ?> filter : value) {
            list.appendTag(filter.writeToNBT());
        }
        tag.setTag("Filters", list);
    }

    public UpgradeTileEntity.RedstoneMode getRedstoneMode(ItemStack stack) {
        Upgrade upgrade = getUpgrade(stack);
        if (!Upgrade.canChangeRedstoneMode(upgrade)) {
            return getDefaultRedstoneMode();
        }
        NBTTagCompound tag = getTypeTag(stack);
        if (tag == null || !tag.hasKey("RedstoneMode")) {
            return getDefaultRedstoneMode();
        }
        int ord = tag.getByte("RedstoneMode");
        UpgradeTileEntity.RedstoneMode[] values = UpgradeTileEntity.RedstoneMode.values();
        return ord >= 0 && ord < values.length ? values[ord] : getDefaultRedstoneMode();
    }

    public void setRedstoneMode(ItemStack stack, UpgradeTileEntity.RedstoneMode value) {
        Upgrade upgrade = getUpgrade(stack);
        if (!Upgrade.canChangeRedstoneMode(upgrade)) {
            return;
        }
        getOrCreateTypeTag(stack).setByte("RedstoneMode", (byte) value.ordinal());
    }

    public UpgradeTileEntity.FilterMode getFilterMode(ItemStack stack) {
        Upgrade upgrade = getUpgrade(stack);
        if (!Upgrade.canChangeFilter(upgrade)) {
            return getDefaultFilterMode();
        }
        NBTTagCompound tag = getTypeTag(stack);
        if (tag == null || !tag.hasKey("FilterMode")) {
            return getDefaultFilterMode();
        }
        int ord = tag.getByte("FilterMode");
        UpgradeTileEntity.FilterMode[] values = UpgradeTileEntity.FilterMode.values();
        return ord >= 0 && ord < values.length ? values[ord] : getDefaultFilterMode();
    }

    public void setFilterMode(ItemStack stack, UpgradeTileEntity.FilterMode value) {
        Upgrade upgrade = getUpgrade(stack);
        if (!Upgrade.canChangeFilter(upgrade)) {
            return;
        }
        getOrCreateTypeTag(stack).setByte("FilterMode", (byte) value.ordinal());
    }

    public UpgradeTileEntity.Distribution getDistribution(ItemStack stack) {
        Upgrade upgrade = getUpgrade(stack);
        if (!Upgrade.canChangeDistributionMode(upgrade)) {
            return getDefaultDistribution();
        }
        NBTTagCompound tag = getTypeTag(stack);
        if (tag == null || !tag.hasKey("Distribution")) {
            return getDefaultDistribution();
        }
        int ord = tag.getByte("Distribution");
        UpgradeTileEntity.Distribution[] values = UpgradeTileEntity.Distribution.values();
        return ord >= 0 && ord < values.length ? values[ord] : getDefaultDistribution();
    }

    public void setDistribution(ItemStack stack, UpgradeTileEntity.Distribution value) {
        Upgrade upgrade = getUpgrade(stack);
        if (!Upgrade.canChangeDistributionMode(upgrade)) {
            return;
        }
        getOrCreateTypeTag(stack).setByte("Distribution", (byte) value.ordinal());
    }
}
