package dev.matswuuu.simulator.player;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.LazyVerticalScrollView;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.element.selector.DropDownList;
import gg.cristalix.enginex.event.element.DropDownListSelectEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.sound.Sound;
import gg.cristalix.enginex.sound.SoundPlayer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

public class SettingsPage extends InventoryPage {

    protected final VerticalScrollView<VerticalLayout> scroll;
    protected SimulatorPlayerSettings settings;

    public SettingsPage(InventoryMenu menu) {
        super(menu);

        this.iconElement = new PageIconElement("Настройки", this);
        iconElement.getDisplay()
                .setTexture(SimulatorTexture.INVENTORY_SETTINGS)
                .setSize(new V3(48, 48));

        this.scroll = new VerticalScrollView<>(VerticalLayout.class)
                .setSize(getSize())
                .setDisableBarOnInactive(true);
        scroll.getBar().setColor(Palette.GREY_DARK_62);
        scroll.getHandle().setColor(Palette.GREY_62);
        scroll.getLayout().setSpacing(14);
        addChild(scroll);
    }

    protected Container row(String text, AbstractElement<?> controlElement) {
        Text textElement = new Text(text)
                .setAutoSkip(300)
                .setOriginAndAlign(Relative.LEFT);

        controlElement.setOriginAndAlign(Relative.RIGHT);

        return new Container()
                .setSize(getSize().setY(32))
                .addChild(textElement, controlElement);
    }

    protected DropDownList dropList(SimulatorPlayerSettings.Hide value,
                                    BiConsumer<SimulatorPlayerSettings, SimulatorPlayerSettings.Hide> consumer,
                                    String none,
                                    String self,
                                    String other,
                                    String all) {
        DropDownList dropList = new DropDownList(none, self, other, all)
                .setSize(new V3(238, 38));
        List<SimulatorPlayerSettings.Hide> list = Arrays.asList(SimulatorPlayerSettings.Hide.values());
        dropList.registerEvent(DropDownListSelectEvent.class, event -> {
            SimulatorPlayerSettings.Hide hide = list.get(event.getIndex());
            consumer.accept(settings, hide);
            MessageService.get().sendJson("sim:upd-settings", settings);
        });
        dropList.setSelected(list.indexOf(value), false);
        return dropList;
    }

    protected List<AbstractElement<?>> build(SimulatorPlayerSettings settings) {
        List<AbstractElement<?>> rows = new ArrayList<>();
        rows.add(row("Скрывать ауры", dropList(settings.getAuras(), SimulatorPlayerSettings::setAuras,
                "Нет", "Только свою", "Только других", "Все")));
        rows.add(row("Скрывать питомцев", dropList(settings.getAuras(), SimulatorPlayerSettings::setPets,
                "Нет", "Только своих", "Только других", "Все")));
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
                SimulatorPlayerSettings.class
        ).whenComplete((response, throwable) -> {
            setLoading(false);

            if (throwable != null) {
                menu.raiseError("§cПроизошла непредвиденная ошибка");
                LoggerUtils.error("Unexpected error while loading donate product", throwable);
                return;
            }

            this.settings = response;
            scroll.clearChildren();
            scroll.addChild(build(settings));
        });
    }

}
