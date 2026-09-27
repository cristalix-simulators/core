package dev.matswuuu.simulator.chat;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.chat.ComponentSerializer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins the component shapes the network payload path accepts, so the shared parsing in
 * {@link ChatComponents} cannot drift between the gson and jackson adapters.
 */
class BaseComponentAdapterTest {

    private static final BaseComponentAdapter ADAPTER = new BaseComponentAdapter();
    private static final BaseComponentAdapter.ArrayAdapter ARRAY_ADAPTER = new BaseComponentAdapter.ArrayAdapter();

    private static JsonElement json(String raw) {
        return JsonParser.parseString(raw);
    }

    private static BaseComponent single(String raw) {
        return ADAPTER.deserialize(json(raw), BaseComponent.class, null);
    }

    private static BaseComponent[] array(String raw) {
        return ARRAY_ADAPTER.deserialize(json(raw), BaseComponent[].class, null);
    }

    private static String textOf(BaseComponent component) {
        return assertInstanceOf(TextComponent.class, component).getText();
    }

    @Test
    @DisplayName("a component object resolves to a text component")
    void componentObjectResolvesToTextComponent() {
        // given / when
        BaseComponent component = single("{\"text\":\"Добро пожаловать\",\"color\":\"green\"}");

        // then
        assertEquals("Добро пожаловать", textOf(component));
        assertEquals(ChatColor.GREEN, component.getColorRaw());
    }

    @Test
    @DisplayName("a component json string resolves to a text component")
    void componentJsonStringResolvesToTextComponent() {
        // given / when
        BaseComponent component = single("\"[{\\\"text\\\":\\\"Добро пожаловать\\\"}]\"");

        // then
        assertEquals("Добро пожаловать", textOf(component));
    }

    @Test
    @DisplayName("a plain string falls back to a literal text component")
    void plainStringFallsBackToLiteralText() {
        // given / when
        BaseComponent component = single("\"Добро пожаловать\"");

        // then
        assertEquals("Добро пожаловать", textOf(component));
    }

    @Test
    @DisplayName("a string holding an empty component array falls back to a literal text component")
    void emptyComponentArrayStringFallsBackToLiteralText() {
        // given / when
        BaseComponent component = single("\"[]\"");

        // then
        assertEquals("[]", textOf(component));
    }

    @Test
    @DisplayName("a malformed component object is rejected instead of rendered as raw json")
    void malformedComponentObjectIsRejected() {
        // given / when / then
        assertThrows(JsonParseException.class, () -> single("{\"bogus\":1}"));
    }

    @Test
    @DisplayName("a malformed component object inside an array is rejected")
    void malformedComponentObjectInArrayIsRejected() {
        // given / when / then
        assertThrows(JsonParseException.class, () -> array("[{\"bogus\":1}]"));
    }

    @Test
    @DisplayName("a bare object where an array is expected is rejected with a clear message")
    void bareObjectWhereArrayExpectedIsRejected() {
        // given / when / then
        JsonParseException failure = assertThrows(JsonParseException.class,
                () -> array("{\"text\":\"Добро\"}"));
        assertTrue(failure.getMessage().contains("array"), failure.getMessage());
    }

    @Test
    @DisplayName("an array of component objects resolves to one component each")
    void arrayOfComponentObjectsResolves() {
        // given / when
        BaseComponent[] components = array("[{\"text\":\"Добро\"},{\"text\":\"пожаловать\"}]");

        // then
        assertEquals(2, components.length);
        assertEquals("Добро", textOf(components[0]));
        assertEquals("пожаловать", textOf(components[1]));
    }

    @Test
    @DisplayName("an array of plain strings resolves through the legacy fallback")
    void arrayOfPlainStringsResolves() {
        // given / when
        BaseComponent[] components = array("[\"§aДобро\",\"пожаловать\"]");

        // then
        assertEquals(2, components.length);
        assertEquals("§aДобро", textOf(components[0]));
        assertEquals("пожаловать", textOf(components[1]));
    }
    @Test
    @DisplayName("a null array element is rejected instead of producing a null component")
    void nullArrayElementIsRejected() {
        // given / when / then
        assertThrows(JsonParseException.class, () -> array("[null,\"пожаловать\"]"));
    }

    @Test
    @DisplayName("null components inside a component json string are dropped")
    void nullComponentsInsideComponentJsonStringAreDropped() {
        // given / when / then
        assertEquals(0, array("\"null\"").length);
        assertEquals(0, array("\"[null]\"").length);
        assertEquals(0, array("\"[null,null]\"").length);
    }

    @Test
    @DisplayName("null components are dropped from a mixed component json string")
    void nullComponentsAreDroppedFromMixedComponentJsonString() {
        // given / when
        BaseComponent[] components = array("\"[{\\\"text\\\":\\\"Добро\\\"},null]\"");

        // then
        assertEquals(1, components.length);
        assertEquals("Добро", textOf(components[0]));
    }

    @Test
    @DisplayName("a component json string resolves to an array of components")
    void componentJsonStringResolvesToArray() {
        // given / when
        BaseComponent[] components = array("\"[{\\\"text\\\":\\\"Добро\\\"},{\\\"text\\\":\\\"пожаловать\\\"}]\"");

        // then
        assertEquals(2, components.length);
        assertEquals("Добро", textOf(components[0]));
    }

    @Test
    @DisplayName("blank text collapses to no components")
    void blankTextCollapsesToNoComponents() {
        // given / when / then
        assertEquals(0, array("\"\"").length);
        assertEquals(0, array("\"   \"").length);
    }

    @Test
    @DisplayName("a component wrapping only extra text is unwrapped to the extra")
    void componentWrappingOnlyExtraTextIsUnwrapped() {
        // given
        TextComponent wrapper = new TextComponent("");
        wrapper.setExtra(List.of(new TextComponent("Добро")));

        // when
        BaseComponent parsed = single(ComponentSerializer.toString(wrapper));

        // then
        assertEquals("Добро", textOf(parsed));
    }

}
