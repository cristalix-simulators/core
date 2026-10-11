package dev.matswuuu.simulator.bot;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

import java.util.Map;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
public class SendBotNotificationPayload extends CorePackage {

    public static final String NOTIFICATION = "notification";
    public static final String CHAT = "chat";

    private String message;
    private String chatId;

    private String messageId;
    private Map<String, String> args;

    public SendBotNotificationPayload(String message, String chatId) {
        this.message = message;
        this.chatId = chatId;
    }

    public SendBotNotificationPayload(String messageId, Map<String, String> args) {
        this.messageId = messageId;
        this.args = args;
    }

}
