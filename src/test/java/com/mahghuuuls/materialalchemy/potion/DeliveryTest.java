package com.mahghuuuls.materialalchemy.potion;

import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionUtils;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DeliveryTest {
    @BeforeAll static void bootstrap() { Bootstrap.register(); }

    @Test void vanillaSplashAppliesOnlyAboveTwentyTicks() {
        for(int ticks : new int[]{1,19,20})
            assertThrows(IllegalArgumentException.class,()->DrinkableBottle.make(MobEffects.SPEED,5,ticks,1));
        assertEquals(21,BottleDescription.markedEffect(DrinkableBottle.make(MobEffects.SPEED,5,21,1)).getDuration());
    }

    @Test void customCloudEffectKeepsTheEntireApplicationTimeAfterReload() {
        for(int form=0;form<3;form++){
            ItemStack original=DrinkableBottle.make(MobEffects.FIRE_RESISTANCE,5,2400,form);
            ItemStack loaded=new ItemStack(original.writeToNBT(new NBTTagCompound()));
            PotionEffect decoded=BottleDescription.markedEffect(loaded);
            assertNotNull(decoded);
            assertEquals(4,decoded.getAmplifier());
            assertSame(MobEffects.FIRE_RESISTANCE,decoded.getPotion());
            assertEquals(2400,decoded.getDuration());
            assertTrue(PotionUtils.getPotionFromItem(loaded).getEffects().isEmpty());
            assertEquals(form==0 ? Items.POTIONITEM : form==1 ? Items.SPLASH_POTION : Items.LINGERING_POTION,loaded.getItem());
        }
        assertNull(BottleDescription.markedEffect(new ItemStack(Items.LINGERING_POTION)));
    }

    @Test void positivePartialSecondsRemainVisible() {
        for(int i : new int[]{1,19,20,21,2401,16777219}) {
            ItemStack b=DrinkableBottle.make(MobEffects.SPEED,1,i,0);
            String expected=i==1 ? "0:00.05" : i==19 ? "0:00.95" : i==20 ? "0:01" : i==21 ? "0:01.05" : i==2401 ? "2:00.05" : "13981:00.95";
            assertEquals(expected,BottleDescription.duration(b,BottleDescription.markedEffect(b)));
        }
    }

    @Test void instantEffectsKeepTheirPotencyAndCarryNoTimedTier() {
        for(int form=0;form<3;form++){
            PotionEffect effect=BottleDescription.markedEffect(DrinkableBottle.make(MobEffects.INSTANT_HEALTH,5,2400,form));
            assertTrue(effect.getPotion().isInstant());
            assertEquals(4,effect.getAmplifier());
            assertEquals(1,effect.getDuration());
        }
    }
}
