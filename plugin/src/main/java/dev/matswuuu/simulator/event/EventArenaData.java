package dev.matswuuu.simulator.event;

import lombok.Data;
import ru.cristalix.core.multiarena.ArenaStatus;

import java.util.Set;
import java.util.UUID;

@Data
public class EventArenaData {

    private Set<UUID> players;
    private ArenaStatus status;

}
