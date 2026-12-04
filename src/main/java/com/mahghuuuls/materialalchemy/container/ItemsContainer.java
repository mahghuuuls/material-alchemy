package com.mahghuuuls.materialalchemy.container;

import com.mahghuuuls.materialalchemy.stand.StandStorage;
import com.mahghuuuls.materialalchemy.catalog.*;
import com.mahghuuuls.materialalchemy.brewing.BatchQuote;
import com.mahghuuuls.materialalchemy.network.BrewChannel;
import com.mahghuuuls.materialalchemy.stand.AlchemyStand;
import java.util.List;
import java.util.Map;
import com.mahghuuuls.materialalchemy.network.PreviewTicket;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.nbt.*;
import net.minecraft.util.NonNullList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityBrewingStand;

public final class ItemsContainer extends Container {
    public enum View { BREW, ITEMS, RECIPES }

    private final TileEntityBrewingStand stand;
    private View view = View.ITEMS;

    private final EntityPlayer owner;
    private final PreviewTicket ticket = new PreviewTicket();
    private int selected;
    private boolean refresh = true;
    private NonNullList<ItemStack> last;
    public NBTTagCompound preview = new NBTTagCompound();

    private NonNullList<ItemStack> snapshot() {
        NonNullList<ItemStack> slots = NonNullList.withSize(StandStorage.SLOTS, ItemStack.EMPTY);
        for (int i = 0; i < slots.size(); ++i) slots.set(i,stand.getStackInSlot(i).copy());
        return slots;
    }

