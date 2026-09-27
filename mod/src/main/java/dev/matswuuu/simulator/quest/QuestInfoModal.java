package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.element.menu.AbstractModal;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.math.V3;

public class QuestInfoModal extends AbstractModal {

    private final Image image;
    private final Text text;
    private final HorizontalLayout rewardLayout;

    public QuestInfoModal() {
        this.image = new Image()
                .setSize(new V3(750, 350));

        this.text = new Text();

        this.rewardLayout = new HorizontalLayout()
                .setSpacing(10);

        setHeader("Информация об задании");
    }

}
