package dev.matswuuu.simulator.chat;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import net.md_5.bungee.api.chat.BaseComponent;
import ru.cristalix.core.network.CorePackage;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AlertPayload extends CorePackage {

    private BaseComponent[] message;

}
