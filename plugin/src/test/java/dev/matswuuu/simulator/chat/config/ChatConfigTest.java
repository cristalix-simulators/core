package dev.matswuuu.simulator.chat.config;

import dev.matswuuu.config.wada.color.ColorDeserializer;
import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.color.palette.Palette;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatConfigTest {

    private static ChatConfig read(String json) {
        JsonMapper mapper = JsonMapper.builder()
                .addModule(new SimpleModule()
                        .addDeserializer(Color.class, new ColorDeserializer()))
                .build();
        return mapper.readValue(json, ChatConfig.class);
    }

    private static ChatMessage readChatMessage(String text) {
        String json = """
                {
                  "joinMessage": {
                    "type": "chat",
                    "id": "join",
                    "text": %s
                  }
                }
                """.formatted(text);
        return assertInstanceOf(ChatMessage.class, read(json).getJoinMessage());
    }

    @Test
    @DisplayName("a chat message resolves to ChatMessage with parsed components")
    void chatMessageResolvesToComponents() {
        // given
        String json = """
                {
                  "joinMessage": {
                    "type": "chat",
                    "id": "join",
                    "text": "[{\\"text\\":\\"Добро пожаловать\\",\\"color\\":\\"green\\",\\"bold\\":true}]"
                  }
                }
                """;

        // when
        AbstractMessage message = read(json).getJoinMessage();

        // then
        ChatMessage chatMessage = assertInstanceOf(ChatMessage.class, message);
        assertEquals("join", chatMessage.getId());
        assertEquals(1, chatMessage.getText().length);
        TextComponent component = assertInstanceOf(TextComponent.class, chatMessage.getText()[0]);
        assertEquals("Добро пожаловать", component.getText());
    }

    @Test
    @DisplayName("a chat message accepts a native array of components")
    void chatMessageAcceptsComponentArray() {
        // given / when
        ChatMessage chatMessage = readChatMessage("""
                [{"text":"Добро пожаловать","color":"green"},{"text":"!"}]""");

        // then
        assertEquals(2, chatMessage.getText().length);
        assertEquals("Добро пожаловать",
                assertInstanceOf(TextComponent.class, chatMessage.getText()[0]).getText());
        assertEquals("!",
                assertInstanceOf(TextComponent.class, chatMessage.getText()[1]).getText());
    }

    @Test
    @DisplayName("a chat message falls back to plain text when the value is not component json")
    void chatMessageFallsBackToPlainText() {
        // given / when
        ChatMessage chatMessage = readChatMessage("\"Добро пожаловать\"");

        // then
        assertEquals(1, chatMessage.getText().length);
        assertEquals("Добро пожаловать",
                assertInstanceOf(TextComponent.class, chatMessage.getText()[0]).getText());
    }

    @Test
    @DisplayName("a chat message keeps legacy section formatting in a plain text body")
    void chatMessageKeepsLegacyFormattingInPlainText() {
        // given / when
        ChatMessage chatMessage = readChatMessage("\"§aДобро пожаловать\"");

        // then
        assertEquals(1, chatMessage.getText().length);
        TextComponent component = assertInstanceOf(TextComponent.class, chatMessage.getText()[0]);
        assertEquals("Добро пожаловать", component.getText());
    }

    @Test
    @DisplayName("a chat message reading an empty component array yields no components")
    void chatMessageReadingEmptyComponentArrayYieldsNoComponents() {
        // given / when / then
        assertEquals(0, readChatMessage("\"[]\"").getText().length);
    }

    @Test
    @DisplayName("a chat message reading null components yields no components")
    void chatMessageReadingNullComponentsYieldsNoComponents() {
        // given / when / then
        assertEquals(0, readChatMessage("\"null\"").getText().length);
        assertEquals(0, readChatMessage("\"[null]\"").getText().length);
        assertEquals(0, readChatMessage("\"[null,null]\"").getText().length);
    }

    @Test
    @DisplayName("a chat message drops null components mixed into a valid array")
    void chatMessageDropsNullComponentsFromMixedArray() {
        // given / when
        ChatMessage chatMessage = readChatMessage("\"[{\\\"text\\\":\\\"Добро\\\"},null]\"");

        // then
        assertEquals(1, chatMessage.getText().length);
        assertEquals("Добро", assertInstanceOf(TextComponent.class, chatMessage.getText()[0]).getText());
    }

    @Test
    @DisplayName("a chat message rejects a null element in a native component array")
    void chatMessageRejectsNullElementInNativeArray() {
        // given / when / then
        assertThrows(RuntimeException.class, () -> readChatMessage("[null]"));
    }

    @Test
    @DisplayName("a chat message rejects a malformed component object in a native array")
    void chatMessageRejectsMalformedComponentObjectInNativeArray() {
        // given / when / then
        assertThrows(RuntimeException.class, () -> readChatMessage("[{\"bogus\":1}]"));
    }

    @Test
    @DisplayName("blank chat text collapses to no components instead of a null component")
    void blankChatTextCollapsesToNoComponents() {
        // given / when / then
        assertEquals(0, readChatMessage("\"\"").getText().length);
        assertEquals(0, readChatMessage("\"   \"").getText().length);
    }

    @Test
    @DisplayName("a notification message resolves to NotificationMessage with text and color")
    void notificationMessageResolvesToTextAndColor() {
        // given
        String json = """
                {
                  "joinMessage": {
                    "type": "notification",
                    "id": "welcome",
                    "text": "Добро пожаловать",
                    "color": "#00FF55"
                  }
                }
                """;

        // when
        AbstractMessage message = read(json).getJoinMessage();

        // then
        NotificationMessage notification = assertInstanceOf(NotificationMessage.class, message);
        assertEquals("welcome", notification.getId());
        assertEquals("Добро пожаловать", notification.getText());
        assertEquals(0.0, notification.getColor().getR(), 1e-6);
        assertEquals(1.0, notification.getColor().getG(), 1e-6);
        assertEquals(1.0 / 3.0, notification.getColor().getB(), 1e-2);
        assertEquals(1.0, notification.getColor().getAlpha(), 1e-6);
    }

    @Test
    @DisplayName("a notification color accepts a palette name")
    void notificationColorAcceptsPaletteName() {
        // given
        String json = """
                {
                  "joinMessage": {
                    "type": "notification",
                    "id": "welcome",
                    "text": "Добро пожаловать",
                    "color": "RED"
                  }
                }
                """;

        // when
        NotificationMessage notification = assertInstanceOf(NotificationMessage.class,
                read(json).getJoinMessage());

        // then
        assertEquals(Palette.RED, notification.getColor());
    }

    @Test
    @DisplayName("scheduled messages keep their times and zone")
    void scheduledMessagesKeepTimesAndZone() {
        // given
        String json = """
                {
                  "scheduledMessages": [
                    {
                      "type": "notification",
                      "id": "restart",
                      "text": "Скоро рестарт",
                      "color": "RED",
                      "times": ["18:00", "23:30"],
                      "zone": "Europe/Kaliningrad"
                    }
                  ]
                }
                """;

        // when
        Set<AbstractMessage> messages = read(json).getScheduledMessages();

        // then
        assertEquals(1, messages.size());
        NotificationMessage notification = assertInstanceOf(NotificationMessage.class, messages.iterator().next());
        assertEquals(Set.of(LocalTime.of(18, 0), LocalTime.of(23, 30)), notification.getTimes());
        assertEquals(ZoneId.of("Europe/Kaliningrad"), notification.getZone());
    }

    @Test
    @DisplayName("a message without times falls back to the default zone and no times")
    void messageWithoutTimesUsesDefaults() {
        // given
        String json = """
                {
                  "randomMessages": [
                    {
                      "type": "notification",
                      "id": "tip",
                      "text": "Совет",
                      "color": "#FFFFFF"
                    }
                  ]
                }
                """;

        // when
        NotificationMessage notification = assertInstanceOf(NotificationMessage.class,
                read(json).getRandomMessages().iterator().next());

        // then
        assertTrue(notification.getTimes().isEmpty());
        assertEquals(ZoneId.of("Europe/Moscow"), notification.getZone());
    }

    @Test
    @DisplayName("the random message interval is read and defaults when absent")
    void randomMessageIntervalIsReadAndDefaults() {
        // given
        String withInterval = """
                {
                  "randomMessageInterval": "PT7M"
                }
                """;

        // when / then
        assertEquals(Duration.ofMinutes(7), read(withInterval).getRandomMessageInterval());
        assertEquals(Duration.ofMinutes(10), read("{}").getRandomMessageInterval());
    }

    @Test
    @DisplayName("an unknown type discriminator is rejected with the known ids")
    void unknownTypeDiscriminatorIsRejected() {
        // given
        String json = """
                {
                  "joinMessage": {
                    "type": "bogus",
                    "id": "join",
                    "text": "Добро пожаловать"
                  }
                }
                """;

        // when / then
        RuntimeException failure = org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class,
                () -> read(json));
        assertTrue(failure.getMessage().contains("bogus"), failure.getMessage());
    }

    @Test
    @DisplayName("a chat message round trips through serialization with its type intact")
    void chatMessageRoundTripsThroughSerialization() {
        // given
        JsonMapper mapper = JsonMapper.builder()
                .addModule(new SimpleModule()
                        .addDeserializer(Color.class, new ColorDeserializer()))
                .build();
        String json = """
                {
                  "joinMessage": {
                    "type": "chat",
                    "id": "join",
                    "text": "[{\\"text\\":\\"Добро пожаловать\\",\\"color\\":\\"green\\"}]"
                  }
                }
                """;

        // when
        ChatConfig config = mapper.readValue(json, ChatConfig.class);
        ChatConfig reparsed = mapper.readValue(mapper.writeValueAsString(config), ChatConfig.class);

        // then
        ChatMessage message = assertInstanceOf(ChatMessage.class, reparsed.getJoinMessage());
        assertEquals("join", message.getId());
        assertEquals(1, message.getText().length);
        BaseComponent component = message.getText()[0];
        assertEquals("Добро пожаловать", assertInstanceOf(TextComponent.class, component).getText());
    }

}
