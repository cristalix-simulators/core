package dev.matswuuu.simulator.chat.config;

import gg.cristalix.wada.color.Color;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class NotificationMessage extends AbstractMessage {

    public static final String TYPE = "notification";

    @NotBlank
    private String text;
    @NotNull
    private Color color;

}
