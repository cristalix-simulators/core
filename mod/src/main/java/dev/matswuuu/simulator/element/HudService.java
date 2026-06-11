package dev.matswuuu.simulator.element;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.player.hud.MainHud;
import dev.matswuuu.simulator.player.hud.TopHud;
import dev.matswuuu.simulator.player.hud.ValueElement;
import dev.matswuuu.simulator.settings.KeyBind;
import dev.xdark.clientapi.event.input.MouseWheel;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.render.context.type.Overlay;
import gg.cristalix.enginex.util.NumberFormatter;
import lombok.Getter;

import java.util.Set;
import java.util.UUID;

@Getter
public class HudService implements Bean {

    private final MainHud mainHud = new MainHud();
    private final TopHud topHud = new TopHud();

    @Override
    public void init() {
//        MessageService.registerListener(
//                UpdateHudPayload.class, ClashMineChannel.UPDATE_HUD,
//                payload -> {
//                    payload.getResources().forEach((resourceName, value) ->
//                            mainHud.updateText(resourceName, NumberFormatter.formatLargeNumber(value)));
//                    topHud.updateText("top", String.valueOf(payload.getTopPlace()));
//                }
//        );

        enableHud(mainHud);
        Overlay.add(topHud, mainHud);
    }

    public void enableHud(AbstractElement<?> hud) {
        mainHud.setEnabled(hud == mainHud);
    }

}
