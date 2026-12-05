package com.mahghuuuls.materialalchemy;

/** Slot counts shared by the catalog, storage and GUI. Outputs follow inputs in saved inventories. */
public final class StandLayout {
    public static final int COLUMNS = 9;
    public static final int INPUTS = 6 * COLUMNS;
    public static final int OUTPUTS = 6 * COLUMNS;
    private static final int SLOT_LIMIT = new net.minecraft.tileentity.TileEntityBrewingStand().getInventoryStackLimit();

    public static int bottleStackLimit(net.minecraft.item.ItemStack bottle) {
        return Math.min(SLOT_LIMIT, bottle.getMaxStackSize());
    }

    private StandLayout() {}
}
