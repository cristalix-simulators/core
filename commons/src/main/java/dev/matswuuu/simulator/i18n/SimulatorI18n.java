package dev.matswuuu.simulator.i18n;

/**
 * Localization key factory and the single source of all simulator localization keys.
 *
 * <p>The server never resolves translations. It builds a localization payload from a key and
 * formatting arguments; the client resolves that payload against the language selected by the
 * player.</p>
 */
public final class SimulatorI18n {

    private static final String PREFIX = "i18n.";
    private static final String DELIMITER = "|!|";

    private SimulatorI18n() {
    }

    /**
     * Builds a localization payload.
     *
     * @param key  localization key, with or without the {@code i18n.} prefix
     * @param args arguments substituted into the translation; arguments that are themselves
     *             localization payloads are marked for nested resolution
     * @return the localization payload understood by the client
     */
    public static String of(String key, Object... args) {
        StringBuilder builder = new StringBuilder(32);
        if (key.startsWith(PREFIX)) {
            builder.append(key);
        } else {
            builder.append(PREFIX).append(key);
        }
        for (Object arg : args) {
            String value = String.valueOf(arg);
            if (value.startsWith(PREFIX)) {
                builder.append(DELIMITER).append('(').append(value).append(')');
            } else {
                builder.append(DELIMITER).append(value);
            }
        }
        return builder.toString();
    }

    // Common actions and states

    public static final String COMMON_APPLY = "i18n.simulator.common.apply";
    public static final String COMMON_CANCEL = "i18n.simulator.common.cancel";
    public static final String COMMON_DELETE = "i18n.simulator.common.delete";
    public static final String COMMON_NO = "i18n.simulator.common.no";
    public static final String COMMON_ALL = "i18n.simulator.common.all";
    public static final String COMMON_UNAVAILABLE = "i18n.simulator.common.unavailable";
    public static final String COMMON_UNEXPECTED_ERROR = "i18n.simulator.common.unexpected_error";
    public static final String COMMON_INVENTORY_FULL = "i18n.simulator.common.inventory_full";
    public static final String COMMON_INSUFFICIENT_FUNDS = "i18n.simulator.common.insufficient_funds";
    public static final String COMMON_INSUFFICIENT_RESOURCES = "i18n.simulator.common.insufficient_resources";
    public static final String COMMON_WORLD_NUMBER_NAME = "i18n.simulator.common.world_number_name";

    // Rarity

    public static final String COMMON_RARITY_LABEL = "i18n.simulator.common.rarity.label";
    public static final String RARITY_COMMON = "i18n.simulator.common.rarity.common";
    public static final String RARITY_RARE = "i18n.simulator.common.rarity.rare";
    public static final String RARITY_EPIC = "i18n.simulator.common.rarity.epic";
    public static final String RARITY_LEGENDARY = "i18n.simulator.common.rarity.legendary";
    public static final String RARITY_MYTHIC = "i18n.simulator.common.rarity.mythic";
    public static final String RARITY_SECRET = "i18n.simulator.common.rarity.secret";
    public static final String RARITY_COMMON_COLORED = "i18n.simulator.common.rarity.common_colored";
    public static final String RARITY_RARE_COLORED = "i18n.simulator.common.rarity.rare_colored";
    public static final String RARITY_EPIC_COLORED = "i18n.simulator.common.rarity.epic_colored";
    public static final String RARITY_LEGENDARY_COLORED = "i18n.simulator.common.rarity.legendary_colored";
    public static final String RARITY_MYTHIC_COLORED = "i18n.simulator.common.rarity.mythic_colored";
    public static final String RARITY_SECRET_COLORED = "i18n.simulator.common.rarity.secret_colored";

    // Item descriptions

    public static final String PERK_VIP_EXPIRES = "i18n.simulator.common.perk.vip_expires";
    public static final String BOOSTER_DURATION = "i18n.simulator.common.booster.duration";
    public static final String STAT_RANGE = "i18n.simulator.common.stat.range";
    public static final String STAT_WITH_NAME = "i18n.simulator.common.stat.with_name";
    public static final String PROGRESS_COMPLETE = "i18n.simulator.common.progress.complete";
    public static final String PROGRESS_INCOMPLETE = "i18n.simulator.common.progress.incomplete";

    // Durations

