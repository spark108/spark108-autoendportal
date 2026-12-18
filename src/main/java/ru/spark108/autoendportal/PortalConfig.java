package ru.spark108.autoendportal;

import java.math.BigDecimal;
import ru.spark108.core.ConfigManager;
import ru.spark108.core.ConfigurationSection;

final class PortalConfig {
    static final String REWARD_AMOUNT = "giveMoneyAmount";
    static final String ECONOMY_PROVIDER = "economyProvider";

    private PortalConfig() {
    }

    static ConfigurationSection register() {
        ConfigurationSection section = new ConfigurationSection("autoendportal")
                .add(REWARD_AMOUNT, BigDecimal.ZERO)
                .add(ECONOMY_PROVIDER, "vault");
        ConfigManager.register(section);
        return section;
    }
}
