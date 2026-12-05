package com.mahghuuuls.materialalchemy.potion;

import java.util.List;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.text.translation.I18n;

/** Interpret the one custom effect carried by a finished Alchemy bottle. */
public final class BottleDescription {
    private BottleDescription() {}

    public static PotionEffect markedEffect(ItemStack stack) {
        if (stack.getSubCompound("materialalchemy")==null) return null;
        List<PotionEffect> effects=PotionUtils.getEffectsFromStack(stack);
        return effects.size()==1 ? effects.get(0) : null;
    }

    public static String name(ItemStack stack,PotionEffect effect) {
        String key=stack.getItem()==Items.SPLASH_POTION ? "splash_name"
                : stack.getItem()==Items.LINGERING_POTION ? "lingering_name" : "potion_name";
        return I18n.translateToLocalFormatted("materialalchemy."+key,I18n.translateToLocal(effect.getEffectName()));
    }

    public static String duration(ItemStack bottle,PotionEffect effect) {
        if (effect.getPotion().isInstant()) return I18n.translateToLocal("materialalchemy.instant");
        String time=Potion.getPotionDurationString(effect,1.0F);
        if (bottle.getItem()==Items.SPLASH_POTION) return I18n.translateToLocalFormatted("materialalchemy.direct_hit",time);
        if (bottle.getItem()==Items.LINGERING_POTION) return I18n.translateToLocalFormatted("materialalchemy.per_application",time);
        return time;
    }

    public static String hint(ItemStack bottle,PotionEffect effect) {
        if (bottle.getItem()==Items.LINGERING_POTION) return I18n.translateToLocal("materialalchemy.cloud_reapply");
        if (bottle.getItem()==Items.SPLASH_POTION && !effect.getPotion().isInstant())
            return I18n.translateToLocal("materialalchemy.splash_range");
        return "";
    }
}
