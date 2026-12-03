package de.maxhenkel.pipez.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.drawable.DynamicDrawable;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.drawable.ItemDrawable;
import com.cleanroommc.modularui.factory.SidedPosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.utils.item.InvWrapper;
import com.cleanroommc.modularui.value.StringValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.SlotGroupWidget;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;

import cpw.mods.fml.common.network.ByteBufUtils;
import de.maxhenkel.pipez.DirectionalPosition;
import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.FluidFilter;
import de.maxhenkel.pipez.ItemFilter;
import de.maxhenkel.pipez.Upgrade;
import de.maxhenkel.pipez.blocks.tileentity.PipeLogicTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.UpgradeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;
import de.maxhenkel.pipez.items.FilterDestinationToolItem;
import de.maxhenkel.pipez.items.UpgradeItem;
import de.maxhenkel.pipez.tag.ITag;
import de.maxhenkel.pipez.tag.SingleFluidTag;
import de.maxhenkel.pipez.tag.TagUtils;
import de.maxhenkel.pipez.utils.DirectionUtils;

public final class PipeGuiFactory {

    private static final String ACTION_CYCLE_REDSTONE = "cycle_redstone";
    private static final String ACTION_CYCLE_DISTRIBUTION = "cycle_distribution";
    private static final String ACTION_CYCLE_FILTER_MODE = "cycle_filter_mode";
    private static final String ACTION_UPDATE_FILTER = "update_filter";
    private static final String ACTION_REMOVE_FILTER = "remove_filter";

    private static final int COLOR_TEXT_WHITE = 0xFFFFFF;
    private static final int COLOR_TEXT_ERROR = 0xFF5555;

    private PipeGuiFactory() {}

