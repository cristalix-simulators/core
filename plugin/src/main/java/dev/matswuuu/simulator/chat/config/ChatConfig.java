package dev.matswuuu.simulator.chat.config;

import jakarta.validation.Valid;
import lombok.Data;

import java.time.Duration;
import java.util.Collections;
import java.util.Set;

@Data
public class ChatConfig {

    @Valid
    private AbstractMessage joinMessage;
    private Set<@Valid AbstractMessage> scheduledMessages = Collections.emptySet();
    private Set<@Valid AbstractMessage> randomMessages = Collections.emptySet();
    private Duration randomMessageInterval = Duration.ofMinutes(10);

}
