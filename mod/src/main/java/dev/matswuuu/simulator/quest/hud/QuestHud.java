package dev.matswuuu.simulator.quest.hud;

import dev.matswuuu.simulator.quest.QuestMenuManager;
import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.component.SocialsUpdateStateEvent;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;
import lombok.Setter;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class QuestHud extends VerticalLayout {

    private static final double SOCIALS_OFFSET = -80;
    private static final double X = -16;
    private static final double Y = 16;
    private static final String REVEAL_GLYPH = "\uE3FE";
    private static final String HIDE_GLYPH = "\uE3F2";
    private static final String REVEAL_TOOLTIP = "Показать откреплённые задания";
    private static final String HIDE_TOOLTIP = "Скрыть откреплённые задания";

    private final Map<String, QuestHudElement> questMap;
    private final QuestMenuManager manager;
    private final Text revealText;
    /**
     * -- SETTER --
     *  Reveals the hidden cards so they can be re-pinned. Flipping this needs no new payload: the
     *  caller re-renders from the last snapshot.
     */
    // The only mutable fields in the class: the render state the cards and the reveal glyph are
    // reconciled against.
    @Getter
    @Setter
    private boolean revealHidden;

    public QuestHud(QuestMenuManager manager) {
        this.questMap = new LinkedHashMap<>();
        this.manager = manager;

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
        revealText.registerEvent(MouseLeftClickEvent.class, event -> manager.toggleReveal());
        addChild(revealText);

        registerEvent(SocialsUpdateStateEvent.class,
                event -> setPosX(event.isMenuOpened() ? SOCIALS_OFFSET : X));
    }

    public void apply(QuestHudPayload payload, Set<String> hidden, Set<String> collapsed) {
        Map<String, QuestHudPayload.Quest> incoming = new LinkedHashMap<>();
        for (QuestHudPayload.Quest quest : payload.getQuests()) {
            incoming.put(quest.getId(), quest);
        }

        for (Iterator<Map.Entry<String, QuestHudElement>> it = questMap.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<String, QuestHudElement> entry = it.next();
            if (!incoming.containsKey(entry.getKey())) {
                removeChild(entry.getValue());
                it.remove();
            }
        }

        boolean anyHidden = false;
        for (Map.Entry<String, QuestHudPayload.Quest> entry : incoming.entrySet()) {
            String questId = entry.getKey();
            QuestHudPayload.Quest quest = entry.getValue();
            QuestHudElement element = questMap.get(questId);
            if (element == null) {
                element = new QuestHudElement(
                        questId, quest.getDisplayName(), manager::togglePin, manager::toggleCollapse);
                questMap.put(questId, element);
                addChild(element);
            }
            // Required, not optional: the server re-emits the name on every snapshot, so without this a
            // config rename never reaches the screen.
            element.setDisplayName(quest.getDisplayName());
            element.update(quest.getRequirements());

            // Pinned is the negation of a membership test in hidden rather than a lookup of its own:
            // the sets the owner passes hold hidden quests, not pinned ones.
            boolean pinned = !hidden.contains(questId);
            if (!pinned) {
                anyHidden = true;
            }
            // While revealing, hidden cards stay enabled so their unpin glyph is clickable again.
            element.setPinned(pinned || revealHidden);
            element.setCollapsed(collapsed.contains(questId));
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

}
