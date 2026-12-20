package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.util.RandomUtils;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.AnimationClip;
import gg.cristalix.enginex.animation.easing.EasingFunc;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.scrollview.type.HorizontalScrollView;
import gg.cristalix.enginex.event.input.MouseWheelEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.util.MathUtil;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Accessors(chain = true)
public class RollElement extends HorizontalScrollView<HorizontalLayout> {

    public static final double WIDTH = 596;

    private final LootBoxMenu lootBox;
    private final Set<LootBoxReward> rewards;

    @Setter
    @Getter
    private int maxIndex = 69;
    @Setter
    @Getter
    private int currentIndex = 7;

    double initialPosX;
    Double startProgress;

    public RollElement(LootBoxMenu lootBox, Set<LootBoxReward> rewards) {
        super(HorizontalLayout.class);
        this.lootBox = lootBox;
        this.rewards = rewards;

        layout.setSpacing(4);
        bar.setEnabled(false);

        setSize(new V3(WIDTH, SlotElement.SIZE.getY()));
        setOriginAndAlign(Relative.CENTER);
        clearEventListeners(MouseWheelEvent.class);
    }

    private void addRewards(Set<LootBoxReward> rewards, int count) {
        for (int i = 0; i < count; i++) {
            addReward(RandomUtils.choice(rewards), 0);
        }
    }

    private SlotElement addReward(LootBoxReward reward, int index) {
        SlotElement slotElement = new SlotElement(lootBox, reward);
        layout.addChild(index, slotElement);
        return slotElement;
    }

    public void initPreviewRewards() {
        layout.clearChildren();
        addRewards(rewards, currentIndex);
        resetProgress();
    }

    public AnimationClip<?> roll(boolean fast, LootBoxReward reward) {
        addRewards(rewards, maxIndex - currentIndex);

        double spacing = layout.getSpacing();
        int winningIndex = layout.getChildCount() - currentIndex;
        SlotElement winnerElement = addReward(reward, winningIndex);

        double x = getSizeX();
        double slotX = SlotElement.SIZE.getX();
        double layoutX = layout.getSizeX();

        double totalOffset = (winningIndex * (slotX + spacing)) - x / 2;
        double randomOffset = ThreadLocalRandom.current().nextDouble(2, slotX - 2);
        double finalOffset = (totalOffset + randomOffset) / (layoutX - x);
        double backOffset = (randomOffset - slotX / 2) / (layoutX - x);

        V3 pos = new V3();
        layout.setPos(pos);

        initialPosX = 0;
        startProgress = null;

        return Animation
                .play(this, "play", fast ? 1.0 : 3.4, EasingFunc.EASE_OUT_QUINT, (e, progress) -> {
                    setScrollProgress(finalOffset * progress);
                })
                .playAfter(new AnimationClip<>(layout, "moveCenter", fast ? 0.2 : 0.6, EasingFunc.EASE_OUT_CUBIC, (e, progress) -> {
                    if (startProgress == null) {
                        startProgress = scrollProgress;
                    }

                    Image spinImage = winnerElement.getSpinImage();
                    spinImage.setEnabled(true).setScale(MathUtil.lerp(0, 1, progress));
                    winnerElement.setColor(AbstractMenu.TEXT_MUTED.lerpHSB(AbstractMenu.SUCCESS, progress).setAlpha(0.42));
                    setScrollProgress(startProgress - (backOffset * progress));
                }))
                .playAfter(new AnimationClip<>(layout, "moveStart", fast ? 1.3 : 2, EasingFunc.EASE_OUT_CUBIC, (e, progress) -> {}))
                .onStop(e -> {
                    initPreviewRewards();
                    resetProgress();
                });
    }

    public void resetProgress() {
        setScrollProgress(0.5);
    }

}
