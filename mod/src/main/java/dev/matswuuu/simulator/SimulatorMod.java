package dev.matswuuu.simulator;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.admin.ModelPreviewer;
import dev.matswuuu.simulator.awakening.AwakeningManager;
import dev.matswuuu.simulator.awakening.AwakeningProtectionCatalyst;
import dev.matswuuu.simulator.awakening.AwakeningTargetData;
import dev.matswuuu.simulator.element.HudService;
import dev.matswuuu.simulator.event.EventMenuManager;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.game.booster.StatBoosterItem;
import dev.matswuuu.simulator.game.perk.Perk;
import dev.matswuuu.simulator.game.perk.VipPerk;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.glossary.GlossaryMenuManager;
import dev.matswuuu.simulator.guide.GuideMenuManager;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.lootbox.LootBoxMenuManager;
import dev.matswuuu.simulator.lootbox.option.LootBoxOption;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.InventoryMenuManager;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.player.hud.ItemPickupHud;
import dev.matswuuu.simulator.quest.QuestMenuManager;
import dev.matswuuu.simulator.rank.RankMenu;
import dev.matswuuu.simulator.rank.RankStage;
import dev.matswuuu.simulator.rebirth.RebirthMenuManager;
import dev.matswuuu.simulator.settings.KeyBind;
import dev.matswuuu.simulator.shop.ShopMenuManager;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.range.StatRange;
import dev.matswuuu.simulator.tutorial.TutorialService;
import dev.matswuuu.simulator.tutorial.handler.UITutorialHintHandler;
import dev.matswuuu.simulator.tutorial.hint.HintData;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.visual.beam.BeamManager;
import dev.matswuuu.simulator.visual.beam.GuardianBeamData;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ClientItemDisplay;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import dev.matswuuu.simulator.visual.donate.DonateButtonData;
import dev.matswuuu.simulator.visual.donate.DonateButtonManager;
import dev.matswuuu.simulator.visual.text.WorldTextData;
import dev.matswuuu.simulator.visual.text.WorldTextManager;
import dev.matswuuu.simulator.visual.tutorial.TutorialButtonData;
import dev.matswuuu.simulator.visual.tutorial.TutorialButtonManager;
import dev.matswuuu.simulator.visual.worlddisplay.WorldDisplayData;
import dev.matswuuu.simulator.visual.worlddisplay.WorldDisplayManager;
import dev.matswuuu.simulator.world.WorldTeleportMenuManager;
import dev.matswuuu.simulator.world.ZoneIntersectionService;
import dev.matswuuu.simulator.world.WorldEntity;
import dev.xdark.clientapi.event.chat.ChatSend;
import gg.cristalix.enginex.Enginex;
import org.lwjgl.input.Keyboard;

import java.util.Arrays;

public abstract class SimulatorMod extends Mod {

    public static KeyBind OPEN_INVENTORY;
    public static KeyBind OPEN_WORLD_TELEPORT;
    public static KeyBind OPEN_GUIDE;
    public static KeyBind OPEN_BATTLE_PASS;
    public static KeyBind TELEPORT_TO_SPAWN;
    public static KeyBind HIDE_PLAYERS;

    protected void registerBeans() {
        Display.REGISTRY.registerSubtype("bukkit-item", ClientItemDisplay.class);
        ItemDisplay.REGISTRY.registerSubtype("bukkit-item", ClientItemDisplay.class);
        Display.REGISTRY.registerSubtype("aura-texture", TextureDisplay.class);
        Display.REGISTRY.registerSubtype("entity", ModelDisplay.class);

        GameObject.REGISTRY.registerSubtype(GameResource.TYPE, GameResource.class);
        GameObject.REGISTRY.registerSubtype(Perk.TYPE, Perk.class);
        GameObject.REGISTRY.registerSubtype(VipPerk.TYPE, VipPerk.class);
        GameObject.REGISTRY.registerSubtype(StatBoosterItem.TYPE, StatBoosterItem.class);
        GameObject.REGISTRY.registerSubtype(AwakeningProtectionCatalyst.TYPE, AwakeningProtectionCatalyst.class);

        MessageUtils.registerDeserializer(Stat.REGISTRY);
        MessageUtils.registerDeserializer(StatRange.REGISTRY);
        MessageUtils.registerDeserializer(Display.REGISTRY);
        MessageUtils.registerDeserializer(ItemDisplay.REGISTRY);
        MessageUtils.registerDeserializer(GameObject.REGISTRY);
        MessageUtils.registerDeserializer(IdentifiableGameObject.class, GameObject.REGISTRY);
        MessageUtils.registerDeserializer(Perk.class, GameObject.REGISTRY);
        MessageUtils.registerDeserializer(GameObjectDefinition.REGISTRY);
        MessageUtils.registerDeserializer(LootBoxOption.REGISTRY);
        MessageUtils.registerDeserializer(WorldEntity.REGISTRY);
        MessageUtils.registerDeserializer(HintData.REGISTRY);

        TutorialService tutorialService = registerBean(new TutorialService());

        VisualObjectService visualObjectService = registerBean(new VisualObjectService());
        DonateButtonManager donateButtonManager = registerBean(new DonateButtonManager());
        WorldTextManager worldTextManager = registerBean(new WorldTextManager());
        TutorialButtonManager tutorialButtonManager = registerBean(new TutorialButtonManager());
        BeamManager beamManager = registerBean(new BeamManager());
        AwakeningManager awakeningTargetManager = registerBean(new AwakeningManager());
        WorldDisplayManager worldDisplayManager = registerBean(new WorldDisplayManager());

        registerBean(new ModelPreviewer());
        HudService hudService = registerBean(new HudService());
        registerBean(new ItemPickupHud(hudService.getMainHud()));
        registerBean(new NotificationService());
        registerBean(new InventoryMenuManager());
        LootBoxMenuManager lootBoxMenuManager = registerBean(new LootBoxMenuManager());
        RebirthMenuManager rebirthMenuManager = registerBean(new RebirthMenuManager());
        WorldTeleportMenuManager worldTeleportMenuManager = registerBean(new WorldTeleportMenuManager());
        registerBean(new ZoneIntersectionService());
        registerBean(new EventMenuManager());
        QuestMenuManager questMenuManager = registerBean(new QuestMenuManager());
        ShopMenuManager shopMenuManager = registerBean(new ShopMenuManager());
        registerBean(new GlossaryMenuManager());
        registerBean(new GuideMenuManager());

        tutorialService.registerHintHandler("shop-menu", new UITutorialHintHandler(shopMenuManager::getMenu));
        tutorialService.registerHintHandler("loot-box", new UITutorialHintHandler(lootBoxMenuManager::getMenu));
        tutorialService.registerHintHandler("quest-menu", new UITutorialHintHandler(questMenuManager::getQuestMenu));
        tutorialService.registerHintHandler("world-menu", new UITutorialHintHandler(worldTeleportMenuManager::getMenu));
        tutorialService.registerHintHandler("rebirth-menu", new UITutorialHintHandler(rebirthMenuManager::getMenu));

        visualObjectService.registerVisualType(DonateButtonData.TYPE, DonateButtonData.class);
        visualObjectService.registerVisualType(WorldTextData.TYPE, WorldTextData.class);
        visualObjectService.registerVisualType(TutorialButtonData.TYPE, TutorialButtonData.class);
        visualObjectService.registerVisualType(GuardianBeamData.TYPE, GuardianBeamData.class);
        visualObjectService.registerVisualType(AwakeningTargetData.TYPE, AwakeningTargetData.class);
        visualObjectService.registerVisualType(WorldDisplayData.TYPE, WorldDisplayData.class);
        visualObjectService.registerManager(donateButtonManager);
        visualObjectService.registerManager(worldTextManager);
        visualObjectService.registerManager(tutorialButtonManager);
        visualObjectService.registerManager(beamManager);
        visualObjectService.registerManager(awakeningTargetManager);
        visualObjectService.registerManager(worldDisplayManager);
    }

