package dev.matswuuu.simulator.element;

import com.google.gson.JsonElement;
import dev.matswuuu.message.JsonUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.player.ShowHudInfoPayload;
import dev.matswuuu.simulator.player.hud.MainHud;
import dev.matswuuu.simulator.player.hud.TopHud;
import dev.matswuuu.simulator.player.hud.UpdateHudPayload;
import dev.matswuuu.simulator.util.CooldownUtils;
import dev.matswuuu.simulator.visual.tutorial.ClickTutorialButtonPayload;
import dev.matswuuu.simulator.visual.tutorial.TutorialButton;
import dev.xdark.clientapi.event.input.MousePress;
import dev.xdark.clientapi.gui.Screen;
import dev.xdark.clientapi.gui.ingame.ChatScreen;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.event.input.MouseLeftReleaseEvent;
import gg.cristalix.enginex.render.context.type.Overlay;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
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
        MessageService.registerListener(
                ShowHudInfoPayload.class, "sim:show-hud",
                payload -> mainHud.setInfo(
                        payload.getId(),
                        payload.getDisplay(),
                        payload.getText(),
                        payload.getLifetime()
                )
        );

        enableHud(mainHud);
        Enginex.getMinecraft().execute(() -> Overlay.add(topHud, mainHud));

        Enginex.registerEvent(MousePress.class, event -> {
            Screen screen = Enginex.getScreen();
            if (screen != null && !(screen instanceof ChatScreen)) return;
            if (!event.getState()) return;
            if (event.getButton() != 0) return;

            mainHud.onMouseClick();
        });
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
