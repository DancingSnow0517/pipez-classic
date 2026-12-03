package de.maxhenkel.pipez.recipes;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import de.maxhenkel.pipez.items.UpgradeItem;

public class CopyNbtRecipe implements IRecipe {

    private static class MatchResult {

        final ItemStack source;
        final List<ItemStack> targets;

        MatchResult(ItemStack source, List<ItemStack> targets) {
            this.source = source;
            this.targets = targets;
        }
    }

    private MatchResult analyze(InventoryCrafting inv) {
        ItemStack source = null;
        List<ItemStack> targets = new ArrayList<>();
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack == null) {
                continue;
            }
            if (!(stack.getItem() instanceof UpgradeItem)) {
                return null;
            }
            if (ClearNbtRecipe.hasConfigTag(stack)) {
                if (source != null) {
                    return null;
                }
                source = stack;
            } else {
                targets.add(stack);
            }
        }
        if (source == null || targets.isEmpty()) {
            return null;
        }
        return new MatchResult(source, targets);
    }

    private boolean allSameAsSource(MatchResult match) {
        for (ItemStack target : match.targets) {
            if (target.getItem() != match.source.getItem() || target.getItemDamage() != match.source.getItemDamage()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean matches(InventoryCrafting inv, World world) {
        MatchResult match = analyze(inv);
        if (match == null) {
            return false;
        }
        return match.targets.size() == 1 || allSameAsSource(match);
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        MatchResult match = analyze(inv);
        if (match == null) {
            return null;
        }
        if (allSameAsSource(match)) {
            ItemStack result = match.source.copy();
            result.stackSize = 1 + match.targets.size();
            return result;
        }
        if (match.targets.size() == 1) {
            ItemStack result = match.targets.get(0)
                .copy();
            result.stackSize = 1;
            copyConfigKeys(match.source, result);
            return result;
        }
        return null;
    }

    private static void copyConfigKeys(ItemStack source, ItemStack target) {
        NBTTagCompound srcTag = source.getTagCompound();
        if (srcTag == null) {
            return;
        }
        NBTTagCompound dstTag = target.getTagCompound();
        if (dstTag == null) {
            dstTag = new NBTTagCompound();
            target.setTagCompound(dstTag);
        }
        for (String key : UpgradeItem.CONFIG_KEYS) {
            if (srcTag.hasKey(key)) {
                dstTag.setTag(
                    key,
                    srcTag.getTag(key)
                        .copy());
            }
        }
    }

    @Override
    public int getRecipeSize() {
        return 2;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return null;
    }

    @SubscribeEvent
    public void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.crafting == null || !(event.crafting.getItem() instanceof UpgradeItem)) {
            return;
        }
        if (!(event.craftMatrix instanceof InventoryCrafting)) {
            return;
        }
        InventoryCrafting inv = (InventoryCrafting) event.craftMatrix;
        MatchResult match = analyze(inv);
        if (match != null && !allSameAsSource(match) && match.targets.size() == 1) {
            // Preserve the configured source upgrade when copying to a different tier
            ItemStack returned = match.source.copy();
            returned.stackSize = 1;
            if (!event.player.inventory.addItemStackToInventory(returned)) {
                event.player.dropPlayerItemWithRandomChoice(returned, false);
            }
        }
    }
}
