package com.mahghuuuls.materialalchemy.brewing;

import com.mahghuuuls.materialalchemy.StandLayout;
import com.mahghuuuls.materialalchemy.catalog.DrinkableFormula;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;

public final class BatchQuote {
    public final Map<Item,Integer> available = new LinkedHashMap<>();
    public final NonNullList<ItemStack> after;
    public final boolean affordable;
    public final int outputRoom;

    public BatchQuote(DrinkableFormula formula, NonNullList<ItemStack> before, int inputs) {
        after = NonNullList.withSize(before.size(), ItemStack.EMPTY);
        for (int i = 0; i < before.size(); ++i) after.set(i, before.get(i).copy());
        for (int i = 0; i < inputs; ++i) {
            ItemStack stack = after.get(i);
            if (!stack.isEmpty()) available.merge(stack.getItem(), stack.getCount(), Integer::sum);
        }
        boolean paid = true;
        for (Map.Entry<Item,Integer> cost : formula.cost.entrySet()) {
            int need = cost.getValue();
            for (int i = 0; i < inputs && need > 0; ++i) {
                ItemStack stack = after.get(i);
                if (stack.isEmpty() || stack.getItem() != cost.getKey()) continue;
                int take = Math.min(stack.getCount(), need);
                stack.shrink(take);
                need -= take;
            }
            if (need != 0) paid = false;
        }
        affordable = paid;
        ItemStack result = formula.bottle();
        long room = 0;
        int stackLimit = StandLayout.bottleStackLimit(result);
        int remaining = formula.yield;
        for (int i = inputs; i < after.size(); ++i) {
            ItemStack slot = after.get(i);
            if (!slot.isEmpty() && (!ItemStack.areItemsEqual(slot,result) || !ItemStack.areItemStackTagsEqual(slot,result))) continue;
            int space = Math.max(0, stackLimit - slot.getCount());
            room += space;
            int add = Math.min(remaining, space);
            if (add == 0) continue;
            ItemStack replacement = result.copy();
            replacement.setCount(slot.getCount() + add);
            after.set(i,replacement);
            remaining -= add;
        }
        outputRoom = (int) Math.min(Integer.MAX_VALUE, room);
    }

    public boolean canBrew(DrinkableFormula formula) { return affordable && outputRoom >= formula.yield; }
}
