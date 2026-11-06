package dev.matswuuu.simulator.player;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.util.NumberUtils;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.element.selector.DropDownList;
import gg.cristalix.enginex.element.selector.Slider;
import gg.cristalix.enginex.element.selector.Toggle;
import gg.cristalix.enginex.event.element.DropDownListSelectEvent;
import gg.cristalix.enginex.event.element.SliderUpdateEvent;
import gg.cristalix.enginex.event.element.ToggleUpdateEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

public abstract class SettingsPage<T extends SimulatorPlayerSettings> extends InventoryPage {

    protected final VerticalScrollView<VerticalLayout> scroll;
    protected T settings;

    public SettingsPage(InventoryMenu menu) {
        super(menu);

        this.iconElement = new PageIconElement(SimulatorI18n.of(SimulatorI18n.SETTINGS_TITLE), this);
        iconElement.getDisplay()
                .setTexture(SimulatorTexture.INVENTORY_SETTINGS)
                .setSize(new V3(48, 48));

        this.scroll = new VerticalScrollView<>(VerticalLayout.class)
                .setSize(getSize())
                .setDisableBarOnInactive(true);
        scroll.getBar().setColor(AbstractMenu.SCROLL_BAR);
        scroll.getHandle().setColor(AbstractMenu.SCROLL_HANDLE);
        scroll.getLayout().setSpacing(14);
        addChild(scroll);
    }

    protected abstract Class<T> getSettingsClass();

    @Override
    public Container setSize(V3 size) {
        scroll.setSize(size);
        return super.setSize(size);
    }

    protected Container row(String text, AbstractElement<?> controlElement) {
        Text textElement = new Text(text)
                .setClientAutoSkip(300)
                .setOriginAndAlign(Relative.LEFT);

        controlElement.setOriginAndAlign(Relative.RIGHT);

        return new Container()
                .setSize(getSize().setY(32))
                .addChild(textElement, controlElement);
    }

    protected AbstractElement<?> group(String name, AbstractElement<?>... elements) {
        VerticalLayout layout = new VerticalLayout()
                .setSpacing(10)
                .addChild(elements);
        return AbstractMenu.getBlock(name, getSizeX(), layout);
    }

    protected void sendSettingsUpdate() {
        MessageService.get().sendJson("sim:upd-settings", settings);
    }

    protected DropDownList dropList(SimulatorPlayerSettings.Hide value,
                                    Consumer<SimulatorPlayerSettings.Hide> consumer,
                                    String none,
                                    String self,
                                    String other,
                                    String all) {
        DropDownList dropList = new DropDownList(none, self, other, all)
                .setSize(new V3(238, 38));
        List<SimulatorPlayerSettings.Hide> list = Arrays.asList(SimulatorPlayerSettings.Hide.values());
        dropList.setSelected(list.indexOf(value), false);
        dropList.registerEvent(DropDownListSelectEvent.class, event -> {
            SimulatorPlayerSettings.Hide newValue = list.get(event.getIndex());
            consumer.accept(newValue);
            sendSettingsUpdate();
        });
        return dropList;
    }

    protected Toggle toggle(boolean value,
                            Consumer<Boolean> consumer) {
        Toggle toggle = new Toggle();
        toggle.setStatusInstant(value);
        toggle.registerEvent(ToggleUpdateEvent.class, event -> {
            boolean newValue = toggle.getBooleanStatus();
            consumer.accept(newValue);
            sendSettingsUpdate();
        });
        return toggle;
    }

    protected Slider slider(int steps,
                            double value,
                            Consumer<Double> consumer) {
        Slider slider = new Slider(steps, true)
                .setSize(new V3(238, 26))
                .setHandleBounded(true);
        slider.setStep(steps * value);
        consumer.accept(value);

        slider.registerEvent(SliderUpdateEvent.class, event -> {
            consumer.accept(event.getValue());
            sendSettingsUpdate();
        });
        return slider;
    }

