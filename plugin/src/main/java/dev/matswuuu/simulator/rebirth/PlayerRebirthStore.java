package dev.matswuuu.simulator.rebirth;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class PlayerRebirthStore {

    private int rebirth;
    private int rebirthPoints;
    // idk what it is
    private Map<String, Integer> ranks = new HashMap<>();

}
