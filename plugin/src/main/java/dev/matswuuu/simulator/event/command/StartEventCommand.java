package dev.matswuuu.simulator.event.command;

import dev.matswuuu.simulator.event.EventService;
import dev.matswuuu.simulator.event.ManualStartPayload;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.network.ISocketClient;

public class StartEventCommand extends BukkitCommand {

    private final StringArgument eventArgument;
    private final EventService eventService;
    private final ISocketClient socketClient;
    private final String namespace;

    public StartEventCommand(EventService eventService, ISocketClient socketClient, String namespace) {
        super("start-event");
        this.eventService = eventService;
        this.socketClient = socketClient;
        this.namespace = namespace;

        this.eventArgument = StringArgument.builder()
                .name("event")
                .tabCompleter((_, input) -> eventService.getEventIds().stream()
                        .filter(id -> id.startsWith(input.toLowerCase()))
                        .toList())
                .build();

        setPermission("simulator.event.start");
        setArguments(eventArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        String eventId = execution.getArgumentValue(eventArgument);
        eventService.getEventProperties(eventId)
                .ifPresentOrElse(
                        eventProperties -> {
                            ManualStartPayload payload = new ManualStartPayload(eventId);
                            socketClient.write(namespace, payload);
                            execution.getSender().sendMessage("Event %s start requested".formatted(eventId));
                        },
                        () -> execution.getSender().sendMessage("Event %s not found".formatted(eventId))
                );
    }

}
