package dev.matswuuu.simulator.player.hud;

import dev.matswuuu.simulator.settings.KeyBind;
import dev.xdark.clientapi.render.font.Font;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.*;

public class MainHud extends VerticalLayout {

    private static final ButtonColor BLACK_62 = new ButtonColor(
            Palette.BLACK_62,
            Palette.GRAY_DARK_86,
            Palette.WHITE_62,
            Palette.GRAY_62
    );
    private static final int SPACING = 4;

    private final Map<Integer, List<ValueElement>> valueElements = new HashMap<>();
    private Button bind1;
    private Button bind2;

    public MainHud() {
        setPos(new V3(0, -4));
        setOriginAndAlign(Relative.BOTTOM);
    }

    private void regroup() {
        if (bind1 == null) return;
        if (bind2 == null) return;

        VerticalLayout innerLayout = new VerticalLayout(SPACING);
        {
            int i = 0;
            HorizontalLayout row = null;
            for (ValueElement valueElement : valueElements.getOrDefault(0, Collections.emptyList())) {
                if (i++ % 2 == 0) {
                    row = new HorizontalLayout(SPACING);
                    row.addChild(valueElement);
                    innerLayout.addChild(row);
                } else {
                    row.addChild(valueElement);
                }
            }
        }
        {
            for (ValueElement valueElement : valueElements.getOrDefault(1, Collections.emptyList())) {
                innerLayout.addChild(valueElement);
            }
        }

        VerticalLayout topLayout = new VerticalLayout(SPACING);
        {
            int i = 0;
            HorizontalLayout row = null;
            for (ValueElement valueElement : valueElements.getOrDefault(2, Collections.emptyList())) {
                if (i++ % 2 == 0) {
                    row = new HorizontalLayout(SPACING);
                    row.addChild(valueElement);
                    topLayout.addChild(row);
                } else {
                    row.addChild(valueElement);
                }
            }
        }
        {
            for (ValueElement valueElement : valueElements.getOrDefault(3, Collections.emptyList())) {
                topLayout.addChild(valueElement);
            }
        }

        HorizontalLayout bottomLayout = new HorizontalLayout(SPACING)
                .addChild(bind1, innerLayout, bind2);

        clearChildren();
        addChild(topLayout, bottomLayout);
    }

    private static V3 getSize(int version) {
        switch (version) {
            case 0:
                return new V3(124, 24);
            case 1:
                return new V3(124 * 2 + SPACING, 24);
            case 2:
                return new V3(180, 24);
            case 3:
                return new V3(364, 24);
            default:
                throw new IllegalArgumentException("Invalid version: " + version);
        }
    }

    public MainHud addBindElement(KeyBind keyBind, ResourceLocation texture) {
        Image image = new Image(texture)
                .setSkipRenderIfTextureNotLoaded(true)
                .setSize(new V3(36, 36))
                .setOriginAndAlign(Relative.CENTER);
        Text bindText = KeyBind.bindText(keyBind)
                .setShadow(true)
                .setPos(new V3(-4, -4))
                .setOriginAndAlign(Relative.BOTTOM_RIGHT);
        Button button = new Button()
                .setButtonColor(BLACK_62)
                .setCarveSize(2)
                .setSize(new V3(52, 52))
                .addChild(image, bindText);
        button.registerEvent(ButtonLeftActionEvent.class, event -> keyBind.press());

        if (bind1 == null) bind1 = button;
        else if (bind2 == null) bind2 = button;
        else throw new IllegalStateException("bind1 and bind2 are already defined");

        regroup();
        return this;
    }

    public MainHud addValueElement(int version, ValueElement element) {
        element.setSize(getSize(version));
        valueElements.computeIfAbsent(version, k -> new ArrayList<>()).add(element);
        regroup();
        return this;
    }

    public void updateText(String id, String text) {
        valueElements.values().stream()
                .flatMap(Collection::stream)
                .filter(element -> element.getId().equals(id))
                .findFirst()
                .ifPresent(element -> element.updateValue(text));
    }

}
