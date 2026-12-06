package verification.race.mixin;

import com.mahghuuuls.materialalchemy.container.ItemsContainer;
import com.mahghuuuls.materialalchemy.network.BrewChannel;
import net.minecraft.entity.player.EntityPlayerMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import verification.race.RaceWitness;

@Mixin(value = ItemsContainer.class, remap = false)
public abstract class RaceScheduleMixin {
    @Inject(method = "request", at = @At("HEAD"), cancellable = true, remap = false)
    private void raceSchedule(EntityPlayerMP player, BrewChannel.Request request, CallbackInfo callback) {
        if (RaceWitness.schedule((ItemsContainer)(Object)this, player, request)) callback.cancel();
    }
}
