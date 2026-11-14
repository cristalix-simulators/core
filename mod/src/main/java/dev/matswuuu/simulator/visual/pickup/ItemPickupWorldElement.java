package dev.matswuuu.simulator.visual.pickup;

import dev.matswuuu.simulator.element.WorldCompoundDisplay;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.VisualUtils;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.xdark.clientapi.world.World;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.easing.EasingFunc;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.WorldPostContext;

import java.util.Objects;
import java.util.function.Function;

/**
 * Shows a picked up item in the world once, like {@link dev.matswuuu.simulator.player.hud.ItemPickupHud}
 * does on the HUD: the item display with its quantity next to it. The element faces the camera, keeps
 * the same on-screen size at any distance ({@link VisualUtils#registerDistanceScale}), pops in, holds
 * and pops out with {@link EasingFunc#EASE_IN_OUT_ELASTIC}, and removes itself {@link #LIFETIME} seconds
 * after it was shown.
 */
public class ItemPickupWorldElement extends AbstractElement<ItemPickupWorldElement> {

    /**
     * Seconds from {@link #show} until the element removes itself.
     */
    public static final double LIFETIME = 2;

    private static final Function<Double, Double> EASING = EasingFunc.EASE_IN_OUT_ELASTIC;
    private static final String ANIMATION_ID = "itemPickup";
    private static final double APPEAR_DURATION = 0.5;
    private static final double DISAPPEAR_DURATION = 0.5;
    private static final double HOLD_DURATION = LIFETIME - APPEAR_DURATION - DISAPPEAR_DURATION;

    /**
     * World scale per block of distance to the camera, so the element keeps its on-screen size.
     */
    private static final double DISTANCE_SCALE = 0.015;

    private static final double ICON_CELL_SIZE = 48;
    private static final double MODEL_DISPLAY_SIZE = 72;
    private static final double ITEM_DISPLAY_SIZE = 40;
    private static final double DEFAULT_DISPLAY_SIZE = 54;

    private final World startWorld = Enginex.getWorld();
    private final HorizontalLayout content;
    private double animationScale;
    private boolean removed;

    private ItemPickupWorldElement(V3 pos, Display display, BigNumber amount) {
        setPos(pos);
        setOrigin(new V3(0.5, 0.5, 0.5));

        double iconSize = display instanceof ModelDisplay ? MODEL_DISPLAY_SIZE
                : display instanceof ItemDisplay ? ITEM_DISPLAY_SIZE
                : DEFAULT_DISPLAY_SIZE;
        WorldCompoundDisplay icon = new WorldCompoundDisplay()
                .setSize(new V3(iconSize, iconSize, iconSize))
                .setOriginAndAlign(Relative.CENTER)
                .apply(display)
                .setInteractive(false);
        Container iconCell = new Container()
                .setSize(new V3(ICON_CELL_SIZE, ICON_CELL_SIZE))
                .setInteractive(false)
                .addChild(icon);

        Text quantity = new Text()
                .setValue("§ex" + amount.getFormatted())
                .setScale(1.3)
                .setShadow(true)
                .setInteractive(false);

        content = new HorizontalLayout()
                .setSpacing(2)
                .setOriginAndAlign(Relative.CENTER)
                .setInteractive(false)
                .addChild(iconCell, quantity);
        addChild(content);
        setInteractive(false);

        registerEvent(PreTickEvent.class, event -> {
            if (!Objects.equals(startWorld, Enginex.getWorld())) {
                remove();
            }
        });
        registerEvent(PreTransformEvent.class, event -> {
            V3 size = content.getSize();
            double side = Math.max(size.getX(), size.getY());
            setRenderSize(new V3(side, side, side));
        });

        VisualUtils.registerRotation(this);
        // The elastic easing overshoots below zero; a negative scale would mirror the element.
        VisualUtils.registerDistanceScale(this, distance -> distance * DISTANCE_SCALE * Math.max(0, animationScale));
    }

    private void playAnimation() {
        Animation.play(this, ANIMATION_ID, APPEAR_DURATION, EASING,
                        (element, progress) -> animationScale = progress)
                .playAfter(ANIMATION_ID, HOLD_DURATION, EASING,
                        (element, progress) -> animationScale = 1)
                .playAfter(ANIMATION_ID, DISAPPEAR_DURATION, EASING,
                        (element, progress) -> animationScale = 1 - progress)
                .onComplete(element -> remove());
    }

    private void remove() {
        if (removed) {
            return;
        }
        removed = true;
        Animation.stop(this);
        WorldPostContext.remove(this);
    }

    /**
     * Shows the object's display with the picked up amount at the world position.
     */
    public static void show(V3 pos, GameObject object, BigNumber amount) {
        show(pos, object.getDisplay(), amount);
    }

    /**
     * Shows the display with the picked up amount at the world position. The element removes itself
     * after {@link #LIFETIME} seconds.
     */
    public static void show(V3 pos, Display display, BigNumber amount) {
        if (pos == null || display == null || amount == null) {
            return;
        }
        ItemPickupWorldElement element = new ItemPickupWorldElement(pos, display, amount);
        element.playAnimation();
        WorldPostContext.add(element);
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {

    }

}
