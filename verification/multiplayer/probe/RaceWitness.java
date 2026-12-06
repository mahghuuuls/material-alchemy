package verification.race;

import com.mahghuuuls.materialalchemy.container.ItemsContainer;
import com.mahghuuuls.materialalchemy.network.BrewChannel;
import net.minecraft.command.*;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;

/** Dedicated fixture only. Holds one real click until a different connected player clicks. */
@Mod(modid="racewitness", name="Alchemy race witness", version="1", acceptableRemoteVersions="*")
public final class RaceWitness {
    private static final BlockPos STAND = new BlockPos(10, 4, 12);
    private static long deadline;
    private static Runnable first;
    private static EntityPlayerMP firstPlayer;

    private static void reset() {
        deadline = 0;
        first = null;
        firstPlayer = null;
    }

    @Mod.EventHandler public void stop(FMLServerStoppedEvent event) { reset(); }

    @Mod.EventHandler public void start(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandBase() {
            public String getName() { return "racewitness"; }
            public String getUsage(ICommandSender sender) { return "racewitness arm|snapshot"; }
            public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                if (args.length == 1 && args[0].equals("snapshot")) {
                    TileEntity tile = server.getWorld(0).getTileEntity(STAND);
                    if (tile == null) throw new CommandException("Fixture stand is missing");
                    System.out.println("RACE stand=" + tile.writeToNBT(new NBTTagCompound()));
                } else if (args.length == 1 && args[0].equals("arm")) {
                    reset();
                    deadline = System.nanoTime() + 300_000_000_000L;
                    System.out.println("RACE armed");
                } else throw new WrongUsageException(getUsage(sender));
            }
        });
    }

    public static boolean schedule(ItemsContainer container, EntityPlayerMP player, BrewChannel.Request msg) {
        if (deadline == 0 || msg.action != 0 || !"race:fire_resistance".equals(msg.id)) return false;
        if (System.nanoTime() > deadline) {
            reset();
            System.out.println("RACE expired; discard run");
            return false;
        }
        if (container != player.openContainer || player.dimension != 0 ||
                ((net.minecraft.inventory.Container)container).getSlot(0).inventory != player.world.getTileEntity(STAND)) return false;
        System.out.println("RACE arrival player=" + player.getName() + " uuid=" + player.getUniqueID()
                + " window=" + msg.window + " ticket=" + msg.ticket);
        if (first == null) {
            firstPlayer = player;
            first = () -> container.request(player, msg);
            return true;
        }
        if (firstPlayer == player) return true;
        Runnable resume = first;
        reset();
        resume.run();
        // The second real request continues into the unmodified production method.
        return false;
    }
}