    public static ModularPanel buildUI(PipeLogicTileEntity pipe, SidedPosGuiData data, PanelSyncManager syncManager,
        UISettings settings) {
        ForgeDirection side = data.getSide();
        PipeType<?>[] pipeTypes = pipe.getPipeTypes();
        if (pipeTypes.length == 0) {
            return ModularPanel.defaultPanel("pipez_extract", 176, 198);
        }

        registerServerActions(pipe, side, pipeTypes, syncManager);

        syncManager.registerSlotGroup("upgrade", 1);
        ModularSlot upgradeSlot = new ModularSlot(new InvWrapper(pipe.getUpgradeInventory()), side.ordinal())
            .filter(stack -> stack != null && stack.getItem() instanceof UpgradeItem)
            .slotGroup("upgrade");

        final int[] currentIndex = new int[] { pipe.getPreferredPipeIndex(side) };
        if (currentIndex[0] < 0 || currentIndex[0] >= pipeTypes.length) {
            currentIndex[0] = 0;
        }

        final FilterEditorState editorState = new FilterEditorState();
        ModularPanel panel = ModularPanel.defaultPanel("pipez_extract", 176, 198);

        IPanelHandler filterPanelHandler = IPanelHandler
            .simple(panel, (mainPanel, player) -> buildFilterEditorPanel(mainPanel, syncManager, editorState), true);

        Predicate<ItemStack> onPlayerInventoryShiftClick = stack -> {
            if (filterPanelHandler.isPanelOpen()) {
                editorState.insertStack(stack);
                return true;
            }
            if (stack.getItem() instanceof UpgradeItem && pipe.getUpgradeItem(side) == null) {
                return false;
            }
            PipeType<?> activeType = pipeTypes[currentIndex[0]];
            if (activeType.hasFilter() && Upgrade.canChangeFilter(pipe.getUpgrade(side))) {
                return sendQuickFilter(pipe, side, activeType, currentIndex[0], syncManager, stack);
            }
            return false;
        };
        panel.child(
            SlotGroupWidget
                .playerInventory(7, true, (index, slot) -> new PipezPlayerItemSlot(onPlayerInventoryShiftClick)));

        Runnable openEditor = () -> {
            if (!filterPanelHandler.isPanelOpen()) {
                filterPanelHandler.openPanel();
            }
            editorState.refreshFields();
        };

        Runnable openAddFilter = () -> {
            PipeType<?> activeType = pipeTypes[currentIndex[0]];
            if (!activeType.hasFilter() || !Upgrade.canChangeFilter(pipe.getUpgrade(side))) {
                return;
            }
            Filter<?, ?> created = activeType.createFilter();
            if (created == null) {
                return;
            }
            editorState.set(created, currentIndex[0]);
            openEditor.run();
        };

        FilterListWidget filterList = new FilterListWidget(
            pipe.getPos(),
            () -> pipe.getFilters(side, pipeTypes[currentIndex[0]]),
            () -> Upgrade.canChangeFilter(pipe.getUpgrade(side)) && pipeTypes[currentIndex[0]].hasFilter(),
            stack -> sendQuickFilter(pipe, side, pipeTypes[currentIndex[0]], currentIndex[0], syncManager, stack),
            filter -> {
                Filter<?, ?> copy = cloneFilter(pipeTypes[currentIndex[0]], filter);
                if (copy == null) {
                    return;
                }
                editorState.set(copy, currentIndex[0]);
                openEditor.run();
            });
        filterList.pos(31, 7)
            .size(138, 68);
        panel.child(filterList);

        // Universal pipe multi-type tabs on the left
        if (pipeTypes.length > 1) {
            for (int i = 0; i < pipeTypes.length; i++) {
                final int tabIndex = i;
                ButtonWidget<?> tabButton = new ButtonWidget<>().pos(-23, 5 + i * 25)
                    .size(26, 24)
                    .excludeAreaInRecipeViewer()
                    .background(
                        new DynamicDrawable(
                            () -> currentIndex[0] == tabIndex ? PipezGuiTextures.TAB_ACTIVE
                                : PipezGuiTextures.TAB_INACTIVE))
                    .hoverBackground(
                        new DynamicDrawable(
                            () -> currentIndex[0] == tabIndex ? PipezGuiTextures.TAB_ACTIVE
                                : PipezGuiTextures.TAB_INACTIVE))
                    .overlay(
                        new ItemDrawable(pipeTypes[tabIndex].getIcon()).asIcon()
                            .size(16, 16))
                    .addTooltipLine(IKey.lang(pipeTypes[tabIndex].getTranslationKey()))
                    .onMousePressed(mouseButton -> {
                        if (mouseButton != 0 || currentIndex[0] == tabIndex) {
                            return false;
                        }
                        currentIndex[0] = tabIndex;
                        filterList.resetSelection();
                        if (filterPanelHandler.isPanelOpen()) {
                            filterPanelHandler.closePanel();
                        }
                        return true;
                    });
                panel.child(tabButton);
            }
        }

        // Redstone mode cycle button
        ButtonWidget<?> redstoneBtn = new ButtonWidget<>().pos(7, 7)
            .size(20, 20)
            .background(
                buttonBackground(
                    () -> Upgrade.canChangeRedstoneMode(pipe.getUpgrade(side)),
                    GuiTextures.MC_BUTTON,
                    GuiTextures.MC_BUTTON_DISABLED))
            .hoverBackground(
                buttonBackground(
                    () -> Upgrade.canChangeRedstoneMode(pipe.getUpgrade(side)),
                    GuiTextures.MC_BUTTON_HOVERED,
                    GuiTextures.MC_BUTTON_DISABLED))
            .overlay(
                new DynamicDrawable(
                    () -> PipezGuiTextures.REDSTONE_ICONS[pipe.getRedstoneMode(side, pipeTypes[currentIndex[0]])
                        .ordinal()]).asIcon()
                            .size(16, 16))
            .tooltipAutoUpdate(true)
            .tooltipDynamic(tooltip -> {
                if (Upgrade.canChangeRedstoneMode(pipe.getUpgrade(side))) {
                    String modeName = StatCollector.translateToLocal(
                        "tooltip.pipez.redstone_mode." + pipe.getRedstoneMode(side, pipeTypes[currentIndex[0]])
                            .getName());
                    tooltip.addLine(StatCollector.translateToLocalFormatted("tooltip.pipez.redstone_mode", modeName));
                }
            })
            .onMousePressed(mouseButton -> {
                if (mouseButton != 0 || !Upgrade.canChangeRedstoneMode(pipe.getUpgrade(side))) {
                    return false;
                }
                syncManager.callSyncedAction(ACTION_CYCLE_REDSTONE, buf -> buf.writeByte(currentIndex[0]));
                return true;
            });
        panel.child(redstoneBtn);

        // Distribution mode cycle button
        ButtonWidget<?> distributionBtn = new ButtonWidget<>().pos(7, 31)
            .size(20, 20)
            .background(
                buttonBackground(
                    () -> Upgrade.canChangeDistributionMode(pipe.getUpgrade(side)),
                    GuiTextures.MC_BUTTON,
                    GuiTextures.MC_BUTTON_DISABLED))
            .hoverBackground(
                buttonBackground(
                    () -> Upgrade.canChangeDistributionMode(pipe.getUpgrade(side)),
                    GuiTextures.MC_BUTTON_HOVERED,
                    GuiTextures.MC_BUTTON_DISABLED))
            .overlay(
                new DynamicDrawable(
                    () -> PipezGuiTextures.DISTRIBUTION_ICONS[pipe.getDistribution(side, pipeTypes[currentIndex[0]])
                        .ordinal()]).asIcon()
                            .size(16, 16))
            .tooltipAutoUpdate(true)
            .tooltipDynamic(tooltip -> {
                if (Upgrade.canChangeDistributionMode(pipe.getUpgrade(side))) {
                    String distName = StatCollector.translateToLocal(
                        "tooltip.pipez.distribution." + pipe.getDistribution(side, pipeTypes[currentIndex[0]])
                            .getName());
                    tooltip.addLine(StatCollector.translateToLocalFormatted("tooltip.pipez.distribution", distName));
                }
            })
            .onMousePressed(mouseButton -> {
                if (mouseButton != 0 || !Upgrade.canChangeDistributionMode(pipe.getUpgrade(side))) {
                    return false;
                }
                syncManager.callSyncedAction(ACTION_CYCLE_DISTRIBUTION, buf -> buf.writeByte(currentIndex[0]));
                return true;
            });
        panel.child(distributionBtn);

        // Filter mode (Whitelist / Blacklist) cycle button
        ButtonWidget<?> filterModeBtn = new ButtonWidget<>().pos(7, 55)
            .size(20, 20)
            .background(
                buttonBackground(
                    () -> Upgrade.canChangeFilter(pipe.getUpgrade(side)) && pipeTypes[currentIndex[0]].hasFilter(),
                    GuiTextures.MC_BUTTON,
                    GuiTextures.MC_BUTTON_DISABLED))
            .hoverBackground(
                buttonBackground(
                    () -> Upgrade.canChangeFilter(pipe.getUpgrade(side)) && pipeTypes[currentIndex[0]].hasFilter(),
                    GuiTextures.MC_BUTTON_HOVERED,
                    GuiTextures.MC_BUTTON_DISABLED))
            .overlay(
                new DynamicDrawable(
                    () -> PipezGuiTextures.FILTER_MODE_ICONS[pipeTypes[currentIndex[0]].hasFilter()
                        ? pipe.getFilterMode(side, pipeTypes[currentIndex[0]])
                            .ordinal()
                        : 0]).asIcon()
                            .size(16, 16))
            .tooltipAutoUpdate(true)
            .tooltipDynamic(tooltip -> {
                if (Upgrade.canChangeFilter(pipe.getUpgrade(side)) && pipeTypes[currentIndex[0]].hasFilter()) {
                    String modeName = StatCollector.translateToLocal(
                        "tooltip.pipez.filter_mode." + pipe.getFilterMode(side, pipeTypes[currentIndex[0]])
                            .getName());
                    tooltip.addLine(StatCollector.translateToLocalFormatted("tooltip.pipez.filter_mode", modeName));
                }
            })
            .onMousePressed(mouseButton -> {
                if (mouseButton != 0 || !Upgrade.canChangeFilter(pipe.getUpgrade(side))
                    || !pipeTypes[currentIndex[0]].hasFilter()) {
                    return false;
                }
                syncManager.callSyncedAction(ACTION_CYCLE_FILTER_MODE, buf -> buf.writeByte(currentIndex[0]));
                return true;
            });
        panel.child(filterModeBtn);

        // Upgrade slot
        panel.child(
            new ItemSlot().slot(upgradeSlot)
                .pos(8, 80));

        // Add / Edit / Remove filter buttons
        ButtonWidget<?> addBtn = createActionButton(
            31,
            79,
            40,
            20,
            "message.pipez.filter.add",
            () -> Upgrade.canChangeFilter(pipe.getUpgrade(side)) && pipeTypes[currentIndex[0]].hasFilter(),
            openAddFilter);
        ButtonWidget<?> editBtn = createActionButton(
            75,
            79,
            42,
            20,
            "message.pipez.filter.edit",
            () -> Upgrade.canChangeFilter(pipe.getUpgrade(side)) && pipeTypes[currentIndex[0]].hasFilter()
                && filterList.getSelectedFilter() != null,
            () -> {
                Filter<?, ?> selected = filterList.getSelectedFilter();
                if (selected != null) {
                    Filter<?, ?> copy = cloneFilter(pipeTypes[currentIndex[0]], selected);
                    if (copy != null) {
                        editorState.set(copy, currentIndex[0]);
                        openEditor.run();
                    }
                }
            });
        ButtonWidget<?> removeBtn = createActionButton(
            121,
            79,
            48,
            20,
            "message.pipez.filter.remove",
            () -> Upgrade.canChangeFilter(pipe.getUpgrade(side)) && pipeTypes[currentIndex[0]].hasFilter()
                && filterList.getSelectedFilter() != null,
            () -> {
                Filter<?, ?> selected = filterList.getSelectedFilter();
                if (selected != null) {
                    UUID id = selected.getId();
                    syncManager.callSyncedAction(ACTION_REMOVE_FILTER, buf -> {
                        buf.writeByte(currentIndex[0]);
                        buf.writeLong(id.getMostSignificantBits());
                        buf.writeLong(id.getLeastSignificantBits());
                    });
                }
            });
        panel.child(addBtn)
            .child(editBtn)
            .child(removeBtn);

        return panel;
    }

