package com.mahghuuuls.materialalchemy.stand;

import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.NonNullList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StandStorageTest {
    @BeforeAll
    static void initializeRegistry() {
        Bootstrap.register();
    }

    private NBTTagCompound occupied() {
        ItemStack powder = new ItemStack(Items.BLAZE_POWDER, 6);
        powder.setStackDisplayName("Preserved powder");
        NBTTagCompound entry = powder.writeToNBT(new NBTTagCompound());
        entry.setByte("Slot", (byte) 4);
        NBTTagList items = new NBTTagList();
        items.appendTag(entry);
        NBTTagCompound tile = new NBTTagCompound();
        tile.setTag("Items", items);
        tile.setByte("Fuel", (byte) 12);
        tile.setShort("BrewTime", (short) 380);
        return tile;
    }

    @Test
    void physicalPowderSurvivesWhileProgressAndFuelAreCleared() {
        NBTTagCompound tile = occupied();
        NonNullList<ItemStack> decoded = StandStorage.read(tile);
        assertEquals(380, tile.getShort("BrewTime"));
        decoded.set(62, new ItemStack(Items.GLASS_BOTTLE, 3));
        StandStorage.write(tile, decoded);
        assertEquals(0, tile.getShort("BrewTime"));
        assertEquals(0, tile.getByte("Fuel"));
        NonNullList<ItemStack> reloaded = StandStorage.read(tile);
        assertEquals("Preserved powder", reloaded.get(4).getDisplayName());
        assertEquals(6, reloaded.get(4).getCount());
        assertEquals(3, reloaded.get(62).getCount());
    }

    @Test
    void oldOutputKeepsItsIndexAndLastNewOutputSurvivesReload() {
        NBTTagCompound old = occupied();
        old.setInteger(StandStorage.FORMAT,1);
        old.getTagList("Items",10).getCompoundTagAt(0).setByte("Slot",(byte)62);
        NonNullList<ItemStack> slots = StandStorage.read(old);
        assertEquals(108,slots.size());
        assertEquals("Preserved powder",slots.get(62).getDisplayName());
        slots.set(107,new ItemStack(Items.GLASS_BOTTLE,4));
        StandStorage.write(old,slots);
        assertEquals(2,old.getInteger(StandStorage.FORMAT));
        assertEquals(4,StandStorage.read(old).get(107).getCount());
        assertEquals(6,StandStorage.read(old).get(62).getCount());
    }

    @Test
    void invalidAndFutureSavesStayIntact() {
        NBTTagCompound tile = occupied();
        NBTTagList items = tile.getTagList("Items", 10);
        items.appendTag(items.getCompoundTagAt(0).copy());
        NBTTagCompound before = tile.copy();
        assertThrows(IllegalArgumentException.class, () -> StandStorage.read(tile));
        assertEquals(before, tile);
    }

    @Test
    void otherwiseValidFutureVersionIsRejected() {
        NBTTagCompound tile = occupied();
        tile.setInteger(StandStorage.FORMAT, 3);
        assertThrows(IllegalArgumentException.class, () -> StandStorage.read(tile));
        assertEquals(3, tile.getInteger(StandStorage.FORMAT));
    }

    @Test
    void everySlotSurvivesRepeatedSerialization() {
        NonNullList<ItemStack> stock = NonNullList.withSize(StandStorage.SLOTS, ItemStack.EMPTY);
        for (int slot = 0; slot < stock.size(); slot++) {
            ItemStack stack = new ItemStack(Items.DYE, 1 + slot % 31, slot % 16);
            stack.setStackDisplayName("Slot " + slot);
            stock.set(slot, stack);
        }
        NBTTagCompound saved = new NBTTagCompound();
        StandStorage.write(saved, stock);
        NBTTagCompound expected = saved.copy();
        for (int pass = 0; pass < 3; pass++) StandStorage.write(saved, StandStorage.read(saved));
        assertEquals(expected, saved);
        NonNullList<ItemStack> restored = StandStorage.read(saved);
        for (int i = 0; i < stock.size(); i++) {
            assertTrue(ItemStack.areItemStacksEqual(stock.get(i), restored.get(i)));
        }
    }
}
