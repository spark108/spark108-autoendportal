package ru.spark108.autoendportal;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraftforge.common.MinecraftForge;
import ru.spark108.core.Spark108Core;

@Mod(modid = AutoEndPortalMod.ID, name = "Spark108-AutoEndPortal", version = "@VERSION@",
        acceptedMinecraftVersions = "[1.7.10]", dependencies = "required-after:spark108core@[1.2,)")
public class AutoEndPortalMod {
    public static final String ID = "spark108autoendportal";
    public static final Block FRAME = new PortalFrameBlock();

    @SidedProxy(clientSide = "ru.spark108.autoendportal.client.ClientProxy",
            serverSide = "ru.spark108.autoendportal.CommonProxy")
    public static CommonProxy proxy;

    private PortalEvents events;
    private PortalPhrases phrases;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        phrases = PortalPhrases.register();
        events = new PortalEvents(PortalConfig.register(), phrases);

        GameRegistry.registerBlock(FRAME, "end_portal_frame");
        GameRegistry.registerTileEntity(PortalFrameTile.class, ID + ":portal_frame");
        EntityRegistry.registerModEntity(PortalFrameCollider.class, "portal_frame_collider", 0,
                this, 80, 20, false);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(events);
        FMLCommonHandler.instance().bus().register(events);
        proxy.registerRenderers();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new AutoEndPortalCommand(events, phrases, Spark108Core.getSelectionManager()));
    }
}
