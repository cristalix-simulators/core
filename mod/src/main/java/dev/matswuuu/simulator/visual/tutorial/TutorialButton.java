package dev.matswuuu.simulator.visual.tutorial;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.util.VisualUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.animation.easing.EasingFunc;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.util.MathUtil;

import java.util.UUID;

public class TutorialButton extends Button implements VisualObject {

    private static final double BOX_SIZE = 14;
    private static final double WIGGLE_DURATION = 1.8;
    private static final double FAST_WIGGLE_DURATION = 0.4;
    private static final double SPARKLE_DURATION = 1.8;

    private final UUID objectId;
    private final long startTime = System.nanoTime();
    private final Container questionMark;
    private final Container[] sparkles = new Container[6];

    public TutorialButton(UUID objectId) {
        this.objectId = objectId;

        setCarveSize(1);
        setOutline(4);
        setSize(new V3(14, 14));
        setOrigin(new V3(0.5, 0.5, 0.5));

        addSparkle(0, 0, -1.55, 0);
        addSparkle(1, BOX_SIZE + 1.1, 1.2, 0.3);
        addSparkle(2, BOX_SIZE + 1.1, BOX_SIZE - 1.9, 0.6);
        addSparkle(3, 0, BOX_SIZE + 1.05, 0.9);
        addSparkle(4, -1.9, BOX_SIZE - 1.9, 1.2);
        addSparkle(5, -1.9, 1.2, 1.5);

        questionMark = questionMark();
        addChild(questionMark);

        registerEvent(PreTransformEvent.class, event -> updateAnimation());
    }

    @Override
    public UUID getObjectId() {
        return objectId;
    }

    @Override
    public Button setSize(V3 size) {
        setRenderSize(VisualUtils.worldSize(size, getRotation()));
        return super.setSize(size);
    }

    @Override
    public Button setRotation(V3 rotation) {
        setRenderSize(VisualUtils.worldSize(getSize(), rotation));
        return super.setRotation(rotation);
    }

    public void applyData(TutorialButtonData visualData) {
        setSize(MessageUtils.from(visualData.getSize()));
        setPos(MessageUtils.from(visualData.getPos()));
        setRotation(MessageUtils.from(visualData.getRotation()));
    }

    private Container questionMark() {
        Text shadow = new Text("?")
                .setFont(Font.MINECRAFT_TEN_V2)
                .setScale(0.8)
                .setColor(AbstractMenu.TUTORIAL_BUTTON_ACCENT)
                .setOriginAndAlign(Relative.CENTER)
                .setPos(new V3(0.45, 0.65, -0.02))
                .setLineHeight(16);
        Text highlight = new Text("?")
                .setFont(Font.MINECRAFT_TEN_V2)
                .setScale(0.8)
                .setColor(AbstractMenu.TEXT_PRIMARY.alpha(0.5))
                .setOriginAndAlign(Relative.CENTER)
                .setPos(new V3(-0.15, -0.25, -0.03));
        Text value = new Text("?")
                .setFont(Font.MINECRAFT_TEN_V2)
                .setScale(0.8)
                .setColor(AbstractMenu.TEXT_PRIMARY)
                .setOriginAndAlign(Relative.CENTER)
                .setPosZ(-0.04);

        return new Container()
                .setPos(new V3(0.5, 1))
                .setOriginAndAlign(Relative.CENTER)
                .addChild(shadow, highlight, value);
    }

    private void addSparkle(int index, double x, double y, double delay) {
        Container sparkle = sparkle(delay)
                .setPos(new V3(x, y, -0.1));
        sparkles[index] = sparkle;
        addChild(sparkle);
    }

