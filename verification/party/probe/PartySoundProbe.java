package verification.party;

import net.minecraftforge.client.event.sound.PlaySoundSourceEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid="alchemypartyprobe",value=Side.CLIENT)
public final class PartySoundProbe {
    @SubscribeEvent public static void played(PlaySoundSourceEvent event) {
        if ("block.brewing_stand.brew".equals(event.getName())) {
            System.out.println("PARTY_COMPLETION_SOUND " + event.getSound().getSound().getSoundLocation());
        }
    }
}