    private static ModularPanel buildFilterEditorPanel(ModularPanel mainPanel, PanelSyncManager syncManager,
        FilterEditorState state) {
        ModularPanel subPanel = ModularPanel.defaultPanel("pipez_filter", 176, 128);
        subPanel.pos(mainPanel.getArea().x, Math.max(4, mainPanel.getArea().y - 16));

        // Item/Tag or Fluid label
        subPanel.child(
            IKey.dynamic(
                () -> StatCollector.translateToLocal(
                    state.filter instanceof FluidFilter ? "message.pipez.filter.fluid_tag"
                        : "message.pipez.filter.item_tag"))
                .asWidget()
                .pos(8, 6));

        // Item / Tag or Fluid text field
        TextFieldWidget itemField = new TextFieldWidget().pos(29, 17)
            .size(140, 18)
            .setMaxLength(256)
            .autoUpdateOnChange(true)
            .setTextColor(COLOR_TEXT_WHITE);
        itemField.tooltipAutoUpdate(true)
            .tooltipDynamic(
                tooltip -> tooltip.addLine(
                    StatCollector.translateToLocal(
                        state.filter instanceof FluidFilter ? "tooltip.pipez.filter.fluid_tag.description"
                            : "tooltip.pipez.filter.item_tag.description")));

        // NBT text field
        TextFieldWidget nbtField = new TextFieldWidget().pos(7, 49)
            .size(162, 18)
            .setMaxLength(32767)
            .autoUpdateOnChange(true)
            .setTextColor(COLOR_TEXT_WHITE);
        nbtField.tooltipBuilder(
            tooltip -> tooltip.addLine(StatCollector.translateToLocal("tooltip.pipez.filter.nbt_string.description")));

        itemField
            .value(new StringValue.Dynamic(() -> state.itemText, text -> onItemTextChanged(state, itemField, text)));
        nbtField.value(new StringValue.Dynamic(() -> state.nbtText, text -> onNbtTextChanged(state, nbtField, text)));
        state.refreshCallback = () -> {
            itemField.setText(state.itemText);
            itemField.setTextColor(COLOR_TEXT_WHITE);
            nbtField.setText(state.nbtText);
            nbtField.setTextColor(COLOR_TEXT_WHITE);
        };
        state.insertCallback = stack -> onInsertStack(state, itemField, nbtField, stack);

        // NEI drag-and-drop & cursor ghost slot
        FilterGhostSlotWidget ghostSlot = new FilterGhostSlotWidget(
            () -> state.filter,
            stack -> onInsertStack(state, itemField, nbtField, stack),
            () -> {
                state.itemText = "";
                itemField.setText("");
                itemField.setTextColor(COLOR_TEXT_WHITE);
                if (state.filter != null) {
                    state.filter.setTag(null);
                }
            });
        ghostSlot.pos(7, 17);

        subPanel.child(ghostSlot)
            .child(itemField);

        // NBT label + field
        subPanel.child(
            IKey.lang("message.pipez.filter.nbt_string")
                .asWidget()
                .pos(8, 39))
            .child(nbtField);

        // Destination label + ghost slot + coordinates display
        subPanel.child(
            IKey.lang("message.pipez.filter.destination")
                .asWidget()
                .pos(8, 71));

        DestinationGhostSlotWidget destinationSlot = new DestinationGhostSlotWidget(() -> state.filter, stack -> {
            if (state.filter == null) {
                return;
            }
            if (stack == null || !(stack.getItem() instanceof FilterDestinationToolItem)) {
                state.filter.setDestination(null);
                return;
            }
            state.filter.setDestination(FilterDestinationToolItem.getDestination(stack));
        });
        destinationSlot.pos(7, 81);
        subPanel.child(destinationSlot);

        Widget<?> destinationDisplay = new DestinationDisplayWidget(() -> state.filter).pos(28, 81)
            .size(92, 18);
        subPanel.child(destinationDisplay);

        // Exact NBT toggle button
        ButtonWidget<?> exactNbtBtn = new ButtonWidget<>().pos(124, 80)
            .size(20, 20)
            .background(
                buttonBackground(
                    () -> state.filter != null && state.filter.getMetadata() != null,
                    GuiTextures.MC_BUTTON,
                    GuiTextures.MC_BUTTON_DISABLED))
            .hoverBackground(
                buttonBackground(
                    () -> state.filter != null && state.filter.getMetadata() != null,
                    GuiTextures.MC_BUTTON_HOVERED,
                    GuiTextures.MC_BUTTON_DISABLED))
            .overlay(
                new DynamicDrawable(
                    () -> PipezGuiTextures.EXACT_NBT_ICONS[state.filter != null && state.filter.isExactMetadata() ? 1
                        : 0]).asIcon()
                            .size(16, 16))
            .tooltipAutoUpdate(true)
            .tooltipDynamic(tooltip -> {
                String key = state.filter != null && state.filter.isExactMetadata() ? "tooltip.pipez.filter.nbt.exact"
                    : "tooltip.pipez.filter.nbt.not_exact";
                tooltip.addLine(StatCollector.translateToLocal(key));
            })
            .onMousePressed(mouseButton -> {
                if (mouseButton != 0 || state.filter == null || state.filter.getMetadata() == null) {
                    return false;
                }
                state.filter.setExactMetadata(!state.filter.isExactMetadata());
                return true;
            });
        subPanel.child(exactNbtBtn);

        // Invert toggle button
        ButtonWidget<?> invertBtn = new ButtonWidget<>().pos(148, 80)
            .size(20, 20)
            .background(GuiTextures.MC_BUTTON)
            .hoverBackground(GuiTextures.MC_BUTTON_HOVERED)
            .overlay(
                new DynamicDrawable(
                    () -> PipezGuiTextures.INVERT_ICONS[state.filter != null && state.filter.isInvert() ? 1 : 0])
                        .asIcon()
                        .size(16, 16))
            .tooltipAutoUpdate(true)
            .tooltipDynamic(tooltip -> {
                String key = state.filter != null && state.filter.isInvert() ? "tooltip.pipez.filter.inverted"
                    : "tooltip.pipez.filter.not_inverted";
                tooltip.addLine(StatCollector.translateToLocal(key));
            })
            .onMousePressed(mouseButton -> {
                if (mouseButton != 0 || state.filter == null) {
                    return false;
                }
                state.filter.setInvert(!state.filter.isInvert());
                return true;
            });
        subPanel.child(invertBtn);

        // Cancel & Submit buttons
        ButtonWidget<?> cancelBtn = createActionButton(
            24,
            104,
            60,
            18,
            "message.pipez.filter.cancel",
            () -> true,
            subPanel::closeIfOpen);

        ButtonWidget<?> submitBtn = createActionButton(
            92,
            104,
            60,
            18,
            "message.pipez.filter.submit",
            () -> state.filter != null && (state.filter.getTag() != null || state.filter.getMetadata() != null),
            () -> {
                if (state.filter == null) {
                    return;
                }
                NBTTagCompound tag = state.filter.writeToNBT();
                int idx = state.pipeIndex;
                syncManager.callSyncedAction(ACTION_UPDATE_FILTER, buf -> {
                    buf.writeByte(idx);
                    ByteBufUtils.writeTag(buf, tag);
                });
                subPanel.closeIfOpen();
            });
        subPanel.child(cancelBtn)
            .child(submitBtn);

        return subPanel;
    }