    public static final String TIME_DURATION = "i18n.simulator.common.time.duration";
    public static final String TIME_YEARS = "i18n.simulator.common.time.years";
    public static final String TIME_MONTHS = "i18n.simulator.common.time.months";
    public static final String TIME_DAYS = "i18n.simulator.common.time.days";
    public static final String TIME_HOURS = "i18n.simulator.common.time.hours";
    public static final String TIME_MINUTES = "i18n.simulator.common.time.minutes";
    public static final String TIME_SECONDS = "i18n.simulator.common.time.seconds";
    public static final String TIME_MILLIS = "i18n.simulator.common.time.millis";
    public static final String TIME_NONE = "i18n.simulator.common.time.none";

    // Loot box options

    public static final String LOOTBOX_SPEED_DEFAULT = "i18n.simulator.lootbox.speed.default";
    public static final String LOOTBOX_SPEED_FAST = "i18n.simulator.lootbox.speed.fast";
    public static final String LOOTBOX_SPEED_AUTO = "i18n.simulator.lootbox.speed.auto";

    // Event

    public static final String EVENT_GAME_POINT_ONE = "i18n.simulator.event.game_point.one";
    public static final String EVENT_GAME_POINT_FEW = "i18n.simulator.event.game_point.few";
    public static final String EVENT_GAME_POINT_MANY = "i18n.simulator.event.game_point.many";
    public static final String EVENT_REBORN_TIMER = "i18n.simulator.event.reborn_timer";
    public static final String EVENT_ENDING_TIMER = "i18n.simulator.event.ending_timer";

    // Client key bindings

    public static final String MENU_KEYBIND_INVENTORY = "i18n.simulator.menu.keybind.inventory";
    public static final String MENU_KEYBIND_WORLD_TELEPORT = "i18n.simulator.menu.keybind.world_teleport";
    public static final String MENU_KEYBIND_GUIDE = "i18n.simulator.menu.keybind.guide";
    public static final String MENU_KEYBIND_BATTLE_PASS = "i18n.simulator.menu.keybind.battle_pass";
    public static final String MENU_KEYBIND_TELEPORT_TO_SPAWN = "i18n.simulator.menu.keybind.teleport_to_spawn";
    public static final String MENU_KEYBIND_HIDE_PLAYERS = "i18n.simulator.menu.keybind.hide_players";

    // Client bootstrap

    public static final String MOD_LOAD_ERROR = "i18n.simulator.mod.load_error";

    // Composite requirement lines

    public static final String REBIRTH_MAIN_REQUIREMENT = "i18n.simulator.rebirth.main_requirement";
    public static final String REBIRTH_MAIN_REQUIREMENT_TIMER = "i18n.simulator.rebirth.main_requirement_timer";
    public static final String QUEST_REQUIREMENT_LINE = "i18n.simulator.quest.requirement_line";
    public static final String GUIDE_REQUIREMENT_EMOJI = "i18n.simulator.guide.requirement_emoji";
    public static final String GUIDE_REQUIREMENT_PROGRESS = "i18n.simulator.guide.requirement_progress";
    public static final String WORLD_REQUIREMENT_PROGRESS = "i18n.simulator.world.requirement_progress";

    // Plugin A

