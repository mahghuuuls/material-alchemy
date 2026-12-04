package com.mahghuuuls.materialalchemy.mixin;

import java.util.List;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.text.translation.I18n;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemPotion.class)
public abstract class DrinkableNameMixin {
    @Inject(method = "getItemStackDisplayName", at = @At("HEAD"), cancellable = true)
    private void alchemyBottleName(ItemStack stack, CallbackInfoReturnable<String> result) {
        if (stack.getSubCompound("materialalchemy") == null) return;
        List<PotionEffect> effects = PotionUtils.getEffectsFromStack(stack);
        if (effects.size() == 1) result.setReturnValue(I18n.translateToLocalFormatted("materialalchemy.potion_name",
                I18n.translateToLocal(effects.get(0).getEffectName())));
    }
}
