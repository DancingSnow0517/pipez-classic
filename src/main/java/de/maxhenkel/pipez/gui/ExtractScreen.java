package de.maxhenkel.pipez.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.FluidFilter;
import de.maxhenkel.pipez.ItemFilter;
import de.maxhenkel.pipez.PipezMod;
import de.maxhenkel.pipez.Upgrade;
import de.maxhenkel.pipez.blocks.tileentity.PipeLogicTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;
import de.maxhenkel.pipez.net.CycleDistributionMessage;
import de.maxhenkel.pipez.net.CycleFilterModeMessage;
import de.maxhenkel.pipez.net.CycleRedstoneModeMessage;
import de.maxhenkel.pipez.net.EditFilterMessage;
import de.maxhenkel.pipez.net.ModNetwork;
import de.maxhenkel.pipez.net.RemoveFilterMessage;
import de.maxhenkel.pipez.net.UpdateFilterMessage;
import de.maxhenkel.pipez.tag.SingleFluidTag;
import de.maxhenkel.pipez.tag.TagUtils;

@SideOnly(Side.CLIENT)
public class ExtractScreen extends GuiContainer {

    public static final ResourceLocation BACKGROUND = new ResourceLocation(
        PipezMod.MODID,
        "textures/gui/container/extract.png");

    private static final int BTN_REDSTONE = 0;
    private static final int BTN_SORT = 1;
    private static final int BTN_FILTER_MODE = 2;
    private static final int BTN_ADD = 3;
    private static final int BTN_EDIT = 4;
    private static final int BTN_REMOVE = 5;

    private final ExtractContainer container;
    private final PipeType<?>[] pipeTypes;
    private int currentIndex;

    private CycleIconButton redstoneButton;
    private CycleIconButton sortButton;
    private CycleIconButton filterButton;
    private GuiButton addFilterButton;
    private GuiButton editFilterButton;
    private GuiButton removeFilterButton;

    private final List<HoverArea> hoverAreas = new ArrayList<>();
    private HoverArea[] tabs;
    private FilterList filterList;

    public ExtractScreen(ExtractContainer container) {
        super(container);
        this.container = container;
        this.xSize = 176;
        this.ySize = 196;

        this.pipeTypes = container.getPipe()
            .getPipeTypes();
        if (pipeTypes.length > 1) {
            tabs = new HoverArea[pipeTypes.length];
        }
        this.currentIndex = container.getIndex();
        if (currentIndex < 0 || currentIndex >= pipeTypes.length) {
            currentIndex = container.getPipe()
                .getPreferredPipeIndex(container.getSide());
        }
    }

