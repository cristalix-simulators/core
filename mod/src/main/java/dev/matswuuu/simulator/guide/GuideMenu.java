package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.element.details.DetailsContentSelectedEvent;
import dev.matswuuu.simulator.element.details.DetailsElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.V3;

public class GuideMenu extends AbstractMenu {

    public GuideMenu() {
        VerticalLayout leftBlock = leftBlock();

        getRootElement()
                .addChild(leftBlock);
        setHeader("Обучение");
    }

    private VerticalLayout leftBlock() {

        DetailsElement details = new DetailsElement();
        details.setSummary(
                new Text("Title")
                        .setFont(Font.MINECRAFT_FIVE)
        );

        Text contentText = new Text("Stage name");
        contentText.registerEvent(DetailsContentSelectedEvent.class, event -> {
            contentText.setColor(event.isSelected() ? Palette.BLUE : Palette.WHITE);
        });
        details.addContent(
            contentText
        );

        return new VerticalLayout()
                .setInset(14)
                .setSpacing(10)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(details);
    }

}
