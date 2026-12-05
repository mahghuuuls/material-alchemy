package verification.automation;

import com.mahghuuuls.materialalchemy.catalog.*;
import com.mahghuuuls.materialalchemy.stand.AlchemyStand;
import java.io.*;
import java.util.*;
import net.minecraft.command.*;
import net.minecraft.block.BlockHopper;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.*;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.potion.PotionUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.*;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.items.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import org.apache.logging.log4j.LogManager;

@Mod(modid="stockprobe",name="Alchemy stock measurements",version="1")
@Mod.EventBusSubscriber
public final class StockProbe extends CommandBase {
    private static final BlockPos POS=new BlockPos(1028,100,1028);
    private static final BlockPos FEED=POS.up(), DRAIN=POS.down();
    private static boolean armed;
    private static IItemHandler retained;
    private static DrinkableFormula formula(int yield) {
        return FormulaCatalog.current().stream().map(FormulaOptions::first).filter(f -> f.yield==yield).findFirst().get();
    }
    @Mod.Instance("stockprobe") public static StockProbe instance;
    @Mod.EventHandler public void init(net.minecraftforge.fml.common.event.FMLInitializationEvent event) {
        net.minecraftforge.common.ForgeChunkManager.setForcedChunkLoadingCallback(this, (tickets, world) ->
            tickets.forEach(net.minecraftforge.common.ForgeChunkManager::releaseTicket));
    }
    @Mod.EventHandler public void start(FMLServerStartingEvent e) {e.registerServerCommand(this);}
    public String getName(){return "stockcheck";}
    public String getUsage(ICommandSender s){return "stockcheck seed|brew|freeze|reload|restart|break";}
    private static void check(boolean b,String s){if(!b) throw new IllegalStateException(s);}
    static void log(String s){LogManager.getLogger("stockprobe").info("STOCK "+s);}
    private static IInventory inv(WorldServer w,BlockPos pos){return (IInventory)w.getTileEntity(pos);}
    private static NBTTagCompound snapshot(WorldServer w){
        NBTTagCompound result=new NBTTagCompound();
        for(BlockPos pos:Arrays.asList(POS,FEED,DRAIN)){
            IInventory inv=inv(w,pos);
            NBTTagList slots=new NBTTagList();
            for(int i=0;i<inv.getSizeInventory();i++) slots.appendTag(inv.getStackInSlot(i).isEmpty() ? new NBTTagCompound() : inv.getStackInSlot(i).writeToNBT(new NBTTagCompound()));
            result.setTag(pos.toString(),slots);
        }
        return result;
    }
    private static File file(WorldServer w){return new File(w.getSaveHandler().getWorldDirectory(),"stock-expect.nbt");}
    private static void compare(WorldServer w) throws IOException{
        check(CompressedStreamTools.read(file(w)).equals(snapshot(w)),"slot, count or tag changed");
    }
    private static ItemStack marked(int n,int slot){
        ItemStack s=new ItemStack(Items.DYE,n,slot%16);
        s.setStackDisplayName("Sample "+slot);
        s.getTagCompound().setIntArray("SampleData",new int[]{slot,2,5});return s;
    }
    @SubscribeEvent public static void settled(net.minecraftforge.fml.common.gameevent.TickEvent.WorldTickEvent event) {
        if(event.phase==net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END && event.world instanceof WorldServer)
            PartnerChecks.afterTicks((WorldServer)event.world);
    }
    @SubscribeEvent public static void logout(PlayerLoggedOutEvent e) throws IOException{
        if(armed && !e.player.world.isRemote){compare((WorldServer)e.player.world);log("disconnect PASS");}
    }
    public void execute(MinecraftServer server,ICommandSender sender,String[] args) throws CommandException {
        WorldServer w=server.getWorld(0);
        try {run(w,args[0]);log(args[0]+" PASS");}
        catch(Exception ex){LogManager.getLogger("stockprobe").error("Stock assertion failed",ex);throw new CommandException(ex.toString());}
    }
    private static void run(WorldServer w,String phase) throws Exception {
        if(phase.equals("seed")){
            w.setBlockState(DRAIN,Blocks.HOPPER.getDefaultState().withProperty(BlockHopper.FACING,EnumFacing.EAST));
            w.setBlockState(POS,Blocks.BREWING_STAND.getDefaultState());
            w.setBlockState(FEED,Blocks.HOPPER.getDefaultState());
            IInventory h=inv(w,FEED);h.setInventorySlotContents(0,new ItemStack(Items.GLASS_BOTTLE,3));
            h.setInventorySlotContents(1,new ItemStack(Items.MAGMA_CREAM));h.setInventorySlotContents(2,marked(1,121));h.markDirty();return;
        }
        if(phase.equals("brew")){
            IInventory s=inv(w,POS);check(s.getSizeInventory()==108 && inv(w,FEED).isEmpty() && inv(w,DRAIN).isEmpty(),"hopper path");
            check(s.getStackInSlot(0).getCount()==3 && s.getStackInSlot(0).getItem()==Items.GLASS_BOTTLE && s.getStackInSlot(1).getItem()==Items.MAGMA_CREAM,"ingredient count");
            check(ItemStack.areItemStacksEqual(s.getStackInSlot(2),marked(1,121)),"non-ingredient hopper stock");
            s.removeStackFromSlot(2);
            DrinkableFormula f=formula(3);
            for(int i=54;i<106;i++)s.setInventorySlotContents(i,marked(3,i));
            NBTTagCompound before=snapshot(w);
            check(!((AlchemyStand)s).alchemyBrew(f) && before.equals(snapshot(w)),"two spaces accepted or mutated");
            s.removeStackFromSlot(105);
            check(((AlchemyStand)s).alchemyBrew(f) && !((AlchemyStand)s).alchemyBrew(f),"one commit");
            for(int i=54;i<105;i++)s.removeStackFromSlot(i);
            check(s.getStackInSlot(0).isEmpty() && s.getStackInSlot(1).isEmpty(),"cost not consumed");
            return;
        }
        if(phase.equals("freeze")){
            IInventory s=inv(w,POS),d=inv(w,DRAIN);
            int total=0;
            for(int i=0;i<d.getSizeInventory();i++){ItemStack b=d.getStackInSlot(i);if(b.isEmpty())continue;
                check(ItemStack.areItemStackTagsEqual(b,formula(3).bottle()) && b.getItem()==Items.POTIONITEM,"wrong collection");total+=b.getCount();}
            check(total==3 && s.isEmpty(),"collected "+total);
            w.setBlockState(DRAIN.east().up(),Blocks.REDSTONE_BLOCK.getDefaultState());
            w.setBlockState(FEED.east(),Blocks.REDSTONE_BLOCK.getDefaultState());
            w.setBlockState(DRAIN.west(),Blocks.REDSTONE_BLOCK.getDefaultState());
            for(int i=0;i<108;i++)s.setInventorySlotContents(i,i==107?formula(3).bottle():marked(i%31+1,i));
            s.markDirty();inv(w,FEED).setInventorySlotContents(4,marked(17,121));inv(w,FEED).markDirty();
            CompressedStreamTools.write(snapshot(w),file(w));
            retained=w.getTileEntity(POS).getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,EnumFacing.DOWN);
            armed=true;return;
        }
        if(phase.equals("reload")){
            compare(w); TileEntity old=w.getTileEntity(POS);
            Chunk chunk=w.getChunk(POS);
            w.getChunkProvider().queueUnload(chunk); for(int i=0;i<20;i++) w.getChunkProvider().tick();
            check(w.getChunkProvider().getLoadedChunk(POS.getX()>>4,POS.getZ()>>4)==null,"unload not observed");
            check(retained.getSlots()==0,"detached handler active"); compare(w);
            check(old!=w.getTileEntity(POS) && retained.getSlots()==0,"stale reference after reload");return;
        }
        if(phase.equals("restart")){check(!armed && retained==null,"same JVM");compare(w);return;}
        if(phase.equals("break")){
            NBTTagCompound hoppers = snapshot(w);
            Map<NBTTagCompound,Integer> expected=new HashMap<>(),actual=new HashMap<>();
            IInventory s=inv(w,POS);for(int i=0;i<108;i++)count(expected,s.getStackInSlot(i));
            w.destroyBlock(POS,false);
            for(EntityItem item:w.getEntitiesWithinAABB(EntityItem.class,new AxisAlignedBB(POS).grow(2)))count(actual,item.getItem());
            check(expected.equals(actual),"break contents");
            for (BlockPos pos : Arrays.asList(FEED, DRAIN)) {
                IInventory hopper = inv(w, pos);
                NBTTagList previous = hoppers.getTagList(pos.toString(), 10);
                for (int i = 0; i < hopper.getSizeInventory(); i++) {
                    ItemStack stack = hopper.getStackInSlot(i);
                    NBTTagCompound now = stack.isEmpty() ? new NBTTagCompound() : stack.writeToNBT(new NBTTagCompound());
                    check(previous.getCompoundTagAt(i).equals(now), "break changed hopper at " + pos + " slot " + i);
                }
            }
            return;
        }
        if(phase.equals("ten")){
            DrinkableFormula f=formula(10);int max=Math.min(new TileEntityBrewingStand().getInventoryStackLimit(),f.bottle().getMaxStackSize());
            w.setBlockState(POS,Blocks.BREWING_STAND.getDefaultState()); IInventory s=inv(w,POS);
            s.clear();s.setInventorySlotContents(1,new ItemStack(Items.GLASS_BOTTLE,10));s.setInventorySlotContents(2,new ItemStack(Items.MAGMA_CREAM));
            ItemStack partial=f.bottle();partial.setCount(Math.max(1,max-3));s.setInventorySlotContents(54,partial);
            ItemStack other=f.bottle();other.setStackDisplayName("Different");s.setInventorySlotContents(55,other);
            check(((AlchemyStand)s).alchemyBrew(f),"ten refused");
            int merged = Math.min(max, partial.getCount() + 10);
            check(s.getStackInSlot(54).getCount() == merged, "matching stack did not fill");
            int spill = partial.getCount() + 10 - merged;
            for (int slot = 56; slot < 108; slot++) {
                int expected = Math.min(max, spill);
                check(s.getStackInSlot(slot).getCount() == expected, "wrong spill count in slot " + slot);
                spill -= expected;
            }
            check(spill == 0, "incomplete spill");
            int total=0,used=0; for(int i=54;i<108;i++){ItemStack b=s.getStackInSlot(i);if(i==55 || b.isEmpty())continue;check(ItemStack.areItemStackTagsEqual(b,f.bottle()) && b.getCount()<=max,"bad stack");total+=b.getCount();used++;}
            check(total==partial.getCount()+10 && used==(total+max-1)/max && ItemStack.areItemStacksEqual(other,s.getStackInSlot(55)),"ten placement");for(int form=0;form<3;form++){ItemStack bottle=com.mahghuuuls.materialalchemy.potion.DrinkableBottle.make(MobEffects.FIRE_RESISTANCE,1,3600,form);log("form="+form+" itemLimit="+bottle.getMaxStackSize()+" inventoryLimit="+s.getInventoryStackLimit());}
            log("limit="+max+" matching bottles="+total+" matching slots="+used+" first="+s.getStackInSlot(54).getCount()+" spillFirst="+s.getStackInSlot(56).getCount());return;
        }
        switch (phase) {
            case "routes": routes(w);return;
            case "large": large(w);return;
            case "charm": case "extra": case "craft": PartnerChecks.foreign(w,phase);return;
            case "cauldron": PartnerChecks.cauldron(w);return;
            case "carry": PartnerChecks.carry(w);return;
            case "loot": PartnerChecks.loot(w);return;
            default: throw new IllegalArgumentException(phase);
        }
    }
    private static void routes(WorldServer w){
        BlockPos second=POS.east(4);
        w.setBlockState(second,Blocks.BREWING_STAND.getDefaultState());
        TileEntityBrewingStand tile=(TileEntityBrewingStand)w.getTileEntity(second);
        check(tile.isEmpty(),"stock shared between stands");
        ItemStack witness=marked(7,21);tile.setInventorySlotContents(107,witness.copy());
        java.util.List<EnumFacing> faces=new ArrayList<>(Arrays.asList(EnumFacing.values()));faces.add(null);
        Chunk chunk=w.getChunk(second);
        for(EnumFacing face:faces){
            IItemHandler h=tile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,face);
            check(h!=null && h.getSlots()==108,"missing handler "+face);
            chunk.setModified(false);
            check(h.insertItem(53,witness,true).isEmpty() && h.insertItem(54,witness,true).getCount()==7,"insert routing");
            check(h.extractItem(107,2,true).getCount()==2 && h.extractItem(53,1,true).isEmpty(),"extract routing");
            check(tile.getStackInSlot(53).isEmpty() && tile.getStackInSlot(107).getCount()==7 && !chunk.needsSaving(false),"simulation mutated stock");
            check(h.insertItem(53,witness.copy(),false).isEmpty() && chunk.needsSaving(false),"insert did not mark dirty");
            check(h.extractItem(53,1,false).isEmpty() && h.insertItem(107,witness,false).getCount()==7,"wrong route accepted");
            chunk.setModified(false);
            check(ItemStack.areItemStacksEqual(h.extractItem(107,7,false),witness) && chunk.needsSaving(false),"extract did not mark dirty");
            tile.removeStackFromSlot(53);tile.setInventorySlotContents(107,witness.copy());
        }
        tile.setLockCode(new net.minecraft.world.LockCode("stock key"));
        EntityPlayerMP player=net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(w);player.setPosition(second.getX(),second.getY(),second.getZ());
        net.minecraft.inventory.Container gui=new com.mahghuuuls.materialalchemy.container.ItemsContainer(player.inventory,tile);
        check(!gui.canInteractWith(player),"locked access");ItemStack key=new ItemStack(Items.STICK);key.setStackDisplayName("stock key");
        player.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND,key);check(gui.canInteractWith(player),"key denied");
        player.setPosition(0,0,0);check(!gui.canInteractWith(player),"distance bypass");
    }
    private static void large(WorldServer w){
        IInventory s=inv(w,POS);ItemStack stack=marked(513,22);
        check(stack.getMaxStackSize()>=513 && s.getInventoryStackLimit()>=513,"large fixture not active "+stack.getMaxStackSize()+"/"+s.getInventoryStackLimit());
        s.setInventorySlotContents(53,stack);s.markDirty();
        TileEntityBrewingStand tile=(TileEntityBrewingStand)s;
        NBTTagCompound raw=tile.writeToNBT(new NBTTagCompound());tile.readFromNBT(raw);
        check(ItemStack.areItemStacksEqual(s.getStackInSlot(53),stack),"large count lost");
    }
    private static void count(Map<NBTTagCompound,Integer> counts,ItemStack stack){
        if(stack.isEmpty())return;NBTTagCompound id=stack.writeToNBT(new NBTTagCompound());id.removeTag("Count");counts.merge(id,stack.getCount(),Integer::sum);
    }
}