    private Container sparkle(double delay) {
        Container sparkle = new Container()
                .setSize(new V3(0.85, 0.85, 1))
                .setOrigin(new V3(0.5, 0.5, 0))
                .setScale(0)
                .setAlpha(0);
        sparkle.setId(String.valueOf(delay));
        sparkle.addChild(
                rect(0.27, 0, 0.31, 0.85, AbstractMenu.TUTORIAL_BUTTON_COMPLETED, 0, 0),
                rect(0, 0.27, 0.85, 0.31, AbstractMenu.TUTORIAL_BUTTON_COMPLETED, 0, 0),
                rect(0.22, 0.22, 0.41, 0.41, AbstractMenu.TUTORIAL_BUTTON_COMPLETED, 0, 0)
        );
        return sparkle;
    }

    private static CarvedRectangle rect(double x, double y, double width, double height, Color color, double carve, double outline) {
        return new CarvedRectangle()
                .setPos(new V3(x, y, 0))
                .setSize(new V3(width, height, 1))
                .setRenderSize(new V3(width, height, width))
                .setCarveSize(carve)
                .setOutline(outline)
                .setColor(color);
    }

    private void updateAnimation() {
        double elapsed = (System.nanoTime() - startTime) / 1_000_000_000.0;
        boolean hovered = isHover();

        double[] wiggle = hovered
                ? fastWiggle(elapsed)
                : wiggle(elapsed);
        setRotationZ(wiggle[0]);
        questionMark.setOffsetY(1 + wiggle[1]);

        double qPulse = cssInterpolate(animationProgress(elapsed, WIGGLE_DURATION),
                new double[][]{
                        {0, 1},
                        {0.4, 1.15},
                        {0.6, 0.95},
                        {1, 1}
                });
        questionMark.setScale(qPulse);

        for (Container sparkle : sparkles) {
            double delay = Double.parseDouble(sparkle.getId());
            double sparkleProgress = animationProgress(elapsed + delay, SPARKLE_DURATION);
            sparkle.setAlpha(cssInterpolate(sparkleProgress, new double[][]{
                    {0, 0},
                    {0.3, 1},
                    {0.6, 0.5},
                    {1, 0}
            }));
            sparkle.setScale(cssInterpolate(sparkleProgress, new double[][]{
                    {0, 0},
                    {0.3, 1.3},
                    {0.6, 0.8},
                    {1, 0}
            }));
        }
    }

    private static double[] wiggle(double elapsed) {
        double progress = animationProgress(elapsed, WIGGLE_DURATION);
        double rotation = cssInterpolate(progress, new double[][]{
                {0, 0},
                {0.15, -8},
                {0.3, 8},
                {0.45, -5},
                {0.6, 5},
                {0.75, -3},
                {0.9, 2},
                {1, 0}
        });
        double y = cssInterpolate(progress, new double[][]{
                {0, 0},
                {0.15, -0.45},
                {0.3, -0.65},
                {0.45, -0.35},
                {0.6, -0.55},
                {0.75, -0.25},
                {0.9, -0.12},
                {1, 0}
        });
        return new double[]{rotation, y};
    }

    private static double[] fastWiggle(double elapsed) {
        double progress = animationProgress(elapsed, FAST_WIGGLE_DURATION);
        double rotation = progress < 0.5
                ? MathUtil.lerp(-10, 10, progress / 0.5)
                : MathUtil.lerp(10, -10, (progress - 0.5) / 0.5);
        return new double[]{rotation, 0};
    }

    private static double animationProgress(double elapsed, double duration) {
        double local = elapsed % duration;
        if (local < 0) {
            local += duration;
        }
        return local / duration;
    }

    private static double cssInterpolate(double progress, double[][] keyframes) {
        for (int i = 1; i < keyframes.length; i++) {
            if (progress <= keyframes[i][0]) {
                double startProgress = keyframes[i - 1][0];
                double endProgress = keyframes[i][0];
                double local = (progress - startProgress) / (endProgress - startProgress);
                return MathUtil.lerp(keyframes[i - 1][1], keyframes[i][1], EasingFunc.EASE_IN_OUT_QUAD.apply(local));
            }
        }
        return keyframes[keyframes.length - 1][1];
    }

}
