package dev.matswuuu.simulator.visual.hint;

import dev.matswuuu.simulator.Bean;
import dev.xdark.clientapi.event.input.MousePress;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

public class WorldHintService implements Bean {

    private static WorldHintService INSTANCE;
    private final Set<WorldHintElement> hints = new LinkedHashSet<>();

    public WorldHintService() {
        INSTANCE = this;
    }

    public static WorldHintService get() {
        return INSTANCE;
    }

    @Override
    public void init() {
        Enginex.registerEvent(MousePress.class, event -> {
            if (Enginex.getScreen() != null) return;
            if (event.getState()) return;
            if (event.getButton() != 1) return;

            WorldHintElement hovered = (WorldHintElement) BoundingBoxUtil.getClosestVisibleElement(hints);
            if (hovered == null || hovered.isRequired()) return;

            hide(hovered);
        });
    }

    @Override
    public void destroy() {
        for (WorldHintElement hint : new ArrayList<>(hints)) {
            hide(hint);
        }
    }

    public void show(WorldHintElement hint) {
        if (hints.add(hint)) {
            WorldContext.add(hint);
        }
    }

    public void hide(WorldHintElement hint) {
        if (hints.remove(hint)) {
            WorldContext.remove(hint);
        }
    }

    public boolean isShown(WorldHintElement hint) {
        return hints.contains(hint);
    }

}
