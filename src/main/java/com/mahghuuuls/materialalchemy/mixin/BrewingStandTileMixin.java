package com.mahghuuuls.materialalchemy.mixin;

import com.mahghuuuls.materialalchemy.stand.AlchemyStand;
import com.mahghuuuls.materialalchemy.stand.StandRecovery;
import com.mahghuuuls.materialalchemy.stand.StandStorage;
import com.mahghuuuls.materialalchemy.stand.StandHandler;
import java.util.stream.IntStream;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.tileentity.TileEntityLockable;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.EmptyHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import org.apache.logging.log4j.LogManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TileEntityBrewingStand.class)
public abstract class BrewingStandTileMixin extends TileEntityLockable implements AlchemyStand {
    @Shadow private NonNullList<ItemStack> brewingItemStacks;
    @Shadow private int brewTime;
    @Shadow private int fuel;

    @Unique private static final int[] alchemySlots = IntStream.range(0, StandStorage.SLOTS).toArray();
    @Unique private NBTTagCompound alchemySource;
    @Unique private boolean alchemyReading;
    @Unique private RuntimeException alchemyDecodeFailure;
    @Unique private final IItemHandler[] alchemyHandlers = new IItemHandler[7];
    @Unique private boolean alchemyActive;
    @Unique private boolean alchemyUnreadable;

    @Unique private boolean alchemyEnsure() {
        if (alchemyReading) return false;
        if (!alchemyActive && world != null && world.getBlockState(pos).getBlock() == Blocks.BREWING_STAND) {
            alchemyActivate();
        }
        if (!alchemyActive && world != null && alchemyDecodeFailure != null) throw alchemyDecodeFailure;
        return alchemyActive;
    }

    @Unique private void alchemyActivate() {
        if (alchemyActive) return;
        alchemyActive = true;
        if (alchemySource == null) {
            alchemySource = ItemStackHelper.saveAllItems(new NBTTagCompound(), brewingItemStacks);
        }
        alchemyReading = true;
        boolean legacy = !alchemySource.hasKey(StandStorage.FORMAT);
        try {
            if (alchemyDecodeFailure != null) throw alchemyDecodeFailure;
            brewingItemStacks = StandStorage.read(alchemySource);
            alchemySource = null;
        } catch (RuntimeException ex) {
            alchemyUnreadable = true;
            brewingItemStacks = NonNullList.withSize(0, ItemStack.EMPTY);
            LogManager.getLogger("materialalchemy").error("Preserving unreadable brewing stand at {}", pos, ex);
        }
        alchemyReading = false;
        brewTime = 0;
        fuel = 0;
        if (legacy && !alchemyUnreadable && world != null && !world.isRemote) markDirty();
    }

    @Override public boolean alchemyBrew(com.mahghuuuls.materialalchemy.catalog.DrinkableFormula formula) {
        if (world == null || world.isRemote || !alchemyCanOpen()) return false;
        com.mahghuuuls.materialalchemy.brewing.BatchQuote quote = new com.mahghuuuls.materialalchemy.brewing.BatchQuote(formula, brewingItemStacks, StandStorage.INPUTS);
        if (!quote.canBrew(formula)) return false;
        brewingItemStacks = quote.after;
        markDirty();
        return true;
    }

    @Override public boolean alchemyCanOpen() {
        return alchemyEnsure() && !alchemyUnreadable;
    }

    @Override public void alchemyPrepareRemoval() {
        alchemyActivate();
        if (alchemyUnreadable && !world.isRemote) {
            String name = StandRecovery.retain(world, alchemySource);
            LogManager.getLogger("materialalchemy").error("Removed unreadable stand at {}. Recovery data: {}", pos, name);
        }
    }

    @Inject(method = "readFromNBT", at = @At("HEAD"))
    private void alchemyBeginRead(NBTTagCompound tag, CallbackInfo ci) {
        alchemyReading = true;
        alchemyDecodeFailure = null;
        alchemyActive = false;
        alchemyUnreadable = false;
        alchemySource = tag.copy();
        brewingItemStacks = NonNullList.withSize(5, ItemStack.EMPTY);
    }

