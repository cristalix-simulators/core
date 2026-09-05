package dev.matswuuu.simulator.world;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.world.payload.RequestWorldEntitiesPayload;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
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
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class WorldInfoElement extends CarvedRectangle {

    public static final Function<WorldEntity, AbstractElement<?>> DEFAULT_FACTORY = worldEntity -> {
        CompoundDisplay compoundDisplay = new CompoundDisplay()
                .setSize(new V3(32, 32))
                .setOriginAndAlign(Relative.CENTER)
                .apply(worldEntity.getDisplay());
        return new Button()
                .setButtonColorInstant(ButtonColor.GRAY_62)
                .setSize(new V3(60, 60))
                .setTooltip(worldEntity.getDisplayName())
                .addChild(compoundDisplay);
    };
    private final Map<String, Function<WorldEntity, AbstractElement<?>>> factories = new HashMap<>();
    private final VerticalScrollView<VerticalLayout> scroll;
    private final Text loadingText;
    private String loadingWorldId;

    public WorldInfoElement() {
        this.scroll = new VerticalScrollView<>(VerticalLayout.class)
                .setPos(new V3(14, 14));
        scroll.getHandle()
                .setColor(Palette.GREY_62);
        scroll.getBar()
                .setColor(Palette.GREY_DARK_62);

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

    public void addElementFactory(String entityType, Function<WorldEntity, AbstractElement<?>> factory) {
        factories.put(entityType, factory);
    }

    private AbstractElement<?> createElement(WorldEntity entity) {
        String type = WorldEntity.REGISTRY.getSubtype(entity.getClass());
        return factories.getOrDefault(type, DEFAULT_FACTORY).apply(entity);
    }

    public void loadEntities(String worldId) {
        this.loadingWorldId = worldId;
        loadingText.setEnabled(true);
        scroll.setEnabled(false);

        MessageService.get().sendAndAwait(
                RequestWorldEntitiesPayload.REQUEST,
                new RequestWorldEntitiesPayload(worldId),
                RequestWorldEntitiesPayload.RESPONSE,
                RequestWorldEntitiesPayload.class
        ).thenAccept(response -> {
            if (!worldId.equals(loadingWorldId)) return;
            loadingText.setEnabled(false);
            scroll.setEnabled(true);
            scroll.clearChildren();

            response.getEntities().forEach((group, worldEntities) -> {
                GridLayout layout = new GridLayout(LayoutPriority.HORIZONTAL)
                        .setColumns(7)
                        .setSpacing(8);
                worldEntities.stream()
                        .sorted(Comparator.comparing(WorldEntity::getDisplayName))
                        .forEach(worldEntity -> layout.addChild(createElement(worldEntity)));

                scroll.addChild(AbstractMenu.getBlock(group, 468, layout));
            });
        });
    }

}