package dev.matswuuu.simulator.tutorial.handler;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.tutorial.WorldHintElement;
import dev.matswuuu.simulator.tutorial.hint.EntityHintData;
import dev.xdark.clientapi.entity.Entity;
import gg.cristalix.enginex.Enginex;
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
 * Shows a world hint over an entity. Path arrow, world marker and waypoint arrow are drawn by the Wada mod,
 * so their packets mirror the server-side Wada managers and are dispatched locally.
 */
public class EntityTutorialHintHandler implements TutorialHintHandler<EntityHintData> {

    private final Map<EntityHintData, HintVisuals> visuals = new HashMap<>();

    @Override
    public void showHint(EntityHintData hintData) {
        removeHint(hintData);

        int entityId = hintData.getEntityId();
        Entity entity = Enginex.getWorld().getEntity(entityId);
        if (entity == null) return;

        WorldHintElement element = new WorldHintElement();
        element.setTargetEntity(entity);
        element.getText()
                .setValue(hintData.getText());
        element.start();

        HintVisuals hintVisuals = new HintVisuals(element);
        if (hintData.isShowPathArrow()) {
            hintVisuals.setPathArrow(showPathArrow(entity));
        }
        if (hintData.isShowMarker()) {
            hintVisuals.setMarker(showMarker(entity, hintData.getText()));
        }
        if (hintData.isShowWaypointArrow()) {
            hintVisuals.setWaypointArrow(showWaypointArrow(entity, hintData.getText()));
        }
        visuals.put(hintData, hintVisuals);
    }

    @Override
    public void removeHint(EntityHintData hintData) {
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

    private UUID showPathArrow(Entity entity) {
        UUID uuid = UUID.randomUUID();
        ModTransfer transfer = new ModTransfer()
                .writeByte(1)
                .writeUUID(uuid)
                .writeColor(Palette.YELLOW)
                .writeBoolean(true);
        writeLocation(transfer, entity);
        MessageService.get().sendToMod("w4:p15r:show", transfer.getBuffer());
        return uuid;
    }

    private UUID showMarker(Entity entity, String ownerName) {
        UUID uuid = UUID.randomUUID();
        ModTransfer transfer = new ModTransfer()
                .writeByte(2)
                .writeUUID(uuid);
        writeLocation(transfer, entity);
        transfer.writeLong(System.currentTimeMillis())
                .writeLong(-1)
                .writeString("")
                .writeString("\uE1F0")
                .writeDouble(4)
                .writeDouble(300)
                .writeVarInt(0)
                .writeString(ownerName)
                .writeColor(Palette.YELLOW);
        MessageService.get().sendToMod("w4:w16r:add", transfer.getBuffer());
        return uuid;
    }

    private UUID showWaypointArrow(Entity entity, String purpose) {
        UUID uuid = UUID.randomUUID();
        ModTransfer transfer = new ModTransfer()
                .writeByte(1)
                .writeUUID(uuid)
                .writeString(purpose);
        writeLocation(transfer, entity);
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

    private void writeLocation(ModTransfer transfer, Entity entity) {
        transfer.writeDouble(entity.getX())
                .writeDouble(entity.getY())
                .writeDouble(entity.getZ());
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
