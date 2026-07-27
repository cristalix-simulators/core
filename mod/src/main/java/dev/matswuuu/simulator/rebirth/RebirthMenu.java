package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.LayoutPriority;
import gg.cristalix.enginex.element.layout.type.Flex;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.event.element.LayoutRescaleEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class RebirthMenu extends AbstractMenu {

    private final Text previousRebirthText;
    private final Text nextRebirthText;
    private final ProgressBar progressBar;
    private final Flex requirementsLayout;
    private final VerticalLayout upgradesLayout;
    private final Button rebornButton;

    public RebirthMenu() {
        this.previousRebirthText = new Text()
                .setPos(new V3(4, 0))
                .setOriginAndAlign(Relative.LEFT);
        this.nextRebirthText = new Text()
                .setPos(new V3(-4, 0))
                .setOriginAndAlign(Relative.RIGHT);
        Container rebirthTextContainer = new Container()
                .setSize(new V3(518, 16))
                .addChild(previousRebirthText, nextRebirthText);

        this.progressBar = new ProgressBar()
                .setSize(new V3(518, 30));
        progressBar.setText("\uE03F 230 из 34M (~5ч 30мин)");

        VerticalLayout progressLayout = new VerticalLayout()
                .setSpacing(8)
                .addChild(rebirthTextContainer, progressBar);

        this.requirementsLayout = new Flex(LayoutPriority.HORIZONTAL, 518)
                .setSpacing(10);
        VerticalLayout layout1 = new VerticalLayout()
                .setSpacing(8)
                .setOriginAndAlign(Relative.CENTER)
                .addChild(getTitle("ТРЕБОВАНИЯ", 518), requirementsLayout);

        this.upgradesLayout = new VerticalLayout();
        Mask upgradesMask = new Mask()
                .setCarveSize(2)
                .addChild(upgradesLayout);
        upgradesLayout.registerEvent(LayoutRescaleEvent.class, event -> upgradesMask.setSize(upgradesLayout.getSize()));
        VerticalLayout layout2 = new VerticalLayout()
                .setSpacing(8)
                .setOriginAndAlign(Relative.CENTER)
                .addChild(getTitle("УЛУЧШЕНИЯ", 518), upgradesMask);

        this.rebornButton = new Button()
                .setButtonColor(ButtonColor.GREEN)
                .setSize(new V3(518, 38));

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(progressLayout, layout1, layout2, rebornButton);

        getRootElement().addChild(layout);
        setHeader("Перерождение");

        requirementsLayout.addChild(createRequirement("работать", true));
        requirementsLayout.addChild(createRequirement("работать", true));
        requirementsLayout.addChild(createRequirement("работать", true));
        requirementsLayout.addChild(createRequirement("поспать", false));
        upgradesLayout.addChild(createUpgrade("работа продуктивность", "§a1 §7\uE430 §a2"));
        upgradesLayout.addChild(createUpgrade("работа продуктивность", "§a1 §7\uE430 §a2"));
        upgradesLayout.addChild(createUpgrade("работа продуктивность", "§a1 §7\uE430 §a2"));
        upgradesLayout.addChild(createUpgrade("работа продуктивность", "§a1 §7\uE430 §a2"));
        upgradesLayout.addChild(createUpgrade("сон хотеть", "§c-1"));
        setCurrentRebirth(1);
        setCanReborn(false);
    }

    private VerticalLayout createRequirement(String text, boolean completed) {
        String emoji = completed ? "\uE0EB" : "\uE0EC";
        Text textElement = new Text(emoji + " " + text);
        return new VerticalLayout()
                .setInset(6)
                .setCarveSize(2)
                .setColor(completed ? Palette.GREEN_62 : Palette.RED_62)
                .addChild(textElement);
    }

    int i = 0;

    private Rectangle createUpgrade(String text, String value) {
        Text leftText = new Text(text)
                .setPos(new V3(8, 0))
                .setOriginAndAlign(Relative.LEFT);
        Text rightText = new Text(value)
                .setPos(new V3(-8, 0))
                .setOriginAndAlign(Relative.RIGHT);
        return new Rectangle()
                .setColor(i++ % 2 == 0 ? Palette.GRAY_MIDDLE_62 : Palette.GREY_DARK_62)
                .setSize(new V3(518, 28))
                .addChild(leftText, rightText);
    }

    public void setCurrentRebirth(int rebirth) {
        previousRebirthText.setValue(rebirth == 0 ? "" : NumberUtils.toRoman(rebirth));
        nextRebirthText.setValue(NumberUtils.toRoman(rebirth + 1));
    }

    public void setCanReborn(boolean canReborn) {
        rebornButton.setActiveInstant(canReborn);
        rebornButton.setText(canReborn ? "Переродиться" : "Не выполнены требования");
        rebornButton.setButtonColorInstant(canReborn ? ButtonColor.BLUE : ButtonColor.RED);
    }

    private Mask getTitle(String title, double sizeX) {
        Text text = new Text(title)
                .setFont(Font.MINECRAFT_FIVE);
        Rectangle line = new Rectangle()
                .setColor(Palette.GRAY_28)
                .setSize(new V3(sizeX / 2, 2));
        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(14)
                .setOriginAndAlign(Relative.CENTER)
                .addChild(line.clone(), text, line.clone());
        return new Mask()
                .setSize(new V3(sizeX, 16))
                .addChild(layout);
    }

}
