package ru.spark108.autoendportal;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import org.apache.logging.log4j.Logger;

final class PortalConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    String dragonDefeatMessage = "&bДракон Края повержен! Открыт доступ в край со спавна.";
    String dragonDefeatKillerMessage = "&bДракон Края повержен! Вы открыли доступ в край, портал находится на спауне.";
    BigDecimal giveMoneyAmount = BigDecimal.ZERO;
    String dragonDefeatGiveMoneyMessage = "&bДракон Края повержен! Открыт доступ в край со спавна. &bИгрок {player} получил дополнительную награду.";
    String dragonDefeatGiveMoneyKillerMessage = "&bДракон Края повержен! Открыт доступ в край со спавна. &bВы получили дополнительную награду: &a{money} монет.";
    String economyProvider = "vault";

    static PortalConfig load(File configDirectory, Logger logger) {
        Path config = configDirectory.toPath().resolve("spark108").resolve("autoendportal").resolve("config.json");
        PortalConfig defaults = new PortalConfig();
        try {
            if (Files.notExists(config)) {
                Files.createDirectories(config.getParent());
                try (Writer writer = Files.newBufferedWriter(config, StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                    GSON.toJson(defaults, writer);
                    writer.write('\n');
                }
                return defaults;
            }
            try (Reader reader = Files.newBufferedReader(config, StandardCharsets.UTF_8)) {
                JsonObject values = GSON.fromJson(reader, JsonObject.class);
                if (values != null) {
                    values.entrySet().removeIf(setting -> setting.getValue().isJsonNull());
                    return GSON.fromJson(values, PortalConfig.class);
                }
            }
        } catch (IOException | JsonParseException e) {
            logger.warn("Using the default settings because " + config + " could not be loaded", e);
        }
        return defaults;
    }
}
