package dev.matswuuu.simulator.glossary;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.RarityHighlight;
import dev.matswuuu.simulator.element.StatsLayout;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.glossary.GlossaryMenuPayload.ObjectData;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.range.StatRange;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.*;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.List;

public class GlossaryPage extends Container {

    private LazyVerticalScroll previewScroll;
    private Text nameText;
    private Text rarityText;
    private CompoundDisplay display;
    private RarityHighlight rarityHighlight;
    private StatsLayout statsLayout;
    private VerticalScrollView<VerticalLayout> rightScroll;
    private VerticalLayout extraInfoLayout;

    private final String pageId;
    private int totalCount;
    private final List<GlossaryMenuPayload.ObjectData> objects = new ArrayList<>();
    private List<GlossaryPreviewElement> previewElements = new ArrayList<>();
    private int requestGeneration;
    private boolean initialized;
    private boolean autoSelect;
    private GlossaryPreviewElement selectedElement;

    public GlossaryPage(String pageId) {
        this.pageId = pageId;

        AbstractElement<?> leftBlock = leftBlock();
        AbstractElement<?> rightBlock = rightBlock();
        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(14)
                .addChild(leftBlock, rightBlock);

        setSize(new V3(1244, 522));
        addChild(layout);
    }

    protected GlossaryMenuPayload createRequest() {
        return new GlossaryMenuPayload();
    }

    protected Class<? extends GlossaryMenuPayload> responseType() {
        return GlossaryMenuPayload.class;
    }

    protected String requestChannel() {
        return GlossaryMenuPayload.REQUEST_GLOSSARY_MENU;
    }

    protected String responseChannel() {
        return GlossaryMenuPayload.RESPONSE_GLOSSARY_MENU;
    }

    protected List<ObjectData> extractObjects(GlossaryMenuPayload response) {
        return response.getObjects();
    }

    protected VerticalLayout getExtraInfoLayout() {
        if (extraInfoLayout == null) {
            this.extraInfoLayout = new VerticalLayout()
                    .setSpacing(8)
                    .setInset(14);
            rightScroll.getLayout().addChild(1, extraInfoLayout);
        }
        return extraInfoLayout;
    }

    protected void onSelect(ObjectData objectData) {
    }

    public void loadInitial() {
        if (initialized) {
            return;
        }
        initialized = true;
        autoSelect = true;
        reset();
        previewScroll.manualLoading();
    }