    // Battle pass
    public static final String BATTLEPASS_ALREADY_PREMIUM = "i18n.simulator.battlepass.already_premium";
    public static final String BATTLEPASS_XP_RECEIVED = "i18n.simulator.battlepass.xp_received";
    public static final String BATTLEPASS_XP_UNIT_ONE = "i18n.simulator.battlepass.xp_unit_one";
    public static final String BATTLEPASS_XP_UNIT_MANY = "i18n.simulator.battlepass.xp_unit_many";
    // Booster
    public static final String BOOSTER_ADDED_TO_QUEUE = "i18n.simulator.booster.added_to_queue";
    public static final String BOOSTER_THANKED_PLAYER = "i18n.simulator.booster.thanked_player";
    public static final String BOOSTER_THANKED_BY_PLAYER = "i18n.simulator.booster.thanked_by_player";
    public static final String BOOSTER_GLOBAL_STARTED = "i18n.simulator.booster.global_started";
    public static final String BOOSTER_LOCAL_STARTED = "i18n.simulator.booster.local_started";
    public static final String BOOSTER_ENDED = "i18n.simulator.booster.ended";
    public static final String BOOSTER_EXTENDED = "i18n.simulator.booster.extended";
    public static final String BOOSTER_THANK_TITLE = "i18n.simulator.booster.thank_title";
    public static final String BOOSTER_THANK_SUBTITLE = "i18n.simulator.booster.thank_subtitle";
    // Chat
    public static final String CHAT_ALERT_PREFIX = "i18n.simulator.chat.alert_prefix";
    public static final String CHAT_VIP_HOVER = "i18n.simulator.chat.vip_hover";
    // Donate
    public static final String DONATE_LIMIT_REACHED = "i18n.simulator.donate.limit_reached";
    public static final String DONATE_UNAVAILABLE = "i18n.simulator.donate.unavailable";
    public static final String DONATE_PURCHASE_FAILED = "i18n.simulator.donate.purchase_failed";
    public static final String DONATE_PURCHASE_UNEXPECTED_ERROR = "i18n.simulator.donate.purchase_unexpected_error";
    public static final String DONATE_GRANT_FAILED = "i18n.simulator.donate.grant_failed";
    public static final String DONATE_PURCHASE_SUCCESS = "i18n.simulator.donate.purchase_success";
    public static final String DONATE_DISCOUNT_LABEL = "i18n.simulator.donate.discount_label";
    public static final String DONATE_BUNDLE_DISCOUNT_LABEL = "i18n.simulator.donate.bundle_discount_label";
    // Glossary
    public static final String GLOSSARY_CATEGORY_PET = "i18n.simulator.glossary.category_pet";
    public static final String GLOSSARY_CATEGORY_AURA = "i18n.simulator.glossary.category_aura";
    // Guide
    public static final String GUIDE_HUD_FOOTER = "i18n.simulator.guide.hud_footer";
    public static final String GUIDE_STAGE_COMPLETED = "i18n.simulator.guide.stage_completed";
    // Loot box
    public static final String LOOTBOX_CASE_DESCRIPTION = "i18n.simulator.lootbox.case_description";
    // Menu
    public static final String MENU_REMOTE_TITLE = "i18n.simulator.menu.remote_title";
    // VIP
    public static final String VIP_REALM_NO_SUBSCRIPTION = "i18n.simulator.vip.realm_no_subscription";
    public static final String VIP_REALM_NOT_FOUND = "i18n.simulator.vip.realm_not_found";
    // Whitelist
    public static final String WHITELIST_LOGIN_DENIED = "i18n.simulator.whitelist.login_denied";
    public static final String WHITELIST_CHECK_FAILED = "i18n.simulator.whitelist.check_failed";


    // Plugin B

