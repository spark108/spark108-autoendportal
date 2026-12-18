package ru.spark108.autoendportal;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraftforge.common.MinecraftForge;

@Mod(modid = AutoEndPortalMod.ID, name = "Spark108-AutoEndPortal", version = "@VERSION@",
        acceptedMinecraftVersions = "[1.7.10]", dependencies = "after:worldedit")
public class AutoEndPortalMod {
    public static final String ID = "spark108autoendportal";
    public static final Block FRAME = new PortalFrameBlock();

    @SidedProxy(clientSide = "ru.spark108.autoendportal.client.ClientProxy",
            serverSide = "ru.spark108.autoendportal.CommonProxy")
    public static CommonProxy proxy;

    private PortalConfig config;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        config = PortalConfig.load(event.getModConfigurationDirectory(), event.getModLog());

        GameRegistry.registerBlock(FRAME, "end_portal_frame");
        GameRegistry.registerTileEntity(PortalFrameTile.class, ID + ":portal_frame");
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        PortalEvents events = new PortalEvents(config);
        MinecraftForge.EVENT_BUS.register(events);
        FMLCommonHandler.instance().bus().register(events);
        proxy.registerRenderers();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new AutoEndPortalCommand());
    }
}
