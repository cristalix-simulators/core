package dev.matswuuu.simulator.queue;

import dev.matswuuu.simulator.queue.config.TitleProperties;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * The queue's current reason for holding players, and the title that reason resolves to.
 *
 * <p>{@code titleProperties} is non-null for every state this plugin builds:
 * {@link dev.matswuuu.simulator.queue.config.QueueConfig#resolveTitle(String)} falls back to the
 * {@code default} key and then to a blank title, so no reader has to null-check it. Only the
 * all-args constructor is generated on purpose - a no-args one would be a second way to build a
 * state with a null title, which is the case the resolution chain exists to rule out.
 */
@Data
@AllArgsConstructor
public class QueueState {

    private String status;
    private TitleProperties titleProperties;

}