    // Awakening
    public static final String AWAKENING_RESULT_SUCCESS = "i18n.simulator.awakening.result.success";
    public static final String AWAKENING_RESULT_FAILED_CATALYST = "i18n.simulator.awakening.result.failed.catalyst";
    public static final String AWAKENING_RESULT_FAILED_BROKEN = "i18n.simulator.awakening.result.failed.broken";
    public static final String AWAKENING_SESSION_ACTIVE = "i18n.simulator.awakening.session.active";
    // Event
    public static final String EVENT_ALREADY_RUNNING = "i18n.simulator.event.already_running";
    public static final String EVENT_WORLDTEXT_ACTIVE = "i18n.simulator.event.worldtext.active";
    public static final String EVENT_WORLDTEXT_NEXT = "i18n.simulator.event.worldtext.next";
    public static final String EVENT_ANNOUNCE_TITLE = "i18n.simulator.event.announce.title";
    public static final String EVENT_ANNOUNCE_SUBTITLE = "i18n.simulator.event.announce.subtitle";
    public static final String EVENT_REGISTRATION_CLOSED = "i18n.simulator.event.registration.closed";
    public static final String EVENT_REGISTRATION_SUCCESS = "i18n.simulator.event.registration.success";
    // Player
    public static final String PLAYER_DATA_CLEAR_CONFIRM = "i18n.simulator.player.data.clear.confirm";
    public static final String PLAYER_DATA_CLEAR_KICK = "i18n.simulator.player.data.clear.kick";
    // Quest
    public static final String QUEST_CLAIM_BRANCH_LOCKED = "i18n.simulator.quest.claim.branch_locked";
    public static final String QUEST_CLAIM_ALREADY_ACCEPTED = "i18n.simulator.quest.claim.already_accepted";
    public static final String QUEST_CLAIM_PARENT_INCOMPLETE = "i18n.simulator.quest.claim.parent_incomplete";
    public static final String QUEST_CLAIM_UNAVAILABLE = "i18n.simulator.quest.claim.unavailable";
    public static final String QUEST_REWARD_RECEIVED = "i18n.simulator.quest.reward.received";
    public static final String QUEST_ACCEPTED = "i18n.simulator.quest.accepted";
    // Rebirth
    public static final String REBIRTH_TALENT_RESET_EMPTY = "i18n.simulator.rebirth.talent.reset.empty";
    public static final String REBIRTH_TALENT_REWARD_LABEL = "i18n.simulator.rebirth.talent.reward_label";
    public static final String REBIRTH_TALENT_RESET_SUCCESS = "i18n.simulator.rebirth.talent.reset.success";
    public static final String REBIRTH_TALENT_POINT_ONE = "i18n.simulator.rebirth.talent.point.one";
    public static final String REBIRTH_TALENT_POINT_FEW = "i18n.simulator.rebirth.talent.point.few";
    public static final String REBIRTH_TALENT_POINT_MANY = "i18n.simulator.rebirth.talent.point.many";
    public static final String REBIRTH_REQUIREMENT_REBIRTH = "i18n.simulator.rebirth.requirement.rebirth";
    public static final String REBIRTH_REQUIREMENT_REBORN = "i18n.simulator.rebirth.requirement.reborn";
    // Requirement
    public static final String REQUIREMENT_AWAKE_OBJECT = "i18n.simulator.requirement.awake_object";
    public static final String REQUIREMENT_BUY_SHOP_PRODUCT = "i18n.simulator.requirement.buy_shop_product";
    public static final String REQUIREMENT_COMPLETE_QUEST = "i18n.simulator.requirement.complete_quest";
    public static final String REQUIREMENT_COMPLETE_QUEST_BRANCH = "i18n.simulator.requirement.complete_quest_branch";
    public static final String REQUIREMENT_COMPLETE_QUEST_ANY = "i18n.simulator.requirement.complete_quest_any";
    public static final String REQUIREMENT_JOIN_EVENT = "i18n.simulator.requirement.join_event";
    public static final String REQUIREMENT_JOIN_EVENT_ANY = "i18n.simulator.requirement.join_event_any";
    public static final String REQUIREMENT_ANY_QUEST_ONE = "i18n.simulator.requirement.any_quest.one";
    public static final String REQUIREMENT_ANY_QUEST_FEW = "i18n.simulator.requirement.any_quest.few";
    public static final String REQUIREMENT_ANY_QUEST_MANY = "i18n.simulator.requirement.any_quest.many";
    public static final String REQUIREMENT_ANY_EVENT_ONE = "i18n.simulator.requirement.any_event.one";
    public static final String REQUIREMENT_ANY_EVENT_FEW = "i18n.simulator.requirement.any_event.few";
    public static final String REQUIREMENT_ANY_EVENT_MANY = "i18n.simulator.requirement.any_event.many";
    public static final String REQUIREMENT_OPEN_LOOT_BOX = "i18n.simulator.requirement.open_loot_box";
    public static final String REQUIREMENT_GO_TO_POINT = "i18n.simulator.requirement.go_to_point";
    public static final String REQUIREMENT_TALK_WITH_NPC = "i18n.simulator.requirement.talk_with_npc";
    public static final String REQUIREMENT_TALK_WITH_NPC_NAME = "i18n.simulator.requirement.talk_with_npc_name";
    public static final String REQUIREMENT_RESOURCE = "i18n.simulator.requirement.resource";
    public static final String REQUIREMENT_TELEPORT_TO_WORLD = "i18n.simulator.requirement.teleport_to_world";
    public static final String REQUIREMENT_WORLD = "i18n.simulator.requirement.world";
    public static final String REQUIREMENT_LOG_IN = "i18n.simulator.requirement.log_in";
    public static final String REQUIREMENT_USE_ITEM = "i18n.simulator.requirement.use_item";
    public static final String REQUIREMENT_PLAY_TIME = "i18n.simulator.requirement.play_time";
    public static final String REQUIREMENT_USE_ITEM_SPECIFIC = "i18n.simulator.requirement.use_item_specific";
    // Shop
    public static final String SHOP_ERROR = "i18n.simulator.shop.error";
    public static final String SHOP_INVALID_QUANTITY = "i18n.simulator.shop.invalid_quantity";
    public static final String SHOP_LIMIT_REACHED = "i18n.simulator.shop.limit_reached";
    public static final String SHOP_PURCHASE_FAILED = "i18n.simulator.shop.purchase_failed";
    public static final String SHOP_PURCHASE_SUCCESS = "i18n.simulator.shop.purchase_success";
    // Menu
    public static final String MENU_KEYBIND_MECHANICS = "i18n.simulator.menu.keybind.mechanics";
    public static final String MENU_KEYBIND_GLOSSARY = "i18n.simulator.menu.keybind.glossary";
    public static final String MENU_KEYBIND_DONATE = "i18n.simulator.menu.keybind.donate";
    public static final String MENU_REMOTE_REBIRTH_TITLE = "i18n.simulator.menu.remote.rebirth.title";
    public static final String MENU_REMOTE_REBIRTH_SUBTITLE = "i18n.simulator.menu.remote.rebirth.subtitle";
    public static final String MENU_REMOTE_EVENT_TITLE = "i18n.simulator.menu.remote.event.title";
    public static final String MENU_REMOTE_EVENT_SUBTITLE = "i18n.simulator.menu.remote.event.subtitle";
    public static final String MENU_REMOTE_LOOT_BOXES_TITLE = "i18n.simulator.menu.remote.loot_boxes.title";
    public static final String MENU_REMOTE_LOOT_BOXES_SUBTITLE = "i18n.simulator.menu.remote.loot_boxes.subtitle";
    public static final String MENU_REMOTE_LOOT_BOXES_OPEN_FOR = "i18n.simulator.menu.remote.loot_boxes.open_for";
    public static final String MENU_REMOTE_LOOT_BOXES_TYPES_TITLE = "i18n.simulator.menu.remote.loot_boxes.types_title";
    public static final String MENU_REMOTE_LOOT_BOX_OPEN = "i18n.simulator.menu.remote.loot_box.open";
    public static final String MENU_REMOTE_SHOP_TITLE = "i18n.simulator.menu.remote.shop.title";
    public static final String MENU_REMOTE_SHOP_SUBTITLE = "i18n.simulator.menu.remote.shop.subtitle";
    public static final String MENU_REMOTE_SHOP_LIST_TITLE = "i18n.simulator.menu.remote.shop.list_title";
    public static final String MENU_REMOTE_SHOP_OPEN = "i18n.simulator.menu.remote.shop.open";
    public static final String MENU_REMOTE_AWAKENING_TITLE = "i18n.simulator.menu.remote.awakening.title";
    public static final String MENU_REMOTE_AWAKENING_SUBTITLE = "i18n.simulator.menu.remote.awakening.subtitle";
    public static final String MENU_REMOTE_AWAKENING_OPEN = "i18n.simulator.menu.remote.awakening.open";
    // World
    public static final String WORLD_DECORATIVE_BLOCKS_COOLDOWN = "i18n.simulator.world.decorative_blocks.cooldown";


