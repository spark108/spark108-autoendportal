package ru.spark108.autoendportal;

import java.math.BigDecimal;
import ru.spark108.core.ConfigManager;
import ru.spark108.core.ConfigurationSection;

final class PortalConfig {
    static final String DEFEAT_MESSAGE = "dragonDefeatMessage";
    static final String DEFEAT_KILLER_MESSAGE = "dragonDefeatKillerMessage";
    static final String REWARD_AMOUNT = "giveMoneyAmount";
    static final String REWARD_MESSAGE = "dragonDefeatGiveMoneyMessage";
    static final String REWARD_KILLER_MESSAGE = "dragonDefeatGiveMoneyKillerMessage";
    static final String ECONOMY_PROVIDER = "economyProvider";

    private PortalConfig() {
    }

    static ConfigurationSection register() {
        ConfigurationSection section = new ConfigurationSection("autoendportal")
                .add(DEFEAT_MESSAGE, "&cДракон Края повержен! &6Открыт доступ в край со спавна.")
                .add(DEFEAT_KILLER_MESSAGE, "&cДракон Края повержен! &6Вы открыли доступ в край, портал находится на спауне.")
                .add(REWARD_AMOUNT, BigDecimal.ZERO)
                .add(REWARD_MESSAGE, "&cДракон Края повержен! &6Открыт доступ в край со спавна. "
                        + "&6Игрок &b{player} &6получил дополнительную награду.")
                .add(REWARD_KILLER_MESSAGE, "&cДракон Края повержен! &6Открыт доступ в край со спавна. "
                        + "&6Вы получили дополнительную награду: &a{money} монет.")
                .add(ECONOMY_PROVIDER, "vault");
        ConfigManager.register(section);
        return section;
    }
}
