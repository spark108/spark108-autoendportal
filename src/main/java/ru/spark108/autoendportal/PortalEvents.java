package ru.spark108.autoendportal;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.spark108.autoendportal.economy.EconomyProvider;
import ru.spark108.autoendportal.economy.EconomyProviders;

public class PortalEvents {
    private static final Logger LOGGER = LogManager.getLogger(AutoEndPortalMod.ID);
    private final PortalConfig config;

    PortalEvents(PortalConfig config) {
        this.config = config;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDragonDeath(LivingDeathEvent event) {
        if (event.entityLiving instanceof EntityDragon && !event.entityLiving.worldObj.isRemote
                && PortalData.get().recordDragonDefeated()) {
            Entity attacker = event.source.getEntity();
            EntityPlayerMP killer = attacker instanceof EntityPlayerMP && !(attacker instanceof FakePlayer)
                    ? (EntityPlayerMP) attacker : null;
            boolean rewarded = killer != null && giveReward(killer);
            announceVictory(killer, rewarded);
        }
    }

    private void announceVictory(EntityPlayerMP killer, boolean rewarded) {
        String playerName = killer == null ? "неизвестный игрок" : killer.getCommandSenderName();
        String amount = rewarded ? config.giveMoneyAmount.stripTrailingZeros().toPlainString() : "";
        String commonTemplate = rewarded ? config.dragonDefeatGiveMoneyMessage : config.dragonDefeatMessage;
        String killerTemplate = rewarded ? config.dragonDefeatGiveMoneyKillerMessage : config.dragonDefeatKillerMessage;
        ChatComponentText common = formatMessage(commonTemplate, playerName, amount);
        ChatComponentText personal = formatMessage(killerTemplate, playerName, amount);

        MinecraftServer server = MinecraftServer.getServer();
        server.addChatMessage(common);
        for (Object onlinePlayer : server.getConfigurationManager().playerEntityList) {
            EntityPlayerMP recipient = (EntityPlayerMP) onlinePlayer;
            recipient.addChatMessage(recipient == killer ? personal : common);
        }
    }

    private ChatComponentText formatMessage(String template, String playerName, String amount) {
        String message = template.replace("{player}", playerName).replace("{money}", amount);
        return new ChatComponentText(message.replaceAll("(?i)&([0-9a-fk-or])", "\u00a7$1"));
    }

    private boolean giveReward(EntityPlayerMP killer) {
        double amount = config.giveMoneyAmount.doubleValue();
        if (amount <= 0.0D || !Double.isFinite(amount)) {
            return false;
        }

        EconomyProvider provider = EconomyProviders.get(config.economyProvider);
        if (provider == null) {
            return false;
        }

        try {
            return provider.deposit(killer.getUniqueID(), killer.getCommandSenderName(), amount);
        } catch (RuntimeException | LinkageError e) {
            LOGGER.warn("Could not give the dragon reward through economy provider " + config.economyProvider, e);
            return false;
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && DimensionManager.getWorld(0) != null) {
            PortalData.get().updatePortals();
        }
    }
}