    @Override public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (!(owner instanceof EntityPlayerMP) || owner.openContainer != this || !canInteractWith(owner)) return;
        if (!refresh && last != null) {
            boolean changed = false;
            for (int i = 0; i < last.size(); ++i) {
                if (!ItemStack.areItemStacksEqual(last.get(i),stand.getStackInSlot(i))) { changed=true; break; }
            }
            if (!changed) return;
        }
        last = snapshot();
        refresh = false;
        List<DrinkableFormula> catalog = FormulaCatalog.current();
        NBTTagCompound data = new NBTTagCompound();
        data.setInteger("count",catalog.size());
        data.setLong("ticket",ticket.renew());
        if (!catalog.isEmpty()) {
            DrinkableFormula formula = catalog.get(selected);
            BatchQuote quote = new BatchQuote(formula,last,StandStorage.INPUTS);
            data.setString("id",formula.id);
            data.setString("name",formula.name);
            data.setTag("bottle",formula.bottle().writeToNBT(new NBTTagCompound()));
            data.setInteger("yield",formula.yield);
            data.setInteger("room",quote.outputRoom);
            data.setBoolean("ready",quote.canBrew(formula));
            NBTTagList costs = new NBTTagList();
            for (Map.Entry<Item,Integer> row : formula.cost.entrySet()) {
                NBTTagCompound cost = new NBTTagCompound();
                cost.setString("item",row.getKey().getRegistryName().toString());
                cost.setInteger("need",row.getValue());
                cost.setInteger("have",quote.available.getOrDefault(row.getKey(),0));
                costs.appendTag(cost);
            }
            data.setTag("costs",costs);
        }
        BrewChannel.CHANNEL.sendTo(new BrewChannel.Preview(windowId,data),(EntityPlayerMP)owner);
    }

    public void request(EntityPlayerMP player, BrewChannel.Request msg) {
        if (player.isSpectator() || windowId != msg.window || player.openContainer != this || player != owner || !canInteractWith(player)) return;
        List<DrinkableFormula> catalog = FormulaCatalog.current();
        detectAndSendChanges();
        if (catalog.isEmpty()) return;
        DrinkableFormula formula = catalog.get(selected);
        if (!formula.id.equals(msg.id) || (msg.action != 0 && msg.action != 1) || view == View.ITEMS || (msg.action == 0 && view != View.BREW) || !ticket.consume(msg.ticket)) return;
        if (msg.action == 0 && view == View.BREW) {
            ((AlchemyStand)stand).alchemyBrew(formula);
        } else if (msg.action == 1 && view != View.ITEMS) {
            for (int step=1; step <= catalog.size(); ++step) {
                int index = (selected+step) % catalog.size();
                if (view == View.RECIPES || new BatchQuote(catalog.get(index),snapshot(),StandStorage.INPUTS).affordable) {
                    selected=index; break;
                }
            }
        } else return;

        refresh=true;
        detectAndSendChanges();
    }

    public View view() {
        return view;
    }

    @Override public boolean enchantItem(EntityPlayer player, int id) {
        if (id < 0 || id >= View.values().length || !canInteractWith(player)) return false;
        view = View.values()[id];
        return true;
    }

    public ItemsContainer(InventoryPlayer player, TileEntityBrewingStand stand) {
        this.stand = stand;
        owner = player.player;
        for (int i = 0; i < StandStorage.INPUTS; ++i) {
            addSlotToContainer(new Slot(stand, i, 8 + i % 9 * 18, 18 + i / 9 * 18) {
                @Override public boolean isEnabled() { return view == View.ITEMS; }
                @Override public boolean canTakeStack(EntityPlayer player) { return view == View.ITEMS; }
                @Override public boolean isItemValid(ItemStack stack) { return view == View.ITEMS; }
            });
        }
        for (int i = 0; i < 9; ++i) {
            addSlotToContainer(new Slot(stand,StandStorage.INPUTS+i,8+18*i,108) {
                @Override public boolean isEnabled() { return view == View.BREW; }
                @Override public boolean canTakeStack(EntityPlayer player) { return view == View.BREW; }
                @Override public boolean isItemValid(ItemStack stack) { return false; }
            });
        }
        for (int i = 0; i < 27; ++i) {
            addSlotToContainer(new Slot(player, i + 9, 8 + i % 9 * 18, 139 + i / 9 * 18));
        }
        for (int i = 0; i < 9; ++i) {
            addSlotToContainer(new Slot(player, i, 8 + i * 18, 197));
        }
    }

    @Override public boolean canInteractWith(EntityPlayer player) {
        return player.world.isBlockLoaded(stand.getPos()) && player.world.getTileEntity(stand.getPos()) == stand && stand.isUsableByPlayer(player) && (player.isSpectator() || !stand.isLocked() || player.canOpen(stand.getLockCode())) && ((AlchemyStand)stand).alchemyCanOpen();
    }

    @Override public ItemStack slotClick(int index, int button, net.minecraft.inventory.ClickType action, EntityPlayer player) {
        if (player.isSpectator() || !canInteractWith(player)) return ItemStack.EMPTY;
        if (view != View.ITEMS && index >= 0 && index < StandStorage.INPUTS) return ItemStack.EMPTY;
        if (index >= StandStorage.INPUTS && index < StandStorage.SLOTS && view != View.BREW) return ItemStack.EMPTY;
        return super.slotClick(index, button, action, player);
    }

    @Override public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        if (!canInteractWith(player) || player.isSpectator() || index < 0 || index >= inventorySlots.size() || (index < StandStorage.INPUTS && view != View.ITEMS)
                || (index >= StandStorage.INPUTS && index < StandStorage.SLOTS && view != View.BREW)
                || (index >= StandStorage.SLOTS && view != View.ITEMS)) return ItemStack.EMPTY;
        Slot slot = inventorySlots.get(index);
        if (!slot.getHasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack before = stack.copy();
        boolean moved = index < StandStorage.SLOTS
                ? mergeItemStack(stack, StandStorage.SLOTS, inventorySlots.size(), true)
                : mergeItemStack(stack, 0, StandStorage.INPUTS, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.putStack(ItemStack.EMPTY);
        else slot.onSlotChanged();
        slot.onTake(player, stack);
        return before;
    }
}
