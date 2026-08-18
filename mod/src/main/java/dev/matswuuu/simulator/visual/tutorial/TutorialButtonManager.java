package dev.matswuuu.simulator.visual.tutorial;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.util.CooldownUtils;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.matswuuu.simulator.visual.donate.ClickDonateButtonPayload;
import dev.xdark.clientapi.event.input.MousePress;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class TutorialButtonManager implements VisualManager<TutorialButtonData, TutorialButton> {

    private final Map<UUID, TutorialButton> buttons = new HashMap<>();

    private TutorialButton getHoveredButton() {
        return (TutorialButton) BoundingBoxUtil.getClosestVisibleElement(buttons.values());
    }

    @Override
    public void init() {
        Enginex.registerEvent(MousePress.class, event -> {
            if (Enginex.getScreen() != null) return;
            if (event.getState()) return;
            if (event.getButton() != 1) return;

            TutorialButton hoveredButton = getHoveredButton();
            if (hoveredButton == null) return;

            CooldownUtils.execute("tutorial-button-click", () -> {
                ClickTutorialButtonPayload payload = new ClickTutorialButtonPayload(hoveredButton.getObjectId());
                MessageService.get().sendJson("sim:click-tutorial", payload);
            }, 500, TimeUnit.MILLISECONDS);
        });
    }

    @Override
    public String getType() {
        return TutorialButtonData.TYPE;
    }

    @Override
    public TutorialButton getVisualObject(UUID id) {
        return buttons.get(id);
    }

    @Override
    public void add(TutorialButtonData visualData) {
        TutorialButton tutorialButton = new TutorialButton(visualData.getId());
        update(tutorialButton, visualData);

        buttons.put(visualData.getId(), tutorialButton);
        WorldContext.add(tutorialButton);
    }

    @Override
    public void remove(TutorialButton visualObject) {
        TutorialButton tutorialButton = buttons.remove(visualObject.getObjectId());
        WorldContext.remove(tutorialButton);
    }

    @Override
    public void update(TutorialButton visualObject, TutorialButtonData visualData) {
        visualObject.applyData(visualData);
    }

}
