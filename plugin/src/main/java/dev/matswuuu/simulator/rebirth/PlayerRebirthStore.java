package dev.matswuuu.simulator.rebirth;

import lombok.Data;

import java.util.HashSet;
import java.util.Set;

@Data
public class PlayerRebirthStore {

    private int rebirth;
    private int rebirthPoints;
    private Set<String> unlockedNodes = new HashSet<>();

}
