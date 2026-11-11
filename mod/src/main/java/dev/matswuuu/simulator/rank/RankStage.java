package dev.matswuuu.simulator.rank;

import lombok.Getter;

/**
 * One rank of a condition, the way the right block of the rank menu shows it.
 *
 * <p>The rank is a number: the row writes it as a roman numeral in the badge on its left.
 * What the player has to do to reach the rank is the requirement, and the progress is how
 * far the player got with the rank that is still ahead.
 *
 * <p>This is the shape the client draws, not the shape the server sends: once the server
 * has ranks to send, they arrive as a payload in {@code commons} and this class is built
 * out of it.
 */
@Getter
public class RankStage {

    /**
     * Where the player stands with the rank.
     */
    public enum State {
        /** The rank is reached. */
        OBTAINED,
        /** The rank is the one the player is working on. */
        NEXT,
        /** The rank is still ahead of the player. */
        LOCKED
    }

    private final int rank;
    private final String requirement;
    private final String bonus;
    private final State state;
    private final double progress;
    private final String progressText;

    public RankStage(int rank,
                     String requirement,
                     String bonus,
                     State state,
                     double progress,
                     String progressText) {
        this.rank = rank;
        this.requirement = requirement;
        this.bonus = bonus;
        this.state = state;
        this.progress = progress;
        this.progressText = progressText;
    }

    /**
     * Whether the rank shows how far the player got towards it. Only the rank the player
     * is working on does: the ranks behind are done and the ones ahead have not started.
     */
    public boolean hasProgress() {
        return state == State.NEXT;
    }
}
