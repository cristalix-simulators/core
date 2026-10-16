# Code-review Alien Simulator (alien-simulator + simulator-core), 2026-10-14

Для разработчика. Статический разбор двух репозиториев, ветка `main` в обоих:

| Репозиторий | Коммит | Java-файлов | Строк | Тестов |
|---|---|---|---|---|
| `alien-simulator` (`commons`, `plugin`, `mod`, `event-commons`, `event-plugin`, `event-mod`) | `9ff6111` | 303 | ~20,3k | 0 |
| `simulator-core` (`commons`, `plugin`, `mod`, `event-plugin`, `queue-plugin`, сервисы `booster`/`event`/`bot`, `tower-payload`) | `fbf3062` | 866 | ~65,4k | 44 файла |

Все находки подтверждены чтением кода. Для каждого канала клиент → сервер я прошёл путь от
`PayloadListener` до мутации состояния игрока, для каждого доната прочитал процессор и место, где
покупка проверяется. Исходников библиотеки `dev.matswuuu.message` (MessageService) и ядра Cristalix
локально нет, поэтому всё, что зависит от их поведения, вынесено в «Чего я не проверил». Клиентский
мод ядра (~16,9k строк) я просмотрел только на утечки глобальных слушателей.

## TL;DR

Главная тема: **изменяемое состояние, которое случайно стало общим**. `BigNumber` мутабельный, `Stat`
мутабельный, и в трёх местах код отдаёт наружу живой объект вместо копии:

- `Alien.getStats()` при каждом вызове прибавляет статы второй эволюции к сохранённому стату первой.
  Вызывается при сериализации пришельца клиенту, при пересчёте статов игрока и в компараторе сортировки
  инвентаря, где список статов присылает клиент. Производство пришельца растёт само по себе, а игрок
  может разогнать его спамом запроса сортировки;
- `GameObjectRewardHandler` кладёт в предмет игрока тот же `BigNumber`, что лежит в конфиге награды.
  Дальше переработка руды, добыча и использование бустера меняют этот объект на месте, то есть награду
  квеста, батлпасса и гайда для всех следующих игроков;
- в `simulator-core` бустеры приходят из сокета и прямо в его потоке правят `HashMap` активных бустеров и
  fastutil-кеш статов игрока, который главный поток читает каждую секунду при начислении эфира.

Вторая тема: **сохранение теряет половину состояния**. Переработчик руды не сохраняется вовсе: всё, что
игрок положил в него, пропадает при выходе, и купленная за донат «офлайн-переработка» не срабатывает
никогда. Руда при каждом входе пересоздаётся полной, поэтому перезаход заменяет платный «обновитель
шахты». Мешок НЛО тоже не сохраняется.

Третья: **платные функции закрыты только в интерфейсе**. Платные слоты инкубатора и фабрики, сортировка
инвентаря и лимит одноразовых товаров проверяются в меню или на клиенте, а обработчики пакетов их не
проверяют. Множитель скорости из настроек сервер применяет без верхней границы: это легальный спидхак.
Весь донат бесплатен на любом сервере, где `PROFILE` не равен ровно `"prod"`, а `docker-compose.prod.yml`
эту переменную не задаёт и смотрит в чужой конфиг-репозиторий на ветке `dev`.

Четвёртая: **донатный выбор эволюции стирает всю стопку** выборщиков при первом использовании, а
покупка дополнительных слотов не обновляет перки, и авто-перенос пришельцев видит слоты только после
перезахода.

Пятая: **тестов нет в alien-simulator, а тесты ядра не запускаются в CI**. Пайплайн ядра гоняет тесты
только у сервисов и `queue-plugin`, а 37 тестовых классов `plugin` и `commons` в CI не попадают.

Что спасает: обработчик квестов, крутка кейсов, бластер в ивентах и раздача очков ивентов написаны
аккуратно и годятся как образец (см. «Что сделано хорошо»).

| # | Severity | Файл | Суть |
|---|---|---|---|
| 1 | 🔴 Critical | `commons/.../alien/Alien.java:76-95` | `getStats()` мутирует статы эволюций при каждом вызове, рост производства без предела |
| 2 | 🔴 Critical | `core plugin/.../reward/handler/player/GameObjectRewardHandler.java:30-34` | Предмет из награды получает `BigNumber` конфига, и любые правки количества меняют награду для всех |
| 3 | 🔴 Critical | `core plugin/.../booster/BoosterService.java:82-98` | Бустеры правят `HashMap` и кеш статов игрока из потока сокета |
| 4 | 🔴 Critical | `incubator/listener/PlaceSlotOccupantPayloadListener.java:38-69` | Платные слоты инкубатора и фабрики доступны без покупки одним пакетом |
| 5 | 🔴 Critical | `incubator/IncubatorService.java:451-460` | Применение выборщика эволюции удаляет всю донатную стопку |
| 6 | 🔴 Critical | `player/persistence/AlienSimulatorPlayerDocument.java:32-37` | Переработчик руды не сохраняется: руда пропадает, «офлайн-переработка» не работает |
| 7 | 🔴 Critical | `mine/OreService.java:205-233` ← `mine/persistent/OreDocument.java:29-34` | Состояние руды выбрасывается при входе: перезаход = бесплатный «обновитель шахты» |
| 8 | 🔴 Critical | `core plugin/.../donate/DonateService.java:209-212`, `docker-compose.prod.yml` | Донат бесплатен везде, кроме `PROFILE=prod`, а prod-compose `PROFILE` не задаёт |
| 9 | 🟠 High | `core plugin/.../settings/SpeedSettingsHandler.java:21-40` | Множитель скорости из пакета без границ: серверный спидхак |
| 10 | 🟠 High | `core plugin/.../player/FakeMiningService.java:24-98` | `HashMap` майнинга из netty-потока, нет проверки дистанции |
| 11 | 🟠 High | `DonateService.java:221-236`, `lootbox/LootBoxService.java:261-293` | Товар выдаётся в потоке инвойса: инвентарь, перки и Bukkit API не с главного потока |
| 12 | 🟠 High | `DonateService.java:160-165` | Лимит покупок донат-товара проверяется только в интерфейсе: двойной клик = двойная оплата |
| 13 | 🟠 High | `incubator/listener/SkipEggGrowingPayloadListener.java:47-68` | Ускорение яйца: цена и цель фиксируются до оплаты, яйцо успевает вылупиться или смениться |
| 14 | 🟠 High | `EvolutionSelectorDonateProcessor.java:35` и ещё 7 мест | Результат `addItem` после оплаты не проверяется: при полном инвентаре товар исчезает |
| 15 | 🟠 High | `IncubatorService.java:281-345,494-527` | Кеш статов не сбрасывается при авто-переносе, авто-скрещивании и очистке эволюции |
| 16 | 🟠 High | `incubator/AdditionalSlotsDonateProcessor.java:23-27` | Покупка доп. слотов не обновляет перки: авто-перенос и автогроуэр не видят слоты до релога |
| 17 | 🟠 High | `mine/OreService.java:83-84,273` | Время респавна руды учитывается дважды, стат скорости респавна почти не работает |
| 18 | 🟠 High | `core commons/.../random/IntRange.java:23-25` | `IntRange.random()` никогда не возвращает максимум |
| 19 | 🟠 High | `core plugin/.../battlepass/listener/BattlePassRewardEventListener.java:43-76` | «Забрать всё» применяет тип бесплатной награды к премиум-наградам |
| 20 | 🟠 High | `alien/AlienService.java:58-67,103-106` | Авто-продажа выбрасывает производство меньше 1 эфира в секунду |
| 21 | 🟠 High | `alien/AlienCalculator.java:25-28` | Лотерея удвоения внутри «производства в секунду»: офлайн-доход, денежный мешок и статистика случайны |
| 22 | 🟠 High | `shop/handler/OrePickaxeHandler.java:24-25` | Покупка кирки при уже имеющейся списывает деньги и ничего не даёт |
| 23 | 🟠 High | `alien/AlienEvolutionFactory.java:33-39` | При загрузке статы эволюций обрезаются по диапазону: бонус скрещивания пропадает после релога |
| 24 | 🟠 High | `core plugin/.../rebirth/talent/TalentService.java:135-174` | Таланты: в сессии награда за каждый ранг, после релога одна на узел; сброс не снимает статы |
| 25 | 🟠 High | `event-plugin/.../starexpedition/tower/TowerService.java:83-92` | Башня «Звёздной экспедиции» не добавляется в мир, ивент не работает |
| 26 | 🟠 High | `core event-plugin/.../lifecycle/EventLifecycleService.java:96-141` | `end()` не идемпотентен, а гидра и башня вызывают его в дополнение к таймеру |
| 27 | 🟠 High | `core queue-plugin/.../QueueModule.java:65-74`, `SimulatorModule.java:676` | Периодические задачи без try/catch умирают навсегда после первого исключения |
| 28 | 🟠 High | `core plugin/.../game/UseItemHandler.java:51-57`, `booster-service/.../BoosterService.java:40-41` | Бустер-предмет списывается до ответа сервиса, очередь бустеров живёт только в памяти |
| 29 | 🟠 High | `core queue-plugin/.../queue/QueueService.java:99-148` | Очередь вынимает игроков и не проверяет результат переноса |
| 30 | 🟠 High | `simulator-core/.gitlab-ci.yml:85` | Тесты `plugin` и `commons` не запускаются в CI, в alien-simulator тестов нет |
| 31-52 | 🟡 Medium | разное | `equals/hashCode` игрока по всем полям, двойной показ статов на клиенте, кейсы с нулевым количеством, НЛО на каждом тике, гонки в сервисах, удаление предметов без проверок, коллизия тегов образов |
| 53-70 | ⚪ Low | разное | Шаблонный README, админ-инструмент в моде, заглушка `#?` в HUD, хеш вместо id слота, устаревшие комментарии, мёртвый код |

