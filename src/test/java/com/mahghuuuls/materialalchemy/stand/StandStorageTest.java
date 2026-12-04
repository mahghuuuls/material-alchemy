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
        tile.setInteger(StandStorage.FORMAT, 2);
        assertThrows(IllegalArgumentException.class, () -> StandStorage.read(tile));
        assertEquals(2, tile.getInteger(StandStorage.FORMAT));
    }
}
