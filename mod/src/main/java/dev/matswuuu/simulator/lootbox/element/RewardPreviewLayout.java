package dev.matswuuu.simulator.lootbox.element;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.lootbox.LootBox;
import dev.matswuuu.simulator.lootbox.LootBoxMenu;
import dev.matswuuu.simulator.lootbox.PlayerLootBoxData;
import dev.matswuuu.simulator.lootbox.LootBoxReward;
import gg.cristalix.enginex.color.palette.Palette;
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

        Text titleText = new Text("Возможные награды");

        int rewardsCount = lootBox.getTotalRewardsCount();
        int columns = COLUMNS;
        int rows = Math.min((int) Math.ceil(rewardsCount / (double) columns), ROWS);

        this.rewardScroll = new LazyVerticalScroll()
                .setElementSize(RewardPreviewElement.SIZE)
                .setGrid(columns, rows)
                .setSpacing(rewardsCount > columns * rows ? 10 : 14);
        rewardScroll.setDisableBarOnInactive(true);
        rewardScroll.setColor(Palette.GRAY_62);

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
        addChild(titleText, new Wrapper(rewardScroll));
    }

}
