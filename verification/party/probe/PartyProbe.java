package verification.party;

import com.mahghuuuls.materialalchemy.container.ItemsContainer;
import com.mahghuuuls.materialalchemy.network.BrewChannel;
import com.mahghuuuls.materialalchemy.network.PreviewTicket;
import java.lang.reflect.Field;
import net.minecraft.command.*;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.ClickType;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LockCode;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;

@Mod(modid="alchemypartyprobe",name="Alchemy party verification",version="1")
public class PartyProbe {
    @Mod.EventHandler public void register(FMLServerStartingEvent e) {
        e.registerServerCommand(new Check());
    }

    public static class Check extends CommandBase {
        public String getName() { return "partyprobe"; }
        public String getUsage(ICommandSender sender) { return "partyprobe reject|replay|access"; }

        private long ticket(ItemsContainer container) throws ReflectiveOperationException {
            Field handle=ItemsContainer.class.getDeclaredField("ticket");
            handle.setAccessible(true);
            Field value=PreviewTicket.class.getDeclaredField("value");
            value.setAccessible(true);
            return value.getLong(handle.get(container));
        }

        @Override public void execute(MinecraftServer server,ICommandSender sender,String[] args) throws CommandException {
            EntityPlayerMP player=getCommandSenderAsPlayer(sender);
            ItemsContainer container=(ItemsContainer)player.openContainer;
            TileEntityBrewingStand tile=(TileEntityBrewingStand)player.world.getTileEntity(new BlockPos(10,4,12));
            try {
                if (args.length==2 && "reject".equals(args[0])) tile.decrStackSize("bottle".equals(args[1]) ? 2 : 0,1);
                container.detectAndSendChanges();
                BrewChannel.Request request=new BrewChannel.Request(container.windowId,ticket(container),"party:fire_resistance",0);
                NBTTagCompound before=tile.writeToNBT(new NBTTagCompound());
                if ("reject".equals(args[0])) {
                    container.request(player,request);
                    if(ticket(container)==request.ticket) throw new CommandException("fresh rejection did not process request");
                } else if ("replay".equals(args[0])) {
                    container.request(player,request);
                    if(tile.getStackInSlot(54).isEmpty() || tile.getStackInSlot(0).getCount()!=1) throw new CommandException("first batch missing");
                    before=tile.writeToNBT(new NBTTagCompound());
                    container.request(player,request);
                } else if ("access".equals(args[0])) {

                    tile.setLockCode(new LockCode("absent key"));
                    before=tile.writeToNBT(new NBTTagCompound());
                    container.request(player,request);
                    if (!before.equals(tile.writeToNBT(new NBTTagCompound()))) throw new CommandException("locked confirmation changed stand");
                    tile.setLockCode(LockCode.EMPTY_CODE);
                    container.enchantItem(player,ItemsContainer.View.OUTPUT.ordinal());
                    tile.setLockCode(new LockCode("absent key"));
                    ItemStack moved=container.slotClick(54,0,ClickType.QUICK_MOVE,player);
                    if (!moved.isEmpty()) throw new CommandException("access revoked but collection succeeded");
                } else throw new CommandException("unknown probe");
                if (!before.equals(tile.writeToNBT(new NBTTagCompound()))) throw new CommandException("stand NBT changed");
                System.out.println("PARTY_PROBE PASS "+args[0]+" "+before);
                if ("access".equals(args[0])) tile.setLockCode(LockCode.EMPTY_CODE);
            } catch (ReflectiveOperationException failure) { throw new CommandException(failure.toString()); }
        }
    }
}
