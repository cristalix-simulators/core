package dev.matswuuu.simulator.shop;

import dev.matswuuu.simulator.element.StatsLayout;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.stat.HasStats;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;

public class BaseShopInfoElement extends ShopInfoElement {

    private final Text descriptionText;
    private final StatsLayout statsLayout;

    public BaseShopInfoElement() {
        double maxWidth = getSizeX();

        this.descriptionText = new Text()
                .setClientAutoSkip(maxWidth / 2);

        this.statsLayout = new StatsLayout();
        statsLayout.setMaxWidth(maxWidth);

        VerticalLayout layout = new VerticalLayout()
                .setSpacing(14)
                .addChild(descriptionText, statsLayout);

        addChild(layout);
    }

    @Override
    public void select(ShopProduct product) {
        super.select(product);
        GameObject gameObject = product.getGameObject();

        descriptionText.setValue(gameObject.getDescription());

        if (gameObject instanceof HasStats) {
            HasStats hasStats = (HasStats) gameObject;
            statsLayout.setEnabled(true);
            statsLayout.setStats(hasStats.getStats());
        } else {
            statsLayout.setEnabled(false);
        }
    }

}