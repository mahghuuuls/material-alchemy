package verification.delivery;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.EnumHand;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionUtils;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid="deliveryprobe",value=Side.CLIENT)
public final class ClientWitness {
    private static String previous="";
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void hover(ItemTooltipEvent e){
        ItemStack s=e.getItemStack();
        if(s.getSubCompound("materialalchemy")==null)return;
        String text=s.getItem()+" "+e.getToolTip().toString();
        if(!text.equals(previous)){DeliveryProbe.log("CLIENT_TOOLTIP "+text); previous=text;}
    }
    private static boolean held;
    private static final Set<String> seen=new HashSet<>();
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        if(e.phase!=TickEvent.Phase.END)return;
        if(Minecraft.getMinecraft().player==null){seen.clear();return;}
        Minecraft mc=Minecraft.getMinecraft();
        boolean testing=mc.currentScreen==null && Math.abs(mc.player.posX-30.5)<0.2
                && !mc.player.capabilities.isCreativeMode
                && mc.player.getHeldItemMainhand().getSubCompound("materialalchemy")!=null;
        if(testing && !held) {
            held=true;
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindUseItem.getKeyCode(),true);
            mc.playerController.processRightClick(mc.player,mc.world,EnumHand.MAIN_HAND);
            DeliveryProbe.log("CLIENT_RIGHT_CLICK");
        } else if(!testing && held){
            held=false;
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindUseItem.getKeyCode(),false);
        }
        Set<String> active=new HashSet<>();
        for(PotionEffect effect:Minecraft.getMinecraft().player.getActivePotionEffects()){
            String key=effect.getPotion().getRegistryName()+" amp="+effect.getAmplifier();
            active.add(key);
            if(!seen.contains(key))DeliveryProbe.log("CLIENT_EFFECT "+key+" remaining="+effect.getDuration());
        }
        seen.clear();seen.addAll(active);
    }
}
