package dev.matswuuu.simulator.world;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.world.payload.OpenTeleportWorldMenuPayload;
import dev.matswuuu.simulator.world.payload.RequestWorldDataPayload;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.LayoutPriority;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

public class WorldInfoElement extends CarvedRectangle {

    public static final Function<WorldEntity, AbstractElement<?>> DEFAULT_FACTORY = worldEntity -> {
        CompoundDisplay compoundDisplay = new CompoundDisplay()
                .setSize(new V3(32, 32))
                .setOriginAndAlign(Relative.CENTER)
                .apply(worldEntity.getDisplay());
        return new Button()
                .setButtonColorInstant(AbstractMenu.NEUTRAL_BUTTON)
                .setSize(new V3(60, 60))
                .setTooltip(worldEntity.getDisplayName())
                .addChild(compoundDisplay);
    };
    private final Map<String, Function<? extends WorldEntity, AbstractElement<?>>> factories = new HashMap<>();
    private final VerticalScrollView<VerticalLayout> scroll;
    private final Text loadingText;
    private String loadingWorldId;

    public WorldInfoElement() {
        this.scroll = new VerticalScrollView<>(VerticalLayout.class)
                .setDisableBarOnInactive(true)
                .setPos(new V3(14, 14));
        scroll.getHandle()
                .setColor(AbstractMenu.SCROLL_HANDLE);
        scroll.getBar()
                .setColor(AbstractMenu.SCROLL_BAR);

        this.loadingText = new Text("\uF03A")
                .setScale(3)
                .setOriginAndAlign(Relative.CENTER);

        setColor(AbstractMenu.BACKGROUND_COLOR);
        setSize(new V3(508, 0));
        addChild(scroll, loadingText);
    }

    @Override
    public CarvedRectangle setSize(V3 size) {
        scroll.setSize(new V3(480 - 14, size.getY() - (14 + 14)));
        return super.setSize(size);
    }

    public <T extends WorldEntity> void addElementFactory(String entityType,
                                                          Function<T, AbstractElement<?>> factory) {
        factories.put(entityType, factory);
    }

    @SuppressWarnings("unchecked")
    private AbstractElement<?> createElement(WorldEntity entity) {
        String type = WorldEntity.REGISTRY.getSubtype(entity.getClass());
        Function<WorldEntity, AbstractElement<?>> factory =
                (Function<WorldEntity, AbstractElement<?>>) factories.getOrDefault(type, DEFAULT_FACTORY);
        return factory.apply(entity);
    }

    public void loadEntities(OpenTeleportWorldMenuPayload.WorldData worldData) {
        String worldId = worldData.getId();
        this.loadingWorldId = worldId;
        loadingText.setEnabled(true);
        scroll.setEnabled(false);

        MessageService.get().sendAndAwait(
                RequestWorldDataPayload.REQUEST,
                new RequestWorldDataPayload(worldId),
                RequestWorldDataPayload.RESPONSE,
                RequestWorldDataPayload.class
        ).thenAccept(response -> {
            if (!worldId.equals(loadingWorldId)) return;
            loadingText.setEnabled(false);
            scroll.setEnabled(true);
            scroll.clearChildren();

            if (worldData.isAvailable()) {
                response.getEntities().forEach((group, worldEntities) -> {
                    GridLayout layout = new GridLayout(LayoutPriority.HORIZONTAL)
                            .setColumns(7)
                            .setSpacing(8);
                    worldEntities.stream()
                            .sorted(Comparator.comparing(WorldEntity::getDisplayName))
                            .forEach(worldEntity -> layout.addChild(createElement(worldEntity)));

                    scroll.addChild(AbstractMenu.getBlock(group, 468, layout));
                });
            } else {
                VerticalLayout requirementLayout = new VerticalLayout()
                        .setSpacing(10);
                for (RequirementData requirement : response.getRequirements()) {
                    RequirementDescription description = requirement.getDescription();

                    Text text = new Text(SimulatorI18n.of(
                            SimulatorI18n.WORLD_REQUIREMENT_PROGRESS,
                            requirement.getEmoji(),
                            description.getDisplayName(),
                            requirement.getProgressText()
                    ));
                    requirementLayout.addChild(text);
                }

                scroll.addChild(AbstractMenu.getBlock(SimulatorI18n.of(SimulatorI18n.WORLD_REQUIREMENTS), 508 - 28, requirementLayout));
            }
        });
    }

}