package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

public class QuestHelpElement extends VerticalLayout {

    @Getter
    private final Text startQuestText;

    public QuestHelpElement() {
        this.startQuestText = new Text(SimulatorI18n.of(SimulatorI18n.QUEST_START));
        Text openInfoText = new Text(SimulatorI18n.of(SimulatorI18n.QUEST_OPEN_INFO));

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
