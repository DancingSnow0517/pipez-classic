package de.maxhenkel.pipez.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import de.maxhenkel.pipez.DirectionalPosition;
import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.FluidFilter;
import de.maxhenkel.pipez.ItemFilter;
import de.maxhenkel.pipez.PipezMod;
import de.maxhenkel.pipez.items.FilterDestinationToolItem;
import de.maxhenkel.pipez.net.ModNetwork;
import de.maxhenkel.pipez.net.OpenExtractMessage;
import de.maxhenkel.pipez.net.UpdateFilterMessage;
import de.maxhenkel.pipez.tag.ITag;
import de.maxhenkel.pipez.tag.TagUtils;
import de.maxhenkel.pipez.utils.DirectionUtils;

@SideOnly(Side.CLIENT)
public class FilterScreen extends GuiContainer {

    public static final ResourceLocation BACKGROUND = new ResourceLocation(
        PipezMod.MODID,
        "textures/gui/container/filter.png");

    private static final int SLOT_HOVER_COLOR = 0x80FFFFFF;
    private static final int COLOR_WHITE = 0xFFFFFF;
    private static final int COLOR_ERROR = 0xAA0000;

    private static final int BTN_EXACT_NBT = 0;
    private static final int BTN_INVERT = 1;
    private static final int BTN_CANCEL = 2;
    private static final int BTN_SUBMIT = 3;

    private final FilterContainer container;
    private Filter<?, ?> filter;

    private GuiTextField itemField;
    private GuiTextField nbtField;

    private CycleIconButton nbtButton;
    private CycleIconButton invertButton;
    private GuiButton cancelButton;
    private GuiButton submitButton;

    private final List<HoverArea> hoverAreas = new ArrayList<>();
    private HoverArea itemHoverArea;
    private HoverArea destinationHoverArea;

    public FilterScreen(FilterContainer container) {
        super(container);
        this.container = container;
        this.filter = container.getFilter();
        this.xSize = 176;
        this.ySize = 222;
    }

    public FilterContainer getFilterContainer() {
        return container;
    }

    public void applySyncedFilter(Filter<?, ?> syncedFilter) {
        this.filter = syncedFilter;
        this.container.setFilter(syncedFilter);
        populateFieldsFromFilter();
    }

    @Override
    @SuppressWarnings("unchecked")
    public void initGui() {
        super.initGui();
        Keyboard.enableRepeatEvents(true);
        buttonList.clear();
        hoverAreas.clear();

        List<CycleIconButton.Icon> nbtIcons = Arrays
            .asList(new CycleIconButton.Icon(BACKGROUND, 176, 16), new CycleIconButton.Icon(BACKGROUND, 192, 16));
        nbtButton = new CycleIconButton(
            BTN_EXACT_NBT,
            guiLeft + 125,
            guiTop + 81,
            nbtIcons,
            () -> filter != null && filter.isExactMetadata() ? 1 : 0);

        List<CycleIconButton.Icon> invertIcons = Arrays
            .asList(new CycleIconButton.Icon(BACKGROUND, 176, 32), new CycleIconButton.Icon(BACKGROUND, 192, 32));
        invertButton = new CycleIconButton(
            BTN_INVERT,
            guiLeft + 149,
            guiTop + 81,
            invertIcons,
            () -> filter != null && filter.isInvert() ? 1 : 0);

        cancelButton = new GuiButton(
            BTN_CANCEL,
            guiLeft + 25,
            guiTop + 105,
            60,
            20,
            StatCollector.translateToLocal("message.pipez.filter.cancel"));
        submitButton = new GuiButton(
            BTN_SUBMIT,
            guiLeft + 91,
            guiTop + 105,
            60,
            20,
            StatCollector.translateToLocal("message.pipez.filter.submit"));

        buttonList.add(nbtButton);
        buttonList.add(invertButton);
        buttonList.add(cancelButton);
        buttonList.add(submitButton);

        itemField = new GuiTextField(fontRendererObj, guiLeft + 29, guiTop + 17, 140, 18);
        itemField.setTextColor(COLOR_WHITE);
        itemField.setEnableBackgroundDrawing(true);
        itemField.setMaxStringLength(256);

        nbtField = new GuiTextField(fontRendererObj, guiLeft + 7, guiTop + 49, 162, 18);
        nbtField.setTextColor(COLOR_WHITE);
        nbtField.setEnableBackgroundDrawing(true);
        nbtField.setMaxStringLength(32767);
        nbtField.setVisible(hasNBT());

        populateFieldsFromFilter();

        itemHoverArea = new HoverArea(8, 18, 16, 16, () -> {
            List<String> tip = FilterList.getFilterTooltip(mc, filter);
            if (!tip.isEmpty() && filter.getTag() != null
                && !filter.getTag()
                    .isSingle()) {
                tip.add(
                    EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                        "tooltip.pipez.filter.accepts_tag",
                        EnumChatFormatting.BLUE + filter.getTag()
                            .getName()));
            }
            return tip;
        });
        hoverAreas.add(itemHoverArea);

