package dev.matswuuu.simulator.chat.config;

import dev.matswuuu.config.wada.color.ColorDeserializer;
import gg.cristalix.wada.color.Color;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatConfigValidationTest {

    private static Set<String> validate(String json) {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            return factory.getValidator().validate(read(json)).stream()
                    .map(ConstraintViolation::getPropertyPath)
                    .map(Object::toString)
                    .collect(Collectors.toSet());
        }
    }

    private static ChatConfig read(String json) {
        JsonMapper mapper = JsonMapper.builder()
                .addModule(new SimpleModule()
                        .addDeserializer(Color.class, new ColorDeserializer()))
                .build();
        return mapper.readValue(json, ChatConfig.class);
    }

    @Test
    @DisplayName("a message without an id is rejected")
    void messageWithoutIdIsRejected() {
        // given
        String json = """
                {
                  "joinMessage": {
                    "type": "notification",
                    "text": "Добро пожаловать",
                    "color": "#FFFFFF"
                  }
                }
                """;

        // when / then
        assertTrue(validate(json).stream().anyMatch(path -> path.endsWith("id")), validate(json).toString());
    }

    @Test
    @DisplayName("a notification message without a color is rejected")
    void notificationWithoutColorIsRejected() {
        // given
        String json = """
                {
                  "joinMessage": {
                    "type": "notification",
                    "id": "welcome",
                    "text": "Добро пожаловать"
                  }
                }
                """;

        // when / then
        assertTrue(validate(json).stream().anyMatch(path -> path.endsWith("color")), validate(json).toString());
    }

    @Test
    @DisplayName("a chat message without text is rejected")
    void chatMessageWithoutTextIsRejected() {
        // given
        String json = """
                {
                  "joinMessage": {
                    "type": "chat",
                    "id": "join"
                  }
                }
                """;

        // when / then
        assertTrue(validate(json).stream().anyMatch(path -> path.endsWith("text")), validate(json).toString());
    }

    @Test
    @DisplayName("an explicitly null times value is rejected instead of silently nulling the field")
    void explicitlyNullTimesIsRejected() {
        // given
        String json = """
                {
                  "joinMessage": {
                    "type": "notification",
                    "id": "welcome",
                    "text": "Добро пожаловать",
                    "color": "#FFFFFF",
                    "times": null
                  }
                }
                """;

        // when / then
        assertTrue(validate(json).stream().anyMatch(path -> path.endsWith("times")), validate(json).toString());
    }

    @Test
    @DisplayName("an explicitly null zone value is rejected instead of silently nulling the field")
    void explicitlyNullZoneIsRejected() {
        // given
        String json = """
                {
                  "joinMessage": {
                    "type": "notification",
                    "id": "welcome",
                    "text": "Добро пожаловать",
                    "color": "#FFFFFF",
                    "zone": null
                  }
                }
                """;

        // when / then
        assertTrue(validate(json).stream().anyMatch(path -> path.endsWith("zone")), validate(json).toString());
    }

    @Test
    @DisplayName("a scheduled message without times is accepted because scheduling is optional")
    void scheduledMessageWithoutTimesIsAccepted() {
        // given
        String json = """
                {
                  "scheduledMessages": [
                    {
                      "type": "notification",
                      "id": "restart",
                      "text": "Скоро рестарт",
                      "color": "RED"
                    }
                  ]
                }
                """;

        // when / then
        assertTrue(validate(json).isEmpty(), validate(json).toString());
    }

    @Test
    @DisplayName("an explicitly null collection or interval is rejected")
    void explicitlyNullCollectionOrIntervalIsRejected() {
        // given / when / then
        assertTrue(validate("{\"scheduledMessages\": null}").contains("scheduledMessages"),
                "scheduledMessages must stay non null");
        assertTrue(validate("{\"randomMessages\": null}").contains("randomMessages"),
                "randomMessages must stay non null");
        assertTrue(validate("{\"randomMessageInterval\": null}").contains("randomMessageInterval"),
                "randomMessageInterval must stay non null");
    }

    @Test
    @DisplayName("a config relying on the defaults produces no violations")
    void configWithDefaultsHasNoViolations() {
        // given / when / then
        assertTrue(validate("{}").isEmpty(), validate("{}").toString());
    }

    @Test
    @DisplayName("a fully populated config produces no violations")
    void fullyPopulatedConfigHasNoViolations() {        // given
        String json = """
                {
                  "joinMessage": {
                    "type": "chat",
                    "id": "join",
                    "text": "[{\\"text\\":\\"Добро пожаловать\\",\\"color\\":\\"green\\"}]"
                  },
                  "scheduledMessages": [
                    {
                      "type": "notification",
                      "id": "restart",
                      "text": "Скоро рестарт",
                      "color": "RED",
                      "times": ["18:00"],
                      "zone": "Europe/Moscow"
                    }
                  ],
                  "randomMessages": [
                    {
                      "type": "notification",
                      "id": "tip",
                      "text": "Совет",
                      "color": "#FFFFFF"
                    }
                  ],
                  "randomMessageInterval": "PT7M"
                }
                """;

        // when / then
        assertTrue(validate(json).isEmpty(), validate(json).toString());
    }

}
