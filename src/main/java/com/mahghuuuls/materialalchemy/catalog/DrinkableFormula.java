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
    public final Potion effect;
    public final int level;
    public final int yield;
    public final int form;
    public final String potencyId, durationId;
    public final Map<Item, Integer> cost;
    private final ItemStack result;

    public DrinkableFormula(JsonObject json) {
        this(json,"default",json.getAsJsonObject("potency"),"default",json.getAsJsonObject("duration"));
    }

    DrinkableFormula(JsonObject json,String potencyId,JsonObject potency,String durationId,JsonObject duration) {
        this.potencyId=potencyId;
        this.durationId=durationId;
        id = text(json,"id");
        name = text(json,"name");
        if (!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") || id.length() > 120 || name.isEmpty() || name.length() > 80)
            throw new IllegalArgumentException("Invalid formula identity or name");
        switch (text(json,"form")) {
            case "drinkable": form=0; break;
            case "splash": form=1; break;
            case "lingering": form=2; break;
            default: throw new IllegalArgumentException("Unknown form "+json.get("form"));
        }
        effect=effect(json);
        level = positive(potency.get("level"));
        if (level > 128) throw new IllegalArgumentException("Unrepresentable potency " + level);
        result = DrinkableBottle.make(effect,level,positive(duration.get("ticks")),form);
        yield = positive(json.get("yield"));
        long capacity = (long) StandLayout.OUTPUTS * StandLayout.bottleStackLimit(result);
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

    static String text(JsonObject object,String field) {
        JsonElement value=object.get(field);
        if (value==null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString() || value.getAsString().isEmpty())
            throw new IllegalArgumentException("Expected nonempty string for "+field);
        return value.getAsString();
    }

    static Potion effect(JsonObject json) {
        ResourceLocation id=new ResourceLocation(text(json,"effect"));
        if (!ForgeRegistries.POTIONS.containsKey(id)) throw new IllegalArgumentException("Unknown effect "+id);
        return ForgeRegistries.POTIONS.getValue(id);
    }

    static int positive(JsonElement number) {
        if (number==null || !number.isJsonPrimitive() || !number.getAsJsonPrimitive().isNumber())
            throw new IllegalArgumentException("Expected a positive integer, got "+number);
        int value = number.getAsBigDecimal().intValueExact();
        if (value < 1) throw new IllegalArgumentException("Expected positive quantity: " + value);
        return value;
    }

    static void addCost(Map<Item,Integer> bill, JsonObject part) {
        if (part==null) throw new IllegalArgumentException("Missing cost object");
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
