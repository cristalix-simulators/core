package dev.matswuuu.simulator.element.attention;

import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.easing.EasingFunc;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.util.MathUtil;

public class AttentionMark extends Container {

    private static final String ANIMATION_ID = "attention_mark";
    private static final V3 DEFAULT_POS = new V3();
    private static final double LIFT_Y = -4;
    private static final double SHAKE_AMPLITUDE = 2.5;
    private static final int SHAKE_COUNT = 4;

    public AttentionMark() {
        Text text = new Text("\uE311")
                .setOriginAndAlign(Relative.CENTER);
        setSize(new V3(16, 16));
        playAttentionAnimation();
        addChild(text);
    }

    private void playAttentionAnimation() {
        Animation.play(this, ANIMATION_ID, 0.16, EasingFunc.EASE_OUT_CUBIC, (element, progress) ->
                element.setPosY(MathUtil.lerp(DEFAULT_POS.getY(), LIFT_Y, progress))
        ).onStop(element -> element.setPos(DEFAULT_POS))
                .playAfter(ANIMATION_ID, 0.42, EasingFunc.LINEAR, (element, progress) -> {
                    double shakeProgress = progress * Math.PI * SHAKE_COUNT * 2;
                    double x = Math.sin(shakeProgress) * SHAKE_AMPLITUDE * (1 - progress * 0.35);
                    element.setPos(new V3(x, LIFT_Y, 0));
                }).onStop(element -> element.setPos(DEFAULT_POS))
                .playAfter(ANIMATION_ID, 0.18, EasingFunc.EASE_OUT_CUBIC, (element, progress) ->
                        element.setPos(new V3(
                                MathUtil.lerp(element.getPos().getX(), DEFAULT_POS.getX(), progress),
                                MathUtil.lerp(LIFT_Y, DEFAULT_POS.getY(), progress),
                                0
                        ))
                ).onStop(element -> element.setPos(DEFAULT_POS))
                .playAfter(ANIMATION_ID, 0.55, EasingFunc.LINEAR, (element, progress) -> element.setPos(DEFAULT_POS))
                .onComplete(e -> playAttentionAnimation());
    }

}