    private static void registerServerActions(PipeLogicTileEntity pipe, ForgeDirection side, PipeType<?>[] pipeTypes,
        PanelSyncManager syncManager) {
        syncManager.registerServerSyncedAction(ACTION_CYCLE_REDSTONE, buf -> {
            int index = buf.readByte() & 0xFF;
            if (index >= pipeTypes.length || !Upgrade.canChangeRedstoneMode(pipe.getUpgrade(side))) {
                return;
            }
            PipeType<?> type = pipeTypes[index];
            UpgradeTileEntity.RedstoneMode current = pipe.getRedstoneMode(side, type);
            pipe.setRedstoneMode(side, type, current.cycle());
        });

        syncManager.registerServerSyncedAction(ACTION_CYCLE_DISTRIBUTION, buf -> {
            int index = buf.readByte() & 0xFF;
            if (index >= pipeTypes.length || !Upgrade.canChangeDistributionMode(pipe.getUpgrade(side))) {
                return;
            }
            PipeType<?> type = pipeTypes[index];
            UpgradeTileEntity.Distribution current = pipe.getDistribution(side, type);
            pipe.setDistribution(side, type, current.cycle());
        });

        syncManager.registerServerSyncedAction(ACTION_CYCLE_FILTER_MODE, buf -> {
            int index = buf.readByte() & 0xFF;
            if (index >= pipeTypes.length || !pipeTypes[index].hasFilter()
                || !Upgrade.canChangeFilter(pipe.getUpgrade(side))) {
                return;
            }
            PipeType<?> type = pipeTypes[index];
            UpgradeTileEntity.FilterMode current = pipe.getFilterMode(side, type);
            pipe.setFilterMode(side, type, current.cycle());
        });

        syncManager.registerServerSyncedAction(ACTION_UPDATE_FILTER, buf -> {
            int index = buf.readByte() & 0xFF;
            NBTTagCompound tag = ByteBufUtils.readTag(buf);
            if (index >= pipeTypes.length || tag == null
                || !pipeTypes[index].hasFilter()
                || !Upgrade.canChangeFilter(pipe.getUpgrade(side))) {
                return;
            }
            PipeType<?> type = pipeTypes[index];
            Filter<?, ?> filter = type.createFilter();
            if (filter == null) {
                return;
            }
            filter.readFromNBT(tag);
            List<Filter<?, ?>> filters = new ArrayList<>(pipe.getFilters(side, type));
            filters.removeIf(
                f -> f.getId()
                    .equals(filter.getId()));
            filters.add(filter);
            pipe.setFilters(side, type, filters);
        });

        syncManager.registerServerSyncedAction(ACTION_REMOVE_FILTER, buf -> {
            int index = buf.readByte() & 0xFF;
            UUID id = new UUID(buf.readLong(), buf.readLong());
            if (index >= pipeTypes.length || !pipeTypes[index].hasFilter()
                || !Upgrade.canChangeFilter(pipe.getUpgrade(side))) {
                return;
            }
            PipeType<?> type = pipeTypes[index];
            List<Filter<?, ?>> filters = new ArrayList<>(pipe.getFilters(side, type));
            if (filters.removeIf(
                f -> f.getId()
                    .equals(id))) {
                pipe.setFilters(side, type, filters);
            }
        });
    }

