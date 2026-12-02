package de.maxhenkel.pipez.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import de.maxhenkel.pipez.BlockPos;
import de.maxhenkel.pipez.DirectionalPosition;
import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.FluidFilter;
import de.maxhenkel.pipez.ItemFilter;
import de.maxhenkel.pipez.PipezMod;
import de.maxhenkel.pipez.tag.ITag;
import de.maxhenkel.pipez.utils.DirectionUtils;

@SideOnly(Side.CLIENT)
public class FilterList extends Gui {

    public static final ResourceLocation BACKGROUND = new ResourceLocation(
        PipezMod.MODID,
        "textures/gui/container/extract.png");

    private final ExtractScreen screen;
    private final Minecraft mc;
    private final int posX;
    private final int posY;
    private final int xSize;
    private final int columnHeight = 22;
    private final int columnCount = 3;

    private final Supplier<List<Filter<?, ?>>> filters;
    private int offset;
    private int selected = -1;

    private final HoverArea[] rowAreas;
    private final HoverArea[] itemAreas;
    private final HoverArea[] blockAreas;

    public FilterList(ExtractScreen screen, int posX, int posY, int xSize, Supplier<List<Filter<?, ?>>> filters) {
        this.screen = screen;
        this.mc = Minecraft.getMinecraft();
        this.posX = posX;
        this.posY = posY;
        this.xSize = xSize;
        this.filters = filters;

        this.rowAreas = new HoverArea[columnCount];
        this.itemAreas = new HoverArea[columnCount];
        this.blockAreas = new HoverArea[columnCount];
        for (int i = 0; i < columnCount; i++) {
            rowAreas[i] = new HoverArea(0, i * columnHeight, xSize - 11, columnHeight);
            itemAreas[i] = new HoverArea(3, 3 + i * columnHeight, 16, 16);
            blockAreas[i] = new HoverArea(xSize - 3 - 16 - 11, 3 + i * columnHeight, 16, 16);
        }
    }

    public void drawBackground(int guiLeft, int guiTop) {
        int baseX = guiLeft + posX;
        int baseY = guiTop + posY;

        List<Filter<?, ?>> list = filters.get();
        int currentOffset = getOffset();
        int currentSelected = getSelected();

        for (int i = currentOffset; i < list.size() && i < currentOffset + columnCount; i++) {
            int row = i - currentOffset;
            int startY = baseY + row * columnHeight;
            Filter<?, ?> filter = list.get(i);

            mc.getTextureManager()
                .bindTexture(BACKGROUND);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            if (i == currentSelected) {
                drawTexturedModalRect(baseX, startY, 0, 218, 125, columnHeight);
            } else {
                drawTexturedModalRect(baseX, startY, 0, 196, 125, columnHeight);
            }

            String displayName = renderFilterIcon(mc, filter, baseX + 3, startY + 3);
            if (displayName != null && filter.getTag() != null) {
                if (filter.getTag()
                    .isSingle()) {
                    drawStringSmall(
                        baseX + 22,
                        startY + 5,
                        EnumChatFormatting.WHITE + StatCollector.translateToLocalFormatted(
                            "message.pipez.filter.item",
                            EnumChatFormatting.BLUE + displayName));
                } else {
                    drawStringSmall(
                        baseX + 22,
                        startY + 5,
                        EnumChatFormatting.WHITE + StatCollector.translateToLocalFormatted(
                            "message.pipez.filter.tag",
                            EnumChatFormatting.BLUE + filter.getTag()
                                .getName()));
                }
            } else {
                drawStringSmall(
                    baseX + 22,
                    startY + 5,
                    EnumChatFormatting.WHITE + StatCollector.translateToLocal("message.pipez.filter.any_item"));
            }

            if (filter.getMetadata() != null && !filter.getMetadata()
                .hasNoTags()) {
                int tagCount = filter.getMetadata()
                    .func_150296_c()
                    .size();
                String tagWord = StatCollector
                    .translateToLocalFormatted("message.pipez.filter.nbt.tag" + (tagCount != 1 ? "s" : ""), tagCount);
                String nbtStr = EnumChatFormatting.WHITE + StatCollector.translateToLocalFormatted(
                    "message.pipez.filter.nbt",
                    EnumChatFormatting.DARK_PURPLE + tagWord + EnumChatFormatting.WHITE);
                if (filter.isExactMetadata()) {
                    nbtStr += " " + StatCollector.translateToLocal("message.pipez.filter.nbt.exact");
                }
                drawStringSmall(baseX + 22, startY + 10, nbtStr);
            }

            if (filter.isInvert()) {
                drawStringSmall(
                    baseX + 22,
                    startY + 15,
                    EnumChatFormatting.DARK_RED + StatCollector.translateToLocal("message.pipez.filter.inverted"));
            }

            if (filter.getDestination() != null) {
                ItemStack blockStack = getBlockStackAt(filter.getDestination());
                String dirChar = String.valueOf(
                    DirectionUtils.getDirectionInitial(
                        filter.getDestination()
                            .getDirection()));
                GuiRenderUtils.renderItemStack(mc, blockStack, baseX + xSize - 3 - 16 - 11, startY + 3, dirChar);
            }
        }

        // Scrollbar
        mc.getTextureManager()
            .bindTexture(BACKGROUND);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        if (list.size() > columnCount) {
            float h = 66.0F - 17.0F;
            float perc = (float) currentOffset / (float) (list.size() - columnCount);
            int scrollY = baseY + (int) (h * perc);
            drawTexturedModalRect(baseX + xSize - 10, scrollY, 125, 196, 10, 17);
        } else {
            drawTexturedModalRect(baseX + xSize - 10, baseY, 135, 196, 10, 17);
        }
    }

