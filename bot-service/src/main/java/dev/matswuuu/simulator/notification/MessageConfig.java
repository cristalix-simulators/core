package dev.matswuuu.simulator.notification;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
public class MessageConfig {

    private List<@Valid @NotNull ScheduledMessage> scheduledMessages = Collections.emptyList();
    private Map<String, @Valid @NotNull Message> messages = new HashMap<>();

}