---

## 🔴 Critical

### 1. `Alien.getStats()` мутирует статы эволюций при каждом вызове

`alien-simulator/commons/src/main/java/dev/matswuuu/simulator/alien/alien/Alien.java:76-95`

```java
public Collection<Stat> getStats() {
    Map<String, Stat> stats = new HashMap<>();
    for (Stat stat : this.stats) {
        stats.put(stat.getName(), stat.copy());          // база копируется
    }
    for (AlienEvolution evolution : evolutions) {
        for (Stat stat : evolution.getStats()) {         // живой Set (AlienEvolution.java:59-62)
            Stat existing = stats.get(stat.getName());
            if (existing != null && existing.canMerge(stat)) {
                existing.merge(stat);                    // :87  this.value += other.value
            } else {
                stats.put(stat.getName(), stat);         // :89  кладётся живой объект, не копия
            }
        }
    }
    return stats.values();
}
```

Базовые статы копируются, а статы эволюций нет. Если у пришельца две эволюции с одинаковым именем
стата и этого стата нет в базе, первая эволюция кладётся в карту как есть, а вторая сливается в неё
через `merge`. То есть каждый вызов `getStats()` прибавляет значение второй эволюции к сохранённому
значению первой.

Это не редкий случай. `EggHatchingService.hatchEgg:140-145` выбирает эволюции через
`WeightedRandomPicker.pick(count)`, то есть с повторами, и одна эволюция может выпасть дважды. Две копии
дают ровно эти условия.

Вызовов много:

- `AlienSimulatorPlayer.java:38-44` регистрирует провайдер статов, который зовёт `alien.getStats()` для
  каждого пришельца на фабрике. Он работает при каждом пересчёте статов после `invalidateStatCache()`,
  по разу на каждое запрошенное имя стата;
- сериализация пришельца клиенту. `GameObjectMapper.java:44-46` вешает `StoredStatsMixin` (сериализация
  через поле) только на `Aura` и `Pet`. Для `Alien` Jackson берёт геттер, поэтому каждое обновление
  слота инкубатора, меню слота и загрузка страницы инвентаря проходят через мутирующий `getStats()`;
- сортировка инвентаря. `InventorySortingService.java:53-68` строит компаратор по списку
  `orderedStatNames` из пакета клиента, длина списка ничем не ограничена, а `getStatValue:109-123`
  зовёт `getStats()` на каждом сравнении. Страница `alien` идёт через
  `RequestLoadItemsAlienPayloadListener.java:25-35`, и проверки покупки сортировщика на сервере нет (№47).

Отсюда эксплойт: игрок шлёт запрос сортировки страницы пришельцев с длинным списком статов, каждый
запрос делает `n log n × k` вызовов `getStats()`, стат эволюции растёт, потом пришелец ставится на
фабрику (`placeAlien` сбрасывает кеш) и производит с раздутым множителем. До перезахода рост не
ограничен. При загрузке `AlienEvolutionFactory.normalize` обрезает значение по диапазону определения
(это отдельная проблема, №23), но заработанный эфир и деньги остаются.

Если ветка `else` срабатывает для стата другого типа с тем же именем (`canMerge` вернул `false`),
`put` заменяет копию базового стата статом эволюции, и базовое значение выпадает из суммы.

**Рекомендация:** в цикле по эволюциям класть `stat.copy()`, а `AlienEvolution.getStats()` отдавать
неизменяемым видом, как уже сделано в `getRawStats()`. Повесить `StoredStatsMixin` и на `Alien`, чтобы
клиент получал сохранённые значения (см. №32). Отдельно решить, нужны ли повторы в `hatchEgg`:
`applyEvolution` дубли по имени запрещает (`IncubatorService.java:443-449`), а вылупление их создаёт.

---

### 2. Награда отдаёт игроку `BigNumber` из конфига, и правки количества меняют награду для всех

`simulator-core/plugin/src/main/java/dev/matswuuu/simulator/reward/handler/player/GameObjectRewardHandler.java:28-35`

```java
public void reward(SimulatorPlayer target, GameObjectReward reward) {
    GameObject object = gameObjectService.create(reward.getName(), target);
    if (object instanceof CountableItem countableItem) {
        countableItem.setQuantity(reward.getQuantity());   // тот же объект, что в конфиге
    }
    playerService.addItem(target, object);
}
```

`BigNumber` мутабельный: `add`, `subtract`, `multiply`, `set` меняют `this` (`BigNumber.java:147-207,451-460`).
Если у игрока ещё нет стопки такого предмета, `SimulatorPlayerInventory.addItem:65-85` кладёт объект в
инвентарь как есть, и количество предмета игрока становится ссылкой на значение из конфига квеста,
батлпасса, гайда или перерождения.

Места, которые потом меняют это количество на месте:

| Где | Что |
|---|---|
| `alien mine/OreService.java:300` | `rawOreItem.getQuantity().add(...)` при добыче |
| `alien mine/recycler/OreRecyclingService.java:133` | `existingEvolite.get().getQuantity().add(...)` при переработке |
| `alien mine/recycler/OreRecycler.java:21-24,48` | `merge` и `set` у руды в переработчике |
| `core game/UseItemHandler.java:72` | `getQuantity().subtract(quantity)` при частичном использовании |
| `core awakening/listener/AwakeningPurchaseListener.java:70` | `subtract(1)` у катализатора |

Сценарий: квест даёт 10 эволита. Первый игрок получает стопку, ссылающуюся на `BigNumber(10)` из
конфига, перерабатывает руду, и в его стопку (то есть в конфиг) добавляется ещё 30. Следующий игрок
получает за тот же квест 40. С бустерами обратный эффект: частичное использование уменьшает награду для
всех, пока конфиг не перезагрузят.

**Рекомендация:** `reward.getQuantity().copy()` в обработчике и копирование во всех `setQuantity` на
границе конфиг → игрок. Надёжнее сделать `BigNumber` неизменяемым или хотя бы убрать мутацию на месте из
`UseItemHandler` и `AwakeningPurchaseListener`. Заодно `BigNumber.ZERO` (`BigNumber.java:20`) сейчас тоже
общий мутабельный экземпляр, и его отдают из `getOrDefault` в нескольких местах (№60).

---

### 3. Бустеры правят `HashMap` и кеш статов игрока из потока сокета

`simulator-core/plugin/src/main/java/dev/matswuuu/simulator/booster/BoosterService.java:82-98`,
`booster/handler/StatBoosterHandler.java:40-48,67-74`, `player/SimulatorPlayer.java:65,121-159`

```java
socketClient.addListener(BoosterStartPayload.class, (_, payload) ->
        startBooster(payload.getBooster()));        // runningBoosters.put, applyBooster
socketClient.addListener(BoosterEndPayload.class, (_, payload) ->
        removeBooster(payload.getBooster()));       // runningBoosters.remove
```

`runningBoosters` и `wadaBoosters` это обычные `HashMap` (`:32-33`). `applyBooster` и `removeBooster`
вызывают `simulatorPlayer.invalidateStatCache(...)`, то есть `remove` на `Object2ObjectOpenHashMap`
(`SimulatorPlayer.java:65`). Одновременно главный поток раз в секунду считает производство
(`AlienService.produceResources`), читает и пишет тот же `statValueCache` в `getStatValue` и через
`BoosterStatProvider.getStats` итерирует `runningBoosters`.

Последствия: `ConcurrentModificationException` в таймере начисления эфира, который обрывает цикл по
игрокам на этом тике, и порча открытой адресации fastutil-карты, после которой поиск может зациклиться и
повесить главный поток.

Авторы этот паттерн знают. `BattlePassService.java:54-55` оборачивает обработчик сокета в
`MinecraftServer.SERVER.postToMainThread`, `EventService.java:331` делает так же, `ChatService.java:223-227`
переносит broadcast на главный поток. В `BoosterService` этого нет, как и в `EventService` для
`EventStartPayload` и в `RestartService.handleState`.

**Рекомендация:** обернуть все четыре слушателя `BoosterService` в `postToMainThread`, как в
`BattlePassService`. Для `EventService` и `RestartService` тоже, там последствия мягче (`activeEvents`
уже `ConcurrentHashMap`), но `Wada.getAlertManager()` и смена статуса реалма тоже идут из сокета.

---

### 4. Платные слоты инкубатора и фабрики доступны без покупки одним пакетом

`alien-simulator/plugin/.../incubator/listener/PlaceSlotOccupantPayloadListener.java:38-69` →
`incubator/IncubatorService.java:234-279`

```java
// PlaceSlotOccupantPayloadListener
IncubatorSlot incubatorSlot = simulatorPlayer.getIncubatorSlot(payload.getSlotId()).orElse(null);
...
requirePlacementAllowed(egg, incubatorSlot.getWorldId());   // проверяет только мир яйца
incubatorService.placeEgg(simulatorPlayer, egg, incubatorSlot);
```

```java
// IncubatorService.placeEgg
if (incubatorSlot.getEgg() != null) throw ...;
playerService.takeItem(simulatorPlayer, egg);
incubatorSlot.placeGrowingEgg(egg);
```

Платные слоты лежат в карте игрока всегда: `initializeInitialSlots:129-174` создаёт все слоты из
конфига, а `normalizeSlots:189-216` только выставляет флаг `available` (`isAvailable:183-187`). Флаг
проверяет одно место, меню: `IncubatorSlotMenu.openDonateIfNotAvailable:26-35`. Ни `placeEgg`, ни
`placeAlien`, ни `mergeFactorySlots`, ни `removeOccupant` на `available` не смотрят. `slotId` клиент знает:
он приходит в данных визуального объекта (`IncubatorSlotModel.java:68-70`).

