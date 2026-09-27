package dev.matswuuu.simulator.chat;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.chat.config.AbstractMessage;
import dev.matswuuu.simulator.chat.config.ChatConfig;
import dev.matswuuu.simulator.chat.config.ChatMessage;
import dev.matswuuu.simulator.chat.config.NotificationMessage;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.multichat.IMultiChatManager;
import gg.cristalix.wada.component.multichat.data.ChatData;
import lombok.extern.slf4j.Slf4j;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import ru.cristalix.core.GlobalSerializers;
import ru.cristalix.core.chat.ChatContext;
import ru.cristalix.core.chat.IChatService;
import ru.cristalix.core.chat.IChatView;
import ru.cristalix.core.formatting.Formatting;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.realm.RealmId;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Slf4j
public class ChatService {

    /**
     * How often {@link #checkMessages()} runs. 600 ticks is 30s at 20 TPS. The period has to
     * stay under 60s so every matching minute of a scheduled message contains at least one
     * check, which holds for any server running at 10 TPS or above. Below that, minutes are
     * skipped and the matching message is silently missed.
     */
    public static final long CHECK_INTERVAL_TICKS = 600L;

    private final List<ChatFormatter> prefixes = List.of(ChatFormatter.VIP_FORMATTER);
    private final List<ChatFormatter> suffixes = List.of();

    private final Plugin plugin;
    private final IChatService chatService;
    private final ConfigSupplier<ChatConfig> chatConfig;
    private final ChatSchedule schedule = new ChatSchedule();

    public ChatService(ISocketClient socketClient,
                       Plugin plugin,
                       IChatService chatService,
                       ConfigSupplier<ChatConfig> chatConfig) {
        this.plugin = plugin;
        this.chatService = chatService;
        this.chatConfig = chatConfig;

        GlobalSerializers.configure(builder -> {
            builder.registerTypeAdapter(BaseComponent.class, new BaseComponentAdapter());
            builder.registerTypeAdapter(BaseComponent[].class, new BaseComponentAdapter.ArrayAdapter());
        });

        socketClient.registerCapabilities(
                Capability.builder()
                        .className(PlayerSendChatMessagePayload.class.getName())
                        .namespace(SimulatorPlugin.NAMESPACE)
                        .notification(true)
                        .build()
        );
        socketClient.registerCapabilities(
                Capability.builder()
                        .className(AlertPayload.class.getName())
                        .namespace(SimulatorPlugin.NAMESPACE)
                        .notification(true)
                        .build()
        );
        socketClient.addListener(PlayerSendChatMessagePayload.class, this::handleChatMessage);
        socketClient.addListener(AlertPayload.class, this::handleAlert);
    }

    private CompletableFuture<BaseComponent> apply(List<ChatFormatter> formatters,
                                                   UUID playerId,
                                                   Map<String, Object> metadata) {
        if (formatters.isEmpty()) {
            return CompletableFuture.completedFuture(new TextComponent(""));
        }

        CompletableFuture<BaseComponent> future = formatters.getFirst()
                .apply(playerId, metadata)
                .thenApply(Formatting::join);

        for (int i = 1; i < formatters.size(); i++) {
            ChatFormatter formatter = formatters.get(i);
            future = future.thenCompose(_ ->
                    formatter.apply(playerId, metadata).thenApply(Formatting::join));
        }
        return future;
    }

    public void onMessageReceived(PlayerSendChatMessagePayload event) {
        UUID playerId = event.getPlayerId();
        boolean multiChat = isMultiChat();

        formatMessage(event).thenAccept(v -> {
            if (v.length == 0) {
                return;
            }
            if (multiChat) {
                UUID chatId = getChatId(event, true);
                var chatPlayers = getChatPlayers(chatId, true);

                IMultiChatManager chatManager = Wada.get().getMultiChatManager();
                chatManager.sendChatMessage(chatId, v, chatPlayers);
            } else {
                broadcast(v);
            }
        }).exceptionally(e -> {
            log.error("Failed to render chat message from {}", playerId, e);
            return null;
        });
    }

    public CompletableFuture<BaseComponent[]> formatMessage(PlayerSendChatMessagePayload event) {
        String json = event.getJson();
        if (json != null) {
            try {
                return CompletableFuture.completedFuture(ChatComponents.parse(json));
            } catch (RuntimeException e) {
                return CompletableFuture.failedFuture(e);
            }
        }

        UUID playerId = event.getPlayerId();
        Map<String, Object> metadata = event.getMetadata() == null ? Map.of() : event.getMetadata();
        String legacy = ChatColor.stripColor(event.getMessage());
        if (legacy == null || legacy.isEmpty()) {
            return CompletableFuture.completedFuture(new BaseComponent[0]);
        }

        boolean multiChat = isMultiChat();
        UUID chatId = getChatId(event, multiChat);
        var chatPlayers = getChatPlayers(chatId, multiChat);

        IChatView chatView = chatService.getChatView(playerId);
        boolean global = legacy.charAt(0) == '!';

        Set<UUID> recipients = chatPlayers.stream()
                .map(Entity::getUniqueId)
                .collect(Collectors.toSet());
        ChatContext context = new ChatContext(legacy, global, recipients);

        ComponentBuilder builder = new ComponentBuilder(new TextComponent());
        return apply(prefixes, playerId, metadata)
                .thenAccept(builder::append)
                .thenRun(() -> builder.append(new TextComponent(" ")))
                .thenCompose(_ ->
                        chatView.getFormattedComponent(playerId, context)
                                .thenApply(builder::append)
                                .thenCompose(_ -> apply(suffixes, playerId, metadata).thenAccept(builder::append))
                                .thenAccept(_ -> builder.append(TextComponent.fromLegacyText("§7 » ")))
                                .thenCompose(_ -> {
                                    String rawMessage = global ? legacy.substring(1) : legacy;
                                    return chatView.format(playerId, rawMessage)
                                            .thenApply(formattedMessage -> builder.append(formattedMessage).create());
                                }));
    }

