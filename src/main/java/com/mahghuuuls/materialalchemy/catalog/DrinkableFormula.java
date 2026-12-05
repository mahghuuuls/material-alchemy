package com.mahghuuuls.materialalchemy.catalog;

import com.mahghuuuls.materialalchemy.StandLayout;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mahghuuuls.materialalchemy.potion.DrinkableBottle;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

public final class DrinkableFormula {
    public final String id;
    public final String name;
    public final int yield;
    public final Map<Item, Integer> cost;
    private final ItemStack result;

    public DrinkableFormula(JsonObject json) {
        id = json.get("id").getAsString();
        name = json.get("name").getAsString();
        if (!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") || id.length() > 120 || name.isEmpty() || name.length() > 80)
            throw new IllegalArgumentException("Invalid formula identity or name");
        if (!"drinkable".equals(json.get("form").getAsString())) throw new IllegalArgumentException("Expected drinkable form");
        ResourceLocation effectId = new ResourceLocation(json.get("effect").getAsString());
        Potion effect = ForgeRegistries.POTIONS.getValue(effectId);
        if (effect == null) throw new IllegalArgumentException("Unknown effect " + effectId);
        JsonObject potency = json.getAsJsonObject("potency");
        JsonObject duration = json.getAsJsonObject("duration");
        int level = positive(potency.get("level"));
        if (level > 128) throw new IllegalArgumentException("Unrepresentable potency " + level);
        result = DrinkableBottle.make(effect, level, positive(duration.get("ticks")));
        yield = positive(json.get("yield"));
        int capacity = StandLayout.OUTPUTS * Math.min(64, result.getMaxStackSize());
        if (yield > capacity) {
            throw new IllegalArgumentException(id + " yields " + yield + " bottles; " + StandLayout.OUTPUTS
                    + " empty output slots hold " + capacity);
        }
        Map<Item,Integer> bill = new LinkedHashMap<>();
        addCost(bill, json.getAsJsonObject("baseCost"));
        addCost(bill, json.getAsJsonObject("formCost"));
        addCost(bill, potency.getAsJsonObject("cost"));
        addCost(bill, duration.getAsJsonObject("cost"));
        bill.merge(Items.GLASS_BOTTLE, yield, Math::addExact);
        if (bill.size() > StandLayout.INPUTS) throw new IllegalArgumentException("More ingredient types than input slots");
        cost = Collections.unmodifiableMap(bill);
    }

    private static int positive(JsonElement number) {
        int value = number.getAsBigDecimal().intValueExact();
        if (value < 1) throw new IllegalArgumentException("Expected positive quantity: " + value);
        return value;
    }

    private static void addCost(Map<Item,Integer> bill, JsonObject part) {
        for (Map.Entry<String,JsonElement> entry : part.entrySet()) {
            ResourceLocation key = new ResourceLocation(entry.getKey());
            if (!ForgeRegistries.ITEMS.containsKey(key)) throw new IllegalArgumentException("Unknown ingredient " + key);
            Item item = ForgeRegistries.ITEMS.getValue(key);
            if (item == Items.AIR) throw new IllegalArgumentException("Air is not an ingredient");
            bill.merge(item, positive(entry.getValue()), Math::addExact);
        }
    }

    public ItemStack bottle() { return result.copy(); }
}