    private static boolean sendQuickFilter(PipeLogicTileEntity pipe, ForgeDirection side, PipeType<?> type,
        int pipeIndex, PanelSyncManager syncManager, ItemStack stack) {
        if (stack == null || !type.hasFilter() || !Upgrade.canChangeFilter(pipe.getUpgrade(side))) {
            return false;
        }
        Filter<?, ?> filter = type.createFilter();
        if (filter == null) {
            return false;
        }
        filter.setExactMetadata(true);
        if (filter instanceof ItemFilter) {
            ItemFilter itemFilter = (ItemFilter) filter;
            ITag<ItemStack> tag = TagUtils.fromItemStack(stack);
            if (tag == null) {
                return false;
            }
            itemFilter.setTag(tag);
            itemFilter.setMetadata(
                stack.getTagCompound() != null ? (NBTTagCompound) stack.getTagCompound()
                    .copy() : null);
        } else if (filter instanceof FluidFilter) {
            FluidStack fluid = FilterDisplayHelper.extractFluid(stack);
            if (fluid == null || fluid.getFluid() == null) {
                return false;
            }
            FluidFilter fluidFilter = (FluidFilter) filter;
            fluidFilter.setTag(
                new SingleFluidTag(
                    fluid.getFluid()
                        .getName(),
                    fluid.getFluid()));
            fluidFilter.setMetadata(fluid.tag != null ? (NBTTagCompound) fluid.tag.copy() : null);
        } else {
            return false;
        }
        NBTTagCompound nbt = filter.writeToNBT();
        syncManager.callSyncedAction(ACTION_UPDATE_FILTER, buf -> {
            buf.writeByte(pipeIndex);
            ByteBufUtils.writeTag(buf, nbt);
        });
        return true;
    }

