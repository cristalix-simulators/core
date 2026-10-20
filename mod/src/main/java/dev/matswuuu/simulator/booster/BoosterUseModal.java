package dev.matswuuu.simulator.booster;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.menu.AbstractModal;
import dev.matswuuu.simulator.game.booster.BoosterItem;
import dev.matswuuu.simulator.game.payload.UseItemPayload;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.TimeUtils;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.selector.Slider;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.SliderUpdateEvent;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;
import lombok.Setter;

/**
 * Modal for using booster items.
 *
 * <p>Slider selects how many boosters to use at once,
 * duration text shows the total duration for the selected count.
 *
 * <p>Usage: {@code menu.addModal(modal); modal.setBooster(item); modal.open();}
 */
public class BoosterUseModal extends AbstractModal {

    private final Text countText;
    private final Slider slider;
    private final Text durationText;
    private final Button confirmButton;
    private final Button cancelButton;

    @Getter
    private BoosterItem booster;
    @Getter
    private int count = 1;
    @Getter
    private int maxCount = 1;
    @Getter
    @Setter
    private Runnable onUsed;

    public BoosterUseModal() {
        this.countText = new Text();
        this.durationText = new Text();
        VerticalLayout textLayout = new VerticalLayout()
                .setSpacing(10)
                .addChild(countText, durationText);

        this.slider = new Slider(1, true)
                .setHandleBounded(true);
        slider.registerEvent(SliderUpdateEvent.class, event -> {
            int selected = (int) Math.round(slider.getStep());
            setCount(selected + 1);
        });

        this.confirmButton = new Button(SimulatorI18n.of(SimulatorI18n.COMMON_APPLY))
                .setButtonColor(AbstractMenu.SUCCESS_BUTTON);
        this.cancelButton = new Button(SimulatorI18n.of(SimulatorI18n.COMMON_CANCEL))
                .setButtonColor(AbstractMenu.DANGER_BUTTON);
        confirmButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            confirmButton.setActive(false);
            MessageService.get().sendAndAwait(
                    UseItemPayload.CHANNEL,
                    new UseItemPayload(booster.getName(), new BigNumber(count)),
                    UseItemPayload.RESPONSE_CHANNEL,
                    UseItemPayload.class
            ).whenComplete((response, throwable) -> {
                if (throwable != null) {
                    LoggerUtils.error("Unexpected error while using item", throwable);
                    getMenu().raiseError(SimulatorI18n.of(SimulatorI18n.COMMON_UNEXPECTED_ERROR));
                    confirmButton.setActiveInstant(true);
                    return;
                }
                if (onUsed != null) {
                    onUsed.run();
                }
                close();
            });
        });
        cancelButton.registerEvent(ButtonLeftActionEvent.class, event -> close());

        HorizontalLayout buttonsLayout = new HorizontalLayout()
                .setSpacing(10)
                .addChild(confirmButton, cancelButton);

        VerticalLayout layout = new VerticalLayout()
                .setSpacing(14)
                .setInset(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(textLayout, slider, buttonsLayout);
        root.addChild(layout);
    }

    @Override
    protected void setHeader(String title) {
//        double x = root.getSizeX() - root.getInset().getX() * 2;
        double x = 300;
        slider.setSize(new V3(x, 26));

        V3 buttonSize = new V3((x - 10) / 2, 38);
        confirmButton.setSize(buttonSize);
        cancelButton.setSize(buttonSize);

        super.setHeader(title);
    }

    public void setBooster(BoosterItem booster) {
        this.booster = booster;
        this.maxCount = booster.getQuantity().toInt();

        slider.setStepsCount(maxCount - 1);
        slider.setEnabled(maxCount > 1);
        setCount(1);

        setHeader(SimulatorI18n.of(SimulatorI18n.BOOSTER_USE_TITLE));
    }

    public void setCount(int value) {
        this.count = value;
        countText.setValue(SimulatorI18n.of(SimulatorI18n.BOOSTER_USE_COUNT, count, maxCount));
        durationText.setValue(SimulatorI18n.of(SimulatorI18n.BOOSTER_USE_DURATION,
                TimeUtils.formatDuration(booster.getDuration().multipliedBy(count))));
    }

    @Override
    public void open() {
        confirmButton.setActiveInstant(true);
        cancelButton.setActiveInstant(true);
        super.open();
    }

}
