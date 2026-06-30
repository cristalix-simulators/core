package dev.matswuuu.simulator.element;

import com.google.gson.JsonElement;
import dev.matswuuu.message.JsonUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.player.hud.MainHud;
import dev.matswuuu.simulator.player.hud.TopHud;
import dev.matswuuu.simulator.player.hud.UpdateHudPayload;
import dev.matswuuu.simulator.player.hud.ValueElement;
import dev.matswuuu.simulator.settings.KeyBind;
import dev.xdark.clientapi.event.input.MouseWheel;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.render.context.type.Overlay;
import gg.cristalix.enginex.util.NumberFormatter;
import lombok.Data;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

@Getter
public class HudService implements Bean {

    private final Map<String, HudUpdater<?>> updaters = new HashMap<>();
    private final MainHud mainHud = new MainHud();
    private final TopHud topHud = new TopHud();

    @Override
    public void init() {
        MessageService.registerListener(
                UpdateHudPayload.class, "sim:update-hud",
                payload -> {
                    for (Map.Entry<String, JsonElement> e : payload.getData().entrySet()) {
                        String id = e.getKey();
                        HudUpdater<?> updater = updaters.get(id);
                        if (updater == null) {
                            throw new IllegalStateException("No hud updater found for " + id);
                        }

                        invokeUpdater(updater, e.getValue());
                    }
                }
        );

        enableHud(mainHud);
        Enginex.getMinecraft().execute(() -> Overlay.add(topHud, mainHud));
    }

    public void enableHud(AbstractElement<?> hud) {
        mainHud.setEnabled(hud == mainHud);
    }

    public <T> void registerHudUpdater(String id, Class<T> dataType, Consumer<T> consumer) {
        updaters.put(id, new HudUpdater<T>() {
            @Override
            public Class<T> getDataType() {
                return dataType;
            }

            @Override
            public void update(T data) {
                consumer.accept(data);
            }
        });
    }

    private <T> void invokeUpdater(HudUpdater<T> updater, JsonElement json) {
        T data = JsonUtils.GSON.fromJson(json, updater.getDataType());
        updater.update(data);
    }

    private interface HudUpdater<T> {

        Class<T> getDataType();

        void update(T data);

    }

}
