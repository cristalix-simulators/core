package dev.matswuuu.simulator.chat;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface ChatFormatter {

    ChatFormatter REALM_FORMATTER = (_, metadata) -> {
        int realmId = getInt(metadata.get(ChatConstant.REALM));
        return new ComponentBuilder(new TextComponent(" §8[#%s]".formatted(realmId)))
//                .event(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
//                        TextComponent.fromLegacyText("Перейти на реалм #%s".formatted(realmId))))
//                .event(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/realm " + realmId))
                .create();
    };
    ChatFormatter VIP_FORMATTER = (_, metadata) -> {
        boolean vip = getBoolean(metadata.get(ChatConstant.VIP));
        if (!vip) {
            return new BaseComponent[0];
        } else {
            return new ComponentBuilder(new TextComponent("\uE36A"))
                    .event(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new BaseComponent[]{
                            new TranslatableComponent(SimulatorI18n.of(SimulatorI18n.CHAT_VIP_HOVER))
                    }))
                    .event(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/donate vip"))
                    .create();
        }
    };

    static int getInt(Object value) {
        return value instanceof Number number
                ? number.intValue()
                : value instanceof String string ? Integer.parseInt(string) : 0;
    }

    static boolean getBoolean(Object value) {
        return value instanceof Boolean bool && bool;
    }

    BaseComponent[] format(UUID playerId, Map<String, Object> metadata);

    default CompletableFuture<BaseComponent[]> apply(UUID playerId, Map<String, Object> metadata) {
        return CompletableFuture.completedFuture(format(playerId, metadata));
    }

}
