package dev.matswuuu.simulator.quest.hud;

import dev.matswuuu.simulator.quest.QuestMenuManager;
import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.component.SocialsUpdateStateEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class QuestHud extends VerticalLayout {

    private static final double X = -16;
    private static final double Y = 16;

    private final Map<String, QuestHudElement> questMap;
    private final QuestMenuManager manager;

    public QuestHud(QuestMenuManager manager) {
        this.questMap = new LinkedHashMap<>();
        this.manager = manager;

        setSpacing(10);
        setPos(new V3(X, Y));
        setOriginAndAlign(Relative.TOP_RIGHT);
        setSkipRenderWhenPlayerListOpen(true);

        registerEvent(SocialsUpdateStateEvent.class,
                event -> setPosX(event.isMenuOpened() ? event.getOffset() : X));
    }

    /**
     * Moves the HUD down from its place in the corner, so a game HUD shown above it does not overlap it.
     */
    public void setTopOffset(double offsetY) {
        setPosY(Y + offsetY);
    }

    public void apply(QuestHudPayload payload, Set<String> collapsed) {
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

            // An unpinned card is disabled, and a disabled element takes no clicks, so this card's own
            // unpin glyph cannot be pressed either. Re-pinning lives in the quest menu's pin control and
            // nowhere else: a card the player unpinned here stays hidden until they open the quest it
            // belongs to. That is deliberate, and it is why the pin control in the info modal exists.
            element.setPinned(manager.isPinned(questId));
            element.setCollapsed(collapsed.contains(questId));
        }
    }

}