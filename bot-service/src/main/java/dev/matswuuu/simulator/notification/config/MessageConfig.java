package dev.matswuuu.simulator.notification.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.*;

@Data
public class MessageConfig {

    private List<@Valid @NotNull ScheduledMessage> scheduledMessages = Collections.emptyList();
    private Map<@NotBlank String, @Valid @NotNull Message> messages = Collections.emptyMap();

}
