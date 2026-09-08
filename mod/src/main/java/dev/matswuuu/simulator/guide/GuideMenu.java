package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.element.details.DetailsContentSelectedEvent;
import dev.matswuuu.simulator.element.details.DetailsElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.guide.payload.OpenGuideMenuPayload;
import dev.matswuuu.simulator.guide.payload.OpenGuideMenuPayload.Category;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;

import java.util.List;

public class GuideMenu extends AbstractMenu {

    private final VerticalLayout categoriesLayout;

    public GuideMenu() {
        this.categoriesLayout = new VerticalLayout()
                .setInset(14)
                .setSpacing(10)
                .setColor(AbstractMenu.BACKGROUND_COLOR);

        getRootElement()
                .addChild(categoriesLayout);
        setHeader("Обучение");
    }

    public void setCategories(List<Category> categories) {
        categoriesLayout.clearChildren();
        for (Category category : categories) {
            DetailsElement details = new DetailsElement();
            details.setSummary(
                    new Text(category.getDisplayName())
                            .setFont(Font.MINECRAFT_FIVE)
            );
            for (OpenGuideMenuPayload.Stage stage : category.getStages()) {
                Text stageText = new Text(stage.getDisplayName());
                stageText.registerEvent(DetailsContentSelectedEvent.class, event -> {
                    stageText.setColor(event.isSelected() ? Palette.BLUE : Palette.WHITE);
                    selectCategory(category);
                });
                details.addContent(stageText);
            }
            categoriesLayout.addChild(details);
        }
    }

    private void selectCategory(Category category) {
    }

}
