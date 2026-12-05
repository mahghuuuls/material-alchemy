package com.mahghuuuls.materialalchemy.potion;

import java.util.Collections;
import java.util.List;
import net.minecraft.init.Items;
import net.minecraft.init.PotionTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionUtils;

public final class DrinkableBottle {
    private DrinkableBottle() {}

    public static ItemStack make(Potion effect, int level, int ticks,int form) {
        if (form==1 && !effect.isInstant() && ticks<=20)
            throw new IllegalArgumentException("Timed splash direct hits require at least 21 ticks");
        if (effect.isInstant()) ticks=1;
        ItemStack bottle = PotionUtils.addPotionToItemStack(new ItemStack(form==0 ? Items.POTIONITEM : form==1 ? Items.SPLASH_POTION : Items.LINGERING_POTION), PotionTypes.WATER);
        PotionUtils.appendEffects(bottle, Collections.singletonList(new PotionEffect(effect, ticks, level - 1)));
        List<PotionEffect> decoded = PotionUtils.getEffectsFromStack(bottle);
        if (decoded.size() != 1 || decoded.get(0).getPotion() != effect || decoded.get(0).getAmplifier() != level - 1
                || decoded.get(0).getDuration() != ticks) throw new IllegalArgumentException("Effect cannot round-trip on this runtime");
        bottle.getOrCreateSubCompound("materialalchemy").setString("effect", effect.getRegistryName().toString());
        return bottle;
    }
}