Значит модифицированный клиент шлёт `PLACE_SLOT_OCCUPANT` с id платного слота и пользуется
дополнительными инкубаторами и фабричными слотами без доната `additional-slots`. Фабричные слоты дают
производство напрямую, `AlienCalculator.productionPerSecond(player)` суммирует все занятые слоты без
оглядки на `available`.

Кроме того, ни один обработчик слотов не проверяет, что игрок находится в мире слота или что мир ему
открыт (`worldService.isAvailable`). Инкубатором закрытой локации можно управлять удалённо, ограничивает
только совместимость яйца с миром.

**Рекомендация:** в `placeEgg`, `placeAlien` и `mergeFactorySlots` отказывать при `!slot.isAvailable()`,
а `available` пересчитывать на покупке (см. №16). Проверку доступности мира слота добавить туда же.

---

### 5. Применение выборщика эволюции удаляет всю донатную стопку

`incubator/IncubatorService.java:451-460`

```java
if (consumeSelector) {
    EvolutionSelector selector = simulatorPlayer.getInventory()
            .<EvolutionSelector>getItem(EvolutionSelector.TYPE).orElse(null);
    ...
    playerService.takeItem(simulatorPlayer, selector);   // removeItem всей стопки
}
```

`EvolutionSelector` это `CountableItem` (`commons/.../EvolutionSelector.java:11`), и продаётся он
пачками: `EvolutionSelectorDonateProcessor.java:31-36` создаёт один предмет с `quantity = count`.
`takeItem` вызывает `SimulatorPlayerInventory.removeItem:92-98`, который удаляет объект из мультимапы
целиком.

Игрок купил 10 выборщиков за кристаллы, применил один, и пропали все 10. Рядом в том же методе эволит
списывается правильно, по одному (`:466-471`), и очиститель в `clearEvolution` тоже (`:514-519`).
Выборщик единственный, у кого списание сделано через `takeItem`.

**Рекомендация:** списывать по одной единице так же, как эволит. Лучше вынести это в
`SimulatorPlayerService.takeItem(player, item, BigNumber amount)` и убрать ручные копии логики.

---

### 6. Переработчик руды не сохраняется: руда пропадает, «офлайн-переработка» не работает

`player/persistence/AlienSimulatorPlayerDocument.java:32-37`, `player/AlienSimulatorPlayer.java:33`,
`mine/recycler/OreRecyclingService.java:190-199`

```java
// AlienSimulatorPlayerDocument
private List<IncubatorSlotDocument> incubatorSlots;
private List<FactorySlotDocument> factorySlots;
private List<AutoGrowerDocument> autoGrowers;
private List<OreDocument> ores;
private OrePickaxeDocument pickaxe;
private UfoDocument ufo;
// oreRecycler здесь нет
```

`OreRecycler` живёт только в поле `AlienSimulatorPlayer.oreRecycler`, документ его не пишет и не
читает, другого сохранения нет (поиск по `getOreRecycler`/`setOreRecycler` находит только сервисы).
Игрок сдаёт всю добытую руду на плиту (`addInputOres:295-310` забирает её из инвентаря), НЛО тоже
сгружает туда мешок (`UfoService.depositBag:277-288`). При выходе всё содержимое переработчика пропадает.

`giveOfflineRecyclerOres` проверяет `recycler.hasInputOres()` на `:199`. После загрузки переработчик
всегда пуст, поэтому метод выходит раньше любого начисления. Донат `offline-recycler` не работает ни у
одного игрока ни разу.

**Рекомендация:** сохранять `inputItems`, `nextRecycleTime`, `recyclingStartTime` в документе игрока.
До исправления снять `offline-recycler` с продажи.

---

### 7. Состояние руды выбрасывается при входе: перезаход = бесплатный «обновитель шахты»

`mine/persistent/OreDocument.java:29-34`, `mine/OreService.java:205-233`

```java
// OreDocument.bind
object.setName(getName());
object.setLastBreakTime(getNextRespawnTime());
object.setWorldName(getWorldName());
// currentBlockData не восстанавливается
```

```java
// OreService.initializeOres
for (Ore ore : simulatorPlayer.getOres()) {
    CustomBlockData blockData = ore.getCurrentBlockData();     // null у каждой загруженной руды
    boolean exists = blockData != null && presetOres.stream()...;
    if (!exists) simulatorPlayer.removeOre(ore);               // удаляются все
}
for (WorldOreDefinition presetOre : presetOres) {
    Ore ore = simulatorPlayer.getOre(...).orElseGet(() -> gameObjectService.create(oreDefinition));
    ore.setCurrentBlockData(new CustomBlockData(blockData));   // стоящий блок
    ...
}
```

Загруженная руда приходит без `currentBlockData`, первый цикл удаляет её всю, второй создаёт новую
стоящую руду с `lastBreakTime = 0`. Сохранённое время респавна никогда не используется, а при
сохранении каждый раз пишется документ на каждую точку руды.

Итог: выход и вход (или переход на другой реалм) возвращает всю шахту целой. Это ровно то, что продаёт
донат `mine-refresher` (`MineRefresherDonateProcessor`, `MineRefresherUseItemHandler` →
`OreService.refreshMine:238-249`), и заодно обход таймеров респавна.

**Рекомендация:** восстанавливать `currentBlockData` из `blockKey` и сохранённого состояния (сломан или
нет), а в `initializeOres` сравнивать по `blockKey` документа, а не по `currentBlockData`.

---

### 8. Донат бесплатен везде, кроме `PROFILE=prod`, а prod-compose `PROFILE` не задаёт

`simulator-core/plugin/.../donate/DonateService.java:209-212`, `SimulatorPlugin.java:19-20`,
`alien-simulator/docker-compose.prod.yml`

```java
if (!SimulatorPlugin.PROFILE.equals("prod")) {
    processPurchase(simulatorPlayer, purchaseData);
    return CompletableFuture.completedFuture(BYPASS_RESULT);
}
```

Проверка открыта по умолчанию: любое значение, кроме точной строки `prod`, выдаёт товар без счёта.
Опечатка вроде `production` или `Prod` превращает боевой сервер в бесплатный донат.

`docker-compose.prod.yml` при этом выглядит устаревшим:

- нет `PROFILE` и `SIMULATOR_NAMESPACE`. Если их нет и в `app_secrets.env`, сервер падает на
  `Objects.requireNonNull` при загрузке класса; если там другое значение, донат бесплатный;
- `CONFIG_GIT_URL` указывает на `.../matswuuu/nnnights/configs.git`, ветка `dev`, тогда как test берёт
  `.../simulators/configs.git`, ветка `test`;
- коллекция задаётся через `DB_COLLECTION`, а test использует `MONGO_PLAYER_COLLECTION` и
  `MONGO_PRODUCTION_STATS_COLLECTION`;
- описан только `game-server`, без ивент-сервера и очереди.

На test-серверах (`PROFILE: test`) донат бесплатный по замыслу. Коллекция там отдельная
(`alien-players-test`), так что это риск только для тестовых данных.

**Рекомендация:** перевернуть условие: бесплатно только при явном `PROFILE` из списка `dev`/`test`,
иначе счёт. Привести `docker-compose.prod.yml` к виду test-файла с явным `PROFILE: prod`.

---

## 🟠 High

### 9. Множитель скорости из пакета без границ: серверный спидхак

`simulator-core/plugin/.../settings/SpeedSettingsHandler.java:21-40`,
`settings/listener/PlayerSettingsUpdateListener.java:35-39`

```java
double multiplier = settings.getSpeedMultiplier();               // из пакета sim:upd-settings
double speed = simulatorPlayer.getStatValue(Stats.SPEED).toDouble();
AttributeModifier modifier = new AttributeModifier(UUID.randomUUID(), MODIFIER_NAME,
        speed * multiplier, AttributeModifier.Operation.ADD_NUMBER);
```

Клиентский слайдер ограничен диапазоном 0..1 (`mod/.../player/SettingsPage.java:102-117,132-136`), а
сервер принимает любой `double` и выставляет атрибут скорости сам. Пакет с `speedMultiplier = 50`
даёт законную с точки зрения сервера скорость, античит её не тронет. Отрицательное значение тоже
проходит.

Тот же обработчик заменяет объект настроек игрока целиком и на каждое сообщение прогоняет
`HidePlayerSettingsHandler.java:24-38` по всем игрокам онлайн (hide/show пакеты) и пишет строку в лог.
Слайдер шлёт обновление на каждый шаг, а модифицированный клиент может слать без паузы.

**Рекомендация:** зажимать `speedMultiplier` в `[0, 1]` на сервере, валидировать остальные поля
настроек, поставить простой кулдаун на `sim:upd-settings`.

---

### 10. `HashMap` майнинга из netty-потока, нет проверки дистанции

`simulator-core/plugin/.../player/FakeMiningService.java:21,24-47,54-98`

```java
private final Map<UUID, MiningSession> mining = new HashMap<>();

ProtocolInjector.getInstance().register(PacketPlayInBlockDig.class, event -> {
    switch (digType) {
        case START_DESTROY_BLOCK -> startMining(player, pos);   // mining.put
        case ABORT_DESTROY_BLOCK -> stopMining(player);          // mining.remove
    }
}, 0);

public void tick() {                                             // главный поток, каждые 2 тика
    mining.entrySet().removeIf(e -> { ... });
}
```

Обработчик пакета работает в потоке сети (так устроены перехватчики пакетов этого типа), `tick` в
главном. Обычный `HashMap` под одновременными `put` и `removeIf` даёт
`ConcurrentModificationException` и потерю сессий. `startMining` к тому же читает `getWorldData` игрока
не с главного потока.