    // Mod A

    public static final String AMOUNT_MAX_TOOLTIP = "i18n.simulator.amount.max_tooltip";
    public static final String AMOUNT_CLEAR_TOOLTIP = "i18n.simulator.amount.clear_tooltip";
    public static final String DONATE_CONFIRM_PURCHASE = "i18n.simulator.donate.confirm_purchase";
    public static final String ERROR_TITLE = "i18n.simulator.error.title";
    public static final String SORTING_RARITY_ASC = "i18n.simulator.sorting.rarity_asc";
    public static final String SORTING_RARITY_DESC = "i18n.simulator.sorting.rarity_desc";
    public static final String SORTING_DIRECTION_ASC = "i18n.simulator.sorting.direction_asc";
    public static final String SORTING_DIRECTION_DESC = "i18n.simulator.sorting.direction_desc";
    public static final String SORTING_RARITY_LABEL = "i18n.simulator.sorting.rarity_label";
    public static final String SORTING_TITLE = "i18n.simulator.sorting.title";
    public static final String SORTING_LOAD_ERROR = "i18n.simulator.sorting.load_error";
    public static final String STATS_TITLE = "i18n.simulator.stats.title";
    public static final String STATS_COUNT_RANGE = "i18n.simulator.stats.count_range";
    public static final String INVENTORY_OTHER_PAGE = "i18n.simulator.inventory.other_page";
    public static final String INVENTORY_OTHER_EMPTY = "i18n.simulator.inventory.other_empty";
    public static final String INVENTORY_LIMIT_TOOLTIP = "i18n.simulator.inventory.limit_tooltip";
    public static final String INVENTORY_LIMIT_VALUE = "i18n.simulator.inventory.limit_value";
    public static final String INVENTORY_DELETE_CONFIRM = "i18n.simulator.inventory.delete_confirm";
    public static final String INVENTORY_MAX_SELECTED_ERROR = "i18n.simulator.inventory.max_selected_error";
    public static final String INVENTORY_MODAL_TITLE = "i18n.simulator.inventory.modal_title";
    public static final String INVENTORY_MODAL_EMPTY = "i18n.simulator.inventory.modal_empty";
    public static final String INVENTORY_PET_PAGE = "i18n.simulator.inventory.pet_page";
    public static final String INVENTORY_PET_EMPTY = "i18n.simulator.inventory.pet_empty";
    public static final String INVENTORY_AURA_PAGE = "i18n.simulator.inventory.aura_page";
    public static final String INVENTORY_AURA_EMPTY = "i18n.simulator.inventory.aura_empty";
    public static final String INVENTORY_FOOTER_EQUIP = "i18n.simulator.inventory.footer.equip";
    public static final String INVENTORY_FOOTER_DELETE = "i18n.simulator.inventory.footer.delete";
    public static final String INVENTORY_FOOTER_LOCK = "i18n.simulator.inventory.footer.lock";
    public static final String NOTIFICATION_TITLE = "i18n.simulator.notification.title";
    public static final String NOTIFICATION_EMPTY = "i18n.simulator.notification.empty";
    public static final String NOTIFICATION_REPEATED = "i18n.simulator.notification.repeated";
    public static final String NOTIFICATION_CLEAR_ALL = "i18n.simulator.notification.clear_all";
    public static final String NOTIFICATION_MSK_DATE = "i18n.simulator.notification.msk_date";
    public static final String NOTIFICATION_HIDE_PLAYERS_ENABLED = "i18n.simulator.notification.hide_players_enabled";
    public static final String NOTIFICATION_HIDE_PLAYERS_DISABLED = "i18n.simulator.notification.hide_players_disabled";
    public static final String SETTINGS_TITLE = "i18n.simulator.settings.title";
    public static final String SETTINGS_HIDE_PLAYERS = "i18n.simulator.settings.hide_players";
    public static final String SETTINGS_HIDE_PINNED_QUESTS = "i18n.simulator.settings.hide_pinned_quests";
    public static final String SETTINGS_HIDE_AURAS = "i18n.simulator.settings.hide_auras";
    public static final String SETTINGS_HIDE_PETS = "i18n.simulator.settings.hide_pets";
    public static final String SETTINGS_ONLY_OWN_AURAS = "i18n.simulator.settings.only_own_auras";
    public static final String SETTINGS_ONLY_OWN_PETS = "i18n.simulator.settings.only_own_pets";
    public static final String SETTINGS_ONLY_OTHERS = "i18n.simulator.settings.only_others";
    public static final String SETTINGS_SPEED_MULTIPLIER = "i18n.simulator.settings.speed_multiplier";
    public static final String SETTINGS_EXTRA_GRAPHICS = "i18n.simulator.settings.extra_graphics";
    public static final String SETTINGS_HIDE_DECORATIVE_BLOCKS = "i18n.simulator.settings.hide_decorative_blocks";
    public static final String SETTINGS_HIDE_DECORATIVE_NPC = "i18n.simulator.settings.hide_decorative_npc";
    public static final String SETTINGS_DISABLE_NPC_MODEL = "i18n.simulator.settings.disable_npc_model";
    public static final String SETTINGS_GUIDE = "i18n.simulator.settings.guide";
    public static final String SETTINGS_HIDE_HINTS = "i18n.simulator.settings.hide_hints";
    public static final String MENU_BATTLE_PASS = "i18n.simulator.menu.battle_pass";
    public static final String MENU_RANK = "i18n.simulator.menu.rank";
    public static final String PLAYER_BOOSTER_TITLE = "i18n.simulator.player.booster_title";
    public static final String PLAYER_BOOSTER_COUNT = "i18n.simulator.player.booster_count";


