package com.mahghuuuls.materialalchemy.mixin;

import com.mahghuuuls.materialalchemy.potion.BottleDescription;
import java.util.List;
import net.minecraft.item.ItemLingeringPotion;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({ItemPotion.class,ItemLingeringPotion.class})
public abstract class BottleTooltipMixin {
    @Redirect(method="addInformation",at=@At(value="INVOKE",
            target="Lnet/minecraft/potion/PotionUtils;addPotionTooltip(Lnet/minecraft/item/ItemStack;Ljava/util/List;F)V"))
    private void alchemyDeliveryTooltip(ItemStack bottle,List<String> lines,float vanillaFactor) {
        PotionEffect effect=BottleDescription.markedEffect(bottle);
        // Vanilla quarters the base lingering effect; cloud custom effects retain full duration.
        PotionUtils.addPotionTooltip(bottle,lines,effect==null ? vanillaFactor : 1.0F);
        if (effect==null) return;
        if (effect.getPotion().isInstant() || bottle.getItem()!=net.minecraft.init.Items.POTIONITEM)
            lines.add(BottleDescription.duration(bottle,effect));
        String hint=BottleDescription.hint(bottle,effect);
        if (!hint.isEmpty()) lines.add(hint);
    }
}