`startMining` не проверяет ни дистанцию до блока, ни что игрок в зоне шахты, ни направление взгляда.
`FakeBlockBreakOreEventListener.java:28-43` тоже ничего не проверяет. Клиент может ломать любую руду
шахты, стоя в одной точке. Скорость ограничена только временем ломания одной сессии.

**Рекомендация:** класть сессию через `ConcurrentHashMap` или переносить обработку на главный поток,
проверять дистанцию до блока (обычные 6 блоков) и зону шахты.

---

### 11. Товар выдаётся в потоке инвойса

`simulator-core/plugin/.../donate/DonateService.java:221-236`, `lootbox/LootBoxService.java:261-293`,
`lootbox/listener/RollLootBoxPayloadListener.java:44-57`

```java
return invoiceService.bill(playerId, purchaseData.invoice())
        .whenComplete((result, e) -> {
            if (result.isSuccess()) {
                processPurchase(simulatorPlayer, purchaseData);   // поток ответа сокета
            }
        });
```

`processPurchase` правит `purchasedDonate`, инвентарь, перки, слоты инкубатора (`normalizeSlots`), НЛО
(`spawnUfo`), атрибуты игрока (`JetpackDonateProcessor` зовёт `setAllowFlight`). Всё это идёт из того
потока, который завершил future инвойса, параллельно с тиками главного потока.

Донатный кейс хуже: в `LootBoxService.roll:266-293` после `deduct` в том же потоке вызываются
`requirementService.callListeners`, `SoundUtils.play` (Bukkit API) и через `RollLootBoxPayloadListener`
`giveRewards`, то есть добавление предметов в инвентарь.

**Рекомендация:** всё после `bill` выполнять через `postToMainThread`, как в
`EventService.givePoints:331`.

---

### 12. Лимит донат-товара проверяется только в интерфейсе

`DonateService.java:160-165`, `donate/config/DonateProductProperties.java:22`

`limit` по умолчанию равен 1, но `isLimitReached` используется только для подсветки в меню
(`SimulatorBalanceProvider.java:32-34`, `DonateButtonManager.java:44`). `proceedPurchase` его не
проверяет, `canPurchase` по умолчанию разрешает всё. Двойной клик по кнопке, пока меню не обновилось,
выставляет два счёта за одноразовый товар.

Последствия по товарам:

- `DonateUfoDonateProcessor.java:29-36` при второй покупке заменяет `ServerUfo`, не убирая сущность
  старого. Старое НЛО остаётся висеть в мире навсегда;
- `DonatePickaxeDonateProcessor.java:29-35` молча перезаписывает текущую кирку;
- перки (`auto-merge`, `offline-income`, `jetpack` и другие) второй раз просто списывают кристаллы.

Тот же лимит у рантайм-товаров: `DonateCurrencyAdapter.onLootBoxAdded` не выставляет `limit`, поэтому
донатный кейс после первой покупки помечается в балансе как «куплено». У `skip-egg-grow` лимит снят
явно (`SkipEggGrowDonateProcessor.java:38`), у кейсов нет.

**Рекомендация:** проверять `isLimitReached` в `DonateService.proceedPurchase` до счёта и держать
per-player флаг «покупка в процессе», чтобы второй запрос отклонялся до ответа инвойса.

---

### 13. Ускорение яйца: цена и цель фиксируются до оплаты

`incubator/listener/SkipEggGrowingPayloadListener.java:47-68`, `egg/SkipEggGrowDonateProcessor.java:55-68`

Цена считается по текущему яйцу, `canPurchase` проверяет, что яйцо в слоте ещё растёт, потом идёт
счёт, а `process` после оплаты снова ищет растущее яйцо в слоте. Между проверкой и оплатой проходит
время ответа инвойса, и за это время:

- яйцо может вылупиться само (`hatch()` раз в секунду), и `process` ничего не найдёт. Кристаллы
  списаны, `purchasedDonate` увеличен, ускорять нечего;
- игрок может вынуть яйцо и положить другое, дороже. Ускорится новое по цене старого;
- двойной клик проходит `canPurchase` дважды, второй счёт оплачивает пустой слот.

Если тот же товар купить через общий канал `sim:donate-buy`, `purchaseData.data()` будет `null`, и
`findGrowingSlot` упадёт с NPE до счёта.

**Рекомендация:** запоминать id яйца в `SkipEggGrowingPayload` и в `process` требовать именно его, а
при неудаче возвращать кристаллы или хотя бы не списывать: проверить ещё раз перед `bill`
недостаточно, нужен флаг «в процессе» как в №12.

---

### 14. Результат `addItem` после оплаты не проверяется

`SimulatorPlayerService.addItem` возвращает `false` и показывает «нет места», если лимит инвентаря
достигнут. Вызовы, которые результат игнорируют:

| Где | Чем платили |
|---|---|
| `incubator/EvolutionSelectorDonateProcessor.java:35` | кристаллы |
| `incubator/EvolutionCleanserDonateProcessor.java:35` | кристаллы |
| `mine/donate/MineRefresherDonateProcessor.java:35` | кристаллы |
| `mine/donate/MineralBoxDonateProcessor.java:59` | кристаллы |
| `core booster/BoosterDonateProcessor.java:36` | кристаллы |
| `core lootbox/LootBoxService.java:307` | валюта кейса |
| `core reward/handler/player/GameObjectRewardHandler.java:34` | награда помечена полученной |
| `mine/OreService.java:295-297` | руда, добытая киркой |

Во всех случаях оплата или отметка «получено» уже произошла, а предмет пропадает. В `mineOre` хуже:
объект создаётся, `addItem` отказывает, а количество потом прибавляется к объекту, которого нет в
инвентаре.

Добавляет случаев способ счёта лимита. `SimulatorPlayerInventory.addItem:65-85` сравнивает число записей
этого типа с лимитом до того, как пробует сложить предмет в существующую стопку. При лимите 1 на тип
вторая покупка выборщика не сложится в первую стопку, а получит отказ.

**Рекомендация:** для счётных предметов сначала пробовать сложить в стопку и только потом считать
лимит. В процессорах доната выдавать предмет до счёта нельзя, поэтому проверять место в `canPurchase`,
как уже делает `MineralBoxDonateProcessor` (правда, с ошибкой единиц, №33).

---

### 15. Кеш статов не сбрасывается при авто-переносе, авто-скрещивании и очистке эволюции

`incubator/IncubatorService.java:281-304,306-345,494-527`, `egg/EggHatchingService.java:135-177`

`invalidateStatCache()` вызывается в ручных путях: `placeAlien:278`, `mergeFactorySlots:382`,
`removeOccupant:426`, `applyEvolution:489`. В автоматических путях его нет:

- `moveAlienToFactory` переносит вылупившегося пришельца на фабрику. Его статы (`money`,
  `production-amount`, `double-chance`) в кеше игрока не учтены;
- `mergeFactoryAliens` (донат `auto-merge`) заменяет двух пришельцев одним более сильным;
- `clearEvolution` удаляет эволюцию, и бонус удалённой эволюции остаётся в кеше.

Основной поток игры у доната авто-скрещивания и автогроуэра идёт ровно этими путями. Кеш обновится при
следующем ручном действии, смене питомца или ауры, при старте бустера (и то только по его стату).

**Рекомендация:** сбрасывать кеш в `moveAlienToFactory`, `mergeFactoryAliens` и `clearEvolution`. Лучше
сделать это одним местом: метод `setAlien` слота через сервис, который сам сбрасывает кеш.

---

### 16. Покупка доп. слотов не обновляет перки

`incubator/AdditionalSlotsDonateProcessor.java:23-27`, `IncubatorService.isAvailable:183-187`

```java
public void process(AlienSimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
    incubatorService.normalizeSlots(simulatorPlayer);   // перки не пересобраны
}
```

`isAvailable` смотрит на `simulatorPlayer.hasPerk("additional-slots")`, а набор перков собирает
`PerkService.initializePerks`. Остальные процессоры перков его зовут (`AutoMergeDonateProcessor:27`,
`OfflineEggGrowDonateProcessor:27` и ещё восемь), этот нет. После покупки `normalizeSlots` снова
выставляет `available = false`.

Меню смотрит не на флаг, а на `purchasedDonate` (`IncubatorSlotMenu.java:27-28`), поэтому вручную слоты
работают сразу. А `moveAlienToFactory:288-292` и автогроуэр (`AutoGrowerService.java:71`,
`getAvailableIncubatorSlots`) фильтруют по `isAvailable` и новые слоты не видят до перезахода.

**Рекомендация:** вызвать `perkService.initializePerks` перед `normalizeSlots`, а проверки в меню и
сервисе свести к одному источнику.

---

### 17. Время респавна руды учитывается дважды

`mine/OreService.java:83-84,273`

```java
// breakOres
ore.setLastBreakTime(now + ore.getRespawnInterval().toMillis());       // :273, «когда можно вернуть»

// updateOres
long nextRespawn = (long) (ore.getLastBreakTime()
        + ore.getRespawnInterval().toMillis() / oreRespawnSpeed);       // :83-84, ещё интервал
```

`lastBreakTime` уже хранит момент, когда руда может вернуться (это прямо описано в javadoc
`Ore.isMined`), а `updateOres` прибавляет к нему ещё один интервал, делённый на скорость. Без стата
руда возвращается через `2 × interval`, со статом скорости 2 через `1,5 × interval` вместо `0,5 ×`.
Стат `ore-respawn-speed` никогда не опустит время ниже одного полного интервала.

