package com.mahghuuuls.materialalchemy;

import com.mahghuuuls.materialalchemy.container.ItemsGuiHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;

@Mod(
    modid = Tags.MOD_ID,
    name = Tags.MOD_NAME,
    version = Tags.VERSION,
    acceptedMinecraftVersions = "[1.12.2]",
    dependencies = "required-after:forge@[14.23.5.2847,);required-after:mixinbooter@[12.6,)"
)
public final class MaterialAlchemyMod {
    @Mod.Instance(Tags.MOD_ID)
    public static MaterialAlchemyMod instance;

    @SidedProxy(clientSide = "com.mahghuuuls.materialalchemy.client.ClientGuiHandler",
            serverSide = "com.mahghuuuls.materialalchemy.container.ItemsGuiHandler")
    public static ItemsGuiHandler screens;

    @Mod.EventHandler
    public void initialize(FMLInitializationEvent event) {
        com.mahghuuuls.materialalchemy.network.BrewChannel.register();
        NetworkRegistry.INSTANCE.registerGuiHandler(this, screens);
    }
    @Mod.EventHandler
    public void load(net.minecraftforge.fml.common.event.FMLServerAboutToStartEvent event) {
        com.mahghuuuls.materialalchemy.catalog.FormulaCatalog.load(net.minecraftforge.fml.common.Loader.instance().getConfigDir().toPath().resolve("materialalchemy/formulas"));
    }
}
