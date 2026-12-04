package com.mahghuuuls.materialalchemy.catalog;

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
    private static List<DrinkableFormula> formulas = Collections.emptyList();
    private FormulaCatalog() {}

    public static List<DrinkableFormula> current() { return formulas; }

    public static void load(Path directory) {
        Map<String,DrinkableFormula> loaded = new LinkedHashMap<>();
        Map<String,Path> sources = new HashMap<>();
        try {
            Files.createDirectories(directory);
            try (Stream<Path> stream = Files.list(directory)) {
                for (Path path : stream.filter(p -> p.toString().endsWith(".json")).sorted().collect(Collectors.toList())) {
                    try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                        DrinkableFormula f = new DrinkableFormula(new JsonParser().parse(reader).getAsJsonObject());
                        Path previous = sources.putIfAbsent(f.id, path);
                        if (previous != null) {
                            loaded.remove(f.id);
                            throw new IllegalArgumentException("Duplicate " + f.id + " also defined in " + previous);
                        }
                        loaded.put(f.id, f);
                    } catch (RuntimeException | IOException ex) {
                        LogManager.getLogger("materialalchemy").error("Disabled formula in " + path, ex);
                    }
                }
            }
        } catch (IOException ex) {
            LogManager.getLogger("materialalchemy").error("Cannot read formulas in " + directory, ex);
        }
        formulas = Collections.unmodifiableList(new ArrayList<>(loaded.values()));
    }
}
