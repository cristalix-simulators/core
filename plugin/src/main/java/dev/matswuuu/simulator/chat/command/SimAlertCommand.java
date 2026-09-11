package dev.matswuuu.simulator.chat.command;

import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.bot.SendBotNotificationPayload;
import dev.matswuuu.simulator.chat.AlertPayload;
import dev.matswuuu.simulator.util.CommandUtils;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.FullStringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.network.ISocketClient;

public class SimAlertCommand extends BukkitCommand {

    private final FullStringArgument messageArgument;
    private final ISocketClient socketClient;

    public SimAlertCommand(ISocketClient socketClient) {
        super("sim-alert");
        setAliases(CommandUtils.getAllAliases("sim-alert"));
        this.socketClient = socketClient;
        this.messageArgument = FullStringArgument.builder()
                .name("message")
                .build();
        setArguments(messageArgument);
        setPermission("simulator.alert");
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        String message = execution.getArgumentValue(messageArgument);
        BaseComponent[] components = TextComponent.fromLegacyText(message);
        AlertPayload payload = new AlertPayload(components);
        socketClient.write(SimulatorPlugin.NAMESPACE, payload);
        socketClient.write(SimulatorPlugin.NAMESPACE, new SendBotNotificationPayload(message, "notification"));
        execution.getSender().sendMessage("Alert sent: " + message);
    }
}
