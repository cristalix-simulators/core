package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

public class QuestHelpElement extends VerticalLayout {

    @Getter
    private final Text startQuestText;

    public QuestHelpElement() {
        this.startQuestText = new Text("\uE3FE Начать задание");
        Text openInfoText = new Text("\uE3FF Открыть информацию о задании");

        VerticalLayout layout = new VerticalLayout()
                .setSpacing(10)
                .addChild(startQuestText, openInfoText);

        setInset(14);
        setColor(AbstractMenu.BACKGROUND_COLOR);
        setPos(new V3(-16, -16));
        setOriginAndAlign(Relative.BOTTOM_RIGHT);
        addChild(layout);
    }

}
