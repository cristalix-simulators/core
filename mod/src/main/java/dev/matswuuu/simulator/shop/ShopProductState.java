package dev.matswuuu.simulator.shop;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import gg.cristalix.enginex.color.palette.ButtonColor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ShopProductState {
    CAN_BUY(AbstractMenu.SUCCESS_BUTTON, SimulatorI18n.of(SimulatorI18n.SHOP_BUY), true),
    NOT_ENOUGH_RESOURCES(AbstractMenu.DANGER_BUTTON, SimulatorI18n.of(SimulatorI18n.COMMON_INSUFFICIENT_RESOURCES), false),
    LIMIT_EXCEEDED(AbstractMenu.DANGER_BUTTON, SimulatorI18n.of(SimulatorI18n.SHOP_LIMIT_EXCEEDED), false),
    INVENTORY_FULL(AbstractMenu.DANGER_BUTTON, SimulatorI18n.of(SimulatorI18n.COMMON_INVENTORY_FULL), false),
    BLOCKED(AbstractMenu.DANGER_BUTTON, SimulatorI18n.of(SimulatorI18n.COMMON_UNAVAILABLE), false);

    private final ButtonColor buttonColor;
    private final String text;
    private final boolean active;
}