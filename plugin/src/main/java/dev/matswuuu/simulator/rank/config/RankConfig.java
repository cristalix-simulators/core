package dev.matswuuu.simulator.rank.config;

import jakarta.validation.Valid;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * The conditions the rank menu offers and the ranks each of them has.
 *
 * <p>The conditions are optional: a game that has no ranks of its own needs no config for
 * them, and the menu of a game without them opens empty.
 */
@Data
public class RankConfig {

    private List<@Valid RankCondition> conditions = new ArrayList<>();

}
