package dev.matswuuu.simulator.element;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.menu.AbstractCanvasMenu;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.menu.AbstractModal;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.player.inventory.SortingStatsRequestPayload;
import dev.matswuuu.simulator.player.inventory.SortingStatsResponsePayload;
import dev.matswuuu.simulator.stat.range.StatRange;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.element.selector.DropDownList;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.DropDownListSelectEvent;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Client-side sorting configuration modal.
 *
 * <p>On {@link #open()} requests available stat ranges for the given page
 * and renders them as an ordinal priority list of {@link OrdinalCheckmarkElement}.
 * Rarity acts as the primary sort key, selected stats form the secondary keys
 * in priority order (lower ordinal means higher priority). The resulting
 * {@link SortConfig} is delivered through {@code onApply} for the owning page
 * to send as sort settings in the load request; sorting itself is applied
 * on the server and the ordered result is returned.
 *
 * <p>Stat-name key uniqueness invariant: stat names are matched case-insensitively.
 * {@code elementsByStat} is keyed by lower-cased stat name (one entry per key),
 * and {@code selectionOrder} never holds two names that are equal ignoring case.
 */
public class SortingModal extends AbstractModal {

    public enum RarityMode {
        ASC,
        DESC
    }

    public enum StatDirection {
        DESC,
        ASC
    }

    public static final class SortConfig {

        @Getter
        private final RarityMode rarityMode;
        @Getter
        private final StatDirection statDirection;
        private final List<String> orderedStatNames;

        public SortConfig(RarityMode rarityMode, StatDirection statDirection, List<String> orderedStatNames) {
            this.rarityMode = rarityMode;
            this.statDirection = statDirection;
            this.orderedStatNames = orderedStatNames;
        }

        public List<String> getOrderedStatNames() {
            return new ArrayList<>(orderedStatNames);
        }

        @Override
        public boolean equals(Object o) {
            // Case-sensitive on purpose: UI matching is case-insensitive,
            // but SortConfig identity preserves the original stat-name casing.
            if (this == o) {
                return true;
            }
            if (o == null || getClass() != o.getClass()) {
                return false;
            }
            SortConfig that = (SortConfig) o;
            return rarityMode == that.rarityMode
                    && statDirection == that.statDirection
                    && orderedStatNames.equals(that.orderedStatNames);
        }

    }

    private static final double X = OrdinalCheckmarkElement.DEFAULT_WIDTH * 2 + 8 + 14;
    private static final double MAX_STATS_HEIGHT = 5 * OrdinalCheckmarkElement.ROW_HEIGHT + 4 * 6;

    private static final String RARITY_ASC_LABEL = SimulatorI18n.of(SimulatorI18n.SORTING_RARITY_ASC);
    private static final String RARITY_DESC_LABEL = SimulatorI18n.of(SimulatorI18n.SORTING_RARITY_DESC);

    private static final String DIRECTION_ASC_LABEL = SimulatorI18n.of(SimulatorI18n.SORTING_DIRECTION_ASC);
    private static final String DIRECTION_DESC_LABEL = SimulatorI18n.of(SimulatorI18n.SORTING_DIRECTION_DESC);


    private UUID playerId;
    private String pageId;

    private final DropDownList rarityDropdown;
    private final DropDownList directionDropdown;
    private final VerticalScrollView<GridLayout> statsList;

    private final Map<String, OrdinalCheckmarkElement> elementsByStat = new LinkedHashMap<>();
    private final List<String> selectionOrder = new ArrayList<>();

    @Getter
    private RarityMode rarityMode = RarityMode.DESC;
    @Getter
    private StatDirection statDirection = StatDirection.DESC;

    /**
     * Last applied config, kept in sync with every state change (dropdowns,
     * toggles, rebuilds) so a stats-list rebuild never discards user toggles.
     */
    private SortConfig pendingSortConfig;
    private int refreshGeneration;

    private Consumer<SortConfig> onApply;

    public SortingModal() {
        this.rarityDropdown = new DropDownList(RARITY_ASC_LABEL, RARITY_DESC_LABEL)
                .setSize(new V3(X, 38));
        rarityDropdown.registerEvent(DropDownListSelectEvent.class, event -> {
            int index = event.getIndex();
            if (index == 0) {
                rarityMode = RarityMode.ASC;
            } else if (index == 1) {
                rarityMode = RarityMode.DESC;
            }
            pendingSortConfig = getSortConfig();
        });

        this.directionDropdown = new DropDownList(DIRECTION_DESC_LABEL, DIRECTION_ASC_LABEL)
                .setSize(new V3(X, 38));
        directionDropdown.registerEvent(DropDownListSelectEvent.class, event -> {
            if (event.getIndex() == 1) {
                statDirection = StatDirection.ASC;
            } else {
                statDirection = StatDirection.DESC;
            }
            pendingSortConfig = getSortConfig();
        });

        this.statsList = new VerticalScrollView<>(GridLayout.class)
                .setSize(new V3(X - 14, MAX_STATS_HEIGHT));
        statsList.getLayout()
                .setColumns(2)
                .setSpacing(8);
        statsList.getBar().setColor(AbstractMenu.SCROLL_BAR);
        statsList.getHandle().setColor(AbstractMenu.SCROLL_HANDLE);
        VerticalLayout statsLayout = new VerticalLayout()
                .setSpacing(10)
                .addChild(directionDropdown, new Wrapper(statsList));

        V3 buttonSize = new V3((X - 10) / 2, 38);
        Button applyButton = new Button(SimulatorI18n.of(SimulatorI18n.COMMON_APPLY))
                .setButtonColor(AbstractMenu.SUCCESS_BUTTON)
                .setSize(buttonSize);
        applyButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            try {
                if (onApply != null) {
                    onApply.accept(getSortConfig());
                }
            } finally {
                close();
            }
        });

        Button cancelButton = new Button(SimulatorI18n.of(SimulatorI18n.COMMON_CANCEL))
                .setButtonColor(AbstractMenu.DANGER_BUTTON)
                .setSize(buttonSize);
        cancelButton.registerEvent(ButtonLeftActionEvent.class, event -> close());

        HorizontalLayout buttonsLayout = new HorizontalLayout()
                .setSpacing(10)
                .addChild(applyButton, cancelButton);

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(
                        AbstractMenu.getBlock(SimulatorI18n.of(SimulatorI18n.SORTING_RARITY_LABEL), X, rarityDropdown),
                        AbstractMenu.getBlock(SimulatorI18n.of(SimulatorI18n.STATS_TITLE), X, statsLayout),
                        buttonsLayout
                );
        root.addChild(layout);
        setHeader(SimulatorI18n.of(SimulatorI18n.SORTING_TITLE));
    }

    @Override
    public void open() {
        super.open();
        refresh();
    }

    /**
     * Sets the page whose stat ranges are requested on {@link #open()}.
     * Must be called before {@link #open()}, otherwise {@link #refresh()}
     * is a no-op and logs an error.
     */
    public SortingModal setPageContext(UUID playerId, String pageId) {
        boolean changed = !Objects.equals(this.playerId, playerId) || !Objects.equals(this.pageId, pageId);
        this.playerId = playerId;
        this.pageId = pageId;
        if (changed) {
            // Invalidate any in-flight refresh() for the previous page.
            ++refreshGeneration;
        }
        return this;
    }

    public SortingModal setOnApply(Consumer<SortConfig> onApply) {
        this.onApply = onApply;
        return this;
    }

    public SortConfig getSortConfig() {
        return new SortConfig(rarityMode, statDirection, new ArrayList<>(selectionOrder));
    }

    /**
     * Restores previously chosen config (dropdown positions + stat priority).
     * The config is stored and re-applied after every stats rebuild, so it is
     * safe to call before the stats are loaded or before {@link #open()}.
     * Stats unknown to the current list are ignored, repeated names
     * (case-insensitive) are applied once.
     */
    public SortingModal setSortConfig(SortConfig config) {
        this.pendingSortConfig = new SortConfig(
                config.getRarityMode(),
                config.getStatDirection(),
                config.getOrderedStatNames()
        );
        this.rarityMode = pendingSortConfig.getRarityMode();
        this.statDirection = pendingSortConfig.getStatDirection();

        rarityDropdown.setSelected(rarityMode == RarityMode.ASC ? 0 : rarityMode == RarityMode.DESC ? 1 : 0, false);
        directionDropdown.setSelected(statDirection == StatDirection.ASC ? 1 : 0, false);

        applyStatSelection(pendingSortConfig.getOrderedStatNames());
        return this;
    }

    public void refresh() {
        if (playerId == null || pageId == null) {
            LoggerUtils.error("SortingModal.refresh() ignored: page context not set, call setPageContext first",
                    new IllegalStateException("page context not set"));
            return;
        }
        setLoading(true);
        final int generation = ++refreshGeneration;

        MessageService.get().sendAndAwait(
                SortingStatsRequestPayload.REQUEST_CHANNEL,
                new SortingStatsRequestPayload(playerId, pageId),
                SortingStatsRequestPayload.RESPONSE_CHANNEL,
                SortingStatsResponsePayload.class
        ).thenAccept(response -> {
            if (generation != refreshGeneration) {
                return;
            }
            List<StatRange<?>> stats = response == null ? null : response.getStats();
            buildStatsList(stats);
        }).exceptionally(ex -> {
            if (generation != refreshGeneration) {
                return null;
            }
            setLoading(false);
            raiseSortingError();
            LoggerUtils.error("Unexpected error while loading sorting stats", ex);
            return null;
        });
    }

    private void raiseSortingError() {
        AbstractGuiScreen screen = getScreen();
        // AbstractCanvasMenu, not AbstractMenu: a scene menu roots a plain container and
        // never extends the layout-based AbstractMenu, and it still owns the error modal.
        if (screen instanceof AbstractCanvasMenu) {
            ((AbstractCanvasMenu<?>) screen).raiseError(SimulatorI18n.of(SimulatorI18n.SORTING_LOAD_ERROR));
        }
    }

    private void buildStatsList(List<StatRange<?>> stats) {
        List<String> previousSelection = new ArrayList<>(selectionOrder);
        statsList.clearChildren();
        elementsByStat.clear();
        selectionOrder.clear();

        if (stats != null) {
            for (StatRange<?> range : stats) {
                if (range == null || range.getName() == null) {
                    continue;
                }
                String key = range.getName().toLowerCase(Locale.ROOT);
                if (elementsByStat.containsKey(key)) {
                    continue;
                }
                OrdinalCheckmarkElement element = new OrdinalCheckmarkElement(
                                range.getName(),
                                range.getDisplayName(),
                                OrdinalCheckmarkElement.DEFAULT_WIDTH
                        )
                        .setItem(range.getName(), range.getDisplayName(), range.getDisplayValue())
                        .setOnToggle(this::toggleStat);
                elementsByStat.put(key, element);
                statsList.addChild(element);
            }
        }
        if (pendingSortConfig != null) {
            applyStatSelection(pendingSortConfig.getOrderedStatNames());
        } else {
            applyStatSelection(previousSelection);
        }
        setLoading(false);
    }

    private void applyStatSelection(List<String> orderedStatNames) {
        selectionOrder.clear();
        for (OrdinalCheckmarkElement element : elementsByStat.values()) {
            element.setOrder(0);
        }
        if (orderedStatNames == null) {
            return;
        }
        Set<String> seen = new HashSet<>();
        for (String statName : orderedStatNames) {
            if (statName == null) {
                continue;
            }
            String key = statName.toLowerCase(Locale.ROOT);
            if (!seen.add(key)) {
                continue;
            }
            OrdinalCheckmarkElement element = elementsByStat.get(key);
            if (element == null) {
                continue;
            }
            selectionOrder.add(element.getKey());
            element.setOrder(selectionOrder.size());
        }
    }

    private void toggleStat(OrdinalCheckmarkElement element) {
        if (element == null) {
            return;
        }
        String key = element.getKey() == null ? "" : element.getKey().toLowerCase(Locale.ROOT);
        if (element.isSelected()) {
            selectionOrder.removeIf(key::equalsIgnoreCase);
            element.setOrder(0);
        } else {
            selectionOrder.add(element.getKey());
            element.setOrder(selectionOrder.size());
            pendingSortConfig = getSortConfig();
            return;
        }
        renumberSelection();
        pendingSortConfig = getSortConfig();
    }

    private void renumberSelection() {
        for (int i = 0; i < selectionOrder.size(); i++) {
            String statName = selectionOrder.get(i);
            if (statName == null) {
                continue;
            }
            OrdinalCheckmarkElement element = elementsByStat.get(statName.toLowerCase(Locale.ROOT));
            if (element != null) {
                element.setOrder(i + 1);
            }
        }
    }
}
