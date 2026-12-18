package ru.spark108.autoendportal.economy;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class EconomyProviders {
    private static final Map<String, EconomyProvider> PROVIDERS = new ConcurrentHashMap<>();

    static {
        register("vault", new VaultEconomyProvider());
    }

    private EconomyProviders() {
    }

    public static void register(String id, EconomyProvider provider) {
        if (id.isEmpty() || PROVIDERS.putIfAbsent(id, provider) != null) {
            throw new IllegalArgumentException("Empty or already registered economy provider ID: " + id);
        }
    }

    public static EconomyProvider get(String id) {
        return PROVIDERS.get(id);
    }
}