    protected void registerBinds() {
        OPEN_INVENTORY = KeyBind.of(
                SimulatorI18n.MENU_KEYBIND_INVENTORY,
                Keyboard.KEY_E,
                () -> getBean(InventoryMenuManager.class).open(Enginex.getPlayer().getUniqueID())
        );
        OPEN_WORLD_TELEPORT = KeyBind.of(
                SimulatorI18n.MENU_KEYBIND_WORLD_TELEPORT,
                Keyboard.KEY_Q,
                () -> Enginex.getChat().sendChatMessage("/worlds")
        );
        OPEN_GUIDE = KeyBind.of(
                SimulatorI18n.MENU_KEYBIND_GUIDE,
                Keyboard.KEY_G,
                () -> Enginex.getChat().sendChatMessage("/guide menu")
        );
        OPEN_BATTLE_PASS = KeyBind.of(
                SimulatorI18n.MENU_KEYBIND_BATTLE_PASS,
                Keyboard.KEY_B,
                () -> Enginex.getChat().sendChatMessage("/bp")
        );
        TELEPORT_TO_SPAWN = KeyBind.of(
                SimulatorI18n.MENU_KEYBIND_TELEPORT_TO_SPAWN,
                Keyboard.KEY_Y,
                () -> Enginex.getChat().sendChatMessage("/world")
        );
        HIDE_PLAYERS = KeyBind.of(
                SimulatorI18n.MENU_KEYBIND_HIDE_PLAYERS,
                Keyboard.KEY_H,
                () -> MessageService.get().sendAndAwait(
                        "sim:pla-set-req",
                        null,
                        "sim:pla-set-res",
                        SimulatorPlayerSettings.class
                ).whenComplete((settings, throwable) -> {
                    if (throwable != null) {
                        LoggerUtils.error("Unexpected error while loading player settings", throwable);
                        return;
                    }

                    boolean hidePlayers = !settings.isHidePlayers();
                    settings.setHidePlayers(hidePlayers);
                    MessageService.get().sendJson("sim:upd-settings", settings);

                    SimulatorMod.get().getBean(NotificationService.class)
                            .showNotification(new Notification()
                                    .setMessage(hidePlayers
                                            ? SimulatorI18n.of(SimulatorI18n.NOTIFICATION_HIDE_PLAYERS_ENABLED)
                                            : SimulatorI18n.of(SimulatorI18n.NOTIFICATION_HIDE_PLAYERS_DISABLED))
                            );
                })
        );

        Enginex.registerEvent(ChatSend.class, event -> {
            if (event.getMessage().equals("123")) {
                event.setCancelled(true);
                RankMenu menu = new RankMenu();
                menu.setCondition("Выращивание пришельцев", "Доход пришельцев");
                menu.setStages(Arrays.asList(
                        new RankStage(1, "10 пришельцев", "+5%", RankStage.State.OBTAINED, 1, "10 / 10"),
                        new RankStage(3, "Вырасти 1 000 пришельцев", "+15%", RankStage.State.NEXT, 0.347, "347 / 1 000"),
                        new RankStage(4, "Вырасти 10 000 пришельцев", "+20%", RankStage.State.LOCKED, 0, "")));
                menu.open();
            }
        });
    }

}
