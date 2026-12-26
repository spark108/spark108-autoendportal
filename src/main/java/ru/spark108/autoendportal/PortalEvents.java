package ru.spark108.autoendportal;

import com.mojang.logging.LogUtils;
import java.math.BigDecimal;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import ru.spark108.autoendportal.economy.EconomyProvider;
import ru.spark108.autoendportal.economy.EconomyProviders;
import ru.spark108.core.ConfigurationSection;

public final class PortalEvents {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int NOTICE_INTERVAL_TICKS = 60;
    private static final double BLOCK_CONTACT_EPSILON = 0.001;
    private final ConfigurationSection config;
    private final PortalPhrases phrases;
    private final Map<ServerPlayer, PortalVisit> portalVisits = new WeakHashMap<>();

    PortalEvents(ConfigurationSection config, PortalPhrases phrases) {
        this.config = config;
        this.phrases = phrases;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDragonDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof EnderDragon dragon && dragon.level() instanceof ServerLevel level) {
            Entity attacker = event.getSource().getEntity();
            ServerPlayer killer = attacker instanceof ServerPlayer player && !(player instanceof FakePlayer)
                    ? player : null;
            recordVictory(level.getServer(), killer);
        }
    }

    boolean recordVictory(MinecraftServer server, ServerPlayer killer) {
        if (!PortalData.get(server).recordDragonDefeated()) {
            return false;
        }
        BigDecimal amount = config.get(PortalConfig.REWARD_AMOUNT, BigDecimal.class);
        boolean rewarded = killer != null && giveReward(killer, amount.doubleValue());
        announceVictory(server, killer, rewarded ? amount : BigDecimal.ZERO);
        return true;
    }

    private void announceVictory(MinecraftServer server, ServerPlayer killer, BigDecimal paidAmount) {
        boolean rewarded = paidAmount.signum() > 0;
        String playerName = killer == null ? "неизвестный игрок" : killer.getGameProfile().getName();
        String amount = rewarded ? paidAmount.stripTrailingZeros().toPlainString() : "";
        Component common = phrases.message(rewarded ? PortalPhrases.REWARD_MESSAGE : PortalPhrases.DEFEAT_MESSAGE,
                "player", playerName, "money", amount);
        Component personal = phrases.message(rewarded ? PortalPhrases.REWARD_KILLER_MESSAGE : PortalPhrases.DEFEAT_KILLER_MESSAGE,
                "player", playerName, "money", amount);
        server.sendSystemMessage(common);
        for (ServerPlayer recipient : server.getPlayerList().getPlayers()) {
            recipient.sendSystemMessage(recipient == killer ? personal : common);
        }
    }

    private boolean giveReward(ServerPlayer killer, double amount) {
        if (amount <= 0 || !Double.isFinite(amount)) {
            return false;
        }
        String id = config.get(PortalConfig.ECONOMY_PROVIDER, String.class);
        EconomyProvider provider = EconomyProviders.get(id);
        if (provider == null) {
            return false;
        }
        try {
            return provider.deposit(killer.getUUID(), killer.getGameProfile().getName(), amount);
        } catch (RuntimeException | LinkageError failure) {
            LOGGER.warn("Could not give the dragon reward through economy provider {}", id, failure);
            return false;
        }
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        PortalData data = PortalData.get(player.serverLevel().getServer());
        if (data.isDragonDefeated() || !isInsidePortal(player, data)) {
            PortalVisit visit = portalVisits.get(player);
            if (visit != null) {
                visit.inside = false;
            }
            return;
        }
        PortalVisit visit = portalVisits.computeIfAbsent(player, ignored -> new PortalVisit());
        if (!visit.inside && player.tickCount - visit.lastNoticeTick >= NOTICE_INTERVAL_TICKS) {
            player.sendSystemMessage(phrases.message(PortalPhrases.INACTIVE_PORTAL_MESSAGE,
                    "player", player.getGameProfile().getName()));
            visit.lastNoticeTick = player.tickCount;
        }
        visit.inside = true;
    }

    private boolean isInsidePortal(ServerPlayer player, PortalData data) {
        ServerLevel level = player.serverLevel();
        AABB bounds = player.getBoundingBox();
        if (PortalFrameBlock.intersectsPortal(level, bounds)) {
            return true;
        }
        if (data.getPortals().isEmpty()) {
            return false;
        }
        AABB inside = bounds.deflate(BLOCK_CONTACT_EPSILON);
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(inside.minX), Mth.floor(inside.minY), Mth.floor(inside.minZ),
                Mth.floor(inside.maxX), Mth.floor(inside.maxY), Mth.floor(inside.maxZ))) {
            if (data.containsPortalBlock(level.dimension(), pos.getX(), pos.getY(), pos.getZ())) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        PortalData.get(event.getServer()).updatePortals(event.getServer());
    }

    private static final class PortalVisit {
        boolean inside;
        int lastNoticeTick = -NOTICE_INTERVAL_TICKS;
    }
}
