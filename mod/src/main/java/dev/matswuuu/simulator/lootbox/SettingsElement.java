package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.lootbox.option.LootBoxOption;
import dev.matswuuu.simulator.lootbox.option.MultipleOpenOption;
import dev.matswuuu.simulator.lootbox.option.SpeedRollOption;
import dev.matswuuu.simulator.tutorial.TutorialHintElement;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.selector.Switcher;
import gg.cristalix.enginex.event.element.SwitcherUpdateEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.List;
import java.util.stream.Collectors;

public class SettingsElement extends VerticalLayout {

    private final LootBoxMenu menu;
    private Switcher countSwitcher;
    private Switcher speedSwitcher;

    public SettingsElement(LootBoxMenu menu) {
        this.menu = menu;
        TutorialHintElement countSwitcher = getCountSwitcher(menu);
        TutorialHintElement speedSwitcher = getSpeedSwitcher(menu);

        HorizontalLayout switcherLayout = new HorizontalLayout()
                .setSpacing(10)
                .addChild(countSwitcher, speedSwitcher);

        addChild(switcherLayout);
        setActiveInstant(true);
    }

    private void resizeElements(Switcher switcher) {
        List<Switcher.SwitcherElement> elements = switcher.getSwitcherElements();
        double sizeX = switcher.getSizeX() / elements.size();
        for (Switcher.SwitcherElement element : elements) {
            element.setSizeX(sizeX);
        }
        switcher.setSelectedInstant(switcher.getSelected());
    }

    private void setActive(Switcher switcher, boolean active) {
        List<Switcher.SwitcherElement> elements = switcher.getSwitcherElements();
        for (Switcher.SwitcherElement element : elements) {
            element.setActive(active);
        }
    }

    private TutorialHintElement getCountSwitcher(LootBoxMenu menu) {
        LootBoxSettings settings = menu.getLootBox().getSettings();

        List<MultipleOpenOption> options = settings.getOptions(MultipleOpenOption.class);
        List<String> formattedAmounts = options.stream()
                .map(option -> "x" + option.getCount())
                .collect(Collectors.toList());

        this.countSwitcher = new Switcher(formattedAmounts)
                .setSize(new V3(240, 38));
        countSwitcher.registerEvent(SwitcherUpdateEvent.class, event -> {
            MultipleOpenOption option = options.get(event.getIndex());
            int count = option.getCount();
            PlayerLootBoxData data = menu.getPlayerData();
            if (data == null) return;

            if (!data.getAvailableCounts().contains(count)) {
                menu.raiseOptionAction(option);
                countSwitcher.setSelectedInstant(0, false);
                return;
            }

            menu.setSelectedCount(count);
        });
        resizeElements(countSwitcher);

        TutorialHintElement tutorialHint = new TutorialHintElement(countSwitcher)
                .setText(SimulatorI18n.of(SimulatorI18n.LOOTBOX_TUTORIAL_COUNT))
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);
        menu.getTutorialSequence().addHint(tutorialHint);

        return tutorialHint;
    }

    private TutorialHintElement getSpeedSwitcher(LootBoxMenu menu) {
        LootBoxSettings settings = menu.getLootBox().getSettings();

        List<SpeedRollOption> options = settings.getOptions(SpeedRollOption.class);
        List<String> formattedSpeeds = options.stream()
                .map(option -> option.getSpeed().getDisplayName())
                .collect(Collectors.toList());

        this.speedSwitcher = new Switcher(formattedSpeeds)
                .setSize(new V3(372, 38));
        speedSwitcher.registerEvent(SwitcherUpdateEvent.class, event -> {
            SpeedRollOption option = options.get(event.getIndex());
            SpeedRollOption.RollSpeed rollSpeed = option.getSpeed();
            PlayerLootBoxData data = menu.getPlayerData();
            if (data == null) return;

            if (!data.getAvailableSpeeds().contains(rollSpeed)) {
                menu.raiseOptionAction(option);
                speedSwitcher.setSelectedInstant(0, false);
                return;
            }

            menu.setSelectedSpeed(rollSpeed);
        });
        resizeElements(speedSwitcher);

        TutorialHintElement tutorialHint = new TutorialHintElement(speedSwitcher)
                .setText(SimulatorI18n.of(SimulatorI18n.LOOTBOX_TUTORIAL_SPEED))
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT);
        menu.getTutorialSequence().addHint(tutorialHint);

        return tutorialHint;
    }

    public SettingsElement setActiveInstant(boolean active) {
        setActive(countSwitcher, active);
        setActive(speedSwitcher, active);
        return this;
    }

    public void applyOption(LootBoxOption option) {
        LootBoxSettings settings = menu.getLootBox().getSettings();

        if (option instanceof MultipleOpenOption) {
            List<MultipleOpenOption> options = settings.getOptions(MultipleOpenOption.class);
            countSwitcher.setActive(options.indexOf(option), true);
        } else if (option instanceof SpeedRollOption) {
            List<SpeedRollOption> options = settings.getOptions(SpeedRollOption.class);
            speedSwitcher.setActive(options.indexOf(option), true);
        }
    }

}
