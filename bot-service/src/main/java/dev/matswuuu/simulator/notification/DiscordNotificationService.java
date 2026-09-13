package dev.matswuuu.simulator.notification;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.notification.config.DiscordNotificationConfig;
import lombok.extern.slf4j.Slf4j;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;

@Slf4j
public class DiscordNotificationService implements NotificationService {

    private final JDA jda;
    private final ConfigSupplier<DiscordNotificationConfig> config;

    public DiscordNotificationService(JDA jda,
                                      ConfigSupplier<DiscordNotificationConfig> config) {
        this.jda = jda;
        this.config = config;
    }

    @Override
    public void send(String id, String message) {
        Long channelId = config.get().getChannels().get(id);
        if (channelId == null) {
            log.warn("Discord channel not configured for id '{}'", id);
            return;
        }

        TextChannel channel = jda.getTextChannelById(channelId);
        if (channel == null) {
            log.warn("Discord channel {} (id '{}') not found", channelId, id);
            return;
        }

        channel.sendMessage(message).queue(
                _ -> log.debug("Sent discord notification to channel {} (id '{}')", channelId, id),
                error -> log.error("Failed to send discord notification to channel {} (id '{}')", channelId, id, error)
        );
    }
}
