package com.mahghuuuls.materialalchemy.stand;

import com.mahghuuuls.materialalchemy.StandLayout;
import net.minecraft.item.ItemStack;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.NonNullList;
import net.minecraftforge.common.util.Constants;

/** Reads a complete inventory into new storage before the tile changes any live slot. */
public final class StandStorage {
    public static final int INPUTS = StandLayout.INPUTS;
    public static final int SLOTS = INPUTS + StandLayout.OUTPUTS;
    public static final String FORMAT = "MaterialAlchemyVersion";
    private static final int VERSION = 2;

    private StandStorage() {}

    public static NonNullList<ItemStack> read(NBTTagCompound source) {
        boolean migrated = source.hasKey(FORMAT);
        int version = source.getInteger(FORMAT);
        if (migrated && (!source.hasKey(FORMAT, Constants.NBT.TAG_INT) || (version != 1 && version != VERSION))) {
            throw new IllegalArgumentException("Unsupported Material Alchemy inventory version");
        }
        NonNullList<ItemStack> decoded = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        if (!source.hasKey("Items") && !migrated) {
            return decoded;
        }
        if (!source.hasKey("Items", Constants.NBT.TAG_LIST)) {
            throw new IllegalArgumentException("Missing or malformed Items list");
        }
        NBTTagList entries = (NBTTagList) source.getTag("Items");
        if (entries.tagCount() > 0 && entries.getTagType() != Constants.NBT.TAG_COMPOUND) {
            throw new IllegalArgumentException("Malformed Items entry type");
        }
        int limit = !migrated ? 5 : version == 1 ? INPUTS + 9 : SLOTS;
        for (int i = 0; i < entries.tagCount(); ++i) {
            NBTTagCompound entry = entries.getCompoundTagAt(i);
            if (!entry.hasKey("Slot", Constants.NBT.TAG_BYTE)) {
                throw new IllegalArgumentException("Missing slot index at entry " + i);
            }
            int slot = entry.getByte("Slot") & 255;
            if (slot >= limit || !decoded.get(slot).isEmpty()) {
                throw new IllegalArgumentException("Invalid or duplicate slot " + slot);
            }
            ItemStack stack = new ItemStack(entry.copy());
            if (stack.isEmpty()) {
                throw new IllegalArgumentException("Unreadable item in slot " + slot);
            }
            decoded.set(slot, stack);
        }
        return decoded;
    }

    public static void write(NBTTagCompound target, NonNullList<ItemStack> slots) {
        if (slots.size() != SLOTS) {
            throw new IllegalArgumentException("Incomplete stand inventory");
        }
        ItemStackHelper.saveAllItems(target, slots);
        target.setInteger(FORMAT, VERSION);
        target.setShort("BrewTime", (short) 0);
        target.setByte("Fuel", (byte) 0);
    }
}
