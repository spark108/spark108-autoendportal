package ru.spark108.autoendportal.economy;

import java.lang.reflect.Method;
import java.util.UUID;

final class VaultEconomyProvider implements EconomyProvider {
    @Override
    public boolean deposit(UUID playerId, String playerName, double amount) {
        Class<?> bukkit;
        try {
            bukkit = Class.forName("org.bukkit.Bukkit");
        } catch (ClassNotFoundException e) {
            return false;
        }

        // Bukkit and Vault are optional on NeoForge, and Vault's API lives in the plugin class loader.
        try {
            Method pluginManager = bukkit.getMethod("getPluginManager");
            Method getPlugin = pluginManager.getReturnType().getMethod("getPlugin", String.class);
            Object vault = getPlugin.invoke(pluginManager.invoke(null), "Vault");
            if (vault == null || !Boolean.TRUE.equals(getPlugin.getReturnType().getMethod("isEnabled").invoke(vault))) {
                return false;
            }

            Class<?> economy = Class.forName("net.milkbowl.vault.economy.Economy", false, vault.getClass().getClassLoader());
            Method servicesManager = bukkit.getMethod("getServicesManager");
            Method loadService = servicesManager.getReturnType().getMethod("load", Class.class);
            Object provider = loadService.invoke(servicesManager.invoke(null), economy);
            return provider != null && deposit(bukkit, economy, provider, playerId, playerName, amount);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not access the Vault economy service", e);
        }
    }

    private boolean deposit(Class<?> bukkit, Class<?> economy, Object provider, UUID playerId, String playerName,
                            double amount) throws ReflectiveOperationException {
        Method deposit;
        Object account;
        try {
            Method getOfflinePlayer = bukkit.getMethod("getOfflinePlayer", UUID.class);
            deposit = economy.getMethod("depositPlayer", getOfflinePlayer.getReturnType(), double.class);
            account = getOfflinePlayer.invoke(null, playerId);
        } catch (NoSuchMethodException e) {
            // Older Vault releases expose accounts by player name only.
            deposit = economy.getMethod("depositPlayer", String.class, double.class);
            account = playerName;
        }

        Object response = deposit.invoke(provider, account, amount);
        return response != null && Boolean.TRUE.equals(deposit.getReturnType().getMethod("transactionSuccess").invoke(response));
    }
}
