package dev.matswuuu.simulator.shop;

import gg.cristalix.enginex.color.palette.ButtonColor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ShopProductState {
    CAN_BUY(ButtonColor.GREEN, "Купить", true),
    NOT_ENOUGH_RESOURCES(ButtonColor.RED, "Недостаточно ресурсов", false),
    LIMIT_EXCEEDED(ButtonColor.RED, "Максимум куплено", false),
    BLOCKED(ButtonColor.RED, "Недоступно", false);

    private final ButtonColor buttonColor;
    private final String text;
    private final boolean active;
}