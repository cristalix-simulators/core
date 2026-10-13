package dev.matswuuu.simulator;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.base.BaseServiceApp;
import dev.matswuuu.simulator.base.ServiceContext;
import dev.matswuuu.simulator.bot.SendBotNotificationPayload;
import dev.matswuuu.simulator.notification.config.DiscordNotificationConfig;
import dev.matswuuu.simulator.notification.DiscordNotificationService;
import dev.matswuuu.simulator.notification.config.Message;
import dev.matswuuu.simulator.notification.config.MessageConfig;
import dev.matswuuu.simulator.notification.ScheduledMessageService;
import lombok.extern.slf4j.Slf4j;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;

@Slf4j
public class BotApp extends BaseServiceApp {

    private ConfigSupplier<DiscordNotificationConfig> discordConfig;
    private ConfigSupplier<MessageConfig> scheduledMessageConfig;
    private ScheduledMessageService scheduledMessageService;
    private JDA jda;

    @Override
    public void initServices(ServiceContext context) {
        ISocketClient socketClient = context.getSocketClient();

        initConfigs(configService -> {
            this.discordConfig = configService.registerConfig(DiscordNotificationConfig.class, "simulator.discord");
            this.scheduledMessageConfig = configService.registerConfig(MessageConfig.class, "simulator.bot.message");
        });

        try {
            this.jda = JDABuilder.createDefault(discordConfig.get().getToken()).build().awaitReady();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for discord connection", e);
        }

        DiscordNotificationService notificationService = new DiscordNotificationService(jda, discordConfig);

        this.scheduledMessageService = new ScheduledMessageService(
                notificationService, scheduledMessageConfig, context.getExecutor());
        scheduledMessageService.init();

        socketClient.registerCapabilities(
                Capability.builder()
                        .className(SendBotNotificationPayload.class.getName())
                        .namespace(BaseServiceApp.NAMESPACE)
                        .notification(true)
                        .build()
        );
        socketClient.addListener(SendBotNotificationPayload.class, (_, payload) -> {
            if (payload.getMessageId() != null) {
                Message message = scheduledMessageConfig.get().getMessages().get(payload.getMessageId());
                if (message == null) {
                    log.warn("Bot message '{}' not found", payload.getMessageId());
                    return;
                }

                String text = message.getText();
                if (payload.getArgs() != null) {
                    for (var entry : payload.getArgs().entrySet()) {
                        text = text.replace(entry.getKey(), entry.getValue());
                    }
                }

                notificationService.send(message.getChatId(), text);
            } else {
                notificationService.send(payload.getChatId(), payload.getMessage());
            }
        });
    }

    @Override
    public void destroyServices() {
        if (scheduledMessageService != null) {
            scheduledMessageService.destroy();
        }
        if (jda != null) {
            jda.shutdown();
        }
    }
}
