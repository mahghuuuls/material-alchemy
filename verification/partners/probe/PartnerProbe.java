package verification.partners;

import com.mahghuuuls.materialalchemy.catalog.DrinkableFormula;
import com.mahghuuuls.materialalchemy.catalog.FormulaCatalog;
import com.mahghuuuls.materialalchemy.catalog.FormulaOptions;
import com.mahghuuuls.materialalchemy.stand.AlchemyStand;
import net.minecraft.command.*;
import net.minecraft.entity.EntityAreaEffectCloud;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.init.*;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.PotionEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod(modid="partnerprobe",name="Alchemy partner measurements",version="1")
@Mod.EventBusSubscriber
public final class PartnerProbe {
    private static EntityPlayerMP target;
    private static Potion effect;
    private static int applications, shots;
    private static String label;

    @SubscribeEvent public static void thrown(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityPotion)) return;
        EntityPotion shot=(EntityPotion)event.getEntity();
        if (target==null || shot.getThrower()!=target) return;
        shots++;
        shot.setPosition(target.posX-3,target.posY+1.15,target.posZ);
        shot.motionX=0.75;
        shot.motionY=0;
        shot.motionZ=0;
    }
    @SubscribeEvent public static void received(PotionEvent.PotionAddedEvent event) {
        if (event.getEntityLiving()==target && event.getPotionEffect().getPotion()==effect) applications++;
    }
    @Mod.EventHandler public void start(FMLServerStartingEvent event) {event.registerServerCommand(new Measure());}
    public static class Measure extends CommandBase {
        public String getName(){return "alchemytrial";}
        public String getUsage(ICommandSender s){return "alchemytrial reset|equip <formula> <label>|observe|damage";}
        public void execute(MinecraftServer server,ICommandSender sender,String[] args) throws CommandException {
            EntityPlayerMP p=getCommandSenderAsPlayer(sender);
            switch(args[0]){
                case "reset":
                    target=null;
                    p.clearActivePotions();
                    p.inventory.clear();
                    p.extinguish();
                    p.setHealth(20);
                    p.setPositionAndUpdate(30.5,4,12.5);
                    for(EntityAreaEffectCloud c:p.world.getEntitiesWithinAABB(EntityAreaEffectCloud.class,p.getEntityBoundingBox().grow(8))) c.setDead();
                    return;
                case "equip":
                    for(FormulaOptions group:FormulaCatalog.current()) {
                        if(!group.id.equals("trial:"+args[1])) continue;
                        DrinkableFormula f=group.first();
                        BlockPos pos=new BlockPos(27,4,15);
                        p.world.setBlockState(pos,Blocks.BREWING_STAND.getDefaultState());
                        TileEntityBrewingStand tile=(TileEntityBrewingStand)p.world.getTileEntity(pos);
                        AlchemyStand stand=(AlchemyStand)tile;
                        if(!stand.alchemyCanOpen()) throw new CommandException("unavailable stand");
                        for(java.util.Map.Entry<net.minecraft.item.Item,Integer> row:f.cost.entrySet()) {
                            int slot=row.getKey()==Items.GLASS_BOTTLE?0:1;
                            tile.setInventorySlotContents(slot,new ItemStack(row.getKey(),row.getValue()));
                        }
                        if(!stand.alchemyBrew(f)) throw new CommandException("stand rejected fixture");
                        ItemStack item=tile.removeStackFromSlot(54);
                        if(item.getSubCompound("materialalchemy")==null || item.getCount()!=1) throw new CommandException("bad output");
                        target=p; effect=f.effect; label=args[2]; applications=0; shots=0;
                        p.setHeldItem(EnumHand.MAIN_HAND,item);
                        p.inventoryContainer.detectAndSendChanges();
                        if(effect.isInstant()) p.setHealth(4);
                        System.out.println("ALCHEMY_EQUIP "+label+" "+item.writeToNBT(new NBTTagCompound()));
                        return;
                    }
                    throw new CommandException("unknown formula "+args[1]);
                case "damage":
                    for(DamageSource src:new DamageSource[]{DamageSource.IN_FIRE, DamageSource.LAVA}) {
                        p.setHealth(20); p.hurtResistantTime=0;
                        p.attackEntityFrom(src,10);
                        System.out.println("ALCHEMY_DAMAGE "+label+" "+src.getDamageType()+" loss="+(20-p.getHealth()));
                    }
                    return;
                case "observe":
                    ItemStack hand=p.getHeldItemMainhand();
                    PotionEffect active=p.getActivePotionEffect(effect);
                    int clouds=p.world.getEntitiesWithinAABB(EntityAreaEffectCloud.class,p.getEntityBoundingBox().grow(8)).size();
                    System.out.println("ALCHEMY_OBSERVE "+label+" held="+(hand.isEmpty()?"empty":hand.getItem().getRegistryName())+" count="+hand.getCount()
                            +" amplifier="+(active==null?-1:active.getAmplifier())+" health="+p.getHealth()+" shots="+shots+" applications="+applications+" clouds="+clouds);
                    return;
                default: throw new WrongUsageException(getUsage(sender));
            }
        }
    }
}
