package dev.matswuuu.simulator.queue.config;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * The title text a status resolves to, as authored in {@code QueueConfig#titles} or passed
 * straight to {@code /restart schedule}.
 *
 * <p>Both fields are {@link NotBlank}, which is what lets the title be sent without a null or
 * emptiness check on the way out. The validator only reaches them through
 * {@code QueueConfig#titles}'s {@code @Valid}, so it covers configured entries and not the empty
 * instance {@link QueueConfig#resolveTitle(String)} manufactures for a queue with nothing
 * configured.
 *
 * <p>Carries the no-args constructor because the config loader deserializes it; {@code QueueState}
 * deliberately does without one.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TitleProperties {

    @NotBlank
    private String title;
    @NotBlank
    private String subtitle;

}