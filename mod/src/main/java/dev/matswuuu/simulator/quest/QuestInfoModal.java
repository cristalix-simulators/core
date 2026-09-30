package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.menu.AbstractModal;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.V3;

public class QuestInfoModal extends AbstractModal {

    private static final double WIDTH = 750;

    private final Image image;
    private final Text text;
    private final HorizontalLayout rewardLayout;

    public QuestInfoModal() {
        this.image = new Image()
                .setSize(new V3(WIDTH, 350));

        this.text = new Text()
                .setClientAutoSkip(WIDTH / 2);

        this.rewardLayout = new HorizontalLayout()
                .setSpacing(10);

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(
                        image,
                        AbstractMenu.getBlock("Информация", WIDTH, text),
                        AbstractMenu.getBlock("Награды за выполнение", WIDTH, rewardLayout)
                );
        root.addChild(layout);

        setHeader("Информация об задании");
    }

}