    private static Filter<?, ?> cloneFilter(PipeType<?> type, Filter<?, ?> original) {
        Filter<?, ?> copy = type.createFilter();
        if (copy == null) {
            return null;
        }
        copy.readFromNBT(original.writeToNBT());
        return copy;
    }

    private static void onItemTextChanged(FilterEditorState state, TextFieldWidget itemField, String text) {
        state.itemText = text != null ? text : "";
        if (state.filter == null) {
            return;
        }
        if (state.itemText.trim()
            .isEmpty()) {
            state.filter.setTag(null);
            itemField.setTextColor(COLOR_TEXT_WHITE);
            return;
        }
        if (state.filter instanceof ItemFilter) {
            ITag<ItemStack> tag = TagUtils.parseItem(state.itemText, true);
            ((ItemFilter) state.filter).setTag(tag);
            itemField.setTextColor(tag == null ? COLOR_TEXT_ERROR : COLOR_TEXT_WHITE);
        } else if (state.filter instanceof FluidFilter) {
            ITag<Fluid> tag = TagUtils.parseFluid(state.itemText, true);
            ((FluidFilter) state.filter).setTag(tag);
            itemField.setTextColor(tag == null ? COLOR_TEXT_ERROR : COLOR_TEXT_WHITE);
        }
    }