Тот же смысл поля ломает НЛО: `refreshMine:245` выставляет стоящей руде `lastBreakTime` в будущем, а
`UfoService.findNearestOre:163` пропускает руду с `lastBreakTime > now`. После донатного обновителя НЛО
игнорирует обновлённую руду целый интервал.

**Рекомендация:** хранить отдельно `brokenAt` и считать `brokenAt + interval / speed`, а «живость» руды
проверять только по блоку, как и задумано.

---

### 18. `IntRange.random()` никогда не возвращает максимум

`simulator-core/commons/.../random/IntRange.java:23-25`

```java
public int random() {
    return min == max ? min : ThreadLocalRandom.current().nextInt(min, max);   // max исключён
}
```

`nextInt(origin, bound)` не включает `bound`. Диапазон `[1, 3]` из конфига даёт только 1 и 2, `[0, 1]`
всегда 0. Используется при вылуплении (`EggHatchingService:140`, число эволюций), при генерации статов
(`StatRangeSet.random:18,28`, число статов) и везде, где конфиг задаёт целый диапазон. Если у яйца
`evolutionRange: {min: 0, max: 1}`, эволюций при вылуплении не будет никогда.

**Рекомендация:** `nextInt(min, max + 1)`. Перед правкой стоит проверить конфиги: возможно, где-то
диапазоны уже подогнаны под эту ошибку.

---

### 19. «Забрать всё» в батлпассе применяет тип бесплатной награды к премиум-наградам

`simulator-core/plugin/.../battlepass/listener/BattlePassRewardEventListener.java:43-76`,
`battlepass/config/BattlePassLevel.java:61-67`

```java
var availableRewards = level.getAllRewards(premium).stream()   // бесплатные + премиум вместе
        .filter(reward -> !battlePassStore.isClaimed(reward.getId()))
        .toList();
switch (level.getRewardType()) {                                // тип только бесплатной линии
    case PICKED, DIRECT -> giveRewards(... availableRewards);
    case RANDOM -> { Reward reward = RandomUtils.choice(availableRewards); markClaimed(all); ... }
    case SELECT -> tiersRequiringSelection.add(i);
}
```

Одиночный клейм различает `getRewardType()` и `getPremiumRewardType()` (`:152`), а «забрать всё» нет:

- бесплатный `DIRECT`, премиум `SELECT` («выбери 1 из 3»): премиум-игрок получает все три;
- бесплатный `RANDOM`: из общего пула выпадает одна награда, а помечаются полученными все, включая
  премиум. Купивший премиум их теряет;
- бесплатный `SELECT`, премиум `DIRECT`: уровень целиком уходит в «требует выбора».

**Рекомендация:** в цикле обрабатывать бесплатную и премиум-линию отдельно, каждую со своим типом.

---

### 20. Авто-продажа выбрасывает производство меньше 1 эфира в секунду

`alien/AlienService.java:58-67,103-106`

```java
if (hasPerk(AutoSellDonateProcessor.DONATE_ID) && settings.isEnableAutoSell()) {
    sellResources(simulatorPlayer, amount);        // на каждого пришельца отдельно
}
...
private BigNumber sellResources(AlienSimulatorPlayer p, BigNumber value) {
    if (value.lessThan(new BigNumber(1))) return BigNumber.ZERO;   // остаток пропал
```

Продажа идёт по каждому пришельцу каждую секунду. Если пришелец даёт 0,5 эфира в секунду, без
авто-продажи эфир копится, а с ней отбрасывается целиком. Платный перк обнуляет доход слабых
пришельцев, то есть именно на старте игры.

**Рекомендация:** сначала суммировать производство всех пришельцев, потом продавать, а дробный остаток
копить в эфире.

---

### 21. Лотерея удвоения внутри «производства в секунду»

`alien/AlienCalculator.java:25-28`, `AlienService.giveOfflineIncome:77-84`,
`moneybag/MoneyBagDonateProcessor.java:20-35`, `alien/stats/AlienProductionStatsService.java:165-167`

```java
boolean applyDouble = ThreadLocalRandom.current().nextDouble() < doubleChance.toDouble();
return a.multiply(1 + (applyDouble ? 1 : 0));
```

Шанс удвоения встроен в функцию, которую используют как «скорость производства»:

- офлайн-доход (`giveOfflineIncome`) бросает кубик один раз на пришельца и умножает результат на все
  секунды офлайна. С шансом 30% офлайн-доход за сутки с вероятностью 30% удваивается целиком;
- денежный мешок за кристаллы (`MoneyBagDonateProcessor.calculate`) тоже. Сумма в описании
  (`MoneyDonateCustomizer.java:21-26`) и выданная сумма считаются разными бросками и почти никогда не
  совпадают;
- панель управления (`AlienProductionStatsService.snapshot`) показывает случайное значение, а стрелка
  тренда сравнивает два случайных снимка.

Спецификация `docs/superpowers/specs/2026-09-20-alien-production-stats-design.md`, раздел 2, прямо
требует для статистики ожидаемое значение без лотереи. Там же перечислены места вызова `invalidate()`,
а в коде он не вызывается нигде (`AlienProductionStatsService.java:71-74`), и TTL кеша 30 секунд вместо
2 из спецификации (`ProductionStatsConfig.java:20`).

**Рекомендация:** разделить на `expectedPerSecond` (база × `(1 + doubleChance)`) для офлайна, мешков и
статистики и бросок кубика только в живом тике. Вызвать `invalidate` в местах из спецификации.

---

### 22. Покупка кирки при уже имеющейся списывает деньги и ничего не даёт

`shop/handler/OrePickaxeHandler.java:22-35`, `simulator-core/plugin/.../shop/ShopService.java:109-131`

```java
if (!(product.getGameObject() instanceof OrePickaxe pickaxe)) return false;
if (simulatorPlayer.getPickaxe() != null) return true;      // «успех» без выдачи
```

`ShopService.buy` на `true` списывает цену и записывает покупку. Если в магазине больше одной кирки,
улучшить кирку нельзя: следующая покупка забирает деньги и оставляет старую.

`ShopHandler.proceedPurchase` возвращает `false` в двух смыслах: «не мой товар» и «не получилось»
(`EggShopHandler` при полном инвентаре). Во втором случае цикл доходит до конца и бросает
`IllegalStateException("No shop handler proceed purchase")` синхронно, до `whenComplete` в
`ShopMenu.buy:62-70`, и меню не получает ни обновления, ни ошибки.

**Рекомендация:** при наличии кирки сравнивать уровень и заменять более сильной или отказывать до
списания. Разделить ответ обработчика на `NOT_MINE`, `SUCCESS`, `FAILED(message)`.

---

### 23. При загрузке статы эволюций обрезаются по диапазону

`alien/AlienEvolutionFactory.java:33-39`, `alien/AlienFactory.java:48-56`, `AlienService.mergeAliens:185-189`

`mergeAliens` умножает статы эволюций на `1 + evolutionTierUpgradeStatPercent`, то есть выводит их выше
диапазона определения. `AlienEvolutionFactory.normalize` при каждой загрузке вызывает
`definition.getStats().normalize(...)`, который зажимает значение в `[min, max]`
(`DoubleRange.normalize`). После перезахода бонус скрещивания для эволюций исчезает.

Для базовых статов эту же ошибку уже нашли и исправили, комментарий в `AlienFactory:48-56` описывает
её подробно. На эволюции исправление не распространили.

**Рекомендация:** в `AlienEvolutionFactory.normalize` заполнять только отображаемые поля
(`displayName`, `textDisplay`), без зажима значения, как в `AlienFactory`.

---

### 24. Таланты: награда за ранг в сессии и одна на узел после релога

`simulator-core/plugin/.../rebirth/talent/TalentService.java:135-174`,
`reward/handler/player/StatRewardHandler.java:15-19`

```java
// upgradeNode, на каждый новый ранг
rewardService.reward(node, simulatorPlayer);          // :150, ещё один StatProvider

// restoreRewards, при входе
for (String nodeId : rebirthStore.getRanks().keySet()) {
    getNode(nodeId).ifPresent(node -> rewardService.applyPersistent(node, simulatorPlayer));   // один раз
}
```

У узла один список наград (`RebirthTalentNode`). В сессии узел третьего ранга даёт три стат-провайдера,
после перезахода один. Какой вариант задуман, из кода не видно, но расходятся они точно.

`resetTree:163-174` возвращает очки, а стат-провайдеры, зарегистрированные `StatRewardHandler`, снять
нельзя: API удаления провайдера нет. Сброс (он платный, `ResetRebirthTalentTreeDonateProcessor`) с
повторной покупкой узлов складывает бонусы до конца сессии.

**Рекомендация:** держать стат-бонусы талантов одним провайдером, который читает текущие ранги из
`PlayerRebirthStore`, вместо регистрации нового провайдера на каждый ранг.

---

### 25. Башня «Звёздной экспедиции» не добавляется в мир

`event-plugin/.../starexpedition/tower/TowerService.java:83-92`

```java
private void spawnTower(TowerConfig config) {
    Location location = worldService.requireLocation(config.getSpawnPoint());
    var world = WorldUtils.getNMSWorld(location);
    this.tower = new EntityTower(world);
    UtilEntity.setHitboxSize(tower, config.getWidth(), config.getHeight());
    tower.getAttributeInstance(GenericAttributes.maxHealth).setValue(config.getMaxHealth());
    tower.setHealth(config.getMaxHealth());
    ModelDisplayUtils.applyModel(tower, config.getModelDisplay());
    // ни setPosition, ни world.addEntity
}
```

Сущность создаётся, но не получает координат и не добавляется в мир. Пришельцам нечего атаковать,
башня не умирает, раунд всегда заканчивается по таймеру. `HydraEntity.spawn` для сравнения идёт через
`location.getWorld().spawnEntity(...)`.

