package com.mahghuuuls.materialalchemy.client;

import com.mahghuuuls.materialalchemy.container.ItemsContainer;
import com.mahghuuuls.materialalchemy.container.ItemsGuiHandler;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

public final class ClientGuiHandler extends ItemsGuiHandler {
    @Override public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        ItemsContainer container = (ItemsContainer)getServerGuiElement(id, player, world, x, y, z);
        return container == null ? null : new ItemsScreen(container);
    }
}
