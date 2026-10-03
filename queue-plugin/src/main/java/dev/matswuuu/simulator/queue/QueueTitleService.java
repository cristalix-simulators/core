package dev.matswuuu.simulator.queue;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.queue.config.QueueConfig;
import dev.matswuuu.simulator.queue.config.TitleProperties;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

/**
 * Owns the queue's {@link QueueState} and keeps everyone waiting on it looking at the title that
 * state resolves to.
 *
 * <p>A status is only ever a lookup key - the text players read comes from
 * {@link QueueConfig#resolveTitle(String)}, unless a caller supplied the title outright, which is
 * how {@code /restart schedule} sets a title without configuring a status for it first. Either way
 * {@link QueueState#getTitleProperties()} is non-null, so nothing downstream has to null-check it.
 */
@Slf4j
public class QueueTitleService {

    /**
     * The stay time is what makes the title permanent: the client only ever drops it once we take
     * it down ourselves, so there is no repeat tick keeping it on screen.
     */
    private static final int FADE_IN_TICKS = 0;
    private static final int STAY_TICKS = Integer.MAX_VALUE;
    private static final int FADE_OUT_TICKS = 0;

    private final ConfigSupplier<QueueConfig> queueConfig;

    /**
     * Last explicitly set status, and the title that came with it. Both outlive a single push
     * because {@link #refresh()} has to be able to rebuild the state from them on a config reload.
     */
    private volatile String status;
    private volatile TitleProperties override;

    @Getter
    private volatile QueueState state;

    public QueueTitleService(ConfigSupplier<QueueConfig> queueConfig) {
        this.queueConfig = queueConfig;
        this.status = null;
        this.override = null;
        this.state = resolve(null, null);
        // QueueState caches the resolved title, and that resolution reads reloadable config, so a
        // reload has to rebuild it. Without this the queue would keep showing text the config just
        // dropped until the next restart was scheduled.
        queueConfig.onReload(_ -> refresh());
    }

    /** Shows the title configured for {@code status}, falling back to the default key. */
    public void setStatus(String status) {
        setStatus(status, null);
    }

    /**
     * @param override title to show verbatim, or {@code null} to take one from the config by
     *                 {@code status}. Lets a caller set a title without naming a status at all.
     */
    public void setStatus(String status, TitleProperties override) {
        this.status = status;
        this.override = override;
        refresh();
    }

    /** Drops the status, falling back to the default title. */
    public void clear() {
        setStatus(null, null);
    }

    /** Shows the current title to one player, or hides it when nothing is configured. */
    public void apply(Player player) {
        TitleProperties titleProperties = state.getTitleProperties();
        if (titleProperties.getTitle() == null) {
            player.resetTitle();
            return;
        }
        player.sendTitle(colorize(titleProperties.getTitle()),
                colorize(titleProperties.getSubtitle()),
                FADE_IN_TICKS, STAY_TICKS, FADE_OUT_TICKS);
    }

    private void refresh() {
        this.state = resolve(status, override);
        log.info("Queue title state changed. status={}, title={}",
                state.getStatus(), state.getTitleProperties().getTitle());
        for (Player player : Bukkit.getOnlinePlayers()) {
            apply(player);
        }
    }

    private QueueState resolve(String status, TitleProperties override) {
        TitleProperties resolved = override != null ? override : queueConfig.get().resolveTitle(status);
        return new QueueState(status, resolved);
    }

    private static String colorize(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

}