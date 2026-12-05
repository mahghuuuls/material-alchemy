package com.mahghuuuls.materialalchemy.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import com.mahghuuuls.materialalchemy.potion.DrinkableBottle;

/** Small client-side search index of the effects offered by this stand's server. */
final class EffectDirectory {
    static final class Entry {
        final String id, name;
        final ItemStack icon;
        Entry(Potion potion) {
            id = potion.getRegistryName().toString();
            name = I18n.format(potion.getName());
            icon = DrinkableBottle.make(potion, 1, 20, 0);
        }
    }

    private final List<Entry> all = new ArrayList<>();
    final List<Entry> matches = new ArrayList<>();
    private String lastQuery;
    private int received = -1;
    int page;

    void update(List<Integer> ids, String text) {
        if (received != ids.size()) {
            all.clear();
            for (int id : ids) {
                Potion effect = Potion.getPotionById(id);
                if (effect != null) all.add(new Entry(effect));
            }
            all.sort(Comparator.comparing((Entry e) -> e.name, String.CASE_INSENSITIVE_ORDER).thenComparing(e -> e.id));
            received = ids.size();
            lastQuery = null;
        }
        String query = text.trim().toLowerCase(Locale.ROOT);
        if (query.equals(lastQuery)) return;
        matches.clear();
        for (Entry entry : all) {
            if (matches(entry.name,entry.id,query)) matches.add(entry);
        }
        lastQuery = query;
        page = 0;
    }

    static boolean matches(String name,String id,String query) {
        return name.toLowerCase(Locale.ROOT).contains(query) || id.contains(query) || id.replace('_',' ').contains(query);
    }
}
