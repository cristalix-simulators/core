package dev.matswuuu.simulator.guide.config;

import dev.matswuuu.simulator.requirement.config.Requirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.Collections;
import java.util.List;

/**
 * An edge of the guide stage graph.
 *
 * <p>When the stage owning this transition is finished, its transitions are checked in declaration
 * order and the first one whose {@link #requirements} are all completed wins. A transition without
 * requirements always matches, so it is the natural fallback at the end of the list. A transition may
 * point to any stage, including one that was already passed, which is how the guide goes back.
 */
@Data
public class GuideTransition {

    @NotBlank
    private String stage;
    private List<@Valid Requirement> requirements = Collections.emptyList();

}
