package dev.matswuuu.simulator.visual.text;

import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.math.V3;

import java.util.UUID;

public class WorldText extends Text implements VisualObject {

    private final UUID objectId;

    public WorldText(UUID objectId) {
        this.objectId = objectId;

        setFont(Font.MINECRAFT_TEN_V2);
        setLineHeight(14);
        setOrigin(new V3(0.5, 0.5, 0.5));
    }

    @Override
    public UUID getObjectId() {
        return objectId;
    }

    @Override
    public Text setSize(V3 size) {
        setRenderSize(new V3(size.getX(), size.getY(), size.getX()));
        return super.setSize(size);
    }

    public void applyData(WorldTextData visualData) {
        setValue(visualData.getText());
        setScale(0.16 * visualData.getScale());
        setPos(MessageUtils.from(visualData.getPos()));
        setRotation(MessageUtils.from(visualData.getRotation()));
    }

}
