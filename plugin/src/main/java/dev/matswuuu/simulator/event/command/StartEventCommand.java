package dev.matswuuu.simulator.event.command;

import dev.matswuuu.simulator.event.EventService;
import dev.matswuuu.simulator.event.ManualStartPayload;
import dev.matswuuu.simulator.util.CommandUtils;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.BooleanArgument;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.network.ISocketClient;

import java.util.concurrent.CompletableFuture;

public class StartEventCommand extends BukkitCommand {

    private static final String SERVICE_UNAVAILABLE = "Event service unavailable";

    private final StringArgument eventArgument;
    private final BooleanArgument forceArgument;
    private final ISocketClient socketClient;
    private final String namespace;

    public StartEventCommand(EventService eventService, ISocketClient socketClient, String namespace) {
        super("start-event");
        setAliases(CommandUtils.getAllAliases("start-event"));
        this.socketClient = socketClient;
        this.namespace = namespace;

        this.eventArgument = StringArgument.builder()
                .name("event")
                .tabCompleter((_, input) -> eventService.getEventIds().stream()
                        .filter(id -> id.startsWith(input.toLowerCase()))
                        .toList())
                .build();
        this.forceArgument = BooleanArgument.builder()
                .name("force")
                .build();

        setPermission("simulator.start-event");
        setArguments(eventArgument, forceArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        String eventId = execution.getArgumentValue(eventArgument);
        boolean force = execution.getArgumentValue(forceArgument);
        ManualStartPayload payload = new ManualStartPayload(eventId, force);
        socketClient.<ManualStartPayload>writeAndAwaitResponse(namespace, payload)
                .whenComplete((response, ex) -> {
                    execution.getSender().sendMessage(ex != null ? SERVICE_UNAVAILABLE : response.getResponseMessage());
                });
    }

}