    @Nullable
    public List<String> getTooltip(int guiLeft, int guiTop, int mouseX, int mouseY) {
        int baseX = guiLeft + posX;
        int baseY = guiTop + posY;
        List<Filter<?, ?>> list = filters.get();
        int currentOffset = getOffset();

        for (int i = 0; i < columnCount; i++) {
            if (currentOffset + i >= list.size()) {
                break;
            }
            Filter<?, ?> filter = list.get(currentOffset + i);
            if (itemAreas[i].isHovered(baseX, baseY, mouseX, mouseY)) {
                List<String> tooltip = getFilterTooltip(mc, filter);
                if (!tooltip.isEmpty()) {
                    if (filter.isInvert()) {
                        tooltip.set(
                            0,
                            EnumChatFormatting.DARK_RED + StatCollector.translateToLocal("tooltip.pipez.filter.not")
                                + " "
                                + EnumChatFormatting.RESET
                                + tooltip.get(0));
                    }
                    if (filter.getTag() != null && !filter.getTag()
                        .isSingle()) {
                        tooltip.add(
                            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                                "tooltip.pipez.filter.accepts_tag",
                                EnumChatFormatting.BLUE + filter.getTag()
                                    .getName()));
                    }
                    return tooltip;
                }
            } else if (blockAreas[i].isHovered(baseX, baseY, mouseX, mouseY)) {
                if (filter.getDestination() != null) {
                    DirectionalPosition dst = filter.getDestination();
                    List<String> tooltip = new ArrayList<>();
                    Block block = getBlockAt(dst);
                    if (block == null || block == Blocks.air) {
                        tooltip.add(
                            EnumChatFormatting.DARK_RED + "["
                                + StatCollector.translateToLocal("tooltip.pipez.filter.unknown_block")
                                + "]");
                    } else {
                        tooltip.add(EnumChatFormatting.BLUE + block.getLocalizedName());
                    }
                    BlockPos pos = dst.getPos();
                    tooltip.add(
                        StatCollector.translateToLocalFormatted(
                            "tooltip.pipez.filter.destination_location",
                            EnumChatFormatting.DARK_GREEN + String.valueOf(pos.getX()) + EnumChatFormatting.RESET,
                            EnumChatFormatting.DARK_GREEN + String.valueOf(pos.getY()) + EnumChatFormatting.RESET,
                            EnumChatFormatting.DARK_GREEN + String.valueOf(pos.getZ()) + EnumChatFormatting.RESET));
                    tooltip.add(
                        StatCollector.translateToLocalFormatted(
                            "tooltip.pipez.filter.destination_distance",
                            EnumChatFormatting.DARK_GREEN + String.valueOf(
                                pos.distManhattan(
                                    screen.getExtractContainer()
                                        .getPipe()
                                        .getPos()))
                                + EnumChatFormatting.RESET));
                    tooltip.add(
                        StatCollector.translateToLocalFormatted(
                            "tooltip.pipez.filter.destination_side",
                            EnumChatFormatting.DARK_GREEN + StatCollector.translateToLocal(
                                "message.pipez.direction." + DirectionUtils.getDirectionName(dst.getDirection()))));
                    return tooltip;
                }
            }
        }
        return null;
    }

    @Nullable
    public static String renderFilterIcon(Minecraft mc, Filter<?, ?> filter, int x, int y) {
        if (filter == null || filter.getTag() == null) {
            return null;
        }
        if (filter instanceof ItemFilter) {
            ItemStack stack = getDisplayItemStack((ItemFilter) filter);
            if (stack != null) {
                GuiRenderUtils.renderItemStack(mc, stack, x, y, null);
                return stack.getDisplayName();
            }
        } else if (filter instanceof FluidFilter) {
            Fluid fluid = getDisplayFluid((FluidFilter) filter);
            if (fluid != null) {
                GuiRenderUtils.renderFluid(mc, fluid, x, y);
                return fluid.getLocalizedName(new FluidStack(fluid, 1000));
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    public static List<String> getFilterTooltip(Minecraft mc, Filter<?, ?> filter) {
        List<String> tooltip = new ArrayList<>();
        if (filter == null || filter.getTag() == null) {
            return tooltip;
        }
        if (filter instanceof ItemFilter) {
            ItemStack stack = getDisplayItemStack((ItemFilter) filter);
            if (stack != null) {
                tooltip.addAll(stack.getTooltip(mc.thePlayer, mc.gameSettings.advancedItemTooltips));
            }
        } else if (filter instanceof FluidFilter) {
            Fluid fluid = getDisplayFluid((FluidFilter) filter);
            if (fluid != null) {
                tooltip.add(fluid.getLocalizedName(new FluidStack(fluid, 1000)));
            }
        }
        return tooltip;
    }

    @Nullable
    public static ItemStack getDisplayItemStack(ItemFilter filter) {
        ITag<ItemStack> tag = filter.getTag();
        if (tag == null) {
            return null;
        }
        List<ItemStack> all = tag.getAll();
        if (all.isEmpty()) {
            return null;
        }
        long time = Minecraft.getMinecraft().theWorld != null ? Minecraft.getMinecraft().theWorld.getTotalWorldTime()
            : 0L;
        ItemStack base = all.get((int) ((time / 20L) % all.size()));
        if (base == null || base.getItem() == null) {
            return null;
        }
        ItemStack copy = base.copy();
        if (copy.getItemDamage() == OreDictionary.WILDCARD_VALUE) {
            copy.setItemDamage(0);
        }
        if (filter.getMetadata() != null) {
            copy.setTagCompound(
                (net.minecraft.nbt.NBTTagCompound) filter.getMetadata()
                    .copy());
        }
        return copy;
    }

    @Nullable
    public static Fluid getDisplayFluid(FluidFilter filter) {
        ITag<Fluid> tag = filter.getTag();
        if (tag == null) {
            return null;
        }
        List<Fluid> all = tag.getAll();
        if (all.isEmpty()) {
            return null;
        }
        long time = Minecraft.getMinecraft().theWorld != null ? Minecraft.getMinecraft().theWorld.getTotalWorldTime()
            : 0L;
        return all.get((int) ((time / 20L) % all.size()));
    }

    @Nullable
    private Block getBlockAt(DirectionalPosition destination) {
        BlockPos pos = destination.getPos();
        if (mc.theWorld != null && mc.theWorld.blockExists(pos.getX(), pos.getY(), pos.getZ())) {
            return mc.theWorld.getBlock(pos.getX(), pos.getY(), pos.getZ());
        }
        return null;
    }

    private ItemStack getBlockStackAt(DirectionalPosition destination) {
        BlockPos pos = destination.getPos();
        if (mc.theWorld != null && mc.theWorld.blockExists(pos.getX(), pos.getY(), pos.getZ())) {
            Block block = mc.theWorld.getBlock(pos.getX(), pos.getY(), pos.getZ());
            int meta = mc.theWorld.getBlockMetadata(pos.getX(), pos.getY(), pos.getZ());
            Item item = Item.getItemFromBlock(block);
            if (item != null) {
                return new ItemStack(item, 1, block.damageDropped(meta));
            }
        }
        return new ItemStack(Blocks.wool);
    }

    private void drawStringSmall(int x, int y, String text) {
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0.0F);
        GL11.glScalef(0.5F, 0.5F, 1.0F);
        mc.fontRenderer.drawString(text, 0, 0, 0x000000, false);
        GL11.glPopMatrix();
    }

    public int getOffset() {
        List<Filter<?, ?>> list = filters.get();
        if (list.size() <= columnCount) {
            offset = 0;
        } else if (offset > list.size() - columnCount) {
            offset = list.size() - columnCount;
        }
        return offset;
    }

    public int getSelected() {
        if (selected >= filters.get()
            .size()) {
            selected = -1;
        }
        return selected;
    }

    public boolean mouseClicked(int guiLeft, int guiTop, int mouseX, int mouseY) {
        int baseX = guiLeft + posX;
        int baseY = guiTop + posY;
        List<Filter<?, ?>> list = filters.get();
        int currentOffset = getOffset();
        for (int i = 0; i < columnCount; i++) {
            if (currentOffset + i >= list.size()) {
                break;
            }
            if (rowAreas[i].isHovered(baseX, baseY, mouseX, mouseY)) {
                selected = currentOffset + i;
                return true;
            }
        }
        return false;
    }

    public boolean mouseScrolled(int dWheel) {
        if (dWheel == 0) {
            return false;
        }
        List<Filter<?, ?>> list = filters.get();
        if (list.size() > columnCount) {
            if (dWheel < 0) {
                offset = Math.min(getOffset() + 1, list.size() - columnCount);
            } else {
                offset = Math.max(getOffset() - 1, 0);
            }
            return true;
        }
        return false;
    }
}
