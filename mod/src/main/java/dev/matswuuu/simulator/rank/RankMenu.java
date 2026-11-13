package dev.matswuuu.simulator.rank;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.rank.RankMenuPayload.ConditionData;
import dev.matswuuu.simulator.rank.RankMenuPayload.RankData;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.input.Input;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.InputTextUpdateEvent;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

public class RankMenu extends AbstractMenu {

    private static final double LEFT_WIDTH = 466;
    private static final double RIGHT_WIDTH = 766;
    private static final double HEIGHT = 522;
    /** Padding of the blocks of the menu. */
    private static final double PADDING = 14;
    /** Gap between the title of the condition and the ranks under it. */
    private static final double HEADER_SPACING = 14;
    /** Scale of the title of the condition, which is the biggest text of the block. */
    private static final double TITLE_SCALE = 1.16;

    private static final int PREVIEW_ROWS = 6;
    private static final double PREVIEW_SPACING = 8;
    private static final V3 PREVIEW_SIZE = new V3(LEFT_WIDTH - 28 - 14, 68);

    // Left
    private LazyVerticalScroll previewScroll;
    /** The conditions the server has sent so far, in the order it sent them. */
    private final List<ConditionData> conditions = new ArrayList<>();
    /** How many conditions there are in all. */
    private int totalCount;
    /** How many rows the list on the left shows, which is fewer than {@link #conditions} while searching. */
    private int visibleCount;
    /** The text of the search field, in lower case. */
    private String query = "";
    /** The condition the right block describes. */
    private ConditionData selected;
    /** The request the client is waiting for an answer to. */
    private int awaitedRequest;
    private int requestCounter;

    // Right
    private Text displayNameText;
    private VerticalLayout stagesLayout;

    public RankMenu() {
        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(10)
                .addChild(leftBlock(), rightBlock());
        getRootElement()
                .addChild(layout);
        setHeader(SimulatorI18n.of(SimulatorI18n.RANK_TITLE));
    }

