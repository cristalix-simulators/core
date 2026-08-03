package dev.matswuuu.simulator.event.command;

import dev.matswuuu.simulator.event.EventService;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

public class StartEventCommand extends BukkitCommand {

    private final StringArgument eventArgument;
    private final EventService eventService;

    public StartEventCommand(EventService eventService) {
        super("start-event");
        this.eventService = eventService;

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
                            eventService.startEvent(eventProperties);
                            execution.getSender().sendMessage("Event %s started".formatted(eventId));
                        },
                        () -> execution.getSender().sendMessage("Event %s not found".formatted(eventId))
                );
    }

}
