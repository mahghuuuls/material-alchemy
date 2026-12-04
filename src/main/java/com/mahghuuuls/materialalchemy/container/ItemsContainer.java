package com.mahghuuuls.materialalchemy.container;

import com.mahghuuuls.materialalchemy.stand.StandStorage;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityBrewingStand;

public final class ItemsContainer extends Container {
    public enum View { BREW, ITEMS, RECIPES }

    private final TileEntityBrewingStand stand;
    private View view = View.ITEMS;

    public View view() {
        return view;
    }

    @Override public boolean enchantItem(EntityPlayer player, int id) {
        if (id < 0 || id >= View.values().length || !canInteractWith(player)) return false;
        view = View.values()[id];
        return true;
    }

    public ItemsContainer(InventoryPlayer player, TileEntityBrewingStand stand) {
        this.stand = stand;
        for (int i = 0; i < StandStorage.INPUTS; ++i) {
            addSlotToContainer(new Slot(stand, i, 8 + i % 9 * 18, 18 + i / 9 * 18) {
                @Override public boolean isEnabled() { return view == View.ITEMS; }
                @Override public boolean canTakeStack(EntityPlayer player) { return view == View.ITEMS; }
                @Override public boolean isItemValid(ItemStack stack) { return view == View.ITEMS; }
            });
        }
        for (int i = 0; i < 27; ++i) {
            addSlotToContainer(new Slot(player, i + 9, 8 + i % 9 * 18, 139 + i / 9 * 18));
        }
        for (int i = 0; i < 9; ++i) {
            addSlotToContainer(new Slot(player, i, 8 + i * 18, 197));
        }
    }

    @Override public boolean canInteractWith(EntityPlayer player) {
        return stand.isUsableByPlayer(player);
    }

    @Override public ItemStack slotClick(int index, int button, net.minecraft.inventory.ClickType action, EntityPlayer player) {
        if (view != View.ITEMS && index >= 0 && index < StandStorage.INPUTS) return ItemStack.EMPTY;
        return super.slotClick(index, button, action, player);
    }

    @Override public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        if (view != View.ITEMS) return ItemStack.EMPTY;
        Slot slot = inventorySlots.get(index);
        if (!slot.getHasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack before = stack.copy();
        boolean moved = index < StandStorage.INPUTS
                ? mergeItemStack(stack, StandStorage.INPUTS, inventorySlots.size(), true)
                : mergeItemStack(stack, 0, StandStorage.INPUTS, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.putStack(ItemStack.EMPTY);
        else slot.onSlotChanged();
        slot.onTake(player, stack);
        return before;
    }
}
