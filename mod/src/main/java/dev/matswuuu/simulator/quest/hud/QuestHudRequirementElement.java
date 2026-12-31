package dev.matswuuu.simulator.quest.hud;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class QuestHudRequirementElement extends VerticalLayout {

    static final int WIDTH = 300;
    static final int TEXT_AUTO_SKIP = WIDTH / 2;

    private final Text nameText;
    private final ProgressBar progressBar;
    private final Text completionText;

    public QuestHudRequirementElement(QuestHudPayload.Requirement requirement) {
        this.nameText = new Text(requirement.getDisplayName())
                .setClientAutoSkip(TEXT_AUTO_SKIP);
        this.completionText = new Text(requirement.getProgressText())
                .setClientAutoSkip(TEXT_AUTO_SKIP);
        this.progressBar = new ProgressBar()
                .setCarveSize(2)
                .setSize(new V3(WIDTH, 8))
                .setOriginAndAlign(Relative.BOTTOM);
        progressBar.getBar().setColor(AbstractMenu.SUCCESS);

        setSpacing(10);
        addChild(nameText, progressBar, completionText);

        update(requirement);
    }

    public void update(QuestHudPayload.Requirement requirement) {
        nameText.setValue(requirement.getDisplayName());
        completionText.setValue(requirement.getProgressText());
        progressBar.setProgress(requirement.getProgress());
    }

    public void setDisplayName(String displayName) {
        nameText.setValue(displayName);
    }

}
