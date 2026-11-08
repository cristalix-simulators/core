package dev.matswuuu.simulator.player.hud;

import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.healthbar.HealthBarHud;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.settings.KeyBind;
import dev.matswuuu.simulator.tutorial.TutorialObject;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.visual.display.Display;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.AnimationClip;
import gg.cristalix.enginex.animation.simple.SimpleAnimation;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;
import lombok.Getter;

import java.time.Duration;
import java.util.*;
import java.util.function.BiFunction;
import java.util.function.Function;

public class MainHud extends VerticalLayout implements TutorialObject {

    private static final int SPACING = 4;

    private final CarvedRectangle infoCarved;
    private final CompoundDisplay infoDisplay;
    private final Text infoText;

    protected final Set<TutorialSequence> tutorials = new HashSet<>();
    private final Map<Integer, List<ValueElement<?>>> valueElements = new HashMap<>();
    @Getter
    private Button bind1;
    @Getter
    private Button bind2;
    @Getter
    private HealthBarHud healthBar;

    private String currentInfoId;

    public MainHud() {
        this.infoDisplay = new CompoundDisplay()
                .setSize(new V3(64, 64))
                .setPos(new V3(10, 0))
                .setOriginAndAlign(Relative.LEFT);
        this.infoText = new Text()
                .setClientAutoSkip((364 - (10 + infoDisplay.getSizeX() + 10 + 10)) / 2D)
                .setPos(new V3(10 + infoDisplay.getSizeX() + 10, 0))
                .setOriginAndAlign(Relative.LEFT);
        this.infoCarved = new CarvedRectangle()
                .setCarveSize(2)
                .setColor(AbstractMenu.SURFACE_DIM)
                .setSize(new V3(364, 20 + infoDisplay.getSizeX()))
                .addChild(infoDisplay, infoText)
                .setAlpha(0)
                .setEnabled(false);

        setSpacing(8);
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
            for (ValueElement<?> valueElement : valueElements.getOrDefault(0, Collections.emptyList())) {
                if (i++ % 2 == 0) {
                    row = new HorizontalLayout(SPACING);
                    row.addChild(valueElement.asElement());
                    innerLayout.addChild(row);
                } else {
                    row.addChild(valueElement.asElement());
                }
            }
        }
        {
            for (ValueElement<?> valueElement : valueElements.getOrDefault(1, Collections.emptyList())) {
                innerLayout.addChild(valueElement.asElement());
            }
        }

        VerticalLayout topLayout = new VerticalLayout(SPACING);
        {
            int i = 0;
            HorizontalLayout row = null;
            for (ValueElement<?> valueElement : valueElements.getOrDefault(2, Collections.emptyList())) {
                if (i++ % 2 == 0) {
                    row = new HorizontalLayout(SPACING);
                    row.addChild(valueElement.asElement());
                    topLayout.addChild(row);
                } else {
                    row.addChild(valueElement.asElement());
                }
            }
        }
        {
            for (ValueElement<?> valueElement : valueElements.getOrDefault(3, Collections.emptyList())) {
                topLayout.addChild(valueElement.asElement());
            }
        }

        HorizontalLayout bottomLayout = new HorizontalLayout(SPACING)
                .addChild(bind1, innerLayout, bind2);