    private static void onNbtTextChanged(FilterEditorState state, TextFieldWidget nbtField, String text) {
        state.nbtText = text != null ? text : "";
        if (state.filter == null) {
            return;
        }
        if (state.nbtText.trim()
            .isEmpty()) {
            nbtField.setTextColor(COLOR_TEXT_WHITE);
            state.filter.setExactMetadata(false);
            state.filter.setMetadata(null);
            return;
        }
        try {
            NBTBase parsed = JsonToNBT.func_150315_a(state.nbtText);
            if (parsed instanceof NBTTagCompound) {
                state.filter.setMetadata((NBTTagCompound) parsed);
                nbtField.setTextColor(COLOR_TEXT_WHITE);
            } else {
                state.filter.setMetadata(null);
                nbtField.setTextColor(COLOR_TEXT_ERROR);
            }
        } catch (NBTException e) {
            state.filter.setMetadata(null);
            nbtField.setTextColor(COLOR_TEXT_ERROR);
        }
    }

    private static void onInsertStack(FilterEditorState state, TextFieldWidget itemField, TextFieldWidget nbtField,
        ItemStack stack) {
        if (stack == null || state.filter == null) {
            return;
        }
        if (state.filter instanceof ItemFilter) {
            ITag<ItemStack> tag = TagUtils.fromItemStack(stack);
            if (tag != null) {
                itemField.setText(tag.getName());
                onItemTextChanged(state, itemField, tag.getName());
            }
            String nbtStr = stack.getTagCompound() != null ? stack.getTagCompound()
                .toString() : "";
            nbtField.setText(nbtStr);
            onNbtTextChanged(state, nbtField, nbtStr);
        } else if (state.filter instanceof FluidFilter) {
            FluidStack fluidStack = FilterDisplayHelper.extractFluid(stack);
            if (fluidStack != null && fluidStack.getFluid() != null) {
                String name = fluidStack.getFluid()
                    .getName();
                itemField.setText(name);
                onItemTextChanged(state, itemField, name);
                String nbtStr = fluidStack.tag != null ? fluidStack.tag.toString() : "";
                nbtField.setText(nbtStr);
                onNbtTextChanged(state, nbtField, nbtStr);
            }
        }
    }

    private static IDrawable buttonBackground(java.util.function.BooleanSupplier enabled, IDrawable active,
        IDrawable disabled) {
        return new DynamicDrawable(() -> enabled.getAsBoolean() ? active : disabled);
    }

    private static ButtonWidget<?> createActionButton(int x, int y, int w, int h, String langKey,
        java.util.function.BooleanSupplier enabled, Runnable onClick) {
        return new ButtonWidget<>().pos(x, y)
            .size(w, h)
            .background(buttonBackground(enabled, GuiTextures.MC_BUTTON, GuiTextures.MC_BUTTON_DISABLED))
            .hoverBackground(buttonBackground(enabled, GuiTextures.MC_BUTTON_HOVERED, GuiTextures.MC_BUTTON_DISABLED))
            .overlay(
                IKey.dynamic(
                    () -> (enabled.getAsBoolean() ? EnumChatFormatting.WHITE : EnumChatFormatting.DARK_GRAY)
                        + StatCollector.translateToLocal(langKey))
                    .alignment(Alignment.Center))
            .onMousePressed(mouseButton -> {
                if (mouseButton != 0 || !enabled.getAsBoolean()) {
                    return false;
                }
                onClick.run();
                return true;
            });
    }

    private static final class FilterEditorState {

        Filter<?, ?> filter;
        int pipeIndex;
        String itemText = "";
        String nbtText = "";
        Runnable refreshCallback;
        Consumer<ItemStack> insertCallback;

