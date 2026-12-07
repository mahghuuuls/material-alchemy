package com.mahghuuuls.materialalchemy.container;

import com.mahghuuuls.materialalchemy.StandLayout;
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
    private static final org.apache.logging.log4j.Logger LOG = org.apache.logging.log4j.LogManager.getLogger("materialalchemy.brewing");

    public enum View { BREW, ITEMS, OUTPUT, RECIPES }

    private final TileEntityBrewingStand stand;
    private View view = View.ITEMS;

    private final EntityPlayer owner;
    private final PreviewTicket ticket = new PreviewTicket();
    public static final int PAGE_SIZE = 4;
    public static final int FORM_FIRST = 10, BACK = 13, PREVIOUS = 14, NEXT = 15;
    private int form, page, selected = -1;
    private String recipeEffect = "";
    private boolean indexSent;
    public final Map<Integer,java.util.Set<String>> clientEffects = new java.util.HashMap<>();
    public int directoryRevision;

    public void receivePreview(NBTTagCompound data) {
        if (!data.hasKey("effectChunk")) {
            preview = data;
            return;
        }
        NBTTagList rows = data.getTagList("effectChunk", 10);
        for (int i = 0; i < rows.tagCount(); i++) {
            NBTTagCompound row = rows.getCompoundTagAt(i);
            clientEffects.computeIfAbsent(row.getInteger("effect"), k -> new java.util.HashSet<>())
                    .add(row.getString("name").toLowerCase(java.util.Locale.ROOT));
        }
        directoryRevision++;
    }

    private void sendEffectIndex(EntityPlayerMP player) {
        List<FormulaOptions> formulas = FormulaCatalog.current();
        // The loader bounds names to 80 characters. Limit each packet to 64 formula names.
        for (int start = 0; start < formulas.size(); start += 64) {
            NBTTagList rows = new NBTTagList();
            for (int i = start; i < Math.min(start + 64, formulas.size()); i++) {
                DrinkableFormula formula = formulas.get(i).first();
                NBTTagCompound row = new NBTTagCompound();
                row.setInteger("effect", net.minecraft.potion.Potion.getIdFromPotion(formula.effect));
                row.setString("name", formula.name);
                rows.appendTag(row);
            }
            NBTTagCompound chunk = new NBTTagCompound();
            chunk.setTag("effectChunk", rows);
            BrewChannel.CHANNEL.sendTo(new BrewChannel.Preview(windowId, chunk), player);
        }
        indexSent = true;
    }

    private int pageCount = 1;
    private final Map<String,DrinkableFormula> listed = new java.util.HashMap<>();
    private final Map<String,Integer> chosenLevels = new java.util.HashMap<>();
    private final Map<String,java.util.NavigableMap<Integer,DrinkableFormula>> listedLevels = new java.util.HashMap<>();
    private String focusedFormula = "";
    private DrinkableFormula selectedBatch;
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
        List<FormulaOptions> catalog = FormulaCatalog.current();
        NBTTagCompound data = new NBTTagCompound();
        data.setInteger("count",catalog.size());
        data.setLong("ticket",ticket.renew());
        data.setInteger("view",view.ordinal());
        data.setInteger("form",form);
        int bottles = 0;
        for (int i=StandStorage.INPUTS;i<last.size();i++) bottles += last.get(i).getCount();
        data.setInteger("output",bottles);
        listed.clear();
        listedLevels.clear();
        if (view == View.RECIPES) {
            if (!indexSent) sendEffectIndex((EntityPlayerMP)owner);
            data.setString("effect",recipeEffect);
        }
        if ((view == View.BREW || view == View.RECIPES) && selected < 0) {
            java.util.Map<Item,Integer> stock = new java.util.HashMap<>();
            for (int i=0;i<StandStorage.INPUTS;i++) {
                ItemStack stack=last.get(i);
                if (!stack.isEmpty()) stock.merge(stack.getItem(),stack.getCount(),Integer::sum);
            }
            Map<String,java.util.NavigableMap<Integer,DrinkableFormula>> eligible=new java.util.HashMap<>();
            java.util.List<DrinkableFormula> choices = new java.util.ArrayList<>();
            for (FormulaOptions group : view == View.RECIPES
                    ? FormulaCatalog.byEffect().getOrDefault(recipeEffect, java.util.Collections.emptyList()) : catalog) {
                if (view==View.BREW && group.first().form!=form) continue;
                java.util.NavigableMap<Integer,DrinkableFormula> levels=group.browseLevels(view==View.BREW ? stock : null);
                if (levels.isEmpty()) continue;
                DrinkableFormula lowest=levels.firstEntry().getValue();
                DrinkableFormula choice=levels.getOrDefault(chosenLevels.getOrDefault(group.id,lowest.level),lowest);
                eligible.put(group.id,levels);
                choices.add(choice);
            }
            pageCount=Math.max(1,(choices.size()+PAGE_SIZE-1)/PAGE_SIZE);
            page=Math.min(page,pageCount-1);
            data.setInteger("page",page);
            data.setInteger("pages",pageCount);
            NBTTagList rows = new NBTTagList();
            for (int i=page*PAGE_SIZE;i<Math.min(choices.size(),(page+1)*PAGE_SIZE);i++) {
                DrinkableFormula choice=choices.get(i);
                NBTTagCompound row=new NBTTagCompound();
                row.setString("id",choice.id);
                row.setString("name",choice.name);
                row.setInteger("form",choice.form);
                row.setTag("bottle",choice.bottle().writeToNBT(new NBTTagCompound()));
                java.util.NavigableMap<Integer,DrinkableFormula> levels=eligible.get(choice.id);
                listedLevels.put(choice.id,levels);
                row.setBoolean("lower",levels.lowerKey(choice.level)!=null);
                row.setBoolean("higher",levels.higherKey(choice.level)!=null);
                row.setBoolean("focused",choice.id.equals(focusedFormula));
                row.setTag("costs",costRows(choice,stock));
                if (view==View.RECIPES) row.setInteger("yield",choice.yield);
                rows.appendTag(row);
                listed.put(choice.id,choice);
            }
            data.setTag("rows",rows);
        }
        if (selected >= 0 && view == View.BREW) {
            DrinkableFormula formula = selectedBatch;
            BatchQuote quote = new BatchQuote(formula,last,StandStorage.INPUTS);
            data.setString("id",formula.id);
            data.setString("name",formula.name);
            data.setTag("bottle",formula.bottle().writeToNBT(new NBTTagCompound()));
            data.setInteger("yield",formula.yield);
            data.setInteger("room",quote.outputRoom);
            data.setBoolean("ready",quote.canBrew(formula));
            data.setTag("costs",costRows(formula,quote.available));
        }
        if (data.hasKey("ready")) {
            LOG.debug("Preview player={} window={} stand={} formula={} ticket={} ready={} costs={} output={}",
                    owner.getName(), windowId, stand.getPos(), data.getString("id"), data.getLong("ticket"),
                    data.getBoolean("ready"), data.getTag("costs"), bottles);
        }
        BrewChannel.CHANNEL.sendTo(new BrewChannel.Preview(windowId,data),(EntityPlayerMP)owner);
    }

    private static NBTTagList costRows(DrinkableFormula formula, Map<Item,Integer> stock) {
        NBTTagList costs = new NBTTagList();
        for (Map.Entry<Item,Integer> row : formula.cost.entrySet()) {
            NBTTagCompound cost = new NBTTagCompound();
            cost.setString("item",row.getKey().getRegistryName().toString());
            cost.setInteger("need",row.getValue());
            cost.setInteger("have",stock.getOrDefault(row.getKey(),0));
            costs.appendTag(cost);
        }
        return costs;
    }

    public void request(EntityPlayerMP player, BrewChannel.Request msg) {
        if (msg.action == 0) {
            LOG.debug("Confirm player={} window={} stand={} formula={} ticket={}",
                    player.getName(), msg.window, stand.getPos(), msg.id, msg.ticket);
        }
        if ((player.isSpectator() && msg.action == 0) || windowId != msg.window || player.openContainer != this || player != owner || !canInteractWith(player)) return;
        if (msg.action >= 16 && msg.action <= 16 + NEXT) {
            enchantItem(player, msg.action - 16);
            detectAndSendChanges();
            return;
        }
        List<FormulaOptions> catalog = FormulaCatalog.current();
        detectAndSendChanges();
        if (catalog.isEmpty()) return;
        if (msg.action == 4 && view == View.RECIPES && selected < 0 && recipeEffect.isEmpty()
                && FormulaCatalog.byEffect().containsKey(msg.id) && ticket.consume(msg.ticket)) {
            recipeEffect=msg.id;
            page=0;
        } else if (msg.action == 1 && view == View.BREW && selected < 0 && listed.containsKey(msg.id) && ticket.consume(msg.ticket)) {
            for (int i=0;i<catalog.size();i++) if (catalog.get(i).id.equals(msg.id)) { selected=i; selectedBatch=listed.get(msg.id); focusedFormula=msg.id; chosenLevels.put(msg.id,selectedBatch.level); break; }
        } else if ((msg.action==2 || msg.action==5) && selected<0 && listed.containsKey(msg.id) && ticket.consume(msg.ticket)) {
            java.util.NavigableMap<Integer,DrinkableFormula> levels=listedLevels.get(msg.id);
            int current=listed.get(msg.id).level;
            Integer next=msg.action==2 ? levels.higherKey(current) : levels.lowerKey(current);
            if (next!=null) {
                focusedFormula=msg.id;
                chosenLevels.put(msg.id,next);
            }
        } else if (msg.action == 0 && view == View.BREW && selected >= 0
                && catalog.get(selected).id.equals(msg.id) && ticket.consume(msg.ticket)) {
            if (((AlchemyStand)stand).alchemyBrew(selectedBatch)) {
                LOG.debug("Committed player={} stand={} formula={} yield={}", player.getName(), stand.getPos(),
                        selectedBatch.id, selectedBatch.yield);
                stand.getWorld().playSound(null,stand.getPos(),net.minecraft.init.SoundEvents.BLOCK_BREWING_STAND_BREW,
                        net.minecraft.util.SoundCategory.BLOCKS,1.0F,1.0F);
            }
        } else return;

        refresh=true;
        detectAndSendChanges();
    }

    public View view() {
        return view;
    }

    @Override public boolean enchantItem(EntityPlayer player, int id) {
        if (!canInteractWith(player)) return false;
        if (id >= 0 && id < View.values().length) {
            view = View.values()[id];
            recipeEffect="";
            selected = -1;
            page = 0;
        } else if (view == View.BREW && id >= FORM_FIRST && id < FORM_FIRST+3) {
            form=id-FORM_FIRST;
            selected=-1;
            page=0;
        } else if (view == View.BREW || view == View.RECIPES) {
            if (id == BACK) {
                if (selected < 0) { recipeEffect=""; page=0; }
                selected=-1;
            }
            else if (id == PREVIOUS) page=Math.max(0,page-1);
            else if (id == NEXT) page=Math.min(pageCount-1,page+1);
            else return false;
        } else return false;
        refresh=true;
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
        for (int i = 0; i < StandLayout.OUTPUTS; ++i) {
            addSlotToContainer(new Slot(stand, StandLayout.INPUTS+i, 8+18*(i%StandLayout.COLUMNS), 18+18*(i/StandLayout.COLUMNS)) {
                @Override public boolean isEnabled() { return view == View.OUTPUT; }
                @Override public boolean canTakeStack(EntityPlayer player) { return view == View.OUTPUT; }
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
        if (index >= StandStorage.INPUTS && index < StandStorage.SLOTS && view != View.OUTPUT) return ItemStack.EMPTY;
        return super.slotClick(index, button, action, player);
    }

    @Override public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        if (!canInteractWith(player) || player.isSpectator() || index < 0 || index >= inventorySlots.size() || (index < StandStorage.INPUTS && view != View.ITEMS)
                || (index >= StandStorage.INPUTS && index < StandStorage.SLOTS && view != View.OUTPUT)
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
