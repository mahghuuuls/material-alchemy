package com.mahghuuuls.materialalchemy.container;

import com.mahghuuuls.materialalchemy.stand.AlchemyStand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

public class ItemsGuiHandler implements IGuiHandler {
    public void receive(com.mahghuuuls.materialalchemy.network.BrewChannel.Preview message) {}

    @Override public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity tile = world.getTileEntity(new BlockPos(x, y, z));
        if (id != 0 || !(tile instanceof TileEntityBrewingStand) || !(tile instanceof AlchemyStand)) return null;
        TileEntityBrewingStand stand = (TileEntityBrewingStand)tile;
        if (!stand.isUsableByPlayer(player) || !((AlchemyStand)stand).alchemyCanOpen()) return null;
        return new ItemsContainer(player.inventory, stand);
    }

    @Override public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return null;
    }
}
