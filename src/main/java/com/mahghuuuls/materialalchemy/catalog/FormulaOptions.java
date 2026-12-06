package com.mahghuuuls.materialalchemy.catalog;

import com.google.gson.JsonObject;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

import net.minecraft.item.Item;

/** Validated potency levels for one formula file, in pack order. */
public final class FormulaOptions {
    public final String id;
    public final Map<String,DrinkableFormula> tiers;

    private final NavigableMap<Integer,DrinkableFormula> levelOrder = new TreeMap<>();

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
        for (DrinkableFormula formula : resolved.values()) levelOrder.putIfAbsent(formula.level,formula);
    }

    public DrinkableFormula adjacentLevel(DrinkableFormula current, boolean higher) {
        Map.Entry<Integer,DrinkableFormula> target = higher
                ? levelOrder.higherEntry(current.level) : levelOrder.lowerEntry(current.level);
        return target == null ? null : target.getValue();
    }

    public DrinkableFormula first() { return tiers.values().iterator().next(); }

    /** A null stock lookup is the unfiltered Recipes view. Keep the first payable base for each level. */
    public NavigableMap<Integer,DrinkableFormula> browseLevels(Map<Item,Integer> stock) {
        if (stock == null) return Collections.unmodifiableNavigableMap(levelOrder);
        NavigableMap<Integer,DrinkableFormula> available = new TreeMap<>();
        for (DrinkableFormula choice : tiers.values())
            if (choice.cost.entrySet().stream().allMatch(e -> stock.getOrDefault(e.getKey(),0)>=e.getValue()))
                available.putIfAbsent(choice.level,choice);
        return available;
    }
}
