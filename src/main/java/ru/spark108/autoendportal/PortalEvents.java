package ru.spark108.autoendportal;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.math.BigDecimal;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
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
    private static final int NOTICE_INTERVAL_TICKS = 60;
    private static final double BLOCK_CONTACT_EPSILON = 0.001D;

    private final ConfigurationSection config;
    private final PortalPhrases phrases;
    private final Map<EntityPlayerMP, PortalVisit> portalVisits = new WeakHashMap<>();

    PortalEvents(ConfigurationSection config, PortalPhrases phrases) {
        this.config = config;
        this.phrases = phrases;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDragonDeath(LivingDeathEvent event) {
        if (event.entityLiving instanceof EntityDragon && !event.entityLiving.worldObj.isRemote) {
            Entity attacker = event.source.getEntity();
            EntityPlayerMP killer = attacker instanceof EntityPlayerMP && !(attacker instanceof FakePlayer)
                    ? (EntityPlayerMP) attacker : null;
            recordVictory(killer);
        }
    }

    boolean recordVictory(EntityPlayerMP killer) {
        if (!PortalData.get().recordDragonDefeated()) {
            return false;
        }
        BigDecimal amount = config.get(PortalConfig.REWARD_AMOUNT, BigDecimal.class);
        boolean rewarded = killer != null && giveReward(killer, amount.doubleValue());
        announceVictory(killer, rewarded ? amount : BigDecimal.ZERO);
        return true;
    }

    private void announceVictory(EntityPlayerMP killer, BigDecimal paidAmount) {
        boolean rewarded = paidAmount.signum() > 0;
        String playerName = killer == null ? "неизвестный игрок" : killer.getCommandSenderName();
        String amount = rewarded ? paidAmount.stripTrailingZeros().toPlainString() : "";
        ChatComponentText common = phrases.message(rewarded ? PortalPhrases.REWARD_MESSAGE : PortalPhrases.DEFEAT_MESSAGE,
                "player", playerName, "money", amount);
        ChatComponentText personal = phrases.message(rewarded ? PortalPhrases.REWARD_KILLER_MESSAGE : PortalPhrases.DEFEAT_KILLER_MESSAGE,
                "player", playerName, "money", amount);

        MinecraftServer server = MinecraftServer.getServer();
        server.addChatMessage(common);
        for (Object onlinePlayer : server.getConfigurationManager().playerEntityList) {
            EntityPlayerMP recipient = (EntityPlayerMP) onlinePlayer;
            recipient.addChatMessage(recipient == killer ? personal : common);
        }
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
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)
                || event.player instanceof FakePlayer) {
            return;
        }

        EntityPlayerMP player = (EntityPlayerMP) event.player;
        PortalData data = PortalData.get();
        if (data.isDragonDefeated() || !isInsidePortal(player, data)) {
            PortalVisit visit = portalVisits.get(player);
            if (visit != null) {
                visit.inside = false;
            }
            return;
        }

        PortalVisit visit = portalVisits.computeIfAbsent(player, ignored -> new PortalVisit());
        if (!visit.inside && player.ticksExisted - visit.lastNoticeTick >= NOTICE_INTERVAL_TICKS) {
            player.addChatMessage(phrases.message(PortalPhrases.INACTIVE_PORTAL_MESSAGE,
                    "player", player.getCommandSenderName()));
            visit.lastNoticeTick = player.ticksExisted;
        }
        visit.inside = true;
    }

    private boolean isInsidePortal(EntityPlayerMP player, PortalData data) {
        World world = player.worldObj;
        int dimension = world.provider.dimensionId;
        AxisAlignedBB bounds = player.boundingBox;
        for (Object candidate : world.getEntitiesWithinAABB(PortalFrameCollider.class, bounds)) {
            if (((PortalFrameCollider) candidate).intersectsOpening(bounds)) {
                return true;
            }
        }
        int minX = MathHelper.floor_double(bounds.minX + BLOCK_CONTACT_EPSILON);
        int minY = MathHelper.floor_double(bounds.minY + BLOCK_CONTACT_EPSILON);
        int minZ = MathHelper.floor_double(bounds.minZ + BLOCK_CONTACT_EPSILON);
        int maxX = MathHelper.floor_double(bounds.maxX - BLOCK_CONTACT_EPSILON);
        int maxY = MathHelper.floor_double(bounds.maxY - BLOCK_CONTACT_EPSILON);
        int maxZ = MathHelper.floor_double(bounds.maxZ - BLOCK_CONTACT_EPSILON);
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int y = minY; y <= maxY; y++) {
                    if (!world.blockExists(x, y, z)) {
                        continue;
                    }
                    Block block = world.getBlock(x, y, z);
                    if (block instanceof PortalFrameBlock && ((PortalFrameBlock) block).intersectsPortal(world, x, y, z, bounds)) {
                        return true;
                    }
                    if (data.containsPortalBlock(dimension, x, y, z)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && DimensionManager.getWorld(0) != null) {
            PortalData.get().updatePortals();
        }
    }

    private static final class PortalVisit {
        boolean inside;
        int lastNoticeTick = -NOTICE_INTERVAL_TICKS;
    }
}