    private boolean isMultiChat() {
        List<ChatData> chats = Wada.get().getMultiChatManager().getAllChats();
        return chats.size() > 1;
    }

    private UUID getChatId(PlayerSendChatMessagePayload event,
                           boolean multiChat) {
        IMultiChatManager chatManager = Wada.get().getMultiChatManager();
        if (!multiChat) {
            return null;
        }
        if (event.getChatId() == null || chatManager.getChatById(event.getChatId()) == null) {
            return chatManager.getGlobalChat().getChatId();
        }
        return event.getChatId();
    }

    private Collection<? extends Player> getChatPlayers(UUID chatId,
                                                        boolean multiChat) {
        IMultiChatManager chatManager = Wada.get().getMultiChatManager();
        return multiChat ? chatManager.getChatPlayers(chatId) : Bukkit.getOnlinePlayers();
    }

    private void handleChatMessage(RealmId realmId, PlayerSendChatMessagePayload payload) {
        onMessageReceived(payload);
        log.debug("Broadcast chat message. playerId={}, realmId={}", payload.getPlayerId(), realmId);
    }

    private void handleAlert(RealmId realmId, AlertPayload payload) {
        BaseComponent[] message = payload.getMessage();
        if (message == null) {
            return;
        }
        BaseComponent[] prefix = TextComponent.fromLegacyText("[ВНИМАНИЕ]");
        BaseComponent[] combined = new BaseComponent[prefix.length + message.length];
        System.arraycopy(prefix, 0, combined, 0, prefix.length);
        System.arraycopy(message, 0, combined, prefix.length, message.length);
        broadcast(combined);
    }

    private void broadcast(BaseComponent[] message) {
        if (message == null || message.length == 0) {
            return;
        }
        if (Bukkit.isPrimaryThread()) {
            Bukkit.broadcast(message);
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.broadcast(message));
    }

    /**
     * Sends the configured join message to a single player. A chat message goes to that player
     * only, a notification message goes to that player with the configured vignette colour.
     * Called once the client mod has loaded so a notification is not dropped. Main thread only.
     */
    public void sendJoinMessage(SimulatorPlayer simulatorPlayer) {
        AbstractMessage message = chatConfig.get().getJoinMessage();
        if (message == null) {
            return;
        }
        deliver(message, List.of(simulatorPlayer));
    }

    /**
     * Sends every scheduled and random message that is due right now. The config is read on
     * every call, so a reload applies within one check and no config value is cached.
     *
     * <p>Main thread only, driven by a repeating task. The schedule state is not thread safe.
     */
    public void checkMessages() {
        try {
            ChatConfig config = chatConfig.get();
            for (AbstractMessage message : schedule.dueScheduledMessages(config, ZonedDateTime::now)) {
                deliver(message, null);
            }
            schedule.dueRandomMessage(config, System.nanoTime())
                    .ifPresent(message -> deliver(message, null));
        } catch (RuntimeException e) {
            // an escaping throw would make bukkit cancel the repeating task for good
            log.error("Scheduled chat check failed.", e);
        }
    }

    /**
     * @param targets the players to send to, or {@code null} to send to everyone online
     */
    private void deliver(AbstractMessage message, Collection<SimulatorPlayer> targets) {
        if (message instanceof ChatMessage chatMessage) {
            deliverChat(chatMessage, targets);
            return;
        }
        if (message instanceof NotificationMessage notification) {
            for (SimulatorPlayer target : notificationTargets(targets)) {
                try {
                    NotificationService.sendWithVignette(target, notification.getColor(), notification.getText());
                } catch (RuntimeException e) {
                    log.error("Failed to send a notification to a player. messageId={}, playerId={}",
                            message.getId(), target.getId(), e);
                }
            }
            return;
        }
        logUnsupported(message);
    }

    private void deliverChat(ChatMessage message, Collection<SimulatorPlayer> targets) {
        BaseComponent[] text = message.getText();
        if (text == null || text.length == 0) {
            return;
        }
        if (targets == null) {
            broadcast(text);
            return;
        }
        for (SimulatorPlayer target : targets) {
            Player player = target.getPlayer();
            if (player == null) {
                log.debug("Skipping a chat message for a player that left. messageId={}", message.getId());
                continue;
            }
            player.sendMessage(text);
        }
    }

    private Collection<SimulatorPlayer> notificationTargets(Collection<SimulatorPlayer> targets) {
        if (targets != null) {
            return targets;
        }
        List<SimulatorPlayer> online = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            if (simulatorPlayer != null && simulatorPlayer.isModsLoaded()) {
                online.add(simulatorPlayer);
            }
        }
        return online;
    }

    private void logUnsupported(AbstractMessage message) {
        log.warn("Skipping a message of an unsupported type. type={}, messageId={}",
                message.getClass().getSimpleName(), message.getId());
    }

}
