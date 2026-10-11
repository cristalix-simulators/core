package dev.matswuuu.simulator.chat.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Duration;
import java.util.Collections;
import java.util.Set;

@Data
public class ChatConfig {

    @Valid
    private AbstractMessage joinMessage;
    @NotNull
    private Set<@Valid AbstractMessage> scheduledMessages = Collections.emptySet();
    @NotNull
    private Set<@Valid AbstractMessage> randomMessages = Collections.emptySet();
    @NotNull
    private Duration randomMessageInterval = Duration.ofMinutes(10);

}
