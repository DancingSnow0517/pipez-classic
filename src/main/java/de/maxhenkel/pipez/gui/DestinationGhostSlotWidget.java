package de.maxhenkel.pipez.gui;

import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.utils.Platform;
import com.cleanroommc.modularui.widget.Widget;

import de.maxhenkel.pipez.DirectionalPosition;
import de.maxhenkel.pipez.Filter;

public class DestinationGhostSlotWidget extends Widget<DestinationGhostSlotWidget> implements Interactable {

    private static final int HOVER_COLOR = 0x80FFFFFF;

    private final Supplier<Filter<?, ?>> filterSupplier;
    private final Consumer<ItemStack> onInsertDestination;

    public DestinationGhostSlotWidget(Supplier<Filter<?, ?>> filterSupplier, Consumer<ItemStack> onInsertDestination) {
        this.filterSupplier = filterSupplier;
        this.onInsertDestination = onInsertDestination;
        size(18, 18);
        background(GuiTextures.SLOT_ITEM);
        tooltipAutoUpdate(true);
        tooltipDynamic(tooltip -> {
            tooltip.addLine(StatCollector.translateToLocal("tooltip.pipez.filter.destination.description"));
            Filter<?, ?> filter = filterSupplier.get();
            if (filter != null && filter.getDestination() != null) {
                tooltip.addLine(
                    EnumChatFormatting.GRAY
                        + StatCollector.translateToLocal("tooltip.pipez.filter.destination.click_to_remove"));
            }
        });
    }

    @Override
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
        Filter<?, ?> filter = filterSupplier.get();
        if (filter != null && filter.getDestination() != null) {
            DirectionalPosition dst = filter.getDestination();
            EntityPlayer player = Platform.getClientPlayer();
            ItemStack blockStack = FilterDisplayHelper
                .getDestinationBlockStack(player != null ? player.worldObj : null, dst);
            GuiDraw.drawItem(blockStack, 1, 1, 16, 16, context.getCurrentDrawingZ());
        }
        if (isHovering()) {
            GuiDraw.drawRect(1, 1, 16, 16, HOVER_COLOR);
        }
    }

    @Override
    public @NotNull Result onMousePressed(int mouseButton) {
        if (mouseButton == 1) {
            onInsertDestination.accept(null);
            Interactable.playButtonClickSound();
            return Result.SUCCESS;
        }
        EntityPlayer player = Platform.getClientPlayer();
        ItemStack cursor = player != null ? player.inventory.getItemStack() : null;
        onInsertDestination.accept(cursor);
        Interactable.playButtonClickSound();
        return Result.SUCCESS;
    }
}
