package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.element.details.DetailsContentSelectedEvent;
import dev.matswuuu.simulator.element.details.DetailsElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.guide.payload.OpenGuideMenuPayload.Stage;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.simple.SimpleAnimation;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.event.HoverEvent;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;

import java.util.List;

public class GuideMenu extends AbstractMenu {

    private final VerticalLayout stagesLayout;

    public GuideMenu() {
        this.stagesLayout = new VerticalLayout()
                .setInset(14)
                .setSpacing(10)
                .setColor(AbstractMenu.BACKGROUND_COLOR);

        getRootElement()
                .addChild(stagesLayout);
        setHeader("Обучение");
    }

    public void setStages(List<Stage> stages) {
        stagesLayout.clearChildren();
        DetailsElement details = new DetailsElement();
        details.setSummary(
                new Text("Обучение")
                        .setFont(Font.MINECRAFT_FIVE)
        );
        for (Stage stage : stages) {
            Text stageText = new Text(stage.getDisplayName());
            stageText.registerEvent(HoverEvent.class, event -> {
                if (details.getSelectedContent() == stageText) {
                    return;
                }
                boolean hover = event.isHover();
                SimpleAnimation.playColor(
                        stageText,
                        hover ? Palette.BLUE_LIGHT : Palette.WHITE,
                        Animation.DEFAULT_ANIMATION_SPEED,
                        hover ? Animation.DEFAULT_OUT_ANIMATION : Animation.DEFAULT_IN_ANIMATION
                );
            });
            stageText.registerEvent(DetailsContentSelectedEvent.class, event -> {
                stageText.setColor(event.isSelected() ? Palette.BLUE : (stageText.isHover() ? Palette.BLUE_LIGHT : Palette.WHITE));
                selectStage(stage);
            });
            details.addContent(stageText);
        }
        stagesLayout.addChild(details);
    }

    private void selectStage(Stage stage) {
    }

}
