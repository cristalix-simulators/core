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

/**
 * One requirement row: what it asks for, a progress bar, and the completion line.
 *
 * <p>All three values arrive from the server already resolved. {@code progressText} is formatted and
 * colourised by {@code RequirementData.getProgressText()}, and the row carries no i18n key, so there
 * is no key table and no number formatter on the client to reach for.
 *
 * <p>{@code displayName} is the plain string the server read off the requirement description. It is
 * <em>not</em> localized per profile: {@code RequirementDescription} holds a bare {@code String} and
 * {@code QuestHudProvider.toRow} passes it through unchanged. If per-profile text is ever wanted it
 * belongs on the server, in {@code RequirementService}.
 */
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class QuestHudRequirementElement extends VerticalLayout {

    static final int WIDTH = 280;

    Text nameText;
    ProgressBar progressBar;
    Text completionText;

    public QuestHudRequirementElement(QuestHudPayload.Requirement requirement) {
        this.nameText = new Text(text(requirement.getDisplayName()))
                .setClientAutoSkip(WIDTH);
        this.completionText = new Text(text(requirement.getProgressText()))
                .setClientAutoSkip(WIDTH);
        this.progressBar = new ProgressBar()
                .setCarveSize(2)
                .setSize(new V3(WIDTH, 8))
                .setOriginAndAlign(Relative.BOTTOM);
        progressBar.getBar().setColor(Palette.GREEN);

        setSpacing(10);
        addChild(nameText, progressBar, completionText);

        update(requirement);
    }

    /**
     * Gson leaves a field absent from the JSON at its default, so a row from an older or partial
     * payload decodes with a null string rather than failing. Both {@code Text}'s constructors and
     * {@code setValue} substitute the literal {@code "null"} for a null argument, so this keeps that
     * word off the HUD; it is cosmetic and guards no crash.
     */
    private static String text(String value) {
        return value == null ? "" : value;
    }

    /**
     * Refreshes all three values from an incoming row.
     *
     * <p>The name is refreshed here rather than through a separate {@link #setDisplayName(String)} call at
     * the call site. It is derived from the same payload as the other two, so leaving it out would let a
     * future call site that only calls {@code update} reintroduce the display-name staleness bug with the
     * whole suite green. {@link #setDisplayName(String)} stays for callers that want to override the name on
     * its own.
     *
     * @param requirement the row, already resolved server-side. Null strings render as an empty line rather
     *                     than the literal {@code "null"} - see {@link #text(String)}.
     */
    public void update(QuestHudPayload.Requirement requirement) {
        nameText.setValue(text(requirement.getDisplayName()));
        completionText.setValue(text(requirement.getProgressText()));
        progressBar.setProgress(fraction(requirement.getProgress()));
    }

    /**
     * Replaces what the row asks for. The name is a field rather than a constructor argument because
     * the server re-emits it on every snapshot: a config rename of the requirement description reaches
     * the client through this setter instead of going stale for the life of the row.
     *
     * @param displayName the new requirement description, already resolved server-side. Null renders as
     *                    an empty line, not the literal {@code "null"} - see {@link #text(String)}.
     */
    public void setDisplayName(String displayName) {
        nameText.setValue(text(displayName));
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
