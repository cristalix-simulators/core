package dev.matswuuu.simulator.shop;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.color.palette.ButtonColor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ShopProductState {
    CAN_BUY(AbstractMenu.SUCCESS_BUTTON, "Купить", true),
    NOT_ENOUGH_RESOURCES(AbstractMenu.DANGER_BUTTON, "Недостаточно ресурсов", false),
    LIMIT_EXCEEDED(AbstractMenu.DANGER_BUTTON, "Максимум куплено", false),
    BLOCKED(AbstractMenu.DANGER_BUTTON, "Недоступно", false);

    private final ButtonColor buttonColor;
    private final String text;
    private final boolean active;
}