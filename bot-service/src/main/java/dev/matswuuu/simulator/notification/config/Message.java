package dev.matswuuu.simulator.notification.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class Message {

    @NotBlank
    private String text;
    @NotBlank
    private String chatId;

}
