package dev.matswuuu.simulator.visual.donate;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.matswuuu.simulator.util.VisualUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.UUID;

public class DonateButton extends Button implements VisualObject {

    private final UUID objectId;
    private AbstractElement<?> discountElement;

    public DonateButton(UUID objectId) {
        this.objectId = objectId;

        setButtonColor(AbstractMenu.FEATURE_BUTTON);
        setCarveSize(1);
        setOutline(4);
        setOrigin(new V3(0.5, 0.5, 0.5));

        getTextElement()
                .setFont(Font.MINECRAFT_TEN_V2)
                .setLineHeight(14)
                .setScale(0.16 * 2.3)
                .setPos(new V3(1, 1, -0.02));
    }

    @Override
    public UUID getObjectId() {
        return objectId;
    }

    private VerticalLayout discountElement(double discount) {
        String text = (int) (discount * 100) + "%";
        Text discountText = new Text(text)
                .setFont(Font.MINECRAFT_TEN_V2)
                .setLineHeight(14)
                .setScale(0.16 * 2)
                .setPos(new V3(0.5, 0.5, -0.02));
        return new VerticalLayout()
                .setInset(1.2)
                .setScale(0.8)
                .setColor(AbstractMenu.DANGER)
                .setCarveSize(1)
                .setOutline(4)
                .setPos(new V3(4, -1, -0.02))
                .setOriginAndAlign(Relative.TOP_RIGHT)
                .addChild(discountText);
    }

    @Override
    public Button setSize(V3 size) {
        V3 scaledSize = size.multiply(16);
        setRenderSize(VisualUtils.worldSize(scaledSize, getRotation()));
        return super.setSize(scaledSize);
    }

    @Override
    public Button setRotation(V3 rotation) {
        setRenderSize(VisualUtils.worldSize(getSize(), rotation));
        return super.setRotation(rotation);
    }

    public void applyData(DonateButtonData visualData) {
        setSize(MessageUtils.from(visualData.getSize()));
        setPos(MessageUtils.from(visualData.getPos()));
        setRotation(MessageUtils.from(visualData.getRotation()));

        if (visualData.isPurchased()) {
            setActiveInstant(false);
            setText(SimulatorI18n.of(SimulatorI18n.DONATE_PURCHASED));
        } else {
            setActiveInstant(true);

            int price = visualData.getPrice();
            double discount = visualData.getDiscount();
            setDiscount(discount);
            setText(SimulatorI18n.of(SimulatorI18n.DONATE_BUY, NumberUtils.formatPrice(price, discount)));
        }
    }

    public void setDiscount(double discount) {
        if (discountElement != null) {
            removeChild(discountElement);
        }
        if (discount > 0) {
            discountElement = discountElement(discount);
            addChild(discountElement);
        }
    }

}
