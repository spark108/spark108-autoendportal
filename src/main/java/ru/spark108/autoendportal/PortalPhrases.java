package ru.spark108.autoendportal;

import java.util.regex.Pattern;
import net.minecraft.command.CommandException;
import net.minecraft.util.ChatComponentText;
import ru.spark108.core.ConfigManager;
import ru.spark108.core.ConfigurationSection;

final class PortalPhrases {
    static final String DEFEAT_MESSAGE = "dragonDefeatMessage";
    static final String DEFEAT_KILLER_MESSAGE = "dragonDefeatKillerMessage";
    static final String REWARD_MESSAGE = "dragonDefeatGiveMoneyMessage";
    static final String REWARD_KILLER_MESSAGE = "dragonDefeatGiveMoneyKillerMessage";
    static final String INACTIVE_PORTAL_MESSAGE = "inactivePortalMessage";

    private static final Pattern COLOR_CODE = Pattern.compile("(?i)&([0-9a-fk-or])");
    private final ConfigurationSection section;

    private PortalPhrases(ConfigurationSection section) {
        this.section = section;
    }

    static PortalPhrases register() {
        ConfigurationSection section = new ConfigurationSection("autoendportal", "phrase")
                .add(DEFEAT_MESSAGE, "&cДракон Края повержен! &6Открыт доступ в край со спавна.")
                .add(DEFEAT_KILLER_MESSAGE, "&cДракон Края повержен! &6Вы открыли доступ в край, портал находится на спауне.")
                .add(REWARD_MESSAGE, "&cДракон Края повержен! &6Открыт доступ в край со спавна. "
                        + "&6Игрок &b{player} &6получил дополнительную награду.")
                .add(REWARD_KILLER_MESSAGE, "&cДракон Края повержен! &6Открыт доступ в край со спавна. "
                        + "&6Вы получили дополнительную награду: &a{money} монет.")
                .add(INACTIVE_PORTAL_MESSAGE, "&cПортал в Край ещё не активирован. &6Сначала победите дракона Края.")
                .add("command.usage", "/autoendportal <set|list|delete <id>|reset|success>")
                .add("command.help.heading", "Команды")
                .add("command.help.set", "Зарегистрировать выделение WorldEdit высотой в один блок.")
                .add("command.help.list", "Показать ID, измерение, координаты и статус порталов.")
                .add("command.help.delete", "Удалить портал по ID.")
                .add("command.help.reset", "Сбросить победу над драконом и деактивировать порталы.")
                .add("command.help.success", "Засчитать победу, открыть порталы и получить настроенную награду.")
                .add("command.worldEditMissing", "Чтобы зарегистрировать выделение, установите WorldEdit для Forge.")
                .add("command.selectionMissing", "Сначала полностью выделите область в WorldEdit в этом измерении.")
                .add("command.selectionHeight", "Высота выделения WorldEdit должна быть ровно один блок.")
                .add("command.selectionBounds", "Выделение выходит за границы координат мира.")
                .add("command.setWaiting", "Портал №{id} зарегистрирован. Он откроется после победы над драконом Края.")
                .add("command.setBuilding", "Портал №{id} зарегистрирован. Начинается установка блоков.")
                .add("command.setActive", "Портал №{id} активирован.")
                .add("command.listEntry", "№{id} | Измерение {dimension} | ({minX}, {y}, {minZ}) — ({maxX}, {y}, {maxZ}) | {state}")
                .add("command.state.waiting", "Ожидает победы над драконом")
                .add("command.state.building", "Устанавливается")
                .add("command.state.active", "Активен")
                .add("command.state.deactivating", "Деактивируется")
                .add("command.listEmpty", "Зарегистрированных порталов нет.")
                .add("command.invalidId", "Укажите положительный целочисленный ID портала.")
                .add("command.unknownId", "Портал №{id} не найден.")
                .add("command.deleted", "Портал №{id} удалён из списка.")
                .add("command.reset", "Победа над драконом сброшена. Порталы снова откроются после следующей победы.")
                .add("command.alreadyDefeated", "Победа над драконом уже засчитана.")
                .add("command.playerOnly", "Эту команду может выполнить только игрок.");
        ConfigManager.register(section);
        return new PortalPhrases(section);
    }

    String text(String key, Object... replacements) {
        String text = section.get(key, String.class);
        for (int index = 0; index < replacements.length; index += 2) {
            text = text.replace("{" + replacements[index] + "}", String.valueOf(replacements[index + 1]));
        }
        return COLOR_CODE.matcher(text).replaceAll("\u00a7$1");
    }

    ChatComponentText message(String key, Object... replacements) {
        return new ChatComponentText(text(key, replacements));
    }

    CommandException error(String key, Object... replacements) {
        return new CommandException("%s", text(key, replacements));
    }
}
