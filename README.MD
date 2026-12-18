# Spark108-AutoEndPortal

Мод для одиночной игры и сервера Minecraft 1.7.10 с Forge 10.13.4.1614. Рамка портала в край находится во вкладке «Декоративные блоки». Все рамки и зарегистрированные области активируются после первого убийства дракона Края в этом сохранении независимо от того, кто его убил. После победы новые рамки и области активируются сразу.

Файл `config/spark108/autoendportal/config.json` загружает Spark108-Core. Для клиента и сервера положите `Spark108-Core-1.0.jar` в папку `mods` рядом с AutoEndPortal. Для сборки используется `lib/Spark108-Core-1.0-dev.jar`. [Релиз Spark108-Core 1.0](https://github.com/spark108/spark108-core/releases/tag/v1.0)

Оператор может менять настройки в игре. Изменения применяются сразу.

```text
/cmgr list spark108.autoendportal.config
/cmgr set spark108.autoendportal.config.giveMoneyAmount 1000
/cmgr reload
```

Все четыре шаблона сообщений поддерживают `{player}` и коды цветов и форматирования вроде `&a`, `&l` и `&r`.

Чтобы выдать награду за первую победу, укажите сумму в `giveMoneyAmount`. Значение `0` отключает выплату. Сумму получает игрок, которому засчитан смертельный удар. При успешном начислении ему показывается `dragonDefeatGiveMoneyKillerMessage`, а остальным игрокам — `dragonDefeatGiveMoneyMessage`. В обоих шаблонах `{money}` заменяется суммой. Без выплаты используются `dragonDefeatKillerMessage` для победителя и `dragonDefeatMessage` для остальных. Если дракон уже был побеждён в этом сохранении, награда задним числом не выдаётся.

```json
{
  "dragonDefeatMessage": "&cДракон Края повержен! &6Открыт доступ в край со спавна.",
  "dragonDefeatKillerMessage": "&cДракон Края повержен! &6Вы открыли доступ в край, портал находится на спауне.",
  "giveMoneyAmount": 0,
  "dragonDefeatGiveMoneyMessage": "&cДракон Края повержен! &6Открыт доступ в край со спавна. &6Игрок &b{player} &6получил дополнительную награду.",
  "dragonDefeatGiveMoneyKillerMessage": "&cДракон Края повержен! &6Открыт доступ в край со спавна. &6Вы получили дополнительную награду: &a{money} монет.",
  "economyProvider": "vault"
}
```

Провайдер `vault` использует зарегистрированную в Vault экономику Bukkit-совместимого сервера. Для подключения другой экономики вызовите `ru.spark108.autoendportal.economy.EconomyProviders.register(id, provider)` при инициализации мода-провайдера и укажите этот же `id` в `economyProvider`. Интерфейс `EconomyProvider` получает UUID, имя игрока и сумму. Возвращайте `true` после успешного начисления.

Для регистрации области установите WorldEdit 6.1.1 для Forge 1.7.10. Выделение должно занимать один слой блоков по высоте. После активации блоки выделения заменяются на ванильные `minecraft:end_portal`.

| Команда | Действие |
| --- | --- |
| `/autoendportal set` | Зарегистрировать текущее выделение WorldEdit. |
| `/autoendportal list` | Показать ID, измерения, координаты и статус порталов. |
| `/autoendportal delete <id>` | Отменить ожидающий портал или убрать блоки созданного портала. |

На сервере команды требуют права оператора уровня 2. Сборка выполняется на Java 8 командой `gradlew.bat build` в Windows или `sh ./gradlew build` в Linux. Оба JAR появятся в `build/libs`.

- `Spark108-AutoEndPortal-<версия>.jar` устанавливается в `mods` клиента или сервера Forge.
- `Spark108-AutoEndPortal-<версия>-dev.jar` используется как зависимость для разработки в ForgeGradle с MCP-именами.
