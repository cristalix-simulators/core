package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;

public class KeyOpenButton extends Button {

    private final LootBoxMenu menu;

    public KeyOpenButton(LootBoxMenu menu) {
        this.menu = menu;

        registerEvent(ButtonLeftActionEvent.class, event -> {
            if (menu.isUnboxing()) return;

            menu.setWithKey(true);
            menu.unbox();
        });
    }

    public void updateText() {
        int selectedCount = menu.getSelectedCount();
        if (selectedCount < 1) return;

        String price = selectedCount + " " + menu.getPlayerData().getKeyEmoji();
        if (!menu.hasSufficientKeys()) {
            setButtonColorInstant(AbstractMenu.DANGER_BUTTON);
            setActiveInstant(false);
            setText(SimulatorI18n.of(SimulatorI18n.LOOTBOX_INSUFFICIENT_FUNDS, price));
            return;
        }

        setButtonColor(AbstractMenu.PRIMARY_BUTTON);
        setActiveInstant(!menu.isUnboxing());
        setText(SimulatorI18n.of(SimulatorI18n.LOOTBOX_OPEN_FOR, price));
    }

}