Это результат последнего рефакторинга (`e2ec562`, сообщение коммита «.», −1671 строка), и он уже в
`main`, а CI собирает образ ивент-сервера на каждый пуш. Комментарии остались от прошлой версии:
`EntityTower:11-22` пишет «используется Slime», а класс наследует `EntityZombie`;
`TowerEventListener:103-107` ссылается на `onSlimeSplit`, которого нет, зато импорт `SlimeSplitEvent` есть.

**Рекомендация:** выставить позицию и вызвать `world.addEntity(tower, SpawnReason.CUSTOM)` или вернуться к
схеме `HydraEntity`. Комментарии привести к коду.

---

### 26. `end()` ивента не идемпотентен, а вызывают его дважды

`simulator-core/event-plugin/.../lifecycle/EventLifecycleService.java:96-141`,
`galacticboss/hydra/HydraService.java:410`, `starexpedition/tower/TowerService.java:116`

`start()` планирует `end()` по таймеру (`:106`). Гидра после победы и башня после падения планируют
ещё один `end()` через 100 тиков. Если босса убили раньше таймера, `end()` выполнится дважды: два
экрана итогов и два `SaveEventRewardPayload`.

В `TowerService:114-115` прямо написано, что двойной `end()` заплатит всем дважды, и автор старается
вызвать его один раз, не заметив вызов из таймера. На практике второй вызов часто приходит, когда
игроков уже перенесли назад, и места пустые. А `addToSet` в `EventRewardService.saveRewards` склеит
одинаковые `(eventId, place)`. Но при другом порядке игроков с равными очками места разойдутся и обе
записи сохранятся.

**Рекомендация:** в начале `end()` проверять `gameState == ENDED` и выходить.

---

### 27. Периодические задачи без try/catch умирают навсегда после первого исключения

`simulator-core/queue-plugin/.../QueueModule.java:65-74`, `plugin/.../SimulatorModule.java:676`,
`plugin/.../AbstractModule.java:21`

```java
executor.scheduleAtFixedRate(queueService::tick, TICK_PERIOD_SECONDS, TICK_PERIOD_SECONDS, TimeUnit.SECONDS);
executor.scheduleAtFixedRate(restartService::tick, RESTART_TICK_PERIOD_SECONDS, ...);
```

Если задача `ScheduledExecutorService` бросает исключение, все её следующие запуски отменяются. В
очереди достаточно одного кривого свойства профиля (`QueueData.getAllowTime` делает `Long.parseLong`,
`getTargetRealm` делает `RealmId.of`), и сервер очереди перестаёт раскидывать игроков до перезапуска.
На игровом сервере то же грозит `RestartService.tick`: сетевой рестарт не выполнится, сервер не
выключится.

Для обновления лидербордов обёртку сделали (`SimulatorModule.java:531-537`), для остальных нет.

Отдельно: `Executors.newScheduledThreadPool(0, ...)` (`AbstractModule.java:21`, `BaseServiceApp.java:31`)
создаёт не больше одного рабочего потока, `ScheduledThreadPoolExecutor` при `corePoolSize = 0` запускает
поток только когда их ноль. Все задачи модуля идут последовательно: лидерборды, тик рестарта,
сохранение статистики производства, загрузка карт, перезагрузка конфига. Пока есть отложенные задачи,
этот поток просыпается каждые 10 мс (keep-alive по умолчанию). Пул в 1 поток стоит задать явно.

**Рекомендация:** обёртка `safe(Runnable)` с логированием для всех `scheduleAtFixedRate` и явный
размер пула.

---

### 28. Бустер-предмет списывается до ответа сервиса, очередь бустеров живёт в памяти

`simulator-core/plugin/.../game/UseItemHandler.java:51-57`, `game/booster/UseBoosterItemHandler.java:46-52`,
`booster/BoosterService.java:154-167`, `booster-service/.../booster/BoosterService.java:40-41,127-165`

`UseItemHandler` списывает предмет сразу после `onUseItem`. `UseBoosterItemHandler` только отправляет
запрос в booster-service через `writeAndAwaitResponse`, а ошибку или таймаут `startBooster` лишь
логирует. Бустеры продаются за кристаллы (`BoosterDonateProcessor`), и при недоступном сервисе предмет
просто сгорает.

В самом booster-service очередь и активные бустеры лежат в памяти (`ConcurrentHashMap` с `LinkedList`
внутри). Перезапуск сервиса теряет все оплаченные бустеры в очереди. Есть и гонка: `run()` забирает
последний бустер из очереди и удаляет ключ при `queue.isEmpty()`, а `scheduleBooster` в это время может
получить ту же очередь по `get` и добавить в неё. Очередь уже снята с карты, бустер не запустится
никогда.

**Рекомендация:** списывать предмет по ответу `started`/`scheduled`/`extended`. Хранить очередь в Mongo
(как `EventRewardService`) и заменить `get`+`add` на `compute`.

---

### 29. Очередь вынимает игроков и не проверяет результат переноса

`simulator-core/queue-plugin/.../queue/QueueService.java:99-106,135-148`

`pollPlayers` удаляет игроков из очереди, `transferBatch` вызывается без проверки результата. Если
перенос не удался, игрок остаётся на сервере очереди в режиме наблюдателя и в очередь не возвращается
(`PlayerListener.enqueue` срабатывает только на вход).

Есть и мелкая гонка: `enqueue` добавляет игрока после асинхронной загрузки прав. Если игрок вышел
раньше, `removeFromQueue` уже отработал, и в очереди остаётся призрак.

**Рекомендация:** возвращать в очередь тех, чей перенос завершился ошибкой, и проверять `isOnline`
перед `addToQueue`.

---

### 30. Тесты `plugin` и `commons` не запускаются в CI, в alien-simulator тестов нет

`simulator-core/.gitlab-ci.yml:68,85`, `alien-simulator/.gitlab-ci.yml`

В ядре сборка идёт с `-x test -x check`, а этап `test` запускает тесты только у `event-service`,
`booster-service`, `bot-service`, `queue-plugin`. Тесты `plugin` (батлпасс, донат, лидерборды, квесты)
и `commons` (`BigNumber`, `NumberUtils`, квест-пейлоады) в CI не попадают, а `plugin/build.gradle.kts`
тратит десятки строк комментариев на то, чтобы они запускались локально.

В alien-simulator тестов нет, `src/test` пустые, этапа тестов в CI нет, хотя `plugin/build.gradle.kts`
подключает JUnit и Mockito. Ошибки №17, №18, №20, №21 и №23 ловятся тестом на несколько строк.

**Рекомендация:** добавить `:plugin:test :commons:test` в этап `test` ядра и начать тесты alien-simulator
с калькуляторов (`AlienCalculator`, `OreCalculator`, `OreService` респавн).

---

## 🟡 Medium

### 31. `equals/hashCode` игрока считаются по всем полям
`player/AlienSimulatorPlayer.java:24-26`. `@EqualsAndHashCode(callSuper = true)` вместе с `@Data`
перекрывает ручные `equals/hashCode` по `id` из `SimulatorPlayer.java:267-278` и считает хеш по всем
слотам, рудам, автогроуэрам, НЛО. Хеш меняется при любом действии игрока и стоит дорого:
`VisualObjectService` собирает игроков в `HashSet<VisualViewer>` при каждом обновлении объектов
(`:45,84,109`). Сейчас множества временные, поэтому сломанные ключи не всплывают, но первая же
`Map<SimulatorPlayer, ...>` перестанет находить игрока. `toString` от `@Data` выводит весь инвентарь.
**Рекомендация:** `@EqualsAndHashCode(onlyExplicitlyIncluded = true)` и `@ToString(onlyExplicitlyIncluded = true)`.

### 32. Клиент получает статы пришельца с эволюциями и применяет их ещё раз
`core plugin/.../jackson/GameObjectMapper.java:44-46`. Комментарий к `StoredStatsMixin` описывает
ровно эту проблему для ауры и питомца («игрок увидит бонус в квадрате»), а `Alien` mixin не получил.
Сервер шлёт `stats` через `getStats()` с влитыми эволюциями, клиентский `Alien` (общий класс из
`commons`) вливает эволюции ещё раз. В подсказке пришельца бонусы эволюций показаны дважды.

### 33. `MineralBoxDonateProcessor.canPurchase` сравнивает количество с лимитом записей
`mine/donate/MineralBoxDonateProcessor.java:35-43`. `total` это 100 минералов на коробку, `existing` и
`limit` считают записи типа в инвентаре. Если лимит записей меньше ста, покупка отклоняется всегда, а
при большом лимите проверка ничего не проверяет. В `process:54` остаток от деления теряется: при трёх видах руды игрок получает 99 из 100.

### 34. Вылупление затирает пришельца, если яйцо положили поверх
`IncubatorService.placeEgg:237` проверяет только `getEgg()`, а `getAlien()` нет.
`EggHatchingService.hatchEgg:166-167` потом делает `setAlien(alien)`, и пришелец, который ждал места на
фабрике, исчезает. Через интерфейс так не сделать (меню слота с пришельцем открывает инфо, а не
размещение), только пакетом, поэтому вредит игрок себе. Проверку стоит добавить.

### 35. Счётные награды кейсов выпадают с количеством 0 или `null`
`core lootbox/LootBoxService.java:307` создаёт награду через фабрику без количества.
`BoosterItemFactory.java:25`, `RawOreItemFactory.java:18` и `MineRefresherFactory.java:18` ставят 0,
`EvoliteFactory.java:14-18` не ставит ничего. Бустер из кейса придёт с количеством 0, эволит упадёт с
NPE при сложении в стопку. В `LootBoxRewardDefinition` поля количества нет. Сейчас не стреляет, если в
кейсах только питомцы, ауры и яйца.

