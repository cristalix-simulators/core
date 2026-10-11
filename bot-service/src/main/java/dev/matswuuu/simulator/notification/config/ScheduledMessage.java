package dev.matswuuu.simulator.notification.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Set;

@Data
public class ScheduledMessage {

    @NotBlank
    private String id;
    @NotEmpty
    private Set<@NotNull LocalTime> times;
    @NotBlank
    private String chatId;
    @NotBlank
    private String message;
    @NotNull
    private ZoneId zone = ZoneId.of("Europe/Moscow");

}
