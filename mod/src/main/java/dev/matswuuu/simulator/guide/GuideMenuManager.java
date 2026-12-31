package dev.matswuuu.simulator.guide;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.guide.payload.GuideHudPayload;
import dev.matswuuu.simulator.guide.payload.OpenGuideMenuPayload;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.render.context.type.Overlay;
import lombok.Getter;

public class GuideMenuManager implements Bean {

    @Getter
    private final GuideMenu menu = new GuideMenu();
    @Getter
    private final GuideHud guideHud = new GuideHud();

    @Override
    public void init() {
        MessageService.registerListener(
                OpenGuideMenuPayload.class, "sim:guide-open-menu",
                payload -> {
                    menu.setStages(payload.getStages());
                    menu.setSkipped(payload.isSkipped());
                    menu.open();
                }
        );
        MessageService.registerListener(
                GuideHudPayload.class, GuideHudPayload.CHANNEL,
                payload -> {
                    guideHud.setEnabled(payload.isVisible());
                    if (!payload.isVisible()) {
                        return;
                    }
                    guideHud.setHeader(payload.getHeader());
                    guideHud.setDescription(payload.getDescription());
                    guideHud.setFooter(payload.getFooter());
                    guideHud.clearContent();
                    if (payload.getContents() != null) {
                        for (GuideHudPayload.Content content : payload.getContents()) {
                            guideHud.addContent(content.getText(), content.getRequired(),
                                    content.getCompleted(), content.getType());
                        }
                    }
                }
        );

        guideHud.setEnabled(false);
        // init() runs on the mod's background load thread, and Overlay is main-thread owned: a lazy
        // singleton over a non-volatile field, whose constructor registers a render event.
        Enginex.getMinecraft().execute(() -> Overlay.add(guideHud));
    }

}
