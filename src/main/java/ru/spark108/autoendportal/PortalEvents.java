package ru.spark108.autoendportal;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.math.BigDecimal;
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
import ru.spark108.core.ConfigurationSection;

public class PortalEvents {
    private static final Logger LOGGER = LogManager.getLogger(AutoEndPortalMod.ID);
    private final ConfigurationSection config;

    PortalEvents(ConfigurationSection config) {
        this.config = config;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDragonDeath(LivingDeathEvent event) {
        if (event.entityLiving instanceof EntityDragon && !event.entityLiving.worldObj.isRemote
                && PortalData.get().recordDragonDefeated()) {
            Entity attacker = event.source.getEntity();
            EntityPlayerMP killer = attacker instanceof EntityPlayerMP && !(attacker instanceof FakePlayer)
                    ? (EntityPlayerMP) attacker : null;
            BigDecimal amount = config.get(PortalConfig.REWARD_AMOUNT, BigDecimal.class);
            boolean rewarded = killer != null && giveReward(killer, amount.doubleValue());
            announceVictory(killer, rewarded ? amount : BigDecimal.ZERO);
        }
    }

    private void announceVictory(EntityPlayerMP killer, BigDecimal paidAmount) {
        boolean rewarded = paidAmount.signum() > 0;
        String playerName = killer == null ? "неизвестный игрок" : killer.getCommandSenderName();
        String amount = rewarded ? paidAmount.stripTrailingZeros().toPlainString() : "";
        String commonTemplate = config.get(rewarded ? PortalConfig.REWARD_MESSAGE : PortalConfig.DEFEAT_MESSAGE, String.class);
        String killerTemplate = config.get(rewarded ? PortalConfig.REWARD_KILLER_MESSAGE : PortalConfig.DEFEAT_KILLER_MESSAGE, String.class);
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

    private boolean giveReward(EntityPlayerMP killer, double amount) {
        if (amount <= 0.0D || !Double.isFinite(amount)) {
            return false;
        }

        String providerId = config.get(PortalConfig.ECONOMY_PROVIDER, String.class);
        EconomyProvider provider = EconomyProviders.get(providerId);
        if (provider == null) {
            return false;
        }

        try {
            return provider.deposit(killer.getUniqueID(), killer.getCommandSenderName(), amount);
        } catch (RuntimeException | LinkageError e) {
            LOGGER.warn("Could not give the dragon reward through economy provider " + providerId, e);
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
