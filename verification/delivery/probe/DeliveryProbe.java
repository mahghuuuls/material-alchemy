package verification.delivery;

import java.util.*;
import net.minecraft.command.*;
import net.minecraft.entity.*;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.*;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraft.util.EnumHand;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.PotionEvent;
import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.registries.*;
import org.apache.logging.log4j.LogManager;

@Mod(modid="deliveryprobe",name="Alchemy delivery measurement",version="1")
@Mod.EventBusSubscriber
public final class DeliveryProbe {
    private static final BlockPos CHEST=new BlockPos(14,4,12);
    private static Trial trial;

    @SubscribeEvent public static void highId(RegistryEvent.Register<Potion> e) throws Exception {
        if (!Loader.isModLoaded("jeid")) return;
        Potion witness=new Potion(false,0x6699aa) {}.setPotionName("High ID witness");
        witness.setRegistryName("deliveryprobe","high");
        // Forge's allocator accepts a requested free numeric ID during registry setup.
        java.lang.reflect.Method add=e.getRegistry().getClass().getDeclaredMethod("add",int.class,IForgeRegistryEntry.class);
        add.setAccessible(true);
        add.invoke(e.getRegistry(),300,witness);
        log("REGISTER "+witness.getRegistryName()+" id="+Potion.getIdFromPotion(witness));
    }

    @Mod.EventHandler public void start(FMLServerStartingEvent e) { e.registerServerCommand(new Check()); }
    static void log(String s) { LogManager.getLogger("deliveryprobe").info("DELIVERY "+s); }
    static void require(boolean ok,String message) throws CommandException { if (!ok) throw new CommandException(message); }

    private static class Trial {
        EntityPlayerMP player;
        EntityCow neighbor;
        Potion effect;
        int form,level,expectedTicks,playerHits,nearHits;
        int firstTicks,nearTicks,firstAmp;
        float healing,nearHeal;
        double distance;
        boolean direct, launched;
        String key;
    }
    @SubscribeEvent public static void launch(EntityJoinWorldEvent e) {
        if (trial==null || e.getWorld().isRemote || !(e.getEntity() instanceof EntityPotion)) return;
        EntityPotion shot=(EntityPotion)e.getEntity();
        if (shot.getThrower()!=trial.player) return;
        trial.launched=true;
        // Aim the actual player-thrown projectile back at a reproducible direct-hit target.
        shot.setPosition(27.5,5.15,12.5);
        shot.motionX=0.75;shot.motionY=0;shot.motionZ=0;
    }
    @SubscribeEvent public static void impact(ProjectileImpactEvent e) {
        if (trial==null || e.getEntity().world.isRemote || !(e.getEntity() instanceof EntityPotion)) return;
        trial.direct=e.getRayTraceResult().entityHit==trial.player;
        trial.distance=e.getEntity().getDistance(trial.neighbor);
        log("IMPACT "+trial.key+" direct="+trial.direct+" neighborDistance="+trial.distance);
    }
    @SubscribeEvent public static void granted(PotionEvent.PotionAddedEvent e) {
        if (trial==null || e.getEntityLiving().world.isRemote || e.getPotionEffect().getPotion()!=trial.effect) return;
        PotionEffect received=e.getPotionEffect();
        if (e.getEntityLiving()==trial.player) {
            if (trial.playerHits++==0) { trial.firstTicks=received.getDuration(); trial.firstAmp=received.getAmplifier(); }
        } else if (e.getEntityLiving()==trial.neighbor && trial.nearHits++==0) trial.nearTicks=received.getDuration();
    }
    @SubscribeEvent public static void healed(LivingHealEvent e) {
        if (trial==null || e.getEntityLiving().world.isRemote || !trial.effect.isInstant()) return;
        if (e.getEntityLiving()==trial.player) { trial.playerHits++; trial.healing+=e.getAmount(); }
        if (e.getEntityLiving()==trial.neighbor) { trial.nearHits++; trial.nearHeal+=e.getAmount(); }
    }

