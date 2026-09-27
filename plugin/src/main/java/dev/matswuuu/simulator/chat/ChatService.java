package dev.matswuuu.simulator.chat;

import dev.matswuuu.simulator.SimulatorPlugin;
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

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Slf4j
public class ChatService {

    private final List<ChatFormatter> prefixes = List.of(ChatFormatter.VIP_FORMATTER);
    private final List<ChatFormatter> suffixes = List.of();

    private final Plugin plugin;
    private final IChatService chatService;

    public ChatService(ISocketClient socketClient,
                       Plugin plugin,
                       IChatService chatService) {
        this.plugin = plugin;
        this.chatService = chatService;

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
        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.broadcast(message));
    }

}
