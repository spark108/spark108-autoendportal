# Spark108-AutoEndPortal

Мод для одиночной игры и сервера Minecraft 1.7.10 с Forge 10.13.4.1614. Рамка портала в край находится во вкладке «Декоративные блоки». Все рамки и зарегистрированные области активируются после первого убийства дракона Края в этом сохранении независимо от того, кто его убил. После победы новые рамки и области активируются сразу.

Для клиента и сервера положите `Spark108-Core-1.2.jar` в папку `mods` рядом с AutoEndPortal. Для сборки используется `lib/Spark108-Core-1.2-dev.jar`. [Spark108-Core](https://github.com/spark108/spark108-core)

## Конфигурация

Spark108-Core загружает две секции из `config/spark108/autoendportal`.

| Файл | Адрес в `/cmgr` | Содержимое |
| --- | --- | --- |
| `config.json` | `spark108.autoendportal.config` | Сумма награды и провайдер экономики. |
| `phrase.json` | `spark108.autoendportal.phrase` | Сообщения о победе, уведомление о закрытом портале, справка, результаты и ошибки команд. |

Оператор может менять настройки в игре. Изменения применяются сразу.

```text
/cmgr list spark108.autoendportal.config
/cmgr set spark108.autoendportal.config.giveMoneyAmount 1000
/cmgr list spark108.autoendportal.phrase
/cmgr set spark108.autoendportal.phrase.inactivePortalMessage &cПортал ещё закрыт.
/cmgr set spark108.autoendportal.phrase.command.deleted &aПортал №{id} удалён.
/cmgr reload
```

Все четыре шаблона сообщений о победе поддерживают `{player}` и коды цветов и форматирования вроде `&a`, `&l` и `&r`.

`inactivePortalMessage` задаёт личное сообщение при входе в неактивную рамку или зарегистрированную область. Оно поддерживает `{player}` и коды через `&` и приходит один раз за вход с паузой не менее 60 игровых тиков между сообщениями одному игроку.

Чтобы выдать награду за первую победу, укажите сумму в `giveMoneyAmount`. Значение `0` отключает выплату. Сумму получает игрок, которому засчитан смертельный удар. При успешном начислении ему показывается `dragonDefeatGiveMoneyKillerMessage`, а остальным игрокам — `dragonDefeatGiveMoneyMessage`. В обоих шаблонах `{money}` заменяется суммой. Без выплаты используются `dragonDefeatKillerMessage` для победителя и `dragonDefeatMessage` для остальных. Если дракон уже был побеждён в этом сохранении, награда задним числом не выдаётся.

```json
{
  "giveMoneyAmount": 0,
  "economyProvider": "vault"
}
```

Фразы команд в `phrase.json` используют ключи с префиксом `command.`. Шаблоны регистрации, удаления и `command.unknownId` поддерживают `{id}`. В `command.listEntry` доступны `{id}`, `{dimension}`, `{minX}`, `{y}`, `{minZ}`, `{maxX}`, `{maxZ}` и `{state}`. Команда `success` использует те же сообщения о победе, что и убийство дракона.

При обновлении с 1.0 перенесите свои тексты из `config.json` в `phrase.json`.

Провайдер `vault` использует зарегистрированную в Vault экономику Bukkit-совместимого сервера. Для подключения другой экономики вызовите `ru.spark108.autoendportal.economy.EconomyProviders.register(id, provider)` при инициализации мода-провайдера и укажите этот же `id` в `economyProvider`. Интерфейс `EconomyProvider` получает UUID, имя игрока и сумму. Возвращайте `true` после успешного начисления.

Выделение можно сделать встроенными командами, модом WorldEdit для Forge или плагином WorldEdit на Bukkit-совместимом Forge-сервере. При наличии WorldEdit команды `pos1`, `pos2` и `clear` вызывают его `//pos1`, `//pos2` и `//desel`. Встроенные `pos1` и `pos2` ставят точки в блоке у ног игрока. [WorldEdit 6.1 для Bukkit и Cauldron](https://dev.bukkit.org/projects/worldedit/files/880435)

Рамку выделения рисует Spark108-Core. Параметр `selectionPreviewEnabled` в `config/spark108/core/config.json` включает и выключает визуализацию. Его можно изменить командой `/cmgr set spark108.core.config.selectionPreviewEnabled false`. Команда `set` принимает прямоугольную или цилиндрическую область высотой в один блок. После активации блоки самой области заменяются на ванильные `minecraft:end_portal`.

| Команда | Действие |
| --- | --- |
| `/autoendportal` | Показать справку по командам. |
| `/autoendportal pos1` | Поставить первую точку выделения. |
| `/autoendportal pos2` | Поставить вторую точку выделения. |
| `/autoendportal clear` | Снять текущее выделение. |
| `/autoendportal set` | Зарегистрировать текущее выделение. |
| `/autoendportal list` | Показать ID, измерения, координаты и статус порталов. |
| `/autoendportal delete <id>` | Отменить ожидающий портал или убрать блоки созданного портала. |
| `/autoendportal reset` | Сбросить засчитанную победу и деактивировать порталы. |
| `/autoendportal success` | Засчитать победу игроку, выполнившему команду, и активировать порталы с настроенной наградой. |

После `reset` рамки и зарегистрированные области вновь ждут победы над драконом. Блоки порталов в больших областях убираются по чанкам. Следующее убийство дракона или вызов `success` открывает порталы и позволяет снова получить настроенную награду. Пока победа засчитана, повторный `success` сообщает об этом.

На сервере команды требуют права оператора уровня 2. Сборка выполняется на Java 8 командой `gradlew.bat build` в Windows или `sh ./gradlew build` в Linux. Оба JAR появятся в `build/libs`.

- `Spark108-AutoEndPortal-<версия>.jar` устанавливается в `mods` клиента или сервера Forge.
- `Spark108-AutoEndPortal-<версия>-dev.jar` используется как зависимость для разработки в ForgeGradle с MCP-именами.
