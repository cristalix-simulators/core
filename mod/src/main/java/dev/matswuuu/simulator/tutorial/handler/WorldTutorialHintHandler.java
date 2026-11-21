package dev.matswuuu.simulator.tutorial.handler;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.tutorial.hint.WorldHintElement;
import dev.matswuuu.simulator.tutorial.hint.WorldHintData;
import dev.matswuuu.simulator.util.MessageUtils;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.transfer.ModTransfer;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Shows a world hint as a box at the position resolved by the server. Path arrow, world marker and waypoint arrow
 * are drawn by the Wada mod, so their packets mirror the server-side Wada managers and are dispatched locally.
 */
public class WorldTutorialHintHandler implements TutorialHintHandler<WorldHintData> {

    private final Map<WorldHintData, HintVisuals> visuals = new HashMap<>();

    @Override
    public void showHint(WorldHintData hintData) {
        removeHint(hintData);

        V3 location = MessageUtils.from(hintData.getPos());
        WorldHintElement element = new WorldHintElement("");
        element.setTextSide(hintData.getTextSide());
        element.setTargetLocation(location, MessageUtils.from(hintData.getSize()));
        element.setTargetTransform(
                MessageUtils.from(hintData.getOrigin()),
                MessageUtils.from(hintData.getAlign()),
                MessageUtils.from(hintData.getRotation())
        );
        element.setText(hintData.getText());
        element.start();

        HintVisuals hintVisuals = new HintVisuals(element);
        if (hintData.isShowPathArrow()) {
            hintVisuals.setPathArrow(showPathArrow(location));
        }
        if (hintData.isShowMarker()) {
            hintVisuals.setMarker(showMarker(location, hintData.getText()));
        }
        if (hintData.isShowWaypointArrow()) {
            hintVisuals.setWaypointArrow(showWaypointArrow(location, hintData.getText()));
        }
        visuals.put(hintData, hintVisuals);
    }

    @Override
    public void removeHint(WorldHintData hintData) {
        HintVisuals hintVisuals = visuals.remove(hintData);
        if (hintVisuals == null) return;

        hintVisuals.getElement().remove();
        if (hintVisuals.getPathArrow() != null) {
            sendRemove("w4:p15r:remove", hintVisuals.getPathArrow());
        }
        if (hintVisuals.getMarker() != null) {
            sendRemove("w4:w16r:remove", hintVisuals.getMarker());
        }
        if (hintVisuals.getWaypointArrow() != null) {
            sendRemove("w4:w18r:remove", hintVisuals.getWaypointArrow());
        }
    }

    private UUID showPathArrow(V3 location) {
        UUID uuid = UUID.randomUUID();
        ModTransfer transfer = new ModTransfer()
                .writeByte(1)
                .writeUUID(uuid)
                .writeColor(AbstractMenu.TUTORIAL_HINT)
                .writeBoolean(true)
                .writeV3(location);
        MessageService.get().sendToMod("w4:p15r:show", transfer.getBuffer());
        return uuid;
    }

    private UUID showMarker(V3 location, String ownerName) {
        UUID uuid = UUID.randomUUID();
        ModTransfer transfer = new ModTransfer()
                .writeByte(2)
                .writeUUID(uuid)
                .writeV3(location)
                .writeLong(System.currentTimeMillis())
                .writeLong(-1)
                .writeString("")
                .writeString("")
                .writeDouble(4)
                .writeDouble(300)
                .writeVarInt(0)
                .writeString(ownerName)
                .writeColor(AbstractMenu.TUTORIAL_HINT);
        MessageService.get().sendToMod("w4:w16r:add", transfer.getBuffer());
        return uuid;
    }

    private UUID showWaypointArrow(V3 location, String purpose) {
        UUID uuid = UUID.randomUUID();
        ModTransfer transfer = new ModTransfer()
                .writeByte(1)
                .writeUUID(uuid)
                .writeString(purpose)
                .writeV3(location)
                .writeV3(new V3(0, 16))
                .writeV3(Relative.TOP)
                .writeBoolean(true);
        MessageService.get().sendToMod("w4:w18r:show", transfer.getBuffer());
        return uuid;
    }

    private void sendRemove(String channel, UUID uuid) {
        ModTransfer transfer = new ModTransfer()
                .writeByte(1)
                .writeUUID(uuid);
        MessageService.get().sendToMod(channel, transfer.getBuffer());
    }

    @Getter
    @Setter
    @RequiredArgsConstructor
    private static class HintVisuals {

        private final WorldHintElement element;
        private UUID pathArrow;
        private UUID marker;
        private UUID waypointArrow;

    }

}
