package com.mahghuuuls.materialalchemy.mixin;

import com.mahghuuuls.materialalchemy.MaterialAlchemyMod;
import com.mahghuuuls.materialalchemy.stand.AlchemyStand;
import net.minecraft.block.BlockBrewingStand;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.stats.StatList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBrewingStand.class)
public abstract class BrewingStandBlockMixin {
    @Inject(method = "breakBlock", at = @At("HEAD"))
    private void alchemyBeforeBreak(World world, BlockPos pos, IBlockState previous, CallbackInfo ci) {
        if (previous.getBlock() != Blocks.BREWING_STAND) return;
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof AlchemyStand) ((AlchemyStand)tile).alchemyPrepareRemoval();
    }

    @Inject(method = "onBlockActivated", at = @At("HEAD"), cancellable = true)
    private void alchemyOpen(World world, BlockPos pos, IBlockState state, EntityPlayer player,
            EnumHand hand, EnumFacing face, float x, float y, float z, CallbackInfoReturnable<Boolean> ci) {
        if (state.getBlock() != Blocks.BREWING_STAND) return;
        ci.setReturnValue(true);
        if (world.isRemote) return;
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof TileEntityBrewingStand) || !(tile instanceof AlchemyStand)) return;
        TileEntityBrewingStand stand = (TileEntityBrewingStand)tile;
        if (stand.isLocked() && !player.canOpen(stand.getLockCode()) && !player.isSpectator()) {
            player.sendStatusMessage(new TextComponentTranslation("container.isLocked", stand.getDisplayName()), true);
            world.playSound(null, pos, SoundEvents.BLOCK_CHEST_LOCKED, SoundCategory.BLOCKS, 1, 1);
            return;
        }
        if (((AlchemyStand)tile).alchemyCanOpen()) {
            player.openGui(MaterialAlchemyMod.instance, 0, world, pos.getX(), pos.getY(), pos.getZ());
            player.addStat(StatList.BREWINGSTAND_INTERACTION);
        }
    }
}
