package com.mahghuuuls.materialalchemy.mixin;

import com.mahghuuuls.materialalchemy.potion.BottleDescription;
import java.util.List;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.translation.I18n;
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
        int first=lines.size();
        PotionUtils.addPotionTooltip(bottle,lines,effect==null ? vanillaFactor : 1.0F);
        if (effect==null) return;
        String effectName=I18n.translateToLocal(effect.getEffectName()).trim();
        String vanilla=effectName;
        if (effect.getAmplifier()>0)
            vanilla+=" "+I18n.translateToLocal("potion.potency."+effect.getAmplifier()).trim();
        if (effect.getDuration()>20)
            vanilla+=" ("+net.minecraft.potion.Potion.getPotionDurationString(effect,1.0F)+")";
        TextFormatting ink=effect.getPotion().isBadEffect() ? TextFormatting.RED : TextFormatting.BLUE;
        String described=ink+effectName+" "+BottleDescription.potency(effect);
        // Replace only the original vanilla effect line; preserve other contributors and attribute lines.
        int index=lines.subList(first,lines.size()).indexOf(ink+vanilla);
        if (index>=0) lines.set(first+index,described);
        else lines.add(described);
        lines.add(BottleDescription.duration(bottle,effect));
        String hint=BottleDescription.hint(bottle,effect);
        if (!hint.isEmpty()) lines.add(hint);
    }
}