    public static final class Check extends CommandBase {
        public String getName(){return "deliverycheck";}
        public String getUsage(ICommandSender s){return "deliverycheck store|apply|verify|after";}
        @Override public void execute(MinecraftServer server,ICommandSender sender,String[] a) throws CommandException {
            EntityPlayerMP player=getCommandSenderAsPlayer(sender);
            WorldServer world=player.getServerWorld();
            if (a[0].equals("store")) {
                if (!(world.getTileEntity(CHEST) instanceof TileEntityChest)) world.setBlockState(CHEST,Blocks.CHEST.getDefaultState());
                TileEntityChest chest=(TileEntityChest)world.getTileEntity(CHEST);
                for(int i=0;i<player.inventory.getSizeInventory();i++) {
                    ItemStack stack=player.inventory.getStackInSlot(i);
                    if(stack.getSubCompound("materialalchemy")==null) continue;
                    List<PotionEffect> effects=PotionUtils.getEffectsFromStack(stack);
                    require(effects.size()==1 && effects.get(0).getPotion().getRegistryName().toString().equals(a[2]),"wrong stored effect");
                    require(chest.getStackInSlot(Integer.parseInt(a[1])).isEmpty(),"occupied measurement slot");
                    chest.setInventorySlotContents(Integer.parseInt(a[1]),player.inventory.removeStackFromSlot(i));
                    chest.markDirty();log("STORED "+a[1]+" stack="+stack.writeToNBT(new NBTTagCompound()));return;
                }
                throw new CommandException("no collected bottle");
            }
            if (a[0].equals("apply")) {
                TileEntityChest chest=(TileEntityChest)world.getTileEntity(CHEST);
                ItemStack stack=chest.removeStackFromSlot(Integer.parseInt(a[1]));chest.markDirty();
                require(!stack.isEmpty(),"missing persisted bottle "+a[1]);
                List<PotionEffect> decoded=PotionUtils.getEffectsFromStack(stack);
                require(decoded.size()==1,"bottle effect count");
                Trial t=new Trial();t.player=player;t.effect=decoded.get(0).getPotion();
                t.form=stack.getItem()==Items.POTIONITEM?0:stack.getItem()==Items.SPLASH_POTION?1:2;
                t.level=Integer.parseInt(a[4]);t.expectedTicks=Integer.parseInt(a[5]);t.key=a[2]+"/"+a[3];
                require(t.effect.getRegistryName().toString().equals(a[2]) && t.form==Integer.parseInt(a[3])
                    && decoded.get(0).getAmplifier()==t.level-1,"bottle identity mismatch");
                if(a[2].equals("deliveryprobe:high")) require(Potion.getIdFromPotion(t.effect)>255,"expected a high registry ID");
                if(!t.effect.isInstant()) require(decoded.get(0).getDuration()==t.expectedTicks,"saved duration mismatch");
                player.clearActivePotions();player.setPositionAndUpdate(30.5,4,12.5);
                player.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(200);
                player.setHealth(10);player.setFire(0);player.extinguish();
                t.neighbor=new EntityCow(world);t.neighbor.setNoAI(true);
                t.neighbor.setPosition(30.5,4,14.5);
                t.neighbor.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(200);
                t.neighbor.setHealth(10);world.spawnEntity(t.neighbor);trial=t;
                log("PERSISTED "+t.key+" registryId="+Potion.getIdFromPotion(t.effect)+" tag="+stack.writeToNBT(new NBTTagCompound()));
                player.setHeldItem(EnumHand.MAIN_HAND,stack);
                player.inventoryContainer.detectAndSendChanges();
                return;
            }
            require(trial!=null,"no ongoing trial");
            Trial t=trial;
            if (a[0].equals("verify")) {
                require(t.playerHits>0,"player received no application for "+t.key);
                if(t.form!=0) require(t.launched && t.direct,"player-thrown projectile missed direct target");
                if(t.effect.isInstant()) {
                    float strength=t.form==2 ? 0.5f : 1f;
                    int per=(int)(strength*(4<<(t.level-1))+0.5);
                    require(t.healing==per*t.playerHits && player.getHealth()==10+t.healing,"unexpected healing "+t.healing+" health="+player.getHealth());
                    if(t.form==1) require(t.nearHeal>0 && t.nearHeal<t.healing,"no splash healing falloff");
                } else {
                    require(t.firstTicks==t.expectedTicks && t.firstAmp==t.level-1,"first application "+t.firstTicks+" amp "+t.firstAmp);
                    PotionEffect active=player.getActivePotionEffect(t.effect);
                    if(t.expectedTicks>90) require(active!=null && active.getDuration()>=t.expectedTicks-90 && active.getDuration()<=t.expectedTicks,"wrong player effect after elapsed ticks");
                    if(t.form==1) {
                        int attenuated=(int)((1-t.distance/4)*t.expectedTicks+0.5);
                        require(t.nearTicks==(attenuated>20 ? attenuated : 0),"nearby duration "+t.nearTicks+" at "+t.distance);
                    }
                }
                if(t.form==2) {
                    List<EntityAreaEffectCloud> clouds=world.getEntitiesWithinAABB(EntityAreaEffectCloud.class,player.getEntityBoundingBox().grow(5));
                    require(clouds.size()==1 && t.playerHits>=2,"cloud did not reapply: hits="+t.playerHits+" clouds="+clouds.size());
                    EntityAreaEffectCloud cloud=clouds.get(0);
                    log("CLOUD "+t.key+" lifetime="+cloud.getDuration()+" age="+cloud.ticksExisted+" firstApplication="+t.firstTicks+" applications="+t.playerHits);
                    cloud.setDead();
                }
                log("VERIFIED "+t.key+" hits="+t.playerHits+" amplifier="+t.firstAmp+" firstTicks="+t.firstTicks+" nearTicks="+t.nearTicks+" health="+player.getHealth()+" healing="+t.healing+" nearHeal="+t.nearHeal);
                return;
            }
            if(a[0].equals("after")){
                if(t.form==2 && !t.effect.isInstant() && t.expectedTicks>90) require(player.isPotionActive(t.effect),"effect ended with removed cloud");
                log("FINISHED "+t.key);t.neighbor.setDead();trial=null;player.clearActivePotions();return;
            }
            throw new CommandException("unknown operation");
        }
    }
}
