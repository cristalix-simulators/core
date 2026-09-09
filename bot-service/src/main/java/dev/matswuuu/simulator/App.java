package dev.matswuuu.simulator;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.base.BaseServiceApp;
import dev.matswuuu.simulator.base.ServiceContext;
import dev.matswuuu.simulator.bot.SendBotNotificationPayload;
import dev.matswuuu.simulator.notification.DiscordNotificationConfig;
import dev.matswuuu.simulator.notification.DiscordNotificationService;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;

public class App extends BaseServiceApp {

    private ConfigSupplier<DiscordNotificationConfig> discordConfig;
    private JDA jda;

    @Override
    protected void initServices(ServiceContext context) {
        ISocketClient socketClient = context.getSocketClient();

        initConfigs(configService -> {
            this.discordConfig = configService.registerConfig(DiscordNotificationConfig.class, "simulator.discord");
        });

        try {
            this.jda = JDABuilder.createDefault(discordConfig.get().getToken()).build().awaitReady();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for discord connection", e);
        }

        DiscordNotificationService notificationService = new DiscordNotificationService(jda, discordConfig);

        socketClient.registerCapabilities(
                Capability.builder()
                        .className(SendBotNotificationPayload.class.getName())
                        .namespace(App.NAMESPACE)
                        .notification(true)
                        .build()
        );
        socketClient.addListener(SendBotNotificationPayload.class, (realmId, payload) ->
                notificationService.send(payload.getId(), payload.getMessage()));
    }

    @Override
    protected void destroyServices() {
        if (jda != null) {
            jda.shutdown();
        }
    }
}
