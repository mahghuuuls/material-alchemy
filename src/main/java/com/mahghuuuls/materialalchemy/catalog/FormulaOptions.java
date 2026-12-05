package com.mahghuuuls.materialalchemy.catalog;

import com.google.gson.JsonObject;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.item.Item;

/** Validated potency levels for one formula file, in pack order. */
public final class FormulaOptions {
    public final String id;
    public final Map<String,DrinkableFormula> tiers;

    private final List<DrinkableFormula> levelOrder;

    FormulaOptions(JsonObject source, SharedTiers shared) {
        id = DrinkableFormula.text(source,"id");
        Map<String,JsonObject> levels = shared.resolve(source,"potency");
        Map.Entry<String,JsonObject> time = shared.resolve(source,"duration").entrySet().iterator().next();
        Map<String,DrinkableFormula> resolved = new LinkedHashMap<>();
        for (Map.Entry<String,JsonObject> level : levels.entrySet()) {
            try {
                resolved.put(level.getKey(),new DrinkableFormula(source,level.getKey(),level.getValue(),time.getKey(),time.getValue()));
            } catch (RuntimeException ex) {
                throw new IllegalArgumentException("potency "+level.getKey()+", duration "+time.getKey()+": "+ex.getMessage(),ex);
            }
        }
        tiers=Collections.unmodifiableMap(resolved);
        levelOrder = new ArrayList<>(resolved.values());
        levelOrder.sort(Comparator.comparingInt(formula -> formula.level));
    }

    public DrinkableFormula adjacentLevel(DrinkableFormula current, boolean higher) {
        int index = levelOrder.indexOf(current);
        int target = index + (higher ? 1 : -1);
        return index >= 0 && target >= 0 && target < levelOrder.size() ? levelOrder.get(target) : null;
    }

    public DrinkableFormula first() { return tiers.values().iterator().next(); }

    public DrinkableFormula affordable(Map<Item,Integer> stock) {
        for (DrinkableFormula choice : tiers.values())
            if (choice.cost.entrySet().stream().allMatch(e -> stock.getOrDefault(e.getKey(),0)>=e.getValue()))
                return choice;
        return null;
    }
}