    public ExtractContainer getExtractContainer() {
        return container;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void initGui() {
        super.initGui();
        buttonList.clear();
        hoverAreas.clear();

        PipeLogicTileEntity pipe = container.getPipe();
        ForgeDirection side = container.getSide();

        filterList = new FilterList(this, 32, 8, 136, () -> pipe.getFilters(side, pipeTypes[currentIndex]));

        List<CycleIconButton.Icon> redstoneIcons = Arrays.asList(
            new CycleIconButton.Icon(BACKGROUND, 176, 16),
            new CycleIconButton.Icon(BACKGROUND, 192, 16),
            new CycleIconButton.Icon(BACKGROUND, 208, 16),
            new CycleIconButton.Icon(BACKGROUND, 224, 16));
        redstoneButton = new CycleIconButton(
            BTN_REDSTONE,
            guiLeft + 7,
            guiTop + 7,
            redstoneIcons,
            () -> pipe.getRedstoneMode(side, pipeTypes[currentIndex])
                .ordinal());

        List<CycleIconButton.Icon> sortIcons = Arrays.asList(
            new CycleIconButton.Icon(BACKGROUND, 176, 0),
            new CycleIconButton.Icon(BACKGROUND, 192, 0),
            new CycleIconButton.Icon(BACKGROUND, 208, 0),
            new CycleIconButton.Icon(BACKGROUND, 224, 0));
        sortButton = new CycleIconButton(
            BTN_SORT,
            guiLeft + 7,
            guiTop + 31,
            sortIcons,
            () -> pipe.getDistribution(side, pipeTypes[currentIndex])
                .ordinal());

        List<CycleIconButton.Icon> filterModeIcons = Arrays
            .asList(new CycleIconButton.Icon(BACKGROUND, 176, 32), new CycleIconButton.Icon(BACKGROUND, 192, 32));
        filterButton = new CycleIconButton(
            BTN_FILTER_MODE,
            guiLeft + 7,
            guiTop + 55,
            filterModeIcons,
            () -> pipeTypes[currentIndex].hasFilter() ? pipe.getFilterMode(side, pipeTypes[currentIndex])
                .ordinal() : 0);

        addFilterButton = new GuiButton(
            BTN_ADD,
            guiLeft + 31,
            guiTop + 79,
            40,
            20,
            StatCollector.translateToLocal("message.pipez.filter.add"));
        editFilterButton = new GuiButton(
            BTN_EDIT,
            guiLeft + 80,
            guiTop + 79,
            40,
            20,
            StatCollector.translateToLocal("message.pipez.filter.edit"));
        removeFilterButton = new GuiButton(
            BTN_REMOVE,
            guiLeft + 129,
            guiTop + 79,
            40,
            20,
            StatCollector.translateToLocal("message.pipez.filter.remove"));

        buttonList.add(redstoneButton);
        buttonList.add(sortButton);
        buttonList.add(filterButton);
        buttonList.add(addFilterButton);
        buttonList.add(editFilterButton);
        buttonList.add(removeFilterButton);

        if (hasTabs()) {
            for (int i = 0; i < pipeTypes.length; i++) {
                final int tabIndex = i;
                tabs[i] = new HoverArea(
                    -23,
                    5 + 25 * i,
                    24,
                    24,
                    () -> Collections
                        .singletonList(StatCollector.translateToLocal(pipeTypes[tabIndex].getTranslationKey())));
                hoverAreas.add(tabs[i]);
            }
        }

        hoverAreas.add(
            new HoverArea(
                7,
                7,
                20,
                20,
                () -> redstoneButton.enabled ? Collections.singletonList(
                    StatCollector.translateToLocalFormatted(
                        "tooltip.pipez.redstone_mode",
                        StatCollector.translateToLocal(
                            "tooltip.pipez.redstone_mode." + pipe.getRedstoneMode(side, pipeTypes[currentIndex])
                                .getName())))
                    : Collections.emptyList()));

        hoverAreas.add(
            new HoverArea(
                7,
                31,
                20,
                20,
                () -> sortButton.enabled ? Collections.singletonList(
                    StatCollector.translateToLocalFormatted(
                        "tooltip.pipez.distribution",
                        StatCollector.translateToLocal(
                            "tooltip.pipez.distribution." + pipe.getDistribution(side, pipeTypes[currentIndex])
                                .getName())))
                    : Collections.emptyList()));

        hoverAreas.add(
            new HoverArea(
                7,
                55,
                20,
                20,
                () -> filterButton.enabled ? Collections.singletonList(
                    StatCollector.translateToLocalFormatted(
                        "tooltip.pipez.filter_mode",
                        StatCollector.translateToLocal(
                            "tooltip.pipez.filter_mode." + pipe.getFilterMode(side, pipeTypes[currentIndex])
                                .getName())))
                    : Collections.emptyList()));

        checkButtons();
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        checkButtons();
    }

    private void checkButtons() {
        Upgrade upgrade = container.getPipe()
            .getUpgrade(container.getSide());
        redstoneButton.enabled = Upgrade.canChangeRedstoneMode(upgrade);
        sortButton.enabled = Upgrade.canChangeDistributionMode(upgrade);
        filterButton.enabled = Upgrade.canChangeFilter(upgrade) && pipeTypes[currentIndex].hasFilter();
        addFilterButton.enabled = filterButton.enabled;
        editFilterButton.enabled = filterButton.enabled && filterList.getSelected() >= 0;
        removeFilterButton.enabled = editFilterButton.enabled;
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (!button.enabled) {
            return;
        }
        PipeLogicTileEntity pipe = container.getPipe();
        ForgeDirection side = container.getSide();
        switch (button.id) {
            case BTN_REDSTONE:
                ModNetwork.INSTANCE.sendToServer(new CycleRedstoneModeMessage(currentIndex));
                break;
            case BTN_SORT:
                ModNetwork.INSTANCE.sendToServer(new CycleDistributionMessage(currentIndex));
                break;
            case BTN_FILTER_MODE:
                ModNetwork.INSTANCE.sendToServer(new CycleFilterModeMessage(currentIndex));
                break;
            case BTN_ADD: {
                Filter<?, ?> created = pipeTypes[currentIndex].createFilter();
                if (created != null) {
                    ModNetwork.INSTANCE.sendToServer(new EditFilterMessage(created, currentIndex));
                }
                break;
            }
            case BTN_EDIT: {
                int sel = filterList.getSelected();
                List<Filter<?, ?>> list = pipe.getFilters(side, pipeTypes[currentIndex]);
                if (sel >= 0 && sel < list.size()) {
                    ModNetwork.INSTANCE.sendToServer(new EditFilterMessage(list.get(sel), currentIndex));
                }
                break;
            }
            case BTN_REMOVE: {
                int sel = filterList.getSelected();
                List<Filter<?, ?>> list = pipe.getFilters(side, pipeTypes[currentIndex]);
                if (sel >= 0 && sel < list.size()) {
                    ModNetwork.INSTANCE.sendToServer(
                        new RemoveFilterMessage(
                            list.get(sel)
                                .getId(),
                            currentIndex));
                }
                break;
            }
            default:
                break;
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRendererObj.drawString(StatCollector.translateToLocal("container.inventory"), 8, ySize - 96 + 3, 0x404040);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager()
            .bindTexture(BACKGROUND);
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);

        if (hasTabs()) {
            for (int i = 0; i < pipeTypes.length; i++) {
                mc.getTextureManager()
                    .bindTexture(BACKGROUND);
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                if (i == currentIndex) {
                    drawTexturedModalRect(guiLeft - 23, guiTop + 5 + 25 * i, 176, 48, 26, 24);
                } else {
                    drawTexturedModalRect(guiLeft - 23, guiTop + 5 + 25 * i, 176, 72, 26, 24);
                }
            }
            for (int i = 0; i < pipeTypes.length; i++) {
                int offsetX = i == currentIndex ? 4 : 6;
                GuiRenderUtils
                    .renderItemStack(mc, pipeTypes[i].getIcon(), guiLeft - 23 + offsetX, guiTop + 5 + 25 * i + 4, null);
            }
        }

        filterList.drawBackground(guiLeft, guiTop);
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
        List<String> filterTip = filterList.getTooltip(guiLeft, guiTop, mouseX, mouseY);
        if (filterTip != null && !filterTip.isEmpty()) {
            drawHoveringText(filterTip, mouseX, mouseY, fontRendererObj);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (filterList.mouseClicked(guiLeft, guiTop, mouseX, mouseY)) {
            checkButtons();
            return;
        }
        if (hasTabs()) {
            for (int i = 0; i < tabs.length; i++) {
                if (currentIndex != i && tabs[i].isHovered(guiLeft, guiTop, mouseX, mouseY)) {
                    mc.getSoundHandler()
                        .playSound(PositionedSoundRecord.func_147674_a(new ResourceLocation("gui.button.press"), 1.0F));
                    currentIndex = i;
                    initGui();
                    return;
                }
            }
        }
        if (isShiftKeyDown()) {
            Slot hovered = getSlotAt(mouseX, mouseY);
            if (hovered != null && !(hovered instanceof UpgradeSlot) && hovered.getHasStack()) {
                addQuickFilter(hovered.getStack());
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

    public void addQuickFilter(ItemStack stack) {
        if (stack == null || !filterButton.enabled) {
            return;
        }
        Filter<?, ?> filter = pipeTypes[currentIndex].createFilter();
        if (filter == null) {
            return;
        }
        filter.setExactMetadata(true);
        if (filter instanceof ItemFilter) {
            ItemFilter itemFilter = (ItemFilter) filter;
            itemFilter.setTag(TagUtils.fromItemStack(stack));
            itemFilter.setMetadata(
                stack.getTagCompound() != null ? (NBTTagCompound) stack.getTagCompound()
                    .copy() : null);
            ModNetwork.INSTANCE.sendToServer(new UpdateFilterMessage(itemFilter, currentIndex));
        } else if (filter instanceof FluidFilter) {
            FluidStack fluid = GuiRenderUtils.getFluidFromItemStack(stack);
            if (fluid != null && fluid.getFluid() != null) {
                FluidFilter fluidFilter = (FluidFilter) filter;
                fluidFilter.setTag(
                    new SingleFluidTag(
                        fluid.getFluid()
                            .getName(),
                        fluid.getFluid()));
                fluidFilter.setMetadata(fluid.tag != null ? (NBTTagCompound) fluid.tag.copy() : null);
                ModNetwork.INSTANCE.sendToServer(new UpdateFilterMessage(fluidFilter, currentIndex));
            }
        }
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int dWheel = Mouse.getEventDWheel();
        if (dWheel != 0) {
            filterList.mouseScrolled(dWheel);
        }
    }

    public boolean hasTabs() {
        return tabs != null;
    }

    public int getTabsX() {
        return guiLeft - 23;
    }

    public int getTabsY() {
        return guiTop + 5;
    }

    public int getTabsWidth() {
        return 23;
    }

    public int getTabsHeight() {
        return hasTabs() ? 25 * tabs.length : 0;
    }
}
