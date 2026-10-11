package dev.matswuuu.simulator.queue.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Data
public class QueueConfig {

    /**
     * Key {@link #resolveTitle(String)} falls back to, so a status nobody configured still has
     * something to show rather than an empty screen.
     */
    public static final String DEFAULT_TITLE_KEY = "default";

    @NotBlank
    private String realmType;
    private String groupName;
    private List<Integer> bounds = List.of();
    @Min(1)
    private int minLimit = 20;
    @Min(1)
    private int maxLimit = 100;
    @Min(1)
    private int limitPerRealm = 20;
    private Map<@NotBlank String, @Valid TitleProperties> titles = Collections.emptyMap();

    public int getLimit(int realms) {
        return Math.clamp((long) realms * limitPerRealm, minLimit, maxLimit);
    }

    /**
     * Resolves the title a status should be shown with, never returning {@code null}.
     *
     * <p>An unconfigured status falls back to the {@value #DEFAULT_TITLE_KEY} key, and a config
     * carrying neither yields an empty {@link TitleProperties} - {@code QueueTitleService} reads
     * that one as "no title is configured" and takes the title down rather than showing it.
     * Returning {@code null} instead would push a null check onto every reader of
     * {@code QueueState} for a case the config can already express as an empty title.
     */
    public TitleProperties resolveTitle(String status) {
        if (status != null) {
            TitleProperties configured = titles.get(status);
            if (configured != null) {
                return configured;
            }
        }
        TitleProperties fallback = titles.get(DEFAULT_TITLE_KEY);
        return fallback != null ? fallback : new TitleProperties();
    }

}