    @Redirect(method = "readFromNBT", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/inventory/ItemStackHelper;loadAllItems(Lnet/minecraft/nbt/NBTTagCompound;Lnet/minecraft/util/NonNullList;)V"))
    private void alchemyGuardLegacyDecode(NBTTagCompound tag, NonNullList<ItemStack> slots) {
        try {
            ItemStackHelper.loadAllItems(tag, slots);
        } catch (RuntimeException failure) {
            // The block owning this tile is known only after chunk attachment.
            alchemyDecodeFailure = failure;
            slots.clear();
        }
    }

    @Inject(method = "readFromNBT", at = @At("RETURN"))
    private void alchemyEndRead(NBTTagCompound tag, CallbackInfo ci) {
        alchemyReading = false;
    }

    @Inject(method = "writeToNBT", at = @At("RETURN"))
    private void alchemySave(NBTTagCompound tag, CallbackInfoReturnable<NBTTagCompound> ci) {
        if (!alchemyEnsure()) return;
        NBTTagCompound result = ci.getReturnValue();
        if (alchemyUnreadable) {
            result.getKeySet().clear();
            result.merge(alchemySource);
        } else {
            StandStorage.write(result, brewingItemStacks);
        }
    }

    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void alchemyStopBrewing(CallbackInfo ci) {
        if (alchemyEnsure()) ci.cancel();
    }

    @Inject(method = {"getSizeInventory", "isEmpty", "getStackInSlot", "decrStackSize", "removeStackFromSlot", "getField"},
            at = @At("HEAD"))
    private void alchemyBeforeRead(CallbackInfoReturnable<?> ci) { alchemyEnsure(); }

    @Inject(method = {"setInventorySlotContents", "clear"}, at = @At("HEAD"))
    private void alchemyBeforeWrite(CallbackInfo ci) { alchemyEnsure(); }

    @Inject(method = "setField", at = @At("HEAD"), cancellable = true)
    private void alchemyIgnoreProgress(CallbackInfo ci) {
        if (alchemyEnsure()) ci.cancel();
    }

    @Inject(method = "getSlotsForFace", at = @At("HEAD"), cancellable = true)
    private void alchemySlotsForFace(EnumFacing side, CallbackInfoReturnable<int[]> ci) {
        if (alchemyEnsure()) ci.setReturnValue(alchemyUnreadable ? new int[0] : alchemySlots);
    }

    @Inject(method = "isItemValidForSlot", at = @At("HEAD"), cancellable = true)
    private void alchemyAcceptInput(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> ci) {
        if (alchemyEnsure()) ci.setReturnValue(!alchemyUnreadable && slot >= 0 && slot < StandStorage.INPUTS);
    }

    @Inject(method = "canExtractItem", at = @At("HEAD"), cancellable = true)
    private void alchemyExtractOutput(int slot, ItemStack stack, EnumFacing face, CallbackInfoReturnable<Boolean> ci) {
        if (alchemyEnsure()) ci.setReturnValue(!alchemyUnreadable && slot >= StandStorage.INPUTS && slot < StandStorage.SLOTS);
    }

    @Inject(method = "getCapability", at = @At("HEAD"), cancellable = true, remap = false)
    private <T> void alchemyInventoryHandler(Capability<T> capability, EnumFacing face, CallbackInfoReturnable<T> ci) {
        if (capability != CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) return;
        if (!alchemyReading && world != null && !alchemyEnsure()) return;
        int index = face == null ? 6 : face.getIndex();
        if (alchemyHandlers[index] == null) {
            TileEntityBrewingStand stand = (TileEntityBrewingStand)(Object)this;
            IItemHandler sided = new SidedInvWrapper(stand, face == null ? EnumFacing.UP : face);
            IItemHandler original = face == null ? new InvWrapper(stand) : sided;
            alchemyHandlers[index] = new StandHandler(() -> {
                if (alchemyReading || world == null || isInvalid() || !world.isBlockLoaded(pos)
                        || world.getTileEntity(pos) != stand) return EmptyHandler.INSTANCE;
                if (!alchemyEnsure()) return original;
                return alchemyUnreadable ? EmptyHandler.INSTANCE : sided;
            });
        }
        ci.setReturnValue(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(alchemyHandlers[index]));
    }
}
