package de.maxhenkel.pipez.gui;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.integration.recipeviewer.RecipeViewerGhostIngredientSlot;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.widget.Widget;

import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.FluidFilter;
import de.maxhenkel.pipez.ItemFilter;

public class FilterGhostSlotWidget extends Widget<FilterGhostSlotWidget>
    implements Interactable, RecipeViewerGhostIngredientSlot<ItemStack> {

    private static final int HOVER_COLOR = 0x80FFFFFF;

    private final EntityPlayer player;
    private final Supplier<Filter<?, ?>> filterSupplier;
    private final Consumer<ItemStack> onInsertStack;
    private final Runnable onClear;

    public FilterGhostSlotWidget(EntityPlayer player, Supplier<Filter<?, ?>> filterSupplier,
        Consumer<ItemStack> onInsertStack, Runnable onClear) {
        this.player = player;
        this.filterSupplier = filterSupplier;
        this.onInsertStack = onInsertStack;
        this.onClear = onClear;
        size(18, 18);
        background(GuiTextures.SLOT_ITEM);
        tooltipAutoUpdate(true);
        tooltipDynamic(tooltip -> {
            Filter<?, ?> filter = filterSupplier.get();
            if (filter == null) {
                return;
            }
            long worldTime = player != null && player.worldObj != null ? player.worldObj.getTotalWorldTime() : 0L;
            List<String> lines = FilterDisplayHelper.getFilterTooltip(filter, player, worldTime, false);
            if (!lines.isEmpty()) {
                tooltip.addStringLines(lines);
            }
        });
    }

    @Override
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
        Filter<?, ?> filter = filterSupplier.get();
        if (filter != null && filter.getTag() != null) {
            long worldTime = player != null && player.worldObj != null ? player.worldObj.getTotalWorldTime() : 0L;
            if (filter instanceof ItemFilter itemFilter) {
                ItemStack stack = FilterDisplayHelper.getDisplayItemStack(itemFilter, worldTime);
                if (stack != null) {
                    GuiDraw.drawItem(stack, 1, 1, 16, 16, context.getCurrentDrawingZ());
                }
            } else if (filter instanceof FluidFilter fluidFilter) {
                FluidStack fs = FilterDisplayHelper.getDisplayFluidStack(fluidFilter, worldTime);
                if (fs != null) {
                    GuiDraw.drawFluidTexture(fs, 1, 1, 16, 16, context.getCurrentDrawingZ());
                }
            }
        }
        if (isHovering()) {
            GuiDraw.drawRect(1, 1, 16, 16, HOVER_COLOR);
        }
    }

    @Override
    public @NotNull Result onMousePressed(int mouseButton) {
        if (mouseButton == 1 || Interactable.hasShiftDown()) {
            onClear.run();
            Interactable.playButtonClickSound();
            return Result.SUCCESS;
        }
        if (player != null) {
            ItemStack cursor = player.inventory.getItemStack();
            if (cursor != null) {
                onInsertStack.accept(cursor);
                Interactable.playButtonClickSound();
                return Result.SUCCESS;
            }
        }
        return Result.ACCEPT;
    }

    @Override
    public boolean handleDragAndDrop(@NotNull ItemStack draggedStack, int button) {
        if (!areAncestorsEnabled()) {
            return false;
        }
        onInsertStack.accept(draggedStack);
        draggedStack.stackSize = 0;
        Interactable.playButtonClickSound();
        return true;
    }
}
