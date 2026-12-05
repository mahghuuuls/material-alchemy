package com.mahghuuuls.materialalchemy.catalog;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.logging.log4j.LogManager;

public final class FormulaCatalog {
    private static List<FormulaOptions> formulas=Collections.emptyList();
    private static Map<String,List<FormulaOptions>> byEffect = Collections.emptyMap();

    public static Map<String,List<FormulaOptions>> byEffect() { return byEffect; }

    private FormulaCatalog() {}

    public static List<FormulaOptions> current() { return formulas; }

    public static void load(Path directory) {
        SharedTiers shared=SharedTiers.load(directory.resolveSibling("tiers.json"));
        Map<String,FormulaOptions> valid=new LinkedHashMap<>();
        Map<String,Path> owners=new HashMap<>();
        try {
            Files.createDirectories(directory);
            try (Stream<Path> paths=Files.list(directory)) {
                for (Path path : paths.filter(p -> p.toString().endsWith(".json")).sorted().collect(Collectors.toList())) {
                    String id="<unknown>";
                    try (Reader reader=Files.newBufferedReader(path,StandardCharsets.UTF_8)) {
                        JsonObject source=new JsonParser().parse(reader).getAsJsonObject();
                        id=DrinkableFormula.text(source,"id");
                        Path previous=owners.putIfAbsent(id,path);
                        if (previous!=null) {
                            valid.remove(id);
                            throw new IllegalArgumentException("duplicate id also defined in "+previous);
                        }
                        valid.put(id,new FormulaOptions(source,shared));
                    } catch (RuntimeException | IOException ex) {
                        LogManager.getLogger("materialalchemy").error("Disabled formula "+id+" in "+path+": "+ex,ex);
                    }
                }
            }
        } catch (IOException ex) {
            LogManager.getLogger("materialalchemy").error("Cannot read formulas in "+directory,ex);
        }
        formulas=Collections.unmodifiableList(new ArrayList<>(valid.values()));
        Map<String,List<FormulaOptions>> groups = new LinkedHashMap<>();
        for (FormulaOptions options : formulas) {
            String effect = options.first().effect.getRegistryName().toString();
            groups.computeIfAbsent(effect, key -> new ArrayList<>()).add(options);
        }
        groups.replaceAll((effect, options) -> {
            options.sort(Comparator.comparingInt((FormulaOptions o) -> o.first().form)
                    .thenComparing(o -> o.first().name, String.CASE_INSENSITIVE_ORDER).thenComparing(o -> o.id));
            return Collections.unmodifiableList(options);
        });
        byEffect = Collections.unmodifiableMap(groups);
        LogManager.getLogger("materialalchemy").info("Loaded "+valid.size()+" brewing formulas: "+valid.keySet());
    }
}
