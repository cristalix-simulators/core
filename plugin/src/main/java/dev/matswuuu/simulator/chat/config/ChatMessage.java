package dev.matswuuu.simulator.chat.config;

import dev.matswuuu.simulator.jackson.BaseComponentArrayDeserializer;
import dev.matswuuu.simulator.jackson.BaseComponentArraySerializer;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import net.md_5.bungee.api.chat.BaseComponent;
import tools.jackson.databind.annotation.JsonDeserialize;
import tools.jackson.databind.annotation.JsonSerialize;

@Data
@EqualsAndHashCode(callSuper = true)
public class ChatMessage extends AbstractMessage {

    public static final String TYPE = "chat";

    @NotNull
    @JsonDeserialize(using = BaseComponentArrayDeserializer.class)
    @JsonSerialize(using = BaseComponentArraySerializer.class)
    private BaseComponent[] text;

}