        clearChildren();
        addChild(infoCarved, topLayout);
        if (healthBar != null) {
            addChild(healthBar);
        }
        addChild(bottomLayout);
    }

    public MainHud addHealthBar() {
        if (healthBar == null) {
            healthBar = new HealthBarHud();
            regroup();
        }
        return this;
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
                .setButtonColor(AbstractMenu.HUD_BUTTON)
                .setCarveSize(2)
                .setSize(new V3(52, 52))
                .addChild(image, bindText);
        button.registerEvent(ButtonLeftActionEvent.class, event -> keyBind.press());

        if (bind1 == null) {
            bind1 = button;
        } else if (bind2 == null) {
            bind2 = button;
        } else {
            throw new IllegalStateException("bind1 and bind2 are already defined");
        }

        regroup();
        return this;
    }

    @SuppressWarnings("unchecked")
    public  <T> Optional<ValueElement<T>> getValueElement(String id) {
        return valueElements.values().stream()
                .flatMap(Collection::stream)
                .filter(element -> element.getId().equals(id))
                .findFirst()
                .map(valueElement -> (ValueElement<T>) valueElement);
    }

    public MainHud addValueElement(int version, ValueElement<?> element) {
        element.asElement().setSize(getSize(version));
        valueElements.computeIfAbsent(version, k -> new ArrayList<>()).add(element);
        regroup();
        return this;
    }

    public void updateText(String id, String text) {
        getValueElement(id).ifPresent(element -> element.updateValue(text));
    }

    public <T> void updateText(String id,
                               T newValue,
                               Function<T, String> formatter,
                               BiFunction<T, T, String> diffFunction) {
        this.<T>getValueElement(id).ifPresent(element -> {
            String diff = diffFunction.apply(element.getValue(), newValue);
            element.setValue(newValue);

            if (diff == null) {
                element.updateValue(formatter.apply(newValue));
                return;
            }

            element.updateValue(formatter.apply(newValue) + " §7(" + diff + ")");
            Enginex.getTimerManager().after(0.6, task -> element.updateValue(formatter.apply(newValue)));
        });
    }

    public void setInfo(String id,
                        Display display,
                        String text,
                        Duration lifetime) {
        this.currentInfoId = id;

        if (lifetime.isNegative()) {
            hideInfo();
            return;
        }

        double autoSkip;
        if (display == null) {
            autoSkip = 364 / 2D;
            infoDisplay.reset();
            infoText.setClientAutoSkip(autoSkip)
                    .setPos(new V3(10, 0));

        } else {
            autoSkip = (364 - (10 + infoDisplay.getSizeX() + 10 + 10)) / 2D;
            infoDisplay.apply(display);
            infoText.setClientAutoSkip(autoSkip)
                    .setPos(new V3(10 + infoDisplay.getSizeX() + 10, 0));
        }

        text = TextUtil.getLocalizedText(text);
        infoText.setValue(text);

        List<String> lines = TextUtil.wrapMessageIntoLines(text, (int) autoSkip);
        infoText.setLineHeight(lines.size() >= 4 ? 18 : 24);

        boolean shown = infoCarved.getAlpha() == 1;
        if (shown) {
            Animation.stop(infoCarved);
        }

        // Duration must stay positive: a duration-0 clip computes 0/0 progress (NaN alpha)
        // when the immediate tick lands in the same millisecond, which permanently breaks the bar.
        // When already shown (alpha == 1) the fade-in is a no-op: lerp(1, 1, x) == 1.
        infoCarved.setEnabled(true);
        AnimationClip<CarvedRectangle> clip = SimpleAnimation.playAlpha(
                infoCarved,
                1,
                Animation.DEFAULT_ANIMATION_SPEED,
                Animation.DEFAULT_OUT_ANIMATION
        );
        if (!lifetime.isZero()) {
            clip.playAfter(lifetime.toMillis() / 1000D, (e, p) -> {})
                    .playAfter(
                            SimpleAnimation.clipAlpha(
                                    infoCarved,
                                    0,
                                    Animation.DEFAULT_ANIMATION_SPEED,
                                    Animation.DEFAULT_IN_ANIMATION
                            ).onComplete(element -> {
                                if (element.getAlpha() == 0) {
                                    element.setEnabled(false);
                                }
                            })
                    );
        }
    }

    private void hideInfo() {
        SimpleAnimation.playAlpha(
                infoCarved,
                0,
                Animation.DEFAULT_ANIMATION_SPEED,
                Animation.DEFAULT_IN_ANIMATION
        ).onComplete(element -> {
            if (element.getAlpha() == 0) {
                element.setEnabled(false);
            }
        });
    }

    public void removeInfo(String id) {
        if (!Objects.equals(currentInfoId, id)) return;
        currentInfoId = null;
        // Stop any running fade-in (an orphaned clip would complete and resurrect the bar),
        // then fade out smoothly instead of a hard alpha cut, which looked like blinking.
        hideInfo();
    }

    public void addTutorialSequence(TutorialSequence tutorialSequence) {
        tutorials.add(tutorialSequence);
    }

    @Override
    public Collection<TutorialSequence> getTutorials() {
        return tutorials;
    }

}