### 36. НЛО на каждом тике пересобирает руду игрока и сканирует блоки
`mine/ufo/UfoService.java:48-55,152-171,188-222`. `tick` идёт раз в тик (`AlienSimulatorModule:308`) по
всем игрокам. `findNearestOre` зовёт `getOres()`, который каждый раз строит `HashSet` из `@Data`-объектов
`Ore` (хеш по `loot`, `CustomBlockData` и прочему), в состоянии IDLE это происходит каждый тик, пока
руды нет. `findNearbyAir` делает 125 `getBlock()` и вызывается перед `navigateTo` каждый тик, даже когда
цель не изменилась. Мешок НЛО не сохраняется (`UfoDocument.java:22-25`) и пропадает при выходе.

### 37. Перерождение заново добавляет стартовые ресурсы
`rebirth/AlienRebornHandler.java:57-61`. Деньги и эфир обнуляются, затем `addResource` прибавляет
`initialResources`. Для ресурсов, которые не обнуляются, стартовое количество добавляется при каждом
перерождении. Эволит, сырая руда, переработчик и мешок НЛО при перерождении сохраняются, хотя
`Evolite` и `RawOreItem` импортированы в класс и не используются: похоже, их обнуление планировали.

### 38. Пробуждение списывает резонит до проверки типа предмета
`core awakening/listener/AwakeningPurchaseListener.java:39-63`. `itemId` из пакета ищется среди всех
предметов, `takeItems(rezonit)` выполняется до приведения `(Awakened) gameObject`. Чужой id (яйцо,
эволит) даёт списание и `ClassCastException`. Число пробуждений не ограничено:
`getAwakeningProbability:72-78` падает до `minProbability`, и при `minProbability > 0` статы растут
бесконечно.

### 39. Рестарт читает позиции игроков не с главного потока
`core restart/RestartService.java:101-130`. `executeRestart` идёт из `executor` (`SimulatorModule:676`)
и вызывает `Bukkit.getOnlinePlayers()`, `player.getLocation()`, профили игроков. Для передачи позиции в
очередь лучше собрать данные через `callSyncMethod`.

### 40. event-service: обычные `HashMap` из нескольких потоков
`core event-service/.../queue/QueueService.java:29-30`. `events` и `queues` меняются из слушателя сокета
(`:55-59`) и из колбэков `arenaService` (`:71-78,117-126`). Два одновременных
`PlayersJoinEventPayload` могут создать две арены или потерять игроков.

### 41. Офлайн-доход без потолка и с «временем выхода» в поле `lastJoinTime`
`AlienService.giveOfflineIncome:69-101`, `EggHatchingService.giveOfflineEggGrow:110-133`,
`core SimulatorPlayerInitializer.java:206`. Поле `lastJoinTime` записывается в `destroy`, то есть
хранит время выхода, и имя вводит в заблуждение. Потолка у офлайна нет: месяц без входа даёт месяц
дохода. Если сервер упал без `PlayerQuitEvent`, при следующем входе офлайн считается от предыдущего
выхода и включает упавшую сессию, а прогресс этой сессии потерян (автосейва в коде симулятора нет, см.
«Чего я не проверил»).

### 42. Сервер продолжает работу после неудачного подключения к Mongo
`core database/MongoModule.java:63-74` логирует ошибку и регистрирует `PlayerDataService` поверх
неподключённой базы. Игроки входят и не грузятся. Здесь лучше упасть при старте.

### 43. Перезагрузка конфига удаляет определения до проверки нового
`core game/GameObjectService.java:37-49`. `onReload` сначала удаляет все старые определения, потом
`cacheConfig` бросает на дубликате имени. Половина определений пропадает, и каждый `create` по этим
именам падает до следующей удачной перезагрузки.

### 44. Сохранение статистики производства глотает ошибки
`alien/stats/ProductionStatsRepository.java:31-43` ловит исключение внутри `runAsync`, future всегда
завершается успешно, и `persistDirty` снимает флаг `dirty` даже при неудаче. Сохраняется при этом
производная величина, которую можно пересчитать из слотов.

### 45. Награды ивента стираются до доставки
`core event-service/.../reward/EventRewardService.java:59-69,95-104`. `findOneAndUpdate` очищает
`placements` и только потом пересылает ответ реалму. Если пересылка не дошла (реалм перезапускается),
награды потеряны. Плагин пересохраняет их, только если игрок успел выйти (`EventService:315-321`).

### 46. Платный сортировщик проверяется только на клиенте
`core game/GameObjectSorterDonateProcessor.java:7-12` ничего не выдаёт, а `InventorySortingService`
сортирует по любым `sortSettings` без проверки покупки. Проверка есть только в клиентском
`SelectablePage.java:158-165`. Кроме обхода доната это ещё и путь к №1.

### 47. Удаление предметов без проверок
`alien/listener/DeleteItemsUpdatePayloadAlienListener.java:26-30` при `pageId = "alien"` удаляет любые
предметы по id, не только пришельцев. `PetService.deletePets:67-75` и `AuraService.deleteAuras:65-73`
не смотрят на флаг `locked`, а удаление активной ауры не снимает визуальную ауру с игрока.

### 48. Оба образа пушатся с одним тегом по коммиту
`alien-simulator/.gitlab-ci.yml:151,169`. И `game-server`, и `event-server` получают тег
`$CI_REGISTRY_IMAGE/$CI_COMMIT_SHORT_SHA:latest`, второй пуш затирает первый. Откатиться по хешу
коммита на нужный образ нельзя. Кроме того, в runtime подтягивается `bukkit-api` 1.17.1
(`docker/plugin/runtime-dependencies.pom`), а компилируется код против 1.17.0 (`gradle/libs.versions.toml`).

### 49. `AutoGrowerMenu` приводит любой предмет к яйцу
`incubator/autogrower/AutoGrowerMenu.java:178`. `inventory.<AlienEgg>getItem(eggId)` с id питомца даёт
`ClassCastException` в лямбде. Вреда нет, но это ещё одно место, где пакету верят на слово.

### 50. Донатный баланс подменяет значение предмета игрока
`core player/SimulatorPlayerService.java:75-82`. `resources.get(DONATE_KEY)` упадёт с NPE, если у
игрока нет ресурса `donate`, а иначе записывает баланс кристаллов в значение настоящего предмета
инвентаря, и оно уходит в сохранение.

### 51. Вход игрока обходит всех онлайн-игроков на каждый глобальный бустер
`core booster/BoosterService.java:187-210`. `applyActiveBoosters` при входе игрока для каждого активного
бустера перестраивает списки всех игроков обработчика (`resolveRelevantPlayers`) и рассылает wada-пакет.
Для глобальных бустеров это обход всех онлайн-игроков на каждый вход. Мелочь, но легко исправить.

### 52. `WeightedRandomPicker` хранит `ThreadLocalRandom` в поле
`core commons/.../util/WeightedRandomPicker.java:10`. Объект, созданный в одном потоке и использованный
в другом, берёт генератор не того потока. Сейчас пикеры живут внутри одного вызова, но класс общий для
клиента и сервера.

---

## ⚪ Low / качество кода

- **53. README это шаблон GitLab.** `alien-simulator/README.md` целиком из стандартной заготовки.
  `AGENTS.md` утверждает, что тестовых зависимостей нет, а `plugin/build.gradle.kts` подключает JUnit,
  Mockito и `diamondpaper` для тестов.
- **54. Админский `ModelPreviewer` в боевом моде.** `mod/.../AlienSimulatorMod.java:60` регистрирует
  его всем игрокам. Он перехватывает сообщения чата, начинающиеся с точки.
- **55. Заглушка `#?` в HUD.** `AlienSimulatorModule.java:354` показывает место в топе как `"#?"`.
- **56. id слота это `Objects.hash(worldId, id, index)`.** `incubator/Slot.java:23-25`. Хеш используется
  как ключ карты слотов и уходит в документы через пересчёт. Коллизия маловероятна, но не исключена, а
  переименование мира или слота меняет все ключи.
- **57. Устаревшие комментарии в «Звёздной экспедиции».** `EntityTower:11-22` («Slime», а класс зомби),
  закомментированные методы `:38-55`, ссылка на несуществующий `onSlimeSplit` и неиспользуемый импорт
  в `TowerEventListener`.
- **58. Слушатели пакетов регистрируются в конструкторах меню.** `AutoGrowerMenu.java:34-49`,
  `ControlPanelMenu.java:44-47`, `core ShopMenu.java:30-33`. Остальные идут через
  `registerMessageListeners`, и искать их приходится в двух местах.
- **59. `GameEggDocument` дублирует поля родителя.** `egg/persistent/GameEggDocument.java:14-15` заново
  объявляет `id` и `name`, которые есть в `IdentifiableGameObjectDocument`.
- **60. `BigNumber.ZERO` общий и мутабельный.** `core commons/.../number/BigNumber.java:20`. Его отдают
  из `getOrDefault` (`SimulatorPlayer.getStatistic:242`, `GuideState:21`, `PlayerShopStore:19`,
  `ResourceRequirementHandler:27` и другие). Сейчас вызывающие код не мутирует, но первый `.add()`
  обнулит ноль во всём сервере.
- **61. `CooldownUtils` хранит ключи вечно.** `core commons/.../util/CooldownUtils.java:12-20`. Статическая
  `HashMap` чистит ключ только при следующей проверке того же ключа. Ключи бластера
  `gun:<id>:<uuid>` копятся за всех игроков ивент-сервера.
