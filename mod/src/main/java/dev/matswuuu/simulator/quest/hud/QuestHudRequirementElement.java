package dev.matswuuu.simulator.quest.hud;

import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.val;

/**
 * One requirement row: what it asks for, a progress bar, and the completion line.
 *
 * <p>All three texts arrive from the server. {@code displayName} is already localized per profile,
 * and {@code progressText} is already formatted and colourised by
 * {@code RequirementData.getProgressText()} — there is no i18n key table or number formatter on the
 * client to reach for.
 */
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class QuestHudRequirementElement extends VerticalLayout {

    static final int WIDTH = 280;

    ProgressBar progressBar;
    Text completionText;

    public QuestHudRequirementElement(QuestHudPayload.Requirement requirement) {
        this.completionText = new Text(text(requirement.getProgressText()))
                .setClientAutoSkip(WIDTH);
        this.progressBar = new ProgressBar()
                .setCarveSize(2)
                .setSize(new V3(WIDTH, 8))
                .setOriginAndAlign(Relative.BOTTOM);
        progressBar.getBar().setColor(Palette.GREEN);

        setSpacing(10);
        addChild(new Text(text(requirement.getDisplayName()))
                .setClientAutoSkip(WIDTH), progressBar, completionText);

        update(requirement);
    }

    /**
     * Gson leaves a field absent from the JSON at its default, so a row from an older or partial
     * payload decodes with null text rather than failing. Render that as an empty line instead of
     * handing null to the text element.
     */
    private static String text(String value) {
        return value == null ? "" : value;
    }

    public void update(QuestHudPayload.Requirement requirement) {
        completionText.setValue(text(requirement.getProgressText()));
        progressBar.setProgress(fraction(requirement.getProgress()));
    }

    /**
     * Completed share, clamped to 0-1. The server already clamps, so this is defence in depth:
     * ProgressBar's own clamp lets NaN through, and a partial payload decodes progress as 0.0.
     */
    static double fraction(double progress) {
        if (Double.isNaN(progress)) {
            return 0;
        }
        return Math.min(1, Math.max(0, progress));
    }

}
