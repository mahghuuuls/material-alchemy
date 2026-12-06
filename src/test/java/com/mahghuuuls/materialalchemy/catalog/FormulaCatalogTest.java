package com.mahghuuuls.materialalchemy.catalog;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.potion.PotionUtils;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class FormulaCatalogTest {
    @TempDir Path root;
    Path directory;
    @BeforeAll static void bootstrap() { Bootstrap.register(); }
    @BeforeEach void setup() throws Exception { directory=Files.createDirectory(root.resolve("formulas")); }

    private JsonObject local(String id) throws Exception {
        JsonObject f=new JsonParser().parse(new String(Files.readAllBytes(Paths.get(
                "verification/party/formulas/fire_resistance.json")),StandardCharsets.UTF_8)).getAsJsonObject();
        f.addProperty("id","test:"+id);
        return f;
    }
    private void write(Path file,String json) throws Exception { Files.write(file,json.getBytes(StandardCharsets.UTF_8)); }
    private void file(String name,JsonObject f) throws Exception { write(directory.resolve(name+".json"),f.toString()); }
    private List<String> load() {
        FormulaCatalog.load(directory);
        return FormulaCatalog.current().stream().map(f -> f.id).collect(Collectors.toList());
    }

    @Test void emptyCatalogAndIndependentLocalSurviveBrokenSharedFile() throws Exception {
        assertTrue(load().isEmpty());
        write(root.resolve("tiers.json"),"{");
        file("local",local("local"));
        JsonObject ref=local("dependent"); ref.addProperty("duration","long"); file("ref",ref);
        assertEquals(Collections.singletonList("test:local"),load());
        write(root.resolve("tiers.json"),"{\"duration\":{\"long\":{\"ticks\":600,\"cost\":{}}}}");
        assertEquals(Arrays.asList("test:local","test:dependent"),load());
    }

    @Test void selectedPricesReplaceOnlyTheReferencedTier() throws Exception {
        JsonObject ref=local("tiers");
        ref.add("potency",new JsonParser().parse("[{\"id\":\"one\",\"level\":1,\"cost\":{}},{\"id\":\"two\",\"level\":2,\"cost\":{\"minecraft:coal\":2}}]"));
        ref.add("duration",new JsonParser().parse("{\"ref\":\"long\",\"cost\":{\"minecraft:coal\":3}}"));
        file("a",ref);
        write(root.resolve("tiers.json"),"{\"duration\":{\"quick\":{\"ticks\":80,\"cost\":{\"minecraft:sugar\":1}},\"long\":{\"ticks\":400,\"cost\":{\"minecraft:redstone\":9}},\"unused\":false}}");
        assertEquals(Collections.singletonList("test:tiers"),load());
        FormulaOptions group=FormulaCatalog.current().get(0);
        DrinkableFormula selected=group.browseLevels(null).lastEntry().getValue();
        assertEquals(Integer.valueOf(5),selected.cost.get(Items.COAL));
        assertFalse(selected.cost.containsKey(Items.REDSTONE));
        assertEquals(Integer.valueOf(3),selected.cost.get(Items.GLASS_BOTTLE));
        assertEquals(1,PotionUtils.getEffectsFromStack(selected.bottle()).get(0).getAmplifier());
        assertEquals(400,PotionUtils.getEffectsFromStack(selected.bottle()).get(0).getDuration());
        assertEquals(400,PotionUtils.getEffectsFromStack(group.first().bottle()).get(0).getDuration());
        Map<net.minecraft.item.Item,Integer> stock=new HashMap<>(group.first().cost);
        assertEquals(Collections.singleton(1),group.browseLevels(stock).keySet());
        stock.put(Items.COAL,5);
        assertEquals(Arrays.asList(1,2),new ArrayList<>(group.browseLevels(stock).keySet()));
        stock.put(Items.GLASS_BOTTLE,2);
        assertTrue(group.browseLevels(stock).isEmpty());
        JsonObject multiple=local("multiple");
        multiple.add("duration",new JsonParser().parse("[\"quick\",\"long\"]"));
        file("multiple",multiple);
        assertEquals(Collections.singletonList("test:tiers"),load());
        JsonObject bad=local("bad"); bad.addProperty("duration","unused");file("bad",bad);
        assertEquals(Collections.singletonList("test:tiers"),load());
    }

    @Test void levelArrowsStepAcrossDistinctNumericLevels() throws Exception {
        JsonObject f=local("levels");
        f.add("potency",new JsonParser().parse("[{\"id\":\"upper\",\"level\":4,\"cost\":{}},{\"id\":\"low\",\"level\":1,\"cost\":{}},{\"id\":\"alt\",\"level\":1,\"cost\":{}}]"));
        file("levels",f);
        load();
        FormulaOptions group=FormulaCatalog.current().get(0);
        assertEquals(Arrays.asList(1,4),new ArrayList<>(group.browseLevels(null).keySet()));
        assertSame(group.tiers.get("low"),group.browseLevels(null).firstEntry().getValue());
    }

    @Test void duplicateIdentityIsAmbiguousEvenIfOneDefinitionIsBroken() throws Exception {
        file("first",local("duplicate"));
        JsonObject bad=local("duplicate"); bad.addProperty("effect","absent:effect");
        file("second",bad);file("third",local("duplicate"));
        file("unrelated",local("valid"));write(directory.resolve("invalid.json"),"{");
        assertEquals(Collections.singletonList("test:valid"),load());
    }

    @Test void invalidNumbersCostsAndUnrepresentableBatchesStayIsolated() throws Exception {
        file("local",local("local"));
        for (String field : Arrays.asList("fraction","overflow","capacity","missing","potency","negative","unknown")) {
            JsonObject f=local(field);
            switch (field) {
                case "fraction": f.addProperty("yield",1.5); break;
                case "overflow": f.getAsJsonObject("baseCost").addProperty("minecraft:glass_bottle",Integer.MAX_VALUE); break;
                case "capacity": f.addProperty("yield",55); break;
                case "missing": f.remove("formCost"); break;
                case "potency": f.getAsJsonObject("potency").addProperty("level",129); break;
                case "negative": f.addProperty("yield",-1); break;
                case "unknown": f.addProperty("effect","missing:effect"); break;
                default: fail();
            }
            file(field,f);
        }
        assertEquals(Collections.singletonList("test:local"),load());
    }

    @Test void badRequiredFieldsIdentifyWhatToFix() throws Exception {
        for (String key : Arrays.asList("id","name","form","effect")) {
            JsonObject f=local("broken");
            f.remove(key);
            assertTrue(assertThrows(IllegalArgumentException.class,() -> new DrinkableFormula(f)).getMessage().contains(key));
            f.addProperty(key,123);
            assertTrue(assertThrows(IllegalArgumentException.class,() -> new DrinkableFormula(f)).getMessage().contains(key));
        }
    }

    @Test void formsAndInstantEffectsUseTheirActualOutputItems() throws Exception {
        JsonObject f=local("heal"); f.addProperty("effect","minecraft:instant_health"); f.remove("duration");
        for(String form : Arrays.asList("drinkable","splash","lingering")) {
            f.addProperty("form",form);f.addProperty("id","test:"+form);file(form,f);
        }
        assertEquals(3,load().size());
        assertEquals(Items.POTIONITEM,FormulaCatalog.current().get(0).first().bottle().getItem());
        assertEquals(Items.LINGERING_POTION,FormulaCatalog.current().get(1).first().bottle().getItem());
        assertEquals(Items.SPLASH_POTION,FormulaCatalog.current().get(2).first().bottle().getItem());
    }
    @Test void effectDirectoryGroupsBasesAndFormsAndDropsRemovedDefinitions() throws Exception {
        JsonObject splash=local("splash"); splash.addProperty("form","splash");
        file("a",splash); file("b",local("alternate")); file("c",local("original"));
        load();
        assertEquals(1,FormulaCatalog.byEffect().size());
        List<FormulaOptions> group=FormulaCatalog.byEffect().get("minecraft:fire_resistance");
        assertEquals(Arrays.asList("test:alternate","test:original","test:splash"),
                group.stream().map(option -> option.id).collect(Collectors.toList()));
        Files.delete(directory.resolve("a.json"));
        load();
        assertEquals(2,FormulaCatalog.byEffect().get("minecraft:fire_resistance").size());
    }
}
