package com.mahghuuuls.materialalchemy.client;

import com.mahghuuuls.materialalchemy.container.ItemsContainer;
import com.mahghuuuls.materialalchemy.container.ItemsGuiHandler;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

public final class ClientGuiHandler extends ItemsGuiHandler {
    @Override public void receive(com.mahghuuuls.materialalchemy.network.BrewChannel.Preview message) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (mc.player != null && mc.player.openContainer instanceof ItemsContainer && mc.player.openContainer.windowId == message.window)
                ((ItemsContainer)mc.player.openContainer).receivePreview(message.data);
        });
    }

    @Override public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        ItemsContainer container = (ItemsContainer)getServerGuiElement(id, player, world, x, y, z);
        return container == null ? null : new ItemsScreen(container);
    }
}
