package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import lombok.Getter;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class RewardPreviewLayout extends VerticalLayout {

    public static final int COLUMNS = 5;
    public static final int ROWS = 2;

    @Getter
    private final LazyVerticalScroll rewardScroll;

    public RewardPreviewLayout(LootBoxMenu menu) {
        LootBox lootBox = menu.getLootBox();

        Text titleText = new Text(SimulatorI18n.of(SimulatorI18n.LOOTBOX_POSSIBLE_REWARDS));

        int rewardsCount = lootBox.getTotalRewardsCount();
        int columns = COLUMNS;
        int rows = Math.min((int) Math.ceil(rewardsCount / (double) columns), ROWS);

        this.rewardScroll = new LazyVerticalScroll()
                .setElementSize(RewardPreviewElement.SIZE)
                .setGrid(columns, rows)
                .setSpacing(rewardsCount > columns * rows ? 10 : 14);
        rewardScroll.setDisableBarOnInactive(true);
        // The grid reserves a scroll bar slot even when there is no bar, so the width is set to match the roll.
        rewardScroll.setSizeX(RollElement.WIDTH);
        rewardScroll.setColor(AbstractMenu.SURFACE_RAISED);

        rewardScroll.setHasMoreData(() -> rewardsCount > rewardScroll.getChildCount());
        rewardScroll.setLoadedCount(() -> rewardScroll.getChildCount() - 1);
        rewardScroll.setLoadMore(loadedCount -> {
            Set<LootBoxReward> allRewards = lootBox.getRewards();
            menu.loadRewards(loadedCount).thenAccept(loadedRewards -> {
                allRewards.addAll(loadedRewards);

                List<AbstractElement<?>> elements = allRewards.stream()
                        .sorted(Comparator.comparingDouble(LootBoxReward::getProbability).reversed())
                        .map(reward -> new RewardPreviewElement(menu, reward))
                        .collect(Collectors.toList());
                rewardScroll.renderLoadedChildren(elements);
            }).exceptionally(e -> {
                LoggerUtils.error("Failed to load rewards", e);
                return null;
            });
        });

        setInset(14);
        setSpacing(10);
        setColor(AbstractMenu.BACKGROUND_COLOR);
        addChild(titleText, rewardScroll);
    }

}
