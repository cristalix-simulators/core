package dev.matswuuu.simulator.visual.donate;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.util.CooldownUtils;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.xdark.clientapi.event.input.MousePress;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class DonateButtonManager implements VisualManager<DonateButtonData, DonateButton> {

    private final Map<UUID, DonateButton> buttons = new HashMap<>();

    private DonateButton getHoveredButton() {
        return (DonateButton) BoundingBoxUtil.getClosestVisibleElement(buttons.values());
    }

    @Override
    public void init() {
        Enginex.registerEvent(MousePress.class, event -> {
            if (Enginex.getScreen() != null) return;
            if (event.getState()) return;
            if (event.getButton() != 1) return;

            DonateButton hoveredButton = getHoveredButton();
            if (hoveredButton == null) return;
            if (!hoveredButton.isActive()) return;

            CooldownUtils.execute("donate-button-click", () -> {
                ClickDonateButtonPayload payload = new ClickDonateButtonPayload(hoveredButton.getObjectId());
                MessageService.get().sendJson("sim:click-donate", payload);
            }, 500, TimeUnit.MILLISECONDS);
        });
    }

    @Override
    public String getType() {
        return DonateButtonData.TYPE;
    }

    @Override
    public DonateButton getVisualObject(UUID id) {
        return buttons.get(id);
    }

    @Override
    public void add(DonateButtonData visualData) {
        DonateButton donateButton = new DonateButton(visualData.getId());
        update(donateButton, visualData);

        buttons.put(visualData.getId(), donateButton);
        WorldContext.add(donateButton);
    }

    @Override
    public void remove(DonateButton visualObject) {
        DonateButton donateButton = buttons.remove(visualObject.getObjectId());
        WorldContext.remove(donateButton);
    }

    @Override
    public void update(DonateButton visualObject, DonateButtonData visualData) {
        visualObject.applyData(visualData);
    }

}
