package ru.spark108.autoendportal.client;

import cpw.mods.fml.client.registry.ClientRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.item.Item;
import net.minecraftforge.client.MinecraftForgeClient;
import ru.spark108.autoendportal.AutoEndPortalMod;
import ru.spark108.autoendportal.CommonProxy;
import ru.spark108.autoendportal.PortalFrameTile;

public class ClientProxy extends CommonProxy {
    @Override
    public void registerRenderers() {
        PortalFrameRenderer renderer = new PortalFrameRenderer();
        ClientRegistry.bindTileEntitySpecialRenderer(PortalFrameTile.class, renderer);
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(AutoEndPortalMod.FRAME), renderer);
        IReloadableResourceManager resources = (IReloadableResourceManager) Minecraft.getMinecraft().getResourceManager();
        resources.registerReloadListener(renderer);
    }
}
