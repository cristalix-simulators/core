package dev.matswuuu.simulator.schedule;

import lombok.Data;

import java.time.LocalTime;
import java.util.Set;

@Data
public class EventProperties {

    private String id;
    private Set<LocalTime> times;
    private int minPlayers;
    private int maxPlayers;

}
