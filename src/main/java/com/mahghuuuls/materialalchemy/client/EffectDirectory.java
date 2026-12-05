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
        final java.util.Set<String> aliases;
        Entry(Potion potion, java.util.Set<String> aliases) {
            this.aliases = aliases;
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

    void update(java.util.Map<Integer,java.util.Set<String>> ids, int revision, String text) {
        if (received != revision) {
            all.clear();
            for (int id : ids.keySet()) {
                Potion effect = Potion.getPotionById(id);
                if (effect != null) all.add(new Entry(effect, ids.get(id)));
            }
            all.sort(Comparator.comparing((Entry e) -> e.name, String.CASE_INSENSITIVE_ORDER).thenComparing(e -> e.id));
            received = revision;
            lastQuery = null;
        }
        String query = text.trim().toLowerCase(Locale.ROOT);
        if (query.equals(lastQuery)) return;
        matches.clear();
        for (Entry entry : all) {
            if (matches(entry.name,entry.id,query) || entry.aliases.stream().anyMatch(alias -> alias.contains(query))) matches.add(entry);
        }
        lastQuery = query;
        page = 0;
    }

    static boolean matches(String name,String id,String query) {
        return name.toLowerCase(Locale.ROOT).contains(query) || id.contains(query) || id.replace('_',' ').contains(query);
    }
}
