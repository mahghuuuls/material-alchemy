package com.mahghuuuls.materialalchemy.brewing;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mahghuuuls.materialalchemy.catalog.DrinkableFormula;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BatchQuoteTest {
    @BeforeAll static void bootstrap() { Bootstrap.register(); }

    private JsonObject fixture() throws Exception {
        byte[] json = Files.readAllBytes(Paths.get("verification/party/formulas/fire_resistance.json"));
        return new JsonParser().parse(new String(json, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test void emptyOutputCapacityUsesAllSixRows() throws Exception {
        JsonObject json = fixture();
        json.addProperty("yield",54);
        assertEquals(54,new DrinkableFormula(json).yield);
        json.addProperty("yield",55);
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,() -> new DrinkableFormula(json));
        assertTrue(failure.getMessage().contains("party:fire_resistance yields 55 bottles"));
        assertTrue(failure.getMessage().contains("54 empty output slots hold 54"));
    }

    private NonNullList<ItemStack> stocked() {
        NonNullList<ItemStack> slots = NonNullList.withSize(108,ItemStack.EMPTY);
        slots.set(0,new ItemStack(Items.MAGMA_CREAM));
        slots.set(1,new ItemStack(Items.REDSTONE));
        slots.set(2,new ItemStack(Items.GLASS_BOTTLE,3));
        return slots;
    }

    @Test void fullBatchPreservesOriginalAndProducesThreeEqualResults() throws Exception {
        DrinkableFormula f = new DrinkableFormula(fixture());
        NonNullList<ItemStack> stock = stocked();
        BatchQuote quote = new BatchQuote(f,stock,54);
        assertTrue(quote.canBrew(f));
        assertEquals(3,stock.get(2).getCount());
        for (int i=0;i<54;i++) assertTrue(quote.after.get(i).isEmpty());
        for (int i=54;i<=56;i++) assertTrue(ItemStack.areItemStacksEqual(f.bottle(),quote.after.get(i)));
        assertTrue(quote.after.get(57).isEmpty());
    }

    @Test void shortagesLeaveOriginalUntouched() throws Exception {
        DrinkableFormula f = new DrinkableFormula(fixture());
        for (int i=0;i<3;i++) {
            NonNullList<ItemStack> stock = stocked();
            stock.get(i).shrink(1);
            assertFalse(new BatchQuote(f,stock,54).canBrew(f));
            assertTrue(stock.get(54).isEmpty());
        }
        NonNullList<ItemStack> stock = stocked();
        for (int i=54;i<106;i++) stock.set(i,new ItemStack(Items.POTIONITEM));
        BatchQuote quote = new BatchQuote(f,stock,54);
        assertEquals(2,quote.outputRoom);
        assertFalse(quote.canBrew(f));
        assertEquals(3,stock.get(2).getCount());
        assertTrue(stock.get(107).isEmpty());
    }

    @Test void repeatedCostsAggregateAcrossComponents() throws Exception {
        JsonObject json = fixture();
        json.getAsJsonObject("formCost").addProperty("minecraft:magma_cream",1);
        DrinkableFormula f = new DrinkableFormula(json);
        assertEquals(2,f.cost.get(Items.MAGMA_CREAM).intValue());
        assertFalse(new BatchQuote(f,stocked(),54).canBrew(f));
    }
}
