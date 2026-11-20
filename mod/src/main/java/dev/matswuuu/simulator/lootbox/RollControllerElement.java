package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.lootbox.option.MultipleOpenOption;
import dev.matswuuu.simulator.lootbox.option.SpeedRollOption;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class RollControllerElement extends VerticalLayout {

    private final LootBoxMenu menu;

    private final List<RollElement> rolls = new ArrayList<>();
    private final Button stopButton;

    // Flag for checking if auto opening is still enabled
    private boolean autoOpening = false;

    public RollControllerElement(LootBoxMenu menu) {
        this.menu = menu;

        LootBox lootBox = menu.getLootBox();
        LootBoxSettings settings = lootBox.getSettings();
        Set<LootBoxReward> rewards = lootBox.getRewards();

        VerticalLayout rollLayout = new VerticalLayout()
                .setSpacing(14);

        MultipleOpenOption maxRollOption = settings.getOptions(MultipleOpenOption.class).stream()
                .max(Comparator.comparingInt(MultipleOpenOption::getCount))
                .orElseThrow(() -> new IllegalStateException("No MultipleOpenOption options provided"));
        for (int i = 0; i < maxRollOption.getCount(); i++) {
            RollElement roll = new RollElement(menu, rewards);
            rolls.add(roll);
            rollLayout.addChild(roll);
        }

        VerticalLayout layout = new VerticalLayout()
                .setSpacing(8)
                .setOriginAndAlign(Relative.CENTER)
                .addChild(
                        new Text("\uE0DB").setOriginAndAlign(Relative.CENTER),
                        rollLayout,
                        new Text("\uE0DC").setOriginAndAlign(Relative.CENTER)
                );

        this.stopButton = new Button()
                .setText(SimulatorI18n.of(SimulatorI18n.LOOTBOX_STOP))
                .setButtonColor(AbstractMenu.DANGER_BUTTON)
                .setSize(new V3(layout.getSizeX(), 38))
                .setEnabled(false);
        stopButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            autoOpening = false;
            stopButton.setActiveInstant(false);
        });

        setInset(new V3(14, 10));
        setSpacing(14);
        setColor(AbstractMenu.BACKGROUND_COLOR);
        addChild(layout, stopButton);
    }

    public void setEnabledRolls(int count) {
        int maxIndex = count - 1;
        for (int i = 0; i < rolls.size(); i++) {
            rolls.get(i).setEnabled(i <= maxIndex);
        }
    }

    public void initPreviewRewards() {
        for (RollElement roll : rolls) {
            roll.initPreviewRewards();
        }
//        menu.updateItem();
    }

    private void roll(boolean fast,
                      boolean auto,
                      List<? extends LootBoxReward> items) {
        this.autoOpening = auto;

        List<CompletableFuture<?>> futures = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            RollElement roll = rolls.get(i);
            LootBoxReward itemId = items.get(i);

            if (roll.isEnabled()) {
                CompletableFuture<Void> future = new CompletableFuture<>();
                futures.add(future);
                roll.roll(fast, itemId).onStop((e) -> future.complete(null));
            }
        }

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).thenRun(() -> {
            if (autoOpening && menu.hasSufficientBalance()) {
                menu.unbox();
            } else {
                autoOpening = false;
                stopButton.setEnabled(false);
                menu.stopUnboxing();
            }
        });
    }

    public void roll(List<? extends LootBoxReward> rewards,
                     int selectedAmount,
                     SpeedRollOption.RollSpeed selectedSpeed) {
        setEnabledRolls(selectedAmount);

        LootBox lootBox = menu.getLootBox();
        LootBoxSettings settings = lootBox.getSettings();
        List<SpeedRollOption.RollSpeed> availableSpeeds = settings.getOptions(SpeedRollOption.class).stream()
                .map(SpeedRollOption::getSpeed)
                .collect(Collectors.toList());
        boolean fast = selectedSpeed == SpeedRollOption.RollSpeed.FAST ||
                (selectedSpeed == SpeedRollOption.RollSpeed.AUTO && availableSpeeds.contains(SpeedRollOption.RollSpeed.FAST));
        boolean auto = selectedSpeed == SpeedRollOption.RollSpeed.AUTO;

        stopButton.setEnabled(selectedSpeed == SpeedRollOption.RollSpeed.AUTO);
        stopButton.setActiveInstant(true);
        roll(fast, auto, rewards);
    }

}
