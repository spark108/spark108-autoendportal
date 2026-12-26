package ru.spark108.autoendportal;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
                .add("command.usage", "/autoendportal <pos1|pos2|clear|set|list|delete <id>|reset|success>")
                .add("command.help.heading", "Команды")
                .add("command.help.pos1", "Отметить первую точку выделения.")
                .add("command.help.pos2", "Отметить вторую точку выделения.")
                .add("command.help.clear", "Снять текущее выделение.")
                .add("command.help.set", "Зарегистрировать выделение высотой в один блок.")
                .add("command.help.list", "Показать ID, измерение, координаты и статус порталов.")
                .add("command.help.delete", "Удалить портал по ID.")
                .add("command.help.reset", "Сбросить победу над драконом и деактивировать порталы.")
                .add("command.help.success", "Засчитать победу, открыть порталы и получить настроенную награду.")
                .add("command.worldEditUnavailable", "Не удалось обратиться к WorldEdit. Проверьте совместимость с сервером.")
                .add("command.selectionMissing", "Сначала полностью выделите область в WorldEdit в этом измерении.")
                .add("command.nativeSelectionMissing", "Поставьте обе точки через /autoendportal pos1 и /autoendportal pos2 в этом измерении.")
                .add("command.positionSet", "Точка {position} установлена в ({x}, {y}, {z}).")
                .add("command.selectionCleared", "Выделение снято.")
                .add("command.selectionShape", "Область размещения портала должна иметь прямоугольную или цилиндрическую форму высотой не более 1 блока.")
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

    MutableComponent message(String key, Object... replacements) {
        return Component.literal(text(key, replacements));
    }

    CommandSyntaxException error(String key, Object... replacements) {
        return new SimpleCommandExceptionType(message(key, replacements)).create();
    }
}