    private AbstractElement<?> leftBlock() {
        this.previewScroll = new LazyVerticalScroll()
                .setElementSize(GlossaryPreviewElement.PREVIEW_ELEMENT_SIZE)
                .setGrid(1, 7)
                .setSpacing(8);
        previewScroll.setPos(new V3(14, 14));

        previewScroll.setHasMoreData(this::hasMoreData);
        previewScroll.setTotalCount(() -> totalCount);
        previewScroll.setLoadedCount(objects::size);
        previewScroll.setLoadMore(this::load);

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(466, 552))
                .addChild(previewScroll);
    }

    private AbstractElement<?> rightBlock() {
        this.nameText = new Text()
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(1.24);
        this.rarityText = new Text();

        this.display = new CompoundDisplay()
                .setSize(new V3(194, 194))
                .setOriginAndAlign(Relative.CENTER);

        VerticalLayout nameLayout = new VerticalLayout()
                .setSpacing(8)
                .setPos(new V3(14, -14))
                .setOriginAndAlign(Relative.BOTTOM_LEFT)
                .addChild(rarityText, nameText);

        this.rarityHighlight = new RarityHighlight();
        rarityHighlight.setTexture(SimulatorTexture.BACKGROUND_1, new V3(101, 40).multiply(6))
                .setTextureOriginAndAlign(Relative.CENTER)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(766, 250))
                .addChild(nameLayout, display);

        this.statsLayout = new StatsLayout(){
            @Override
            protected AbstractElement<?> getEntry(StatRange<?> stat) {
                return createStatElement(stat);
            }
        };
        statsLayout.setMaxWidth(766 - 28)
                .setInset(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR);

        VerticalScrollView<VerticalLayout> scroll = new VerticalScrollView<>(VerticalLayout.class)
                .setSize(new V3(766, 552))
                .addChild(rarityHighlight, statsLayout);
        scroll.getBar().setEnabled(false);
        this.rightScroll = scroll;

        return scroll;
    }

    private boolean hasMoreData() {
        return totalCount > objects.size();
    }

    private void load(int offset) {
        previewScroll.prepareLoading();
        int generation = requestGeneration;
        GlossaryMenuPayload request = createRequest();
        request.setCategory(pageId);
        request.setOffset(offset);

        MessageService.get().sendAndAwait(
                requestChannel(),
                request,
                responseChannel(),
                responseType()
        ).whenComplete((response, throwable) -> {
            if (generation != requestGeneration) {
                return;
            }
            if (throwable != null) {
                renderItems();
                LoggerUtils.error("Unexpected error while loading glossary items", throwable);
                return;
            }

            int newTotal = response.getTotal();
            if (offset > 0 && newTotal != totalCount) {
                reset();
                previewScroll.manualLoading();
                return;
            }

            totalCount = newTotal;
            List<ObjectData> batch = extractObjects(response);
            if (batch != null) {
                objects.addAll(batch);
            }
            renderItems();

            if (autoSelect) {
                if (trySelectFirstAvailable()) {
                    autoSelect = false;
                } else if (hasMoreData() && batch != null && !batch.isEmpty()) {
                    load(objects.size());
                } else {
                    autoSelect = false;
                }
            }
        });
    }

    private void renderItems() {
        List<AbstractElement<?>> elements = new ArrayList<>(objects.size());
        previewElements = new ArrayList<>(objects.size());
        for (GlossaryMenuPayload.ObjectData objectData : objects) {
            GlossaryPreviewElement element = createElement(objectData);
            elements.add(element);
            previewElements.add(element);
        }
        previewScroll.renderLoadedChildren(elements);
        updateState();
    }

    private boolean trySelectFirstAvailable() {
        for (int i = 0; i < objects.size(); i++) {
            if (objects.get(i).isAvailable()) {
                select(previewElements.get(i));
                return true;
            }
        }
        return false;
    }

    private void updateState() {
        boolean hasMore = hasMoreData();
        boolean empty = objects.isEmpty() && !hasMore;
        previewScroll.updateLazyState(hasMore, empty);
    }

    private void reset() {
        objects.clear();
        previewElements.clear();
        totalCount = 0;
        requestGeneration++;
        selectedElement = null;
        previewScroll.reset();
    }

    private GlossaryPreviewElement createElement(GlossaryMenuPayload.ObjectData objectData) {
        GlossaryPreviewElement element = new GlossaryPreviewElement(objectData);
        element.registerEvent(ButtonLeftActionEvent.class, event -> select(element));
        return element;
    }

    private AbstractElement<?> createStatElement(StatRange<?> statRange) {
        int index = statsLayout.getLayout().getChildCount();

        CompoundDisplay display = new CompoundDisplay()
                .setSize(new V3(32, 32))
                .setPos(new V3(14, 0))
                .setOriginAndAlign(Relative.LEFT)
                .apply(statRange.getTextDisplay());
        Text nameText = new Text(statRange.getDisplayName())
                .setPos(new V3(display.getPosX() + display.getSizeX() + 14, 0))
                .setOriginAndAlign(Relative.LEFT);
        Text valueText = new Text(statRange.getDisplayValue())
                .setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT);

        return new Rectangle()
                .setSize(new V3(766 - 28, 48))
                .setColor(index % 2 == 0 ? AbstractMenu.ROW_BACKGROUND : AbstractMenu.ROW_BACKGROUND_ALTERNATE)
                .addChild(display, nameText, valueText);
    }

    private void select(GlossaryPreviewElement element) {
        GlossaryMenuPayload.ObjectData objectData = element.getObjectData();
        if (!objectData.isAvailable()) {
            return;
        }

        if (selectedElement != null) {
            selectedElement.setActiveInstant(true);
        }
        selectedElement = element;
        element.setActiveInstant(false);

        Rarity rarity = objectData.getRarity();

        nameText.setValue(objectData.getDisplayName());
        display.apply(objectData.getDisplay());
        if (rarity != null) {
            rarityText.setValue(rarity.getColoredDisplayName());
            Color rarityColor = HasRarityElement.fromRarity(rarity);
            rarityHighlight.setRarityColor(rarityColor == null ? null : rarityColor.alpha(0.62));
        } else {
            rarityText.setValue("");
        }

        statsLayout.setStats(objectData.getStats());
        onSelect(objectData);
    }

}