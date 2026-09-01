package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.util.NumberUtils;
import gg.cristalix.enginex.Enginex;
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
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.LayoutRescaleEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class RebirthMenu extends AbstractMenu {

    private final Text previousRebirthText;
    private final Text nextRebirthText;
    private final ProgressBar progressBar;

    private final Flex requirementsLayout;
    private final VerticalLayout requirementsGroup;

    private final VerticalLayout upgradesLayout;
    private final VerticalLayout upgradesGroup;

    private final Text cannotRebornText;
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

        VerticalLayout progressLayout = new VerticalLayout()
                .setSpacing(8)
                .addChild(rebirthTextContainer, progressBar);

        this.requirementsLayout = new Flex(LayoutPriority.HORIZONTAL, 518)
                .setSpacing(10);
        this.requirementsGroup = new VerticalLayout()
                .setSpacing(8)
                .setOriginAndAlign(Relative.CENTER)
                .addChild(getTitleElement("требования", 518), requirementsLayout);

        this.upgradesLayout = new VerticalLayout();
        Mask upgradesMask = new Mask()
                .setCarveSize(2)
                .setOutlineColor(Palette.getOutlineColor(AbstractMenu.BACKGROUND_COLOR))
                .addChild(upgradesLayout);
        upgradesLayout.registerEvent(LayoutRescaleEvent.class, event -> upgradesMask.setSize(upgradesLayout.getSize()));
        this.upgradesGroup = new VerticalLayout()
                .setSpacing(8)
                .setOriginAndAlign(Relative.CENTER)
                .addChild(getTitleElement("улучшения", 518), upgradesMask);

        this.cannotRebornText = new Text("\uE311 §cНе выполнены требования для перерождения");
        this.rebornButton = new Button()
                .setText("Переродиться")
                .setButtonColor(ButtonColor.GREEN)
                .setSize(new V3(254, 38));
        rebornButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            MessageService.get().sendJson("sim:reborn", null);
            close();
        });
        Button upgradeTreeButton = new Button("\uE0E9 Дерево улучшений")
                .setButtonColor(ButtonColor.PURPLE)
                .setSize(new V3(254, 38));
        upgradeTreeButton.registerEvent(ButtonLeftActionEvent.class, event ->
                MessageService.get().sendJson("sim:reborn-tree-r", null)
        );
        HorizontalLayout buttonLayout = new HorizontalLayout()
                .setSpacing(10)
                .addChild(rebornButton, upgradeTreeButton);

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(progressLayout, requirementsGroup, upgradesGroup, cannotRebornText, buttonLayout);

        getRootElement().addChild(layout);
        setHeader("Перерождение");
    }

    private VerticalLayout createRequirement(String displayName, String details, boolean completed) {
        String emoji = completed ? "\uE0EB" : "\uE0EC";
        Text textElement = new Text(emoji + " " + displayName);
        return new VerticalLayout()
                .setInset(6)
                .setCarveSize(2)
                .setColor(completed ? Palette.GREEN_62 : Palette.RED_62)
                .setTooltip(details)
                .addChild(textElement);
    }

    private Rectangle createUpgrade(String text, String value) {
        Text leftText = new Text(text)
                .setPos(new V3(8, 0))
                .setOriginAndAlign(Relative.LEFT);
        Text rightText = new Text(value)
                .setPos(new V3(-8, 0))
                .setOriginAndAlign(Relative.RIGHT);
        return new Rectangle()
                .setColor(requirementsLayout.getChildCount() % 2 == 0 ? Palette.GRAY_MIDDLE_62 : Palette.GREY_DARK_62)
                .setSize(new V3(518, 28))
                .addChild(leftText, rightText);
    }

    public void setCurrentRebirth(int rebirth) {
        previousRebirthText.setValue(NumberUtils.isRoman(rebirth)
                ? NumberUtils.toRoman(rebirth) : "MAX");
        nextRebirthText.setValue(NumberUtils.isRoman(rebirth + 1)
                ? NumberUtils.toRoman(rebirth + 1) : "MAX");
    }

    public void setMainRequirement(String text, double progress, long timeLeft) {
        if (timeLeft > 0) {
            text += String.format("(~%s)", Enginex.formatSeconds((int) (timeLeft / 1000)));
        }
        progressBar.setText(text);
        progressBar.setProgressInstant(progress);
    }

    public void addRequirement(String displayName, String details, double progress) {
        requirementsLayout.addChild(createRequirement(displayName, details, progress >= 1));
        requirementsGroup.setEnabled(true);
    }

    public void clearRequirements() {
        requirementsLayout.clearChildren();
        requirementsGroup.setEnabled(false);
    }

    public void addUpgrade(String displayName, String displayValue) {
        upgradesLayout.addChild(createUpgrade(displayName, displayValue));
        upgradesGroup.setEnabled(true);
    }

    public void clearUpgrades() {
        upgradesLayout.clearChildren();
        upgradesGroup.setEnabled(false);
    }

    public void setCanReborn(boolean canReborn) {
        rebornButton.setActiveInstant(canReborn);
        cannotRebornText.setEnabled(!canReborn);
    }

}
