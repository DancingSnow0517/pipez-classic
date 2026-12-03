package de.maxhenkel.pipez.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.drawable.DynamicDrawable;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.integration.recipeviewer.RecipeViewerGhostIngredientSlot;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.utils.Platform;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.ScrollingTextWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;

import de.maxhenkel.pipez.BlockPos;
import de.maxhenkel.pipez.DirectionalPosition;
import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.FluidFilter;
import de.maxhenkel.pipez.ItemFilter;
import de.maxhenkel.pipez.utils.DirectionUtils;

public class FilterListWidget extends ListWidget<IWidget, FilterListWidget>
    implements RecipeViewerGhostIngredientSlot<ItemStack> {

    private static final int CARD_HEIGHT = 24;
    private static final long DOUBLE_CLICK_MS = 350L;

    private final BlockPos pipePos;
    private final Supplier<List<Filter<?, ?>>> filtersSupplier;
    private final BooleanSupplier canModifySupplier;
    private final Consumer<ItemStack> onQuickAddStack;
    private final Consumer<Filter<?, ?>> onDoubleClickFilter;

    private final List<NBTTagCompound> lastSnapshot = new ArrayList<>();
    private boolean initializedList;

    @Nullable
    private UUID selectedId;
    @Nullable
    private UUID lastClickedId;
    private long lastClickTime;

    private int savedScrollY;
    private boolean restoreScroll;

    public FilterListWidget(BlockPos pipePos, Supplier<List<Filter<?, ?>>> filtersSupplier,
        BooleanSupplier canModifySupplier, Consumer<ItemStack> onQuickAddStack,
        Consumer<Filter<?, ?>> onDoubleClickFilter) {
        this.pipePos = pipePos;
        this.filtersSupplier = filtersSupplier;
        this.canModifySupplier = canModifySupplier;
        this.onQuickAddStack = onQuickAddStack;
        this.onDoubleClickFilter = onDoubleClickFilter;

        padding(3);
        crossAxisAlignment(Alignment.CrossAxis.START);
        background(GuiTextures.SLOT_ITEM, new Rectangle().color(0x45000000));
    }

    @Override
    public void onInit() {
        super.onInit();
        syncEntries(true);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        syncEntries(false);
    }

    @Override
    public boolean layoutWidgets() {
        boolean layoutComplete = super.layoutWidgets();
        if (layoutComplete && restoreScroll) {
            getScrollData().scrollTo(getScrollArea(), savedScrollY);
            restoreScroll = false;
        }
        return layoutComplete;
    }

    @Nullable
    public Filter<?, ?> getSelectedFilter() {
        if (selectedId == null) {
            return null;
        }
        for (Filter<?, ?> filter : filtersSupplier.get()) {
            if (selectedId.equals(filter.getId())) {
                return filter;
            }
        }
        selectedId = null;
        return null;
    }

    public void resetSelection() {
        selectedId = null;
        lastClickedId = null;
        savedScrollY = 0;
        restoreScroll = true;
        initializedList = false;
        syncEntries(true);
    }

    private void syncEntries(boolean force) {
        List<Filter<?, ?>> filters = filtersSupplier.get();
        if (!force && initializedList && matchesSnapshot(filters)) {
            return;
        }

        if (isValid() && initializedList) {
            savedScrollY = getScrollY();
            restoreScroll = true;
        }

        lastSnapshot.clear();
        for (Filter<?, ?> filter : filters) {
            lastSnapshot.add(filter.writeToNBT());
        }
        initializedList = true;

        if (selectedId != null && getSelectedFilter() == null) {
            selectedId = null;
        }

        removeAll();
        for (Filter<?, ?> filter : filters) {
            child(createFilterCard(filter));
        }
    }

    private boolean matchesSnapshot(List<Filter<?, ?>> filters) {
        if (filters.size() != lastSnapshot.size()) {
            return false;
        }
        for (int i = 0; i < filters.size(); i++) {
            NBTTagCompound current = filters.get(i)
                .writeToNBT();
            if (!current.equals(lastSnapshot.get(i))) {
                return false;
            }
        }
        return true;
    }

    private IWidget createFilterCard(Filter<?, ?> filter) {
        UUID filterId = filter.getId();
        ButtonWidget<?> card = new ButtonWidget<>().widthRel(1F)
            .height(CARD_HEIGHT)
            .marginBottom(2)
            .background(new DynamicDrawable(() -> cardBackground(filterId.equals(selectedId), false)))
            .hoverBackground(new DynamicDrawable(() -> cardBackground(filterId.equals(selectedId), true)))
            .onMousePressed(mouseButton -> {
                if (mouseButton != 0) {
                    return false;
                }
                selectedId = filterId;
                long now = System.currentTimeMillis();
                if (filterId.equals(lastClickedId) && now - lastClickTime <= DOUBLE_CLICK_MS
                    && canModifySupplier.getAsBoolean()) {
                    onDoubleClickFilter.accept(filter);
                    lastClickedId = null;
                } else {
                    lastClickedId = filterId;
                    lastClickTime = now;
                }
                return true;
            });

        Flow row = Flow.row()
            .full()
            .padding(3, 2)
            .childPadding(4);

        row.child(new FilterIconWidget(filter));

        Flow textCol = Flow.column()
            .expanded()
            .height(20)
            .crossAxisAlignment(Alignment.CrossAxis.START);

        String subtitle = buildSubtitle(filter);
        int titleHeight = subtitle != null ? 10 : 18;
        textCol.child(
            new ScrollingTextWidget(IKey.dynamic(() -> buildTitle(filter))).widthRel(1F)
                .height(titleHeight)
                .scale(0.8F)
                .shadow(true)
                .color(0xFFFFFFFF));

        if (subtitle != null) {
            textCol.child(
                new TextWidget<>(IKey.str(subtitle)).widthRel(1F)
                    .height(8)
                    .textAlign(Alignment.CenterLeft)
                    .scale(0.65F)
                    .shadow(true)
                    .color(0xFFE0E0E0));
        }

        row.child(textCol);

        if (filter.getDestination() != null) {
            row.child(new DestinationIconWidget(filter.getDestination(), pipePos));
        }

        card.child(row);
        return card;
    }

    private static IDrawable cardBackground(boolean selected, boolean hovered) {
        int fill = selected ? (hovered ? 0xFF7D8FA8 : 0xFF6E7F99) : (hovered ? 0xFF7C7C7C : 0xFF6B6B6B);
        int border = selected ? 0xFFE6E6E6 : 0xFF3F3F3F;
        return IDrawable.of(
            new Rectangle().color(fill),
            new Rectangle().color(border)
                .hollow(1));
    }

    private static String buildTitle(Filter<?, ?> filter) {
        EntityPlayer player = Platform.getClientPlayer();
        long worldTime = player != null && player.worldObj != null ? player.worldObj.getTotalWorldTime() : 0L;
        String displayName = FilterDisplayHelper.getFilterDisplayName(filter, worldTime);
        if (displayName != null && filter.getTag() != null) {
            if (filter.getTag()
                .isSingle()) {
                return displayName;
            }
            return EnumChatFormatting.AQUA + "#"
                + filter.getTag()
                    .getName();
        }
        return StatCollector.translateToLocal(
            filter instanceof FluidFilter ? "message.pipez.filter.any_fluid" : "message.pipez.filter.any_item");
    }

    @Nullable
    private static String buildSubtitle(Filter<?, ?> filter) {
        StringBuilder sb = new StringBuilder();
        if (filter.getMetadata() != null && !filter.getMetadata()
            .hasNoTags()) {
            int tagCount = filter.getMetadata()
                .func_150296_c()
                .size();
            String tagWord = StatCollector
                .translateToLocalFormatted("message.pipez.filter.nbt.tag" + (tagCount != 1 ? "s" : ""), tagCount);
            sb.append(
                StatCollector.translateToLocalFormatted(
                    "message.pipez.filter.nbt",
                    EnumChatFormatting.LIGHT_PURPLE + tagWord + EnumChatFormatting.GRAY));
            if (filter.isExactMetadata()) {
                sb.append(' ')
                    .append(StatCollector.translateToLocal("message.pipez.filter.nbt.exact"));
            }
        }
        if (filter.isInvert()) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(EnumChatFormatting.RED)
                .append(StatCollector.translateToLocal("message.pipez.filter.inverted"));
        }
        return sb.length() > 0 ? sb.toString() : null;
    }

    @Override
    public boolean handleDragAndDrop(@NotNull ItemStack draggedStack, int button) {
        if (!areAncestorsEnabled() || !canModifySupplier.getAsBoolean()) {
            return false;
        }
        onQuickAddStack.accept(draggedStack);
        draggedStack.stackSize = 0;
        Interactable.playButtonClickSound();
        return true;
    }

    private static final class FilterIconWidget extends Widget<FilterIconWidget> {

        private final Filter<?, ?> filter;

        FilterIconWidget(Filter<?, ?> filter) {
            this.filter = filter;
            size(16, 16);
            tooltipAutoUpdate(true);
            tooltipDynamic(tooltip -> {
                EntityPlayer player = Platform.getClientPlayer();
                long worldTime = player != null && player.worldObj != null ? player.worldObj.getTotalWorldTime() : 0L;
                List<String> lines = FilterDisplayHelper.getFilterTooltip(filter, player, worldTime, true);
                if (!lines.isEmpty()) {
                    tooltip.addStringLines(lines);
                }
            });
        }

        @Override
        public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
            if (filter.getTag() == null) {
                return;
            }
            EntityPlayer player = Platform.getClientPlayer();
            long worldTime = player != null && player.worldObj != null ? player.worldObj.getTotalWorldTime() : 0L;
            if (filter instanceof ItemFilter) {
                ItemStack stack = FilterDisplayHelper.getDisplayItemStack((ItemFilter) filter, worldTime);
                if (stack != null) {
                    GuiDraw.drawItem(stack, 0, 0, 16, 16, context.getCurrentDrawingZ());
                }
            } else if (filter instanceof FluidFilter) {
                FluidStack fs = FilterDisplayHelper.getDisplayFluidStack((FluidFilter) filter, worldTime);
                if (fs != null) {
                    GuiDraw.drawFluidTexture(fs, 0, 0, 16, 16, context.getCurrentDrawingZ());
                }
            }
        }
    }

    private static final class DestinationIconWidget extends Widget<DestinationIconWidget> {

        private final DirectionalPosition destination;

        DestinationIconWidget(DirectionalPosition destination, BlockPos pipePos) {
            this.destination = destination;
            size(16, 16);
            tooltipAutoUpdate(true);
            tooltipDynamic(tooltip -> {
                EntityPlayer player = Platform.getClientPlayer();
                List<String> lines = FilterDisplayHelper
                    .getDestinationTooltip(player != null ? player.worldObj : null, destination, pipePos);
                if (!lines.isEmpty()) {
                    tooltip.addStringLines(lines);
                }
            });
        }

        @Override
        public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
            EntityPlayer player = Platform.getClientPlayer();
            ItemStack blockStack = FilterDisplayHelper
                .getDestinationBlockStack(player != null ? player.worldObj : null, destination);
            GuiDraw.drawItem(blockStack, 0, 0, 16, 16, context.getCurrentDrawingZ());
            String dirChar = String.valueOf(DirectionUtils.getDirectionInitial(destination.getDirection()));
            GuiDraw.drawText(dirChar, 10, 9, 0.75F, 0xFFFFFF, true);
        }
    }
}
