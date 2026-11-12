package dev.matswuuu.simulator.rank.config;

import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.visual.display.Display;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * One condition of the rank menu: a thing the player does, the ranks they reach by doing
 * it, and the bonus every rank grants.
 *
 * <p>The texts are localization keys, not plain words: the client resolves them against
 * the language the player picked.
 */
@Data
public class RankCondition {

    @NotBlank
    private String id;
    /** The name of the condition, as it is written in the title of the block. */
    @NotBlank
    private String displayName;
    /** The icon of the condition, drawn on the left of its row in the list. Nothing is drawn when it is empty. */
    @NotNull
    private Display display;
    /** The metric the ranks of the condition raise, as it is written under the title. */
    @NotBlank
    private String metric;
    /**
     * The unit the requirement of a rank is counted in, as a localization key: the ranks of
     * a condition that counts grown aliens ask for "1 000 aliens", and the unit is the word
     * that says so.
     */
    @NotBlank
    private String unit;
    /**
     * What moves the player towards the next rank. Every credit the requirement system gives
     * this requirement is added to the counter of the condition; the target of the requirement
     * itself is not what the ranks are measured by, the {@link RankLevel#getRequired() ranks} are.
     *
     * <p>Optional: a condition without a requirement is credited only through
     * {@link dev.matswuuu.simulator.rank.RankService#addProgress}.
     */
    @Valid
    private Requirement requirement;
    /**
     * The name shown while the player has reached no rank of the condition, as a
     * localization key or plain text.
     */
    @NotBlank
    private String unrankedName;
    /** The ranks of the condition, from the first one to the last. */
    @NotEmpty
    private List<@Valid RankLevel> ranks = new ArrayList<>();

}