- **62. Шаблонные блоки делегатов.** `SimulatorModule.java:577-639,750-789` и
  `AlienSimulatorModule.java:200-259`: шестнадцать одинаковых `addDelegate` по три строки. Хватит одного
  метода `withDefaultDelegates(handler)`.
- **63. Импорты без использования.** `AlienRebornHandler` импортирует `Evolite` и `RawOreItem`,
  `TowerEventListener` импортирует `SlimeSplitEvent`, и ни один из них не используется.
- **64. Ключ руды метеоритного дождя без мира.** `event-plugin/.../meteorshower/ore/OreService.java:56-60`
  кладёт руду по `blockKey` без id мира. Если ивент когда-нибудь получит две карты, точки совпадут.
- **65. Разбиение очереди названо наоборот.** `core queue-plugin/.../QueueService.java:166-172`
  `partition(players, realms.size())` режет на куски размером с число реалмов, а не на число реалмов.
  Распределение всё равно получается круговым, но при одном реалме это сотня вызовов `transferBatch`
  по одному игроку.
- **66. Плейсхолдеры в CI.** `alien-simulator/.gitlab-ci.yml:9-12` (`TARGET_REPO_GIT_URL` на
  `github.com/username/target-repo.git`, пустые `TARGET_REPO_TOKEN`, `CI_DEPLOY_KEY`) не используются.
- **67. `cap_add: SYS_PTRACE` у всех контейнеров.** `docker-compose.yml`. Для дампов и профилирования
  удобно, но в проде лишнее.
- **68. Перки слотов питомцев захардкожены.** `core game/pet/PetService.java:34-43` знает перки `pet-slot-1`,
  `pet-slot-2` по имени.
- **69. Эволюции по имени не уникальны при вылуплении.** `EggHatchingService.java:140-145` (см. №1).
  Если повторы не задуманы, `pick(count)` стоит заменить выбором без возвращения.
- **70. `StatRangeSet.random` падает, если `count` больше числа статов.** `core commons/.../StatRangeSet.java:22`,
  `subList(0, count)`. Защищает только валидация конфига, которой здесь нет.

---

## Что сделано хорошо и стоит сохранить

1. **Клейм квеста.** `core quest/QuestService.claim:67-105` проверяет ветку, доступность ветки,
   принадлежность квеста ветке, повторный клейм и родителей, причём id квеста ищется только внутри
   переданной ветки. Слушатель (`ClaimQuestPayloadListener`) сводит каждый отказ к понятному сообщению.
   Это лучший образец клиент-серверного канала в проекте.

2. **Крутка кейсов.** `core lootbox/LootBoxService.roll:227-259` сверяет число открытий и скорость с
   купленными перками, проверяет место в инвентаре и баланс до списания. Претензия к нему только про
   поток после доната (№11).

3. **Бластер в ивентах серверно-авторитетен.** `event-plugin/.../game/gun/GunService.java:59-177` сам
   считает попадание по взгляду игрока, с проверкой перекрытия блоками и кулдауном, а клиенту только
   рассылает визуал. `TowerEventListener:33-95` разрешает урон по башне только мобам и для снарядов
   проверяет стрелка, а не тип урона, и комментарий объясняет почему.

4. **Передача на главный поток там, где о ней подумали.** `BattlePassService:54-75` и
   `EventService.givePoints:296-331`, причём очки ивента пересохраняются, если игрок ушёл, пока шёл
   запрос. Если повторить этот шаблон в `BoosterService` и `DonateService`, №3 и №11 закрываются.

5. **Гайд не выдаёт награды повторно.** `core guide/GuideService.java:49-73`: перезапуск и пропуск
   переносят `completedStageIds`, поэтому открытые без прав команды `/guide start` и `/guide skip`
   ничего не ломают.

6. **Дерево талантов падает при опасной настройке.** `TalentService.java:62` отказывается стартовать
   при `usePoints=false`, а списание очков в `upgradeNode:141-147` сделано дельтой, чтобы не затереть
   очки, начисленные при открытом меню.

7. **Цена доната одна для клиента и сервера.** `DonateService.java:145-158` считает цену через общий
   `NumberUtils.getDiscountedPrice`, а количество проверяется по карте цен
   (`DonateProductProperties.validateCount:29-33`), так что нельзя купить «3 за цену 1».

8. **Скрещивание не портит родителей.** `AlienService.mergeAliens:150-191` копирует статы и эволюции и
   объясняет в комментарии, почему иначе авто-скрещивание умножало бы бонусы. НЛО засчитывает только
   реально сломанные блоки (`UfoService.java:244-248`). `StoredStatsMixin` с тестом формата проводов
   закрыл «бонус в квадрате» для ауры и питомца.

9. **Комментарии объясняют «почему».** `FakeMiningService:33-43` (почему `STOP_DESTROY_BLOCK` не
   останавливает сессию), `CancellablePlayerListener:60-62` (почему HIGHEST, а не MONITOR),
   `LeaderboardService:407-415` (почему снимок списка), `DonateService.getPrice` (какой баг закрыт).
   Тесты в ядре есть и покрывают тонкие места: сравнение `BigNumber`, скидки, квест-пейлоады.

10. **Лимит питомцев и атомарная выдача наград ивента.** `PetSelectableItemUpdateListener:43-47`
    проверяет число активных питомцев на сервере, `EventRewardService.takeRewards:95-104` забирает
    награды одной атомарной операцией Mongo.

---

## Чего я не проверил

- **Поток доставки `PayloadListener.onMessage`.** Исходников `dev.matswuuu.message` нет ни в
  репозиториях, ни в кешах Gradle и Maven. Я исходил из главного потока: обработчики настроек зовут
  Bukkit API атрибутов, и вне главного потока это падало бы сразу. Если доставка идёт из netty, почти
  все обработчики этого отчёта гоняются с тиками, и №10 становится общим правилом. Там же не видно,
  ограничивает ли библиотека частоту и размер пакетов.
- **Поток `ProtocolInjector` и `ISocketClient`.** Для №10 я принял сетевой поток (так устроены
  перехватчики пакетов), для №3 поток сокета. Второе косвенно подтверждают `BattlePassService` и
  `ChatService`, которые сами переносят работу на главный поток.
- **Сохранение игрока в ядре Cristalix.** `PlayerDataService` и `PlayerChangeConnectionStateListener`
  из `ru.cristalix.core`: в какой момент выхода зовётся `serialize`, есть ли автосейв, на каком потоке
  и в каком порядке относительно входа приходит `PlayerDataLoadEvent`. От этого зависят №41 и
  `EventService.givePoints` (если ответ придёт до входа, `isOnline()` вернёт `false`, и очки будут
  пересохраняться на каждом входе).
- **Конфиги.** Репозиторий конфигов я не видел. Серьёзность №1 зависит от того, есть ли эволюции с
  одинаковым статом, которого нет в базе пришельца. №2 от того, выдают ли награды счётные предметы.
  №19 от сочетаний типов наград в батлпассе. №22 от числа кирок в магазине. №8 от значения `PROFILE` в
  `app_secrets.env` на проде. №18 от того, как заданы целые диапазоны.
- **Сборка Docker.** CI копирует зависимости с `-DstripVersion=true`, это даёт `diamondpaper.jar`, а
  `Dockerfile` берёт `libs/diamondpaper-*.jar`. Если пайплайн зелёный, я неверно читаю поведение
  плагина, и проверять стоит на живом раннере.
- **События wada.** Батлпасс, таланты и донат-меню приходят как Bukkit-события библиотеки wada. Можно ли
  с клиента подделать уровень или ранг в этих событиях, зависит от wada, сервер свою часть проверок
  делает.
- **Клиентский мод ядра** (~16,9k строк) я прочитал только на предмет глобальных слушателей.
  Утечек там не нашёл, остальное не смотрел.

---

## Приоритет исправлений

**1. Сейчас, на работающем сервере.** №8 (донат по `PROFILE`), №3 (бустеры из сокета), №1 и №2 (общее
мутабельное состояние). Первый пункт открывает бесплатный донат одной опечаткой, остальные три портят
состояние всех игроков без чьего-либо умысла. Правки короткие: перевернуть условие, обернуть слушатели в
`postToMainThread`, добавить `copy()` в двух местах.

**2. Платные функции, которые не работают или обходятся.** №4, №5, №6, №7, №16 и №12. Пока они не
закрыты, «офлайн-переработку» и «доп. слоты» лучше убрать из продажи: первая не работает совсем, вторая
работает наполовину и обходится пакетом.

**3. Граница доверия.** №9, №10, №46, №47. Общее правило: значение из пакета это запрос, а не факт.
Скорость зажимается, дистанция проверяется, платная функция проверяется на сервере.

**4. Деньги и потоки.** №11, №13, №14, №22, №28. Выдача после оплаты на главном потоке, флаг «покупка
в процессе», проверка места до счёта.

**5. Прежде чем считать баланс.** №15, №17, №18, №20, №21, №23, №24. Любые замеры экономики до этих
правок бессмысленны: кеш статов отстаёт, руда возвращается вдвое дольше, максимум диапазонов не
выпадает, офлайн-доход это лотерея. Здесь же завести тесты (№30), именно такие ошибки ловятся тестом
на несколько строк.

**6. Ивенты и инфраструктура.** №25 и №26 (башня и двойной `end()`), №27 (задачи, которые умирают
молча), №29 (очередь), №48 (теги образов).

**7. Планово.** Остальной Medium и Low.

Сквозная рекомендация: большая часть списка сводится к трём привычкам. Не отдавать наружу живой
`BigNumber` или `Stat` (копия на границе или неизменяемый тип). Любой колбэк сокета или инвойса
переносить на главный поток. Всё, что пришло в пакете, проверять на сервере так же, как это уже
сделано в `QuestService.claim`.