    // Mod B

    // Awakening
    public static final String AWAKENING_EMPTY = "i18n.simulator.awakening.empty";
    public static final String AWAKENING_SORT_RARITY_ASC = "i18n.simulator.awakening.sort.rarity_asc";
    public static final String AWAKENING_SORT_RARITY_DESC = "i18n.simulator.awakening.sort.rarity_desc";
    public static final String AWAKENING_CATALYST_USE = "i18n.simulator.awakening.catalyst.use";
    public static final String AWAKENING_CATALYST_TOOLTIP = "i18n.simulator.awakening.catalyst.tooltip";
    public static final String AWAKENING_BUY_BUTTON = "i18n.simulator.awakening.buy_button";
    public static final String AWAKENING_TITLE = "i18n.simulator.awakening.title";
    public static final String AWAKENING_SELECT_OBJECT = "i18n.simulator.awakening.select_object";
    public static final String AWAKENING_BUY_PRICE = "i18n.simulator.awakening.buy_price";
    public static final String AWAKENING_INSUFFICIENT_REZONIT = "i18n.simulator.awakening.insufficient_rezonit";
    public static final String AWAKENING_REZONIT_ONE = "i18n.simulator.awakening.rezonit.one";
    public static final String AWAKENING_REZONIT_FEW = "i18n.simulator.awakening.rezonit.few";
    public static final String AWAKENING_REZONIT_MANY = "i18n.simulator.awakening.rezonit.many";
    // Booster
    public static final String BOOSTER_USE_TITLE = "i18n.simulator.booster.use.title";
    public static final String BOOSTER_USE_COUNT = "i18n.simulator.booster.use.count";
    public static final String BOOSTER_USE_DURATION = "i18n.simulator.booster.use.duration";
    // Event
    public static final String EVENT_TITLE = "i18n.simulator.event.title";
    public static final String EVENT_STARTS_IN = "i18n.simulator.event.starts_in";
    public static final String EVENT_STARTS_IN_LABEL = "i18n.simulator.event.starts_in_label";
    public static final String EVENT_JOIN = "i18n.simulator.event.join";
    public static final String EVENT_ALREADY_STARTED = "i18n.simulator.event.already_started";
    public static final String EVENT_STATE_ACTIVE = "i18n.simulator.event.state.active";
    public static final String EVENT_STATE_NEXT = "i18n.simulator.event.state.next";
    // Glossary
    public static final String GLOSSARY_TITLE = "i18n.simulator.glossary.title";
    // Guide
    public static final String GUIDE_TITLE = "i18n.simulator.guide.title";
    public static final String GUIDE_SKIP = "i18n.simulator.guide.skip";
    public static final String GUIDE_START = "i18n.simulator.guide.start";
    public static final String GUIDE_SKIP_CONFIRM = "i18n.simulator.guide.skip_confirm";
    public static final String GUIDE_PROGRESS = "i18n.simulator.guide.progress";
    public static final String GUIDE_STAGES = "i18n.simulator.guide.stages";
    public static final String GUIDE_OPEN_DETAILS = "i18n.simulator.guide.open_details";
    // Lootbox
    public static final String LOOTBOX_LOCK = "i18n.simulator.lootbox.lock";
    public static final String LOOTBOX_PREVIEW_TUTORIAL = "i18n.simulator.lootbox.preview_tutorial";
    public static final String LOOTBOX_INSUFFICIENT_FUNDS = "i18n.simulator.lootbox.insufficient_funds";
    public static final String LOOTBOX_OPEN_FOR = "i18n.simulator.lootbox.open_for";
    public static final String LOOTBOX_POSSIBLE_REWARDS = "i18n.simulator.lootbox.possible_rewards";
    public static final String LOOTBOX_STOP = "i18n.simulator.lootbox.stop";
    public static final String LOOTBOX_TUTORIAL_COUNT = "i18n.simulator.lootbox.tutorial.count";
    public static final String LOOTBOX_TUTORIAL_SPEED = "i18n.simulator.lootbox.tutorial.speed";
    // Quest
    public static final String QUEST_TOOLTIP_COLLAPSE = "i18n.simulator.quest.tooltip.collapse";
    public static final String QUEST_TOOLTIP_EXPAND = "i18n.simulator.quest.tooltip.expand";
    public static final String QUEST_TOOLTIP_UNPIN = "i18n.simulator.quest.tooltip.unpin";
    public static final String QUEST_TOOLTIP_PIN = "i18n.simulator.quest.tooltip.pin";
    public static final String QUEST_START = "i18n.simulator.quest.start";
    public static final String QUEST_OPEN_INFO = "i18n.simulator.quest.open_info";
    public static final String QUEST_REQUIREMENTS = "i18n.simulator.quest.requirements";
    public static final String QUEST_REWARDS_COMPLETION = "i18n.simulator.quest.rewards_completion";
    public static final String QUEST_REWARDS = "i18n.simulator.quest.rewards";
    public static final String QUEST_TUTORIAL_LIST = "i18n.simulator.quest.tutorial.list";
    public static final String QUEST_TUTORIAL_TAKE = "i18n.simulator.quest.tutorial.take";
    public static final String QUEST_TUTORIAL_DETAILS = "i18n.simulator.quest.tutorial.details";
    // Rebirth
    public static final String REBIRTH_REQUIREMENTS = "i18n.simulator.rebirth.requirements";
    public static final String REBIRTH_REWARDS = "i18n.simulator.rebirth.rewards";
    public static final String REBIRTH_REQUIREMENTS_NOT_MET = "i18n.simulator.rebirth.requirements_not_met";
    public static final String REBIRTH_BUTTON = "i18n.simulator.rebirth.button";
    public static final String REBIRTH_TALENT_TREE = "i18n.simulator.rebirth.talent_tree";
    public static final String REBIRTH_TITLE = "i18n.simulator.rebirth.title";
    public static final String REBIRTH_TUTORIAL_MAIN_REQUIREMENT = "i18n.simulator.rebirth.tutorial.main_requirement";
    public static final String REBIRTH_TUTORIAL_REQUIREMENTS = "i18n.simulator.rebirth.tutorial.requirements";
    public static final String REBIRTH_TUTORIAL_REWARDS = "i18n.simulator.rebirth.tutorial.rewards";
    public static final String REBIRTH_TUTORIAL_REBIRTH = "i18n.simulator.rebirth.tutorial.rebirth";
    public static final String REBIRTH_TUTORIAL_TALENT_TREE = "i18n.simulator.rebirth.tutorial.talent_tree";
    // Rank
    public static final String RANK_TITLE = "i18n.simulator.rank.title";
    public static final String RANK_STAGE_OBTAINED = "i18n.simulator.rank.stage_obtained";
    public static final String RANK_STAGE_NEXT = "i18n.simulator.rank.stage_next";
    public static final String RANK_CURRENT_RANK = "i18n.simulator.rank.current_rank";
    public static final String RANK_SEARCH_PLACEHOLDER = "i18n.simulator.rank.search_placeholder";
    // Shop
    public static final String SHOP_QUANTITY = "i18n.simulator.shop.quantity";
    public static final String SHOP_QUANTITY_TOOLTIP = "i18n.simulator.shop.quantity_tooltip";
    public static final String SHOP_TUTORIAL_INFO = "i18n.simulator.shop.tutorial.info";
    public static final String SHOP_TUTORIAL_BALANCE = "i18n.simulator.shop.tutorial.balance";
    public static final String SHOP_TUTORIAL_PRODUCTS = "i18n.simulator.shop.tutorial.products";
    public static final String SHOP_BUY = "i18n.simulator.shop.buy";
    public static final String SHOP_BUY_PRICE = "i18n.simulator.shop.buy_price";
    public static final String SHOP_LIMIT_EXCEEDED = "i18n.simulator.shop.limit_exceeded";
    // Tutorial
    public static final String TUTORIAL_INFO_TOOLTIP = "i18n.simulator.tutorial.info_tooltip";
    // Donate
    public static final String DONATE_PURCHASED = "i18n.simulator.donate.purchased";
    public static final String DONATE_BUY = "i18n.simulator.donate.buy";
    // World
    public static final String WORLD_TELEPORT_TITLE = "i18n.simulator.world.teleport.title";
    public static final String WORLD_TELEPORT_BUTTON = "i18n.simulator.world.teleport.button";
    public static final String WORLD_SELECTED = "i18n.simulator.world.selected";
    public static final String WORLD_SELECT = "i18n.simulator.world.select";
    public static final String WORLD_REQUIREMENTS = "i18n.simulator.world.requirements";
    public static final String WORLD_TUTORIAL_WORLDS = "i18n.simulator.world.tutorial.worlds";
    public static final String WORLD_TUTORIAL_FIRST_WORLD = "i18n.simulator.world.tutorial.first_world";
    public static final String WORLD_TUTORIAL_INFO = "i18n.simulator.world.tutorial.info";
    public static final String WORLD_TUTORIAL_TELEPORT = "i18n.simulator.world.tutorial.teleport";

    // Model preview
    public static final String ADMIN_HELP_SPAWN = "i18n.simulator.alien.admin.help.spawn";
    public static final String ADMIN_HELP_MENU = "i18n.simulator.alien.admin.help.menu";
    public static final String ADMIN_HELP_TEXTURE = "i18n.simulator.alien.admin.help.texture";
    public static final String ADMIN_HELP_ANIMATION = "i18n.simulator.alien.admin.help.animation";
    public static final String ADMIN_HELP_ROTATION = "i18n.simulator.alien.admin.help.rotation";
    public static final String ADMIN_HELP_BASE_SIZE = "i18n.simulator.alien.admin.help.base_size";
    public static final String ADMIN_HELP_POS = "i18n.simulator.alien.admin.help.pos";
    public static final String ADMIN_HELP_SCALE = "i18n.simulator.alien.admin.help.scale";
    public static final String ADMIN_HELP_INFO = "i18n.simulator.alien.admin.help.info";
    public static final String ADMIN_HELP_HELP = "i18n.simulator.alien.admin.help.help";

}
