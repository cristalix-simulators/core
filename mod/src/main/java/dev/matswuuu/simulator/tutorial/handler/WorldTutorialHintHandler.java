package dev.matswuuu.simulator.tutorial.handler;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.tutorial.WorldHintElement;
import dev.matswuuu.simulator.tutorial.hint.WorldHintData;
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
 * Shows a world hint at a point in the world. Path arrow, world marker and waypoint arrow are drawn by the Wada mod,
 * so their packets mirror the server-side Wada managers and are dispatched locally.
 */
public abstract class WorldTutorialHintHandler<T extends WorldHintData> implements TutorialHintHandler<T> {

    private final Map<T, HintVisuals> visuals = new HashMap<>();

    /**
     * Creates the hint element for the target, or returns {@code null} if the target is not available on the client.
     */
    protected abstract WorldHintElement createElement(T hintData);

    /**
     * Point the Wada visuals lead to.
     */
    protected abstract V3 getLocation(T hintData);

    @Override
    public void showHint(T hintData) {
        removeHint(hintData);

        WorldHintElement element = createElement(hintData);
        if (element == null) return;

        element.getText()
                .setValue(hintData.getText());
        element.start();

        V3 location = getLocation(hintData);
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
    public void removeHint(T hintData) {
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
                .writeColor(Palette.YELLOW)
                .writeBoolean(true);
        writeV3(transfer, location);
        MessageService.get().sendToMod("w4:p15r:show", transfer.getBuffer());
        return uuid;
    }

    private UUID showMarker(V3 location, String ownerName) {
        UUID uuid = UUID.randomUUID();
        ModTransfer transfer = new ModTransfer()
                .writeByte(2)
                .writeUUID(uuid);
        writeV3(transfer, location);
        transfer.writeLong(System.currentTimeMillis())
                .writeLong(-1)
                .writeString("")
                .writeString("")
                .writeDouble(4)
                .writeDouble(300)
                .writeVarInt(0)
                .writeString(ownerName)
                .writeColor(Palette.YELLOW);
        MessageService.get().sendToMod("w4:w16r:add", transfer.getBuffer());
        return uuid;
    }

    private UUID showWaypointArrow(V3 location, String purpose) {
        UUID uuid = UUID.randomUUID();
        ModTransfer transfer = new ModTransfer()
                .writeByte(1)
                .writeUUID(uuid)
                .writeString(purpose);
        writeV3(transfer, location);
        writeV3(transfer, new V3(0, 16));
        writeV3(transfer, Relative.TOP);
        transfer.writeBoolean(true);
        MessageService.get().sendToMod("w4:w18r:show", transfer.getBuffer());
        return uuid;
    }

    private void sendRemove(String channel, UUID uuid) {
        ModTransfer transfer = new ModTransfer()
                .writeByte(1)
                .writeUUID(uuid);
        MessageService.get().sendToMod(channel, transfer.getBuffer());
    }

    private void writeV3(ModTransfer transfer, V3 v3) {
        transfer.writeDouble(v3.getX())
                .writeDouble(v3.getY())
                .writeDouble(v3.getZ());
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
