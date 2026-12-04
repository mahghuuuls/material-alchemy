package com.mahghuuuls.materialalchemy.stand;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;

/** Keep undecodable tile data available even when its block is destroyed. */
public final class StandRecovery extends WorldSavedData {
    private NBTTagCompound original = new NBTTagCompound();

    public StandRecovery(String name) { super(name); }

    public static String retain(World world, NBTTagCompound original) {
        MapStorage storage = world.getPerWorldStorage();
        String prefix = "materialalchemy_recovered_stand";
        String name = prefix + "_" + java.util.UUID.randomUUID();
        StandRecovery record = new StandRecovery(name);
        record.original = original.copy();
        storage.setData(name, record);
        record.markDirty();
        return name;
    }

    @Override public void readFromNBT(NBTTagCompound data) { original = data.copy(); }
    @Override public NBTTagCompound writeToNBT(NBTTagCompound data) {
        data.merge(original);
        return data;
    }
}
