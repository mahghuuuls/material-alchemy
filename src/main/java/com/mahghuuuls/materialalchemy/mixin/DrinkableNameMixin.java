package com.mahghuuuls.materialalchemy.mixin;

import com.mahghuuuls.materialalchemy.potion.BottleDescription;
import net.minecraft.item.ItemLingeringPotion;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemSplashPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ItemPotion.class,ItemSplashPotion.class,ItemLingeringPotion.class})
public abstract class DrinkableNameMixin {
    @Inject(method="getItemStackDisplayName",at=@At("HEAD"),cancellable=true)
    private void alchemyBottleName(ItemStack stack, CallbackInfoReturnable<String> result) {
        PotionEffect effect=BottleDescription.markedEffect(stack);
        if (effect!=null) result.setReturnValue(BottleDescription.name(stack,effect));
    }
}
