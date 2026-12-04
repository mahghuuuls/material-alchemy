package com.mahghuuuls.materialalchemy.stand;

import java.util.function.Supplier;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

/** Capability references can outlive world attachment and the first inventory migration. */
public final class StandHandler implements IItemHandler {
    private final Supplier<IItemHandler> delegate;

    public StandHandler(Supplier<IItemHandler> delegate) {
        this.delegate = delegate;
    }

    @Override public int getSlots() { return delegate.get().getSlots(); }
    @Override public ItemStack getStackInSlot(int slot) { return delegate.get().getStackInSlot(slot); }
    @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return delegate.get().insertItem(slot, stack, simulate); }
    @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return delegate.get().extractItem(slot, amount, simulate); }
    @Override public int getSlotLimit(int slot) { return delegate.get().getSlotLimit(slot); }
    @Override public boolean isItemValid(int slot, ItemStack stack) { return delegate.get().isItemValid(slot, stack); }
}
