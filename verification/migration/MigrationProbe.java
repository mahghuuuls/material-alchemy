package verification.alchemy;

import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.tileentity.TileEntityHopper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

@Mod(modid = "alchemymigrationprobe", name = "Alchemy migration verification", version = "1")
@Mod.EventBusSubscriber(modid = "alchemymigrationprobe")
public final class MigrationProbe {
    private static TileEntityBrewingStand decoding;
    private static IItemHandler retainedDuringRead;

    @SubscribeEvent
    public static void register(RegistryEvent.Register<Item> event) {
        event.getRegistry().register(new Item() {
            @Override public net.minecraftforge.common.capabilities.ICapabilityProvider initCapabilities(ItemStack stack, NBTTagCompound nbt) {
                if (nbt == null || !nbt.getBoolean("ProbeFailure")) return null;
                if (decoding != null) retainedDuringRead = decoding.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
                throw new IllegalArgumentException("deliberately unreadable probe item");
            }
        }.setRegistryName("alchemymigrationprobe", "throwing_item"));
    }

    private static void require(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }

    @Mod.EventHandler
    public void run(FMLServerStartedEvent event) throws Exception {
        WorldServer world = FMLCommonHandler.instance().getMinecraftServerInstance().getWorld(0);
        BlockPos pos = new BlockPos(7, 120, 7);
        world.setBlockState(pos.down(), Blocks.HOPPER.getDefaultState());
        world.setBlockState(pos, Blocks.BREWING_STAND.getDefaultState());
        TileEntityBrewingStand stand = (TileEntityBrewingStand)world.getTileEntity(pos);
        TileEntityHopper hopper = (TileEntityHopper)world.getTileEntity(pos.down());
        NBTTagCompound raw = stand.writeToNBT(new NBTTagCompound());
        raw.removeTag("MaterialAlchemyVersion");
        NBTTagCompound input = new ItemStack(Items.SUGAR, 9).writeToNBT(new NBTTagCompound());
        input.setByte("Slot", (byte)3);
        NBTTagList entries = new NBTTagList();
        entries.appendTag(input);
        raw.setTag("Items", entries);
        raw.setByte("Fuel", (byte)8);
        raw.setShort("BrewTime", (short)170);
        stand.readFromNBT(raw.copy());
        Field slots = ReflectionHelper.findField(TileEntityBrewingStand.class, "brewingItemStacks", "field_145945_j");
        require(((List<?>)slots.get(stand)).size() == 5, "stand activated before hopper");
        require(!TileEntityHopper.pullItems(hopper), "hopper extracted stock");
        require(((List<?>)slots.get(stand)).size() == 108, "hopper did not activate migration");
        require(stand.getStackInSlot(3).getCount() == 9 && hopper.isEmpty(), "stock changed");
        System.out.println("ALCHEMY_PROBE hopper-first PASS " + stand.getClass().getName());

        TileEntityBrewingStand detached = stand.getClass().asSubclass(TileEntityBrewingStand.class).newInstance();
        detached.readFromNBT(raw.copy());
        IItemHandler early = detached.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        require(early != null, "missing cached handler");
        require(early.getSlots() == 0 && early.extractItem(3, 1, false).isEmpty(), "unattached stock exposed");
        world.setTileEntity(pos, detached);
        require(early.extractItem(3, 1, true).isEmpty(), "early simulated extraction");
        require(early.extractItem(3, 1, false).isEmpty(), "early actual extraction");
        require(detached.getStackInSlot(3).getCount() == 9, "early handler changed stock");
        System.out.println("ALCHEMY_PROBE retained-handler PASS");

        input.setString("id", "alchemymigrationprobe:throwing_item");
        NBTTagCompound capData = new NBTTagCompound();
        capData.setBoolean("ProbeFailure", true);
        input.setTag("ForgeCaps", capData);
        NBTTagCompound before = raw.copy();

        decoding = detached;
        detached.readFromNBT(raw.copy());
        decoding = null;
        require(Item.getByNameOrId("alchemymigrationprobe:throwing_item") != null, "probe item missing from registry");

        require(retainedDuringRead != null, "decoder callback missing: " + raw + " class=" + Item.getByNameOrId("alchemymigrationprobe:throwing_item").getClass());
        require(retainedDuringRead.getSlots() == 0, "read-time handler exposed slots");
        require(detached.getSizeInventory() == 0, "throwing decoder exposed slots");
        require(before.equals(detached.writeToNBT(new NBTTagCompound())), "throwing decoder changed raw save");
        System.out.println("ALCHEMY_PROBE throwing-decoder PASS");
        input.setString("id", "minecraft:sugar");
        detached.readFromNBT(raw.copy());
        require(retainedDuringRead.extractItem(3, 1, false).isEmpty(), "read-time handler bypassed migration");
        System.out.println("ALCHEMY_PROBE attached-read-handler PASS");
        if (net.minecraftforge.fml.relauncher.FMLLaunchHandler.isDeobfuscatedEnvironment()) {
            FMLCommonHandler.instance().getMinecraftServerInstance().initiateShutdown();
        }
    }
}
