package com.mahghuuuls.materialalchemy.catalog;

import com.google.gson.*;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

final class SharedTiers {
    private final Path path;
    private final JsonObject document;
    private final String failure;

    private SharedTiers(Path path, JsonObject document, String failure) {
        this.path=path;
        this.document=document;
        this.failure=failure;
    }

    static SharedTiers load(Path path) {
        try (Reader reader=Files.newBufferedReader(path,StandardCharsets.UTF_8)) {
            return new SharedTiers(path,new JsonParser().parse(reader).getAsJsonObject(),null);
        } catch (IOException | RuntimeException ex) {
            return new SharedTiers(path,null,ex.toString());
        }
    }

    private JsonObject reference(String kind,String key) {
        try {
            if (failure!=null) throw new IllegalArgumentException(failure);
            JsonObject definitions=document.getAsJsonObject(kind);
            if (definitions==null || !definitions.has(key)) throw new IllegalArgumentException("unknown tier");
            JsonObject tier=definitions.getAsJsonObject(key);
            validate(kind,tier);
            return tier;
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException(path+" "+kind+"["+key+"]: "+ex.getMessage(),ex);
        }
    }

    private static void validate(String kind,JsonObject tier) {
        String field=kind.equals("potency") ? "level" : "ticks";
        int value=DrinkableFormula.positive(tier.get(field));
        if (field.equals("level") && value>128) throw new IllegalArgumentException("unrepresentable level "+value);
        DrinkableFormula.addCost(new LinkedHashMap<>(),tier.getAsJsonObject("cost"));
    }

    Map<String,JsonObject> resolve(JsonObject formula,String kind) {
        JsonElement input=formula.get(kind);
        if (input==null) {
            if (kind.equals("duration") && DrinkableFormula.effect(formula).isInstant()) {
                JsonObject instant=new JsonObject();
                instant.addProperty("ticks",1);
                instant.add("cost",new JsonObject());
                return Collections.singletonMap("instant",instant);
            }
            throw new IllegalArgumentException("missing "+kind);
        }
        if (kind.equals("duration") && input.isJsonArray() && input.getAsJsonArray().size() != 1)
            throw new IllegalArgumentException("choose one duration for this formula; all potency levels share it");
        Map<String,JsonObject> result=new LinkedHashMap<>();
        Iterable<JsonElement> entries=input.isJsonArray() ? input.getAsJsonArray() : Collections.singletonList(input);
        for (JsonElement entry : entries) {
            JsonObject local=entry.isJsonObject() ? entry.getAsJsonObject() : new JsonObject();
            String ref=entry.isJsonPrimitive() ? entry.getAsString() : local.has("ref") ? DrinkableFormula.text(local,"ref") : null;
            String key=local.has("id") ? DrinkableFormula.text(local,"id") : ref;
            if (key==null && !input.isJsonArray()) key="default";
            if (key==null || key.isEmpty() || key.length()>120 || result.containsKey(key))
                throw new IllegalArgumentException("missing, invalid or duplicate "+kind+" tier id: "+key);
            JsonObject tier=new JsonObject();
            if (ref!=null) for (Map.Entry<String,JsonElement> field : reference(kind,ref).entrySet())
                tier.add(field.getKey(),field.getValue());
            for (Map.Entry<String,JsonElement> field : local.entrySet()) tier.add(field.getKey(),field.getValue());
            try {
                validate(kind,tier);
            } catch (RuntimeException ex) {
                throw new IllegalArgumentException(kind+"["+key+"]: "+ex.getMessage(),ex);
            }
            result.put(key,tier);
        }
        if (result.isEmpty()) throw new IllegalArgumentException("empty "+kind+" tiers");
        return result;
    }
}
