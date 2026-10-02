package dev.matswuuu.simulator.quest.hud;

import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.component.SocialsUpdateStateEvent;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.val;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Root of the quest HUD: a top-right stack of {@link QuestHudElement} cards.
 *
 * <p>The corner is shared with {@code NotificationService}, which renders in PostOverlay and would
 * otherwise draw toasts over these cards. Rather than negotiating space, {@link #setSuppressed} hands
 * the corner over: the HUD is hidden for as long as anything is showing.
 *
 * <p>Hiding a card is only reversible through {@link #setRevealHidden}. Unpinning disables the card, and
 * a disabled EngineX element neither renders nor dispatches clicks — so without a way to reveal the
 * hidden ones, an unpin would be a one-way door whose state outlives the session.
 */
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class QuestHud extends VerticalLayout {

    private static final double SOCIALS_OFFSET = -80;
    private static final double X = -16;
    private static final double Y = 16;
    private static final String REVEAL_GLYPH = "\uE3FE";
    private static final String HIDE_GLYPH = "\uE3F2";
    private static final String REVEAL_TOOLTIP = "Показать откреплённые задания";
    private static final String HIDE_TOOLTIP = "Скрыть откреплённые задания";

    Map<String, QuestHudElement> questMap;
    Consumer<String> onTogglePin;
    Consumer<String> onToggleCollapse;
    Runnable onToggleReveal;
    Text revealText;
    // NonFinal: these two are the state the class exists to mutate, so makeFinal must not reach them.
    @NonFinal
    boolean revealHidden;
    @NonFinal
    boolean anyHidden;

    public QuestHud(Consumer<String> onTogglePin,
                    Consumer<String> onToggleCollapse,
                    Runnable onToggleReveal) {
        this.questMap = new LinkedHashMap<>();
        this.onTogglePin = onTogglePin;
        this.onToggleCollapse = onToggleCollapse;
        this.onToggleReveal = onToggleReveal;

        setSpacing(10);
        setPos(new V3(X, Y));
        setOriginAndAlign(Relative.TOP_RIGHT);
        setSkipRenderWhenPlayerListOpen(true);

        // Starts disabled: the server's first payload can arrive a tick or more after Overlay.add, and
        // an enabled control before then would be clickable with nothing behind it. The initial glyph
        // must be REVEAL, because revealHidden is false here and that is the action available.
        this.revealText = new Text(REVEAL_GLYPH)
                .setTooltip(REVEAL_TOOLTIP)
                .setOriginAndAlign(Relative.LEFT)
                .setEnabled(false);
        revealText.registerEvent(MouseLeftClickEvent.class, event -> onToggleReveal.run());
        addChild(revealText);

        registerEvent(SocialsUpdateStateEvent.class,
                event -> setPosX(event.isMenuOpened() ? SOCIALS_OFFSET : X));
    }

    /**
     * Reconciles the rendered cards against a snapshot.
     *
     * <p>A null {@code quests} list is reachable, though not for the reason a decoded payload usually is.
     * {@code QuestHudPayload} declares both {@code @NoArgsConstructor} and {@code @AllArgsConstructor},
     * and Gson prefers the no-args one, so the {@code = new ArrayList<>()} initializer does run and an
     * absent {@code quests} key decodes to an empty list rather than null. Null only arrives from the
     * all-args constructor handed a null list, or from an explicit {@code "quests": null} in the JSON —
     * {@code ReflectiveTypeAdapterFactory.Adapter.read} returns null for a null token and assigns it to
     * the field. {@code mod}'s {@code HudService.invokeUpdater} neither null-checks nor catches, so a null
     * list would surface as a client crash rather than a degraded HUD — clear the cards instead.
     *
     * <p>Applying pin and collapse on every payload is what makes the state survive a quest leaving
     * and coming back.
     */
    public void apply(QuestHudPayload payload, QuestHudState state) {
        if (payload == null || payload.getQuests() == null) {
            clear();
            return;
        }

        Map<String, QuestHudPayload.Quest> incoming = new LinkedHashMap<>();
        for (QuestHudPayload.Quest quest : payload.getQuests()) {
            if (quest == null || quest.getId() == null) {
                continue;
            }
            incoming.put(quest.getId(), quest);
        }

        for (Iterator<Map.Entry<String, QuestHudElement>> it = questMap.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<String, QuestHudElement> entry = it.next();
            if (!incoming.containsKey(entry.getKey())) {
                removeChild(entry.getValue());
                it.remove();
            }
        }

        anyHidden = false;
        for (Map.Entry<String, QuestHudPayload.Quest> entry : incoming.entrySet()) {
            String questId = entry.getKey();
            val quest = entry.getValue();
            // Not val: the branch below reassigns this local, and lombok.val declares locals final.
            QuestHudElement element = questMap.get(questId);
            if (element == null) {
                element = new QuestHudElement(
                        questId, quest.getDisplayName(), onTogglePin, onToggleCollapse);
                questMap.put(questId, element);
                addChild(element);
            }
            // Required, not optional: the server re-emits the name on every snapshot, so without this a
            // config rename never reaches the screen.
            element.setDisplayName(quest.getDisplayName());
            element.update(quest.getRequirements());

            boolean pinned = state.isPinned(questId);
            if (!pinned) {
                anyHidden = true;
            }
            // While revealing, hidden cards stay enabled so their unpin glyph is clickable again.
            element.setPinned(pinned || revealHidden);
            element.setCollapsed(state.isCollapsed(questId));
        }

        // Nothing left to reveal, so the mode has nothing to offer. Without this it latches: the glyph is
        // disabled, so it cannot be clicked off, and the flag would stay set for the rest of the session.
        // This is the same root cause as clear() leaving it set, reached by the far more common path of
        // re-pinning the last hidden quest.
        if (!anyHidden) {
            revealHidden = false;
        }

        revealText.setEnabled(anyHidden);
        revealText.setValue(revealHidden ? HIDE_GLYPH : REVEAL_GLYPH);
        revealText.setTooltip(revealHidden ? HIDE_TOOLTIP : REVEAL_TOOLTIP);
    }

    private void clear() {
        for (QuestHudElement element : questMap.values()) {
            removeChild(element);
        }
        questMap.clear();
        anyHidden = false;
        revealText.setEnabled(false);
    }

    /**
     * Reveals the hidden cards so they can be re-pinned. Flipping this needs no new payload: the
     * caller re-renders from the last snapshot.
     */
    public void setRevealHidden(boolean revealHidden) {
        this.revealHidden = revealHidden;
    }

    public boolean isRevealHidden() {
        return revealHidden;
    }

    /**
     * Hands the top-right corner to notifications while {@code suppressed} is true. Cards keep
     * their state; they just stop rendering, so the HUD reappears intact.
     *
     * <p>Alpha rather than {@code setEnabled(false)}: a layout's {@code rescale()} skips disabled
     * children, so disabling the root would stop the cards from being sized. {@code GuideHud}
     * toggles alpha for the same reason.
     */
    public void setSuppressed(boolean suppressed) {
        setAlpha(suppressed ? 0 : 1);
    }
}
