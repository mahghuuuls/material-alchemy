package verification.automation;

import com.mahghuuuls.materialalchemy.catalog.FormulaCatalog;
import java.util.List;
import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.*;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.*;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.loot.*;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

final class PartnerChecks {
    private static final BlockPos POS=new BlockPos(34,105,34);
    private static final String STATE="knightminer.inspirations.library.recipe.cauldron.ICauldronRecipe$CauldronState";
    static void check(boolean b,String message){if(!b)throw new IllegalStateException(message);}
    private static WorldServer observedWorld;
    private static long finishTick;
    private static String partner;
    private static NBTTagCompound initialItems;
    private static net.minecraft.inventory.IInventory feeder;
    private static ItemStack expectedInput, expectedReagent;
    private static net.minecraftforge.common.ForgeChunkManager.Ticket ticket;
    private static final BlockPos FURNACE=POS.east(3);
    static void afterTicks(WorldServer world){
        if(world!=observedWorld)return;
        TileEntityBrewingStand stand=(TileEntityBrewingStand)world.getTileEntity(POS);
        if(feeder!=null){
            if(!feeder.isEmpty())return;
            feeder=null;
            for(int slot=0;slot<stand.getSizeInventory();slot++){
                ItemStack wanted=slot<3?expectedInput:slot==3?expectedReagent:ItemStack.EMPTY;
                if(!ItemStack.areItemStacksEqual(wanted,stand.getStackInSlot(slot))){
                    observedWorld=null;StockProbe.log("foreign hopper mismatch at "+slot);return;
                }
            }
            initialItems=stand.writeToNBT(new NBTTagCompound());
            StockProbe.log("foreign hopper delivered three awkward potions and "+expectedReagent.getItem().getRegistryName());
            finishTick=world.getTotalWorldTime()+450;
        }
        if(world.getTotalWorldTime()<finishTick)return;
        observedWorld=null;
        NBTTagCompound after=stand.writeToNBT(new NBTTagCompound());
        if(partner.equals("extra"))StockProbe.log("fire-only fuel charges="+stand.getField(1));
        net.minecraft.inventory.IInventory oven=(net.minecraft.inventory.IInventory)world.getTileEntity(FURNACE);
        ItemStack cooked=oven.getStackInSlot(2);
        boolean active=cooked.getItem()==Items.IRON_INGOT && cooked.getCount()>=2;
        StockProbe.log("same-chunk furnace ingots="+cooked.getCount());
        net.minecraftforge.common.ForgeChunkManager.releaseTicket(ticket);
        if(active && initialItems.equals(after) && world.getBlockState(POS.down()).getBlock()==Blocks.FIRE
                && (!partner.equals("extra") || stand.getField(1)>0))
            StockProbe.log("world ticks "+partner+" PASS");
        else StockProbe.log("world ticks "+partner+" FAILED "+after);
    }
    static void foreign(WorldServer w,String name){
        check(FormulaCatalog.current().isEmpty(),"expected empty catalog");
        PotionType type=name.equals("charm")?PotionTypes.MUNDANE:PotionTypes.AWKWARD;
        Item reagent=name.equals("charm")?Items.POISONOUS_POTATO:Items.DIAMOND;
        ItemStack input=PotionUtils.addPotionToItemStack(new ItemStack(Items.POTIONITEM),type);
        if(name.equals("extra")){
            for(Item item:ForgeRegistries.ITEMS){
                ItemStack out=BrewingRecipeRegistry.getOutput(input,new ItemStack(item));
                if(!out.isEmpty() && PotionUtils.getPotionFromItem(out).getRegistryName().getNamespace().equals("extraalchemy")){
                    reagent=item;break;
                }
            }
        }
        ItemStack ingredient=new ItemStack(reagent);
        ItemStack output=BrewingRecipeRegistry.getOutput(input,ingredient);
        check(!output.isEmpty(),"no control recipe for "+reagent);
        PotionType target=PotionUtils.getPotionFromItem(output);
        check(name.equals("extra")?target.getRegistryName().getNamespace().equals("extraalchemy"):
                target==(name.equals("charm")?PotionTypes.POISON:PotionTypes.HEALING),"wrong control "+target);
        w.setBlockState(POS.down(2),Blocks.NETHERRACK.getDefaultState());
        w.setBlockState(POS.down(),Blocks.FIRE.getDefaultState());
        w.setBlockState(POS,Blocks.BREWING_STAND.getDefaultState());
        TileEntityBrewingStand tile=(TileEntityBrewingStand)w.getTileEntity(POS);
        ticket=net.minecraftforge.common.ForgeChunkManager.requestTicket(StockProbe.instance,w,net.minecraftforge.common.ForgeChunkManager.Type.NORMAL);
        check(ticket!=null,"fixture ticket unavailable");
        net.minecraftforge.common.ForgeChunkManager.forceChunk(ticket,new ChunkPos(POS));
        w.setBlockState(FURNACE,Blocks.FURNACE.getDefaultState());
        net.minecraft.inventory.IInventory oven=(net.minecraft.inventory.IInventory)w.getTileEntity(FURNACE);
        oven.setInventorySlotContents(0,new ItemStack(Blocks.IRON_ORE,8));
        oven.setInventorySlotContents(1,new ItemStack(Items.COAL));
        observedWorld=w;partner=name;finishTick=w.getTotalWorldTime()+450;
        if(name.equals("extra")){
            check(tile.isEmpty(),"stand already occupied");
            w.setBlockState(POS.up(),Blocks.HOPPER.getDefaultState());
            feeder=(net.minecraft.inventory.IInventory)w.getTileEntity(POS.up());
            expectedInput=input.copy();expectedReagent=ingredient.copy();
            for(int i=0;i<3;i++)feeder.setInventorySlotContents(i,input.copy());
            feeder.setInventorySlotContents(3,ingredient.copy());
            feeder.markDirty();
        }else{
            tile.setInventorySlotContents(0,input.copy());tile.setInventorySlotContents(3,ingredient.copy());
            tile.setInventorySlotContents(4,new ItemStack(Items.BLAZE_POWDER));
            initialItems=tile.writeToNBT(new NBTTagCompound());
        }
        StockProbe.log("foreign "+name+" input="+type.getRegistryName()+" reagent="+reagent.getRegistryName()+" registry output="+target.getRegistryName());
    }
    static void cauldron(WorldServer w) throws Exception {
        w.setBlockState(POS.down(2),Blocks.NETHERRACK.getDefaultState());
        w.setBlockState(POS,Blocks.CAULDRON.getDefaultState());
        Object tile=w.getTileEntity(POS);
        tile.getClass().getMethod("setFluidLevel",int.class).invoke(tile,2);
        Object initial=Class.forName(STATE).getMethod("potion",PotionType.class).invoke(null,PotionTypes.AWKWARD);
        tile.getClass().getMethod("setState",Class.forName(STATE),boolean.class).invoke(tile,initial,true);
        w.setBlockState(POS.down(),Blocks.FIRE.getDefaultState());
        IBlockState state=w.getBlockState(POS);
        EntityItem ingredient=new EntityItem(w,POS.getX()+0.5,POS.getY()+0.3,POS.getZ()+0.5,new ItemStack(Items.MAGMA_CREAM));
        state.getBlock().onEntityCollision(w,POS,state.getBlock().getActualState(state,w,POS),ingredient);
        Object result=tile.getClass().getMethod("getState").invoke(tile);
        check(Class.forName(STATE).getMethod("getPotion").invoke(result)==PotionTypes.FIRE_RESISTANCE,"cauldron state "+result+" block "+state);
    }
    static void loot(WorldServer w){
        LootTable table=w.getLootTableManager().getLootTableFromLocation(new ResourceLocation("stockprobe","potion"));
        List<ItemStack> loot=table.generateLootForPools(new Random(7),new LootContext.Builder(w).build());
        check(loot.size()==1 && PotionUtils.getPotionFromItem(loot.get(0))==PotionTypes.FIRE_RESISTANCE,"loot result");
    }
    static void carry(WorldServer w) throws Exception {
        EntityPlayerMP player=w.getMinecraftServer().getPlayerList().getPlayers().get(0);
        player.setPositionAndUpdate(POS.getX(),POS.getY(),POS.getZ()+1);
        player.setHeldItem(EnumHand.MAIN_HAND,ItemStack.EMPTY);player.setHeldItem(EnumHand.OFF_HAND,ItemStack.EMPTY);
        player.getEntityData().setBoolean("carryOnKeyPressed",true);
        w.setBlockState(POS,Blocks.BREWING_STAND.getDefaultState());
        TileEntityBrewingStand stand=(TileEntityBrewingStand)w.getTileEntity(POS);
        ItemStack sample=new ItemStack(Items.DYE,17,4);sample.setStackDisplayName("carry sentinel");
        stand.setInventorySlotContents(53,sample);
        stand.setInventorySlotContents(107,PotionUtils.addPotionToItemStack(new ItemStack(Items.POTIONITEM),PotionTypes.LONG_FIRE_RESISTANCE));
        NBTTagCompound before=stand.writeToNBT(new NBTTagCompound());
        Vec3d hit=new Vec3d(POS).add(0.5,0.5,0.5);
        net.minecraftforge.common.ForgeHooks.onRightClickBlock(player,EnumHand.MAIN_HAND,POS,EnumFacing.UP,hit);
        ItemStack carried=player.getHeldItemMainhand();
        check(w.isAirBlock(POS) && !carried.isEmpty(),"pickup failed");
        BlockPos next=POS.east();w.setBlockState(next.down(),Blocks.STONE.getDefaultState());
        carried.onItemUse(player,w,next.down(),EnumHand.MAIN_HAND,EnumFacing.UP,.5f,1f,.5f);
        check(w.getBlockState(next).getBlock()==Blocks.BREWING_STAND,"placement failed");
        NBTTagCompound after=w.getTileEntity(next).writeToNBT(new NBTTagCompound());
        check(before.getTag("Items").equals(after.getTag("Items")),"relocated items changed");
        check(w.getEntitiesWithinAABB(EntityItem.class,new AxisAlignedBB(POS).grow(3)).isEmpty(),"pickup duplicated items");
    }
}