        void set(Filter<?, ?> filter, int pipeIndex) {
            this.filter = filter;
            this.pipeIndex = pipeIndex;
            if (filter != null && filter.getTag() != null) {
                this.itemText = filter.getTag()
                    .isSingle()
                        ? filter.getTag()
                            .getName()
                        : "#" + filter.getTag()
                            .getName();
            } else {
                this.itemText = "";
            }
            this.nbtText = filter != null && filter.getMetadata() != null ? filter.getMetadata()
                .toString() : "";
        }

        void refreshFields() {
            if (refreshCallback != null) {
                refreshCallback.run();
            }
        }

        void insertStack(ItemStack stack) {
            if (insertCallback != null) {
                insertCallback.accept(stack);
            }
        }
    }

    private static final class PipezPlayerItemSlot extends ItemSlot {

        private final Predicate<ItemStack> onShiftClick;
        private boolean swallowedShiftClick;

        PipezPlayerItemSlot(Predicate<ItemStack> onShiftClick) {
            this.onShiftClick = onShiftClick;
        }

        @Override
        public @org.jetbrains.annotations.NotNull Result onMousePressed(int mouseButton) {
            if (mouseButton == 0 && Interactable.hasShiftDown() && isSynced()) {
                ItemStack stack = getSlot().getStack();
                if (stack != null && onShiftClick.test(stack)) {
                    swallowedShiftClick = true;
                    Interactable.playButtonClickSound();
                    return Result.SUCCESS;
                }
            }
            swallowedShiftClick = false;
            return super.onMousePressed(mouseButton);
        }

        @Override
        public boolean onMouseRelease(int mouseButton) {
            if (swallowedShiftClick) {
                swallowedShiftClick = false;
                return true;
            }
            return super.onMouseRelease(mouseButton);
        }
    }

    private static final class DestinationDisplayWidget extends Widget<DestinationDisplayWidget>
        implements Interactable {

        private final java.util.function.Supplier<Filter<?, ?>> filterSupplier;

        DestinationDisplayWidget(java.util.function.Supplier<Filter<?, ?>> filterSupplier) {
            this.filterSupplier = filterSupplier;
            background(GuiTextures.DISPLAY);
            tooltipAutoUpdate(true);
            tooltipDynamic(tooltip -> {
                Filter<?, ?> filter = filterSupplier.get();
                if (filter == null || filter.getDestination() == null) {
                    return;
                }
                DirectionalPosition dst = filter.getDestination();
                String dirName = StatCollector
                    .translateToLocal("message.pipez.direction." + DirectionUtils.getDirectionName(dst.getDirection()));
                tooltip.addLine(
                    StatCollector.translateToLocalFormatted(
                        "tooltip.pipez.filter_destination_tool.destination",
                        EnumChatFormatting.DARK_GREEN + String.valueOf(
                            dst.getPos()
                                .getX())
                            + EnumChatFormatting.RESET,
                        EnumChatFormatting.DARK_GREEN + String.valueOf(
                            dst.getPos()
                                .getY())
                            + EnumChatFormatting.RESET,
                        EnumChatFormatting.DARK_GREEN + String.valueOf(
                            dst.getPos()
                                .getZ())
                            + EnumChatFormatting.RESET,
                        EnumChatFormatting.DARK_GREEN + dirName));
            });
        }

        @Override
        public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
            Filter<?, ?> filter = filterSupplier.get();
            String text;
            if (filter != null && filter.getDestination() != null) {
                DirectionalPosition dst = filter.getDestination();
                String dirInitial = String.valueOf(DirectionUtils.getDirectionInitial(dst.getDirection()));
                text = StatCollector.translateToLocalFormatted(
                    "message.pipez.filter_destination_tool.destination",
                    EnumChatFormatting.GREEN + String.valueOf(
                        dst.getPos()
                            .getX())
                        + EnumChatFormatting.WHITE,
                    EnumChatFormatting.GREEN + String.valueOf(
                        dst.getPos()
                            .getY())
                        + EnumChatFormatting.WHITE,
                    EnumChatFormatting.GREEN + String.valueOf(
                        dst.getPos()
                            .getZ())
                        + EnumChatFormatting.WHITE,
                    EnumChatFormatting.GREEN + dirInitial);
            } else {
                text = StatCollector.translateToLocal("message.pipez.filter_destination_tool.destination.any");
            }
            GuiDraw.drawText(text, 4, 7, 0.5F, COLOR_TEXT_WHITE, false);
        }
    }
}