    protected List<AbstractElement<?>> build(T settings) {
        List<AbstractElement<?>> rows = new ArrayList<>();
        rows.add(row(SimulatorI18n.of(SimulatorI18n.SETTINGS_HIDE_PLAYERS),
                toggle(settings.isHidePlayers(), this.settings::setHidePlayers)));
        rows.add(row(SimulatorI18n.of(SimulatorI18n.SETTINGS_HIDE_PINNED_QUESTS),
                toggle(settings.isHidePinnedQuestsOnNotifications(), this.settings::setHidePinnedQuestsOnNotifications)));
        rows.add(row(SimulatorI18n.of(SimulatorI18n.SETTINGS_HIDE_AURAS),
                dropList(settings.getAuras(), this.settings::setAuras,
                        SimulatorI18n.of(SimulatorI18n.COMMON_NO),
                        SimulatorI18n.of(SimulatorI18n.SETTINGS_ONLY_OWN_AURAS),
                        SimulatorI18n.of(SimulatorI18n.SETTINGS_ONLY_OTHERS),
                        SimulatorI18n.of(SimulatorI18n.COMMON_ALL))));
        rows.add(row(SimulatorI18n.of(SimulatorI18n.SETTINGS_HIDE_PETS),
                dropList(settings.getPets(), this.settings::setPets,
                        SimulatorI18n.of(SimulatorI18n.COMMON_NO),
                        SimulatorI18n.of(SimulatorI18n.SETTINGS_ONLY_OWN_PETS),
                        SimulatorI18n.of(SimulatorI18n.SETTINGS_ONLY_OTHERS),
                        SimulatorI18n.of(SimulatorI18n.COMMON_ALL))));

        Text speedText = new Text()
                .setOriginAndAlign(Relative.RIGHT);
        Slider speedSlier = slider(10, settings.getSpeedMultiplier(), (multiplier) -> {
            speedText.setValue(NumberUtils.formatPercent(multiplier) + "%");
            this.settings.setSpeedMultiplier(multiplier);
        }).setSize(new V3(180, 26)).setOriginAndAlign(Relative.LEFT);
        rows.add(row(SimulatorI18n.of(SimulatorI18n.SETTINGS_SPEED_MULTIPLIER), new Container().setSize(new V3(238, 26)).addChild(speedSlier, speedText)));

        rows.add(group(SimulatorI18n.of(SimulatorI18n.SETTINGS_EXTRA_GRAPHICS),
                row(SimulatorI18n.of(SimulatorI18n.SETTINGS_HIDE_DECORATIVE_BLOCKS),
                        toggle(settings.isHideDecorativeBlocks(), this.settings::setHideDecorativeBlocks)),
                row(SimulatorI18n.of(SimulatorI18n.SETTINGS_HIDE_DECORATIVE_NPC),
                        toggle(settings.isHideDecorativeNpc(), this.settings::setHideDecorativeNpc)),
                row(SimulatorI18n.of(SimulatorI18n.SETTINGS_DISABLE_NPC_MODEL),
                        toggle(settings.isDisableNpcModel(), this.settings::setDisableNpcModel))
        ));

        rows.add(group(SimulatorI18n.of(SimulatorI18n.SETTINGS_GUIDE),
                row(SimulatorI18n.of(SimulatorI18n.SETTINGS_HIDE_HINTS),
                        toggle(settings.isHideHints(), this.settings::setHideHints))
        ));

        return rows;
    }

    @Override
    public void open() {
        super.open();
        setLoading(true);

        MessageService.get().sendAndAwait(
                "sim:pla-set-req",
                null,
                "sim:pla-set-res",
                getSettingsClass()
        ).whenComplete((response, throwable) -> {
            setLoading(false);

            if (throwable != null) {
                menu.raiseError(SimulatorI18n.of(SimulatorI18n.COMMON_UNEXPECTED_ERROR));
                LoggerUtils.error("Unexpected error while loading donate product", throwable);
                return;
            }

            this.settings = response;
            scroll.clearChildren();
            scroll.addChild(build(settings));
        });
    }

}
