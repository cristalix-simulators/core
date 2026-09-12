package dev.matswuuu.simulator.bot;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SendBotNotificationPayload extends CorePackage {

    public static final String NOTIFICATION = "notification";
    public static final String CHAT = "chat";

    private String message;
    private String chatId;

}