        hoverAreas.add(
            new HoverArea(
                29,
                17,
                140,
                18,
                () -> Collections
                    .singletonList(StatCollector.translateToLocal("tooltip.pipez.filter.item_tag.description"))));

        hoverAreas.add(
            new HoverArea(
                7,
                49,
                162,
                18,
                () -> Collections.singletonList(
                    StatCollector.translateToLocal(
                        hasNBT() ? "tooltip.pipez.filter.nbt_string.description"
                            : "tooltip.pipez.filter.nbt_string.no_nbt"))));

        hoverAreas.add(
            new HoverArea(
                125,
                81,
                20,
                20,
                () -> Collections.singletonList(
                    StatCollector.translateToLocal(
                        filter != null && filter.isExactMetadata() ? "tooltip.pipez.filter.nbt.exact"
                            : "tooltip.pipez.filter.nbt.not_exact"))));

        hoverAreas.add(
            new HoverArea(
                149,
                81,
                20,
                20,
                () -> Collections.singletonList(
                    StatCollector.translateToLocal(
                        filter != null && filter.isInvert() ? "tooltip.pipez.filter.inverted"
                            : "tooltip.pipez.filter.not_inverted"))));

        destinationHoverArea = new HoverArea(8, 83, 16, 16, () -> {
            List<String> tip = new ArrayList<>();
            tip.add(StatCollector.translateToLocal("tooltip.pipez.filter.destination.description"));
            if (filter != null && filter.getDestination() != null) {
                tip.add(
                    EnumChatFormatting.GRAY
                        + StatCollector.translateToLocal("tooltip.pipez.filter.destination.click_to_remove"));
            }
            return tip;
        });
        hoverAreas.add(destinationHoverArea);

        hoverAreas.add(new HoverArea(25, 82, 96, 18, () -> {
            if (filter == null || filter.getDestination() == null) {
                return Collections.emptyList();
            }
            DirectionalPosition dst = filter.getDestination();
            String dirName = StatCollector
                .translateToLocal("message.pipez.direction." + DirectionUtils.getDirectionName(dst.getDirection()));
            return Collections.singletonList(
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
        }));
    }

    private void populateFieldsFromFilter() {
        if (itemField == null || nbtField == null || filter == null) {
            return;
        }
        if (filter.getTag() != null) {
            if (filter.getTag()
                .isSingle()) {
                itemField.setText(
                    filter.getTag()
                        .getName());
            } else {
                itemField.setText(
                    "#" + filter.getTag()
                        .getName());
            }
        } else {
            itemField.setText("");
        }
        itemField.setTextColor(COLOR_WHITE);
        nbtField.setText(
            filter.getMetadata() != null ? filter.getMetadata()
                .toString() : "");
        nbtField.setTextColor(COLOR_WHITE);
        nbtField.setVisible(hasNBT());
        nbtButton.enabled = filter.getMetadata() != null;
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        Keyboard.enableRepeatEvents(false);
    }