    private AbstractElement<?> leftBlock() {
        Input searchInput = new Input()
                .setSize(new V3(LEFT_WIDTH - PADDING * 2, 38))
                .setPos(new V3(PADDING, PADDING))
                .setPlaceholder(SimulatorI18n.of(SimulatorI18n.RANK_SEARCH_PLACEHOLDER));
        searchInput.registerEvent(InputTextUpdateEvent.class, event -> search(event.getText()));

        this.previewScroll = new LazyVerticalScroll()
                .setElementSize(PREVIEW_SIZE)
                .setGrid(1, PREVIEW_ROWS)
                .setSpacing(PREVIEW_SPACING);
        previewScroll.setHasMoreData(this::hasMoreData);
        previewScroll.setTotalCount(() -> totalCount);
        previewScroll.setLoadedCount(conditions::size);
        previewScroll.setLoadMore(this::load);
        previewScroll.setPos(new V3(PADDING, searchInput.getPosY() + searchInput.getSizeY() + 10));

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(LEFT_WIDTH, HEIGHT))
                .addChild(searchInput, previewScroll);
    }

    /**
     * The block that describes the condition the player picked on the left: its name, the
     * metric the ranks of the condition raise, and the ranks themselves.
     */
    private AbstractElement<?> rightBlock() {
        this.displayNameText = new Text()
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(TITLE_SCALE)
                .setAutoSkip((RIGHT_WIDTH - PADDING * 2) / TITLE_SCALE)
                .setPos(new V3(PADDING, PADDING));
        this.stagesLayout = new VerticalLayout()
                .setPos(new V3(PADDING, PADDING + displayNameText.getScaledSizeY() + HEADER_SPACING));

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(RIGHT_WIDTH, HEIGHT))
                .addChild(displayNameText, stagesLayout);
    }

    /**
     * Fills the menu with what the server sent.
     *
     * @param payload the conditions of the player and the condition the menu opens on
     */
    public void apply(RankMenuPayload payload) {
        this.totalCount = payload.getTotal();
        this.conditions.clear();
        this.conditions.addAll(payload.getConditions() == null
                ? Collections.emptyList()
                : payload.getConditions());

        ConditionData selected = findCondition(payload.getSelectedCondition());
        if (selected != null) {
            this.selected = selected;
        }

        renderConditions();
        renderRanks();
    }

    /**
     * Takes the answer to a request of the list of conditions.
     *
     * <p>An answer to a request the client has already overtaken is dropped: the search
     * field may have changed while the request was on its way, and the answer to the old
     * one would put a list of conditions that no longer matches what the player asked for.
     */
    public void onConditions(RankMenuPayload payload) {
        if (payload.getRequestId() != awaitedRequest) {
            return;
        }
        awaitedRequest = 0;

        this.totalCount = payload.getTotal();
        List<ConditionData> batch = payload.getConditions() == null
                ? Collections.emptyList()
                : payload.getConditions();
        if (payload.getOffset() == 0) {
            conditions.clear();
            conditions.addAll(batch);
            renderConditions();
            return;
        }
        conditions.addAll(batch);
        appendConditions(batch);
    }

    /**
     * Whether the server has conditions the client does not have yet.
     */
    private boolean hasMoreData() {
        return conditions.size() < totalCount;
    }

    /**
     * Asks the server for the next batch of conditions.
     *
     * @param offset the batch the client asks for
     */
    private void load(int offset) {
        int requestId = ++requestCounter;
        awaitedRequest = requestId;

        RankMenuPayload request = new RankMenuPayload();
        request.setRequestId(requestId);
        request.setOffset(offset);
        MessageService.get().sendJson(RankMenuPayload.REQUEST_RANK_MENU, request);
    }

    /**
     * Narrows the list of conditions down to the ones the search field asks for.
     *
     * <p>The list starts from the first batch again: the names of the conditions are
     * localization keys, and the client is the only side that knows the language the
     * player reads them in, so the client is the side that filters them.
     */
    private void search(String text) {
        String query = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        if (Objects.equals(this.query, query)) {
            return;
        }
        this.query = query;

        conditions.clear();
        totalCount = 0;
        visibleCount = 0;
        previewScroll.reset();
        previewScroll.manualLoading();
    }

    /**
     * Draws the conditions the client has, narrowed down to what the search field asks for.
     */
    private void renderConditions() {
        List<AbstractElement<?>> elements = toElements(conditions);
        visibleCount = elements.size();

        startLoadingIfIdle();
        previewScroll.renderLoadedChildren(elements);
        previewScroll.updateLazyState(hasMoreData(), visibleCount == 0);
        loadMoreIfShort(visibleCount);
    }

    /**
     * Adds the rows of a later batch under the ones already drawn. The rows on screen are
     * kept, so the list stays where the player scrolled it.
     */
    private void appendConditions(List<ConditionData> batch) {
        List<AbstractElement<?>> elements = toElements(batch);
        visibleCount += elements.size();

        startLoadingIfIdle();
        previewScroll.appendLoadedChildren(elements);
        previewScroll.updateLazyState(hasMoreData(), visibleCount == 0);
        loadMoreIfShort(visibleCount);
    }

    private List<AbstractElement<?>> toElements(List<ConditionData> source) {
        return source.stream()
                .filter(this::matchesQuery)
                .map(this::createConditionElement)
                .collect(Collectors.toList());
    }

    /**
     * The rows have to land before the spinner of the scroll, and the scroll only does that
     * on the path it takes while it is loading.
     */
    private void startLoadingIfIdle() {
        if (!previewScroll.isLoading()) {
            previewScroll.startLoading();
        }
    }

    /**
     * Asks for the next batch when the rows on screen do not fill the list.
     *
     * <p>The scroll only asks for more when the player scrolls to its end, and a search
     * that leaves a handful of rows on screen leaves it nothing to scroll. The rows that
     * are left have to come from somewhere, so the next batch is asked for until the list
     * is full or the server has nothing left.
     */
    private void loadMoreIfShort(int visible) {
        if (visible >= PREVIEW_ROWS || !hasMoreData() || previewScroll.isLoading()) {
            return;
        }
        load(conditions.size());
    }

    /**
     * Whether a condition is one of the ones the search field asks for. The name of a
     * condition is a localization key, so it is resolved before it is matched against.
     */
    private boolean matchesQuery(ConditionData condition) {
        if (query.isEmpty()) {
            return true;
        }
        String name = TextUtil.getLocalizedText(condition.getDisplayName()).toLowerCase(Locale.ROOT);
        return name.contains(query) || condition.getId().toLowerCase(Locale.ROOT).contains(query);
    }

    private AbstractElement<?> createConditionElement(ConditionData condition) {
        RankConditionElement element = new RankConditionElement(condition, PREVIEW_SIZE);
        element.registerEvent(ButtonLeftActionEvent.class, event -> selectCondition(condition));
        return element;
    }

    /**
     * Shows the ranks of the condition the player picked.
     */
    private void selectCondition(ConditionData condition) {
        this.selected = condition;
        renderRanks();
    }

    /**
     * Draws the ranks of the picked condition on the right.
     */
    private void renderRanks() {
        if (selected == null) {
            setCondition(null);
            setStages(null);
            return;
        }
        setCondition(selected.getDisplayName());
        setStages(selected);
    }

    /**
     * The condition with an id, among the ones the client has.
     */
    private ConditionData findCondition(String conditionId) {
        if (conditionId == null) {
            return null;
        }
        return conditions.stream()
                .filter(condition -> Objects.equals(condition.getId(), conditionId))
                .findFirst()
                .orElse(null);
    }

    /**
     * Shows the condition the right block describes.
     *
     * @param displayName name of the condition, as it is written in the title of the block
     */
    public void setCondition(String displayName) {
        displayNameText.setValue(displayName);

        double y = PADDING + displayNameText.getScaledSizeY();
        stagesLayout.setPos(new V3(PADDING, y + HEADER_SPACING));
    }

    /**
     * Fills the right block with the ranks of the condition.
     */
    public void setStages(ConditionData conditionData) {
        stagesLayout.clearChildren();

        if (conditionData != null) {
            List<RankData> ranks = conditionData.getRanks();
            double width = RIGHT_WIDTH - PADDING * 2;
            List<AbstractElement<?>> elements = new ArrayList<>(ranks.size());
            for (int i = 0; i < ranks.size(); i++) {
                elements.add(new RankStageElement(conditionData, ranks.get(i), width, i == ranks.size() - 1));
            }
            stagesLayout.addChild(elements);
        }
    }

}
