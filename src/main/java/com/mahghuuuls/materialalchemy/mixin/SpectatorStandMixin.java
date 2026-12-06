package com.mahghuuuls.materialalchemy.mixin;

import com.mahghuuuls.materialalchemy.MaterialAlchemyMod;
import com.mahghuuuls.materialalchemy.stand.AlchemyStand;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityPlayerMP.class)
public abstract class SpectatorStandMixin {
    @Inject(method = "displayGUIChest", at = @At("HEAD"), cancellable = true)
    private void alchemyObserveStand(IInventory inventory, CallbackInfo callback) {
        EntityPlayerMP player = (EntityPlayerMP)(Object)this;
        if (!player.isSpectator() || !(inventory instanceof TileEntityBrewingStand)
                || !(inventory instanceof AlchemyStand)) return;
        TileEntityBrewingStand stand = (TileEntityBrewingStand)inventory;
        BlockPos pos = stand.getPos();
        if (stand.getWorld() != player.world || player.world.getBlockState(pos).getBlock() != Blocks.BREWING_STAND) return;
        callback.cancel();
        if (stand.isUsableByPlayer(player) && ((AlchemyStand)stand).alchemyCanOpen()) {
            player.openGui(MaterialAlchemyMod.instance, 0, player.world, pos.getX(), pos.getY(), pos.getZ());
        }
    }
}