    private boolean hasNBT() {
        return true;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (itemField != null) {
            itemField.updateCursorCounter();
        }
        if (nbtField != null) {
            nbtField.updateCursorCounter();
        }
        if (submitButton != null && filter != null) {
            submitButton.enabled = filter.getTag() != null || filter.getMetadata() != null;
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (!button.enabled || filter == null) {
            return;
        }
        switch (button.id) {
            case BTN_EXACT_NBT:
                filter.setExactMetadata(!filter.isExactMetadata());
                break;
            case BTN_INVERT:
                filter.setInvert(!filter.isInvert());
                break;
            case BTN_CANCEL:
                ModNetwork.INSTANCE.sendToServer(new OpenExtractMessage(container.getIndex()));
                break;
            case BTN_SUBMIT:
                ModNetwork.INSTANCE.sendToServer(new UpdateFilterMessage(filter, container.getIndex()));
                break;
            default:
                break;
        }
    }

    private void onItemTextChanged(String text) {
        if (filter == null) {
            return;
        }
        if (text.trim()
            .isEmpty()) {
            filter.setTag(null);
            itemField.setTextColor(COLOR_WHITE);
            return;
        }
        if (filter instanceof ItemFilter) {
            ITag<ItemStack> tag = TagUtils.parseItem(text, true);
            ((ItemFilter) filter).setTag(tag);
            itemField.setTextColor(tag == null ? COLOR_ERROR : COLOR_WHITE);
        } else if (filter instanceof FluidFilter) {
            ITag<net.minecraftforge.fluids.Fluid> tag = TagUtils.parseFluid(text, true);
            ((FluidFilter) filter).setTag(tag);
            itemField.setTextColor(tag == null ? COLOR_ERROR : COLOR_WHITE);
        }
    }

    private void onNbtTextChanged(String text) {
        if (filter == null) {
            return;
        }
        if (text.trim()
            .isEmpty()) {
            nbtField.setTextColor(COLOR_WHITE);
            nbtButton.enabled = false;
            filter.setExactMetadata(false);
            filter.setMetadata(null);
            return;
        }
        nbtButton.enabled = true;
        try {
            NBTBase parsed = JsonToNBT.func_150315_a(text);
            if (parsed instanceof NBTTagCompound) {
                filter.setMetadata((NBTTagCompound) parsed);
                nbtField.setTextColor(COLOR_WHITE);
            } else {
                filter.setMetadata(null);
                nbtField.setTextColor(COLOR_ERROR);
            }
        } catch (NBTException e) {
            filter.setMetadata(null);
            nbtField.setTextColor(COLOR_ERROR);
        }
    }

    public void onInsertStack(ItemStack stack) {
        if (stack == null || filter == null) {
            return;
        }
        if (filter instanceof ItemFilter) {
            ITag<ItemStack> tag = TagUtils.fromItemStack(stack);
            if (tag != null) {
                itemField.setText(tag.getName());
                onItemTextChanged(tag.getName());
            }
            String nbtStr = stack.getTagCompound() != null ? stack.getTagCompound()
                .toString() : "";
            nbtField.setText(nbtStr);
            onNbtTextChanged(nbtStr);
        } else if (filter instanceof FluidFilter) {
            FluidStack fluidStack = GuiRenderUtils.getFluidFromItemStack(stack);
            if (fluidStack != null && fluidStack.getFluid() != null) {
                String name = fluidStack.getFluid()
                    .getName();
                itemField.setText(name);
                onItemTextChanged(name);
                String nbtStr = fluidStack.tag != null ? fluidStack.tag.toString() : "";
                nbtField.setText(nbtStr);
                onNbtTextChanged(nbtStr);
            }
        }
    }

    public void onInsertDestination(ItemStack stack) {
        if (filter == null) {
            return;
        }
        if (stack == null || !(stack.getItem() instanceof FilterDestinationToolItem)) {
            filter.setDestination(null);
            return;
        }
        filter.setDestination(FilterDestinationToolItem.getDestination(stack));
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRendererObj.drawString(StatCollector.translateToLocal("message.pipez.filter.item_tag"), 8, 7, 0x404040);
        fontRendererObj.drawString(StatCollector.translateToLocal("message.pipez.filter.nbt_string"), 8, 39, 0x404040);
        fontRendererObj.drawString(StatCollector.translateToLocal("message.pipez.filter.destination"), 8, 71, 0x404040);
        fontRendererObj.drawString(StatCollector.translateToLocal("container.inventory"), 8, ySize - 96 + 3, 0x404040);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager()
            .bindTexture(BACKGROUND);
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);

        FilterList.renderFilterIcon(mc, filter, guiLeft + 8, guiTop + 18);

        GL11.glPushMatrix();
        GL11.glTranslatef(guiLeft + 31, guiTop + 89, 0.0F);
        GL11.glScalef(0.5F, 0.5F, 1.0F);
        if (filter != null && filter.getDestination() != null) {
            DirectionalPosition dst = filter.getDestination();
            String dirInitial = String.valueOf(DirectionUtils.getDirectionInitial(dst.getDirection()));
            String text = StatCollector.translateToLocalFormatted(
                "message.pipez.filter_destination_tool.destination",
                EnumChatFormatting.DARK_GREEN + String.valueOf(
                    dst.getPos()
                        .getX())
                    + EnumChatFormatting.WHITE,
                EnumChatFormatting.DARK_GREEN + String.valueOf(
                    dst.getPos()
                        .getY())
                    + EnumChatFormatting.WHITE,
                EnumChatFormatting.DARK_GREEN + String.valueOf(
                    dst.getPos()
                        .getZ())
                    + EnumChatFormatting.WHITE,
                EnumChatFormatting.DARK_GREEN + dirInitial);
            fontRendererObj.drawString(text, 0, 0, COLOR_WHITE, false);
        } else {
            fontRendererObj.drawString(
                StatCollector.translateToLocal("message.pipez.filter_destination_tool.destination.any"),
                0,
                0,
                COLOR_WHITE,
                false);
        }
        GL11.glPopMatrix();

        itemField.drawTextBox();
        if (hasNBT()) {
            nbtField.drawTextBox();
        }

        if (itemHoverArea.isHovered(guiLeft, guiTop, mouseX, mouseY)) {
            drawGradientRect(guiLeft + 8, guiTop + 18, guiLeft + 24, guiTop + 34, SLOT_HOVER_COLOR, SLOT_HOVER_COLOR);
        }
        if (destinationHoverArea.isHovered(guiLeft, guiTop, mouseX, mouseY)) {
            drawGradientRect(guiLeft + 8, guiTop + 83, guiLeft + 24, guiTop + 99, SLOT_HOVER_COLOR, SLOT_HOVER_COLOR);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        for (HoverArea area : hoverAreas) {
            if (area.isHovered(guiLeft, guiTop, mouseX, mouseY)) {
                List<String> tip = area.getTooltip();
                if (tip != null && !tip.isEmpty()) {
                    drawHoveringText(tip, mouseX, mouseY, fontRendererObj);
                    return;
                }
            }
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        itemField.mouseClicked(mouseX, mouseY, button);
        if (hasNBT()) {
            nbtField.mouseClicked(mouseX, mouseY, button);
        }

        if (itemHoverArea.isHovered(guiLeft, guiTop, mouseX, mouseY)) {
            if (isShiftKeyDown()) {
                itemField.setText("");
                if (filter != null) {
                    filter.setTag(null);
                }
            } else {
                onInsertStack(mc.thePlayer.inventory.getItemStack());
            }
            return;
        }
        if (destinationHoverArea.isHovered(guiLeft, guiTop, mouseX, mouseY)) {
            onInsertDestination(mc.thePlayer.inventory.getItemStack());
            return;
        }
        if (isShiftKeyDown()) {
            Slot hovered = getSlotAt(mouseX, mouseY);
            if (hovered != null && hovered.getHasStack()) {
                onInsertStack(hovered.getStack());
                return;
            }
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    private Slot getSlotAt(int mouseX, int mouseY) {
        for (int i = 0; i < inventorySlots.inventorySlots.size(); i++) {
            Slot slot = (Slot) inventorySlots.inventorySlots.get(i);
            if (mouseX >= guiLeft + slot.xDisplayPosition - 1 && mouseX < guiLeft + slot.xDisplayPosition + 17
                && mouseY >= guiTop + slot.yDisplayPosition - 1
                && mouseY < guiTop + slot.yDisplayPosition + 17) {
                return slot;
            }
        }
        return null;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.thePlayer.closeScreen();
            return;
        }
        if (itemField.isFocused()) {
            String prev = itemField.getText();
            if (itemField.textboxKeyTyped(typedChar, keyCode)) {
                if (!prev.equals(itemField.getText())) {
                    onItemTextChanged(itemField.getText());
                }
                return;
            }
        }
        if (hasNBT() && nbtField.isFocused()) {
            String prev = nbtField.getText();
            if (nbtField.textboxKeyTyped(typedChar, keyCode)) {
                if (!prev.equals(nbtField.getText())) {
                    onNbtTextChanged(nbtField.getText());
                }
                return;
            }
        }
        super.keyTyped(typedChar, keyCode);
    }
}
