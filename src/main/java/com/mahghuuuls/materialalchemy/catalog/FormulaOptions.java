package com.mahghuuuls.materialalchemy.catalog;

import com.google.gson.JsonObject;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.item.Item;

/** All validated combinations for one formula file, in pack order. */
public final class FormulaOptions {
    public final String id;
    public final Map<String,Map<String,DrinkableFormula>> tiers;

    FormulaOptions(JsonObject source, SharedTiers shared) {
        id = DrinkableFormula.text(source,"id");
        Map<String,JsonObject> levels = shared.resolve(source,"potency");
        Map<String,JsonObject> times = shared.resolve(source,"duration");
        Map<String,Map<String,DrinkableFormula>> resolved = new LinkedHashMap<>();
        for (Map.Entry<String,JsonObject> level : levels.entrySet()) {
            Map<String,DrinkableFormula> row = new LinkedHashMap<>();
            for (Map.Entry<String,JsonObject> time : times.entrySet()) {
                try {
                    row.put(time.getKey(),new DrinkableFormula(source,level.getKey(),level.getValue(),time.getKey(),time.getValue()));
                } catch (RuntimeException ex) {
                    throw new IllegalArgumentException("potency "+level.getKey()+", duration "+time.getKey()+": "+ex.getMessage(),ex);
                }
            }
            resolved.put(level.getKey(),Collections.unmodifiableMap(row));
        }
        tiers=Collections.unmodifiableMap(resolved);
    }

    public DrinkableFormula next(DrinkableFormula current,boolean changePotency) {
        String level=current.potencyId, duration=current.durationId;
        if (changePotency) level=following(tiers.keySet(),level);
        else duration=following(tiers.get(level).keySet(),duration);
        return tiers.get(level).get(duration);
    }

    private static String following(Set<String> ids,String current) {
        boolean found=false;
        for (String id : ids) {
            if (found) return id;
            found=id.equals(current);
        }
        return ids.iterator().next();
    }

    public DrinkableFormula first() { return tiers.values().iterator().next().values().iterator().next(); }

    public DrinkableFormula affordable(Map<Item,Integer> stock) {
        for (Map<String,DrinkableFormula> row : tiers.values())
            for (DrinkableFormula choice : row.values())
                if (choice.cost.entrySet().stream().allMatch(e -> stock.getOrDefault(e.getKey(),0)>=e.getValue()))
                    return choice;
        return null;
    }
}
