package dev.matswuuu.simulator.notification.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class DiscordNotificationConfig {

    @NotBlank
    private String token;
    @NotNull
    private Map<String, Long> channels = new HashMap<>();

}
