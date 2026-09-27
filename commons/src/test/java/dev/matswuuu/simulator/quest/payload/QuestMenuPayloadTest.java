package dev.matswuuu.simulator.quest.payload;

import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class QuestMenuPayloadTest {

    private static TextureDisplay texture(String path) {
        TextureDisplay display = new TextureDisplay();
        display.setPath(path);
        return display;
    }

    @Test
    void questData_carriesNodeSettings() {
        NodeSettings node = new NodeSettings(
                new double[]{100.0, 200.0},
                new double[]{0.0, 90.0, 0.0},
                texture("textures/quest/moon.png"),
                texture("frames/locked.png"),
                texture("frames/excluded.png"),
                texture("frames/available.png"),
                texture("frames/affordable.png"),
                texture("frames/unlocked.png"),
                0xFF1A1A1A, 0xFF2A2A2A, 0xFF101010, 0x80404040
        );

        QuestMenuPayload.QuestData data = new QuestMenuPayload.QuestData(
                "moon-1",
                "Лунный патруль",
                Collections.emptyList(),
                Collections.emptyList(),
                Collections.emptyList(),
                node
        );

        assertEquals("Лунный патруль", data.getDisplayName());
        assertArrayEquals(new double[]{100.0, 200.0}, data.getNodeSettings().getPos());
        assertArrayEquals(new double[]{0.0, 90.0, 0.0}, data.getNodeSettings().getRotation());
        assertEquals("textures/quest/moon.png", data.getNodeSettings().getTexture().getPath());
        assertEquals("frames/locked.png", data.getNodeSettings().getLocked().getPath());
        assertEquals("frames/unlocked.png", data.getNodeSettings().getUnlocked().getPath());

        assertEquals(Integer.valueOf(0xFF1A1A1A), data.getNodeSettings().getDefaultColor());
        assertEquals(Integer.valueOf(0xFF2A2A2A), data.getNodeSettings().getHoverColor());
        assertEquals(Integer.valueOf(0xFF101010), data.getNodeSettings().getActiveColor());
        assertEquals(Integer.valueOf(0x80404040), data.getNodeSettings().getNonActiveColor());
    }

    @Test
    void menuSettings_carriesBackgroundLinksAndZoom() {
        MenuSettings.LinkColors links = new MenuSettings.LinkColors(
                0x9E808080, 0x9E1A1A1A, 0xFFFFFFFF, 0xFFFFFFFF,
                0xFFFFFFFF, 0xFFFFFFFF, 0x9E000000, 0x9E000000);

        MenuSettings settings = new MenuSettings(
                texture("textures/quest/bg.png"), "FILL", 0.25, 1920, 1080,
                Collections.singletonList("textures/quest/decor.png"), 18, 1, true,
                links, 0.1, 1.4,
                new MenuSettings.QuestList(0xFF3B6FE0, 1.15));

        assertEquals("textures/quest/bg.png", settings.getBackgroundTexture().getPath());
        assertEquals("FILL", settings.getBackgroundMode());
        assertEquals(0.25, settings.getBackgroundParallax(), 1e-9);
        assertEquals(Collections.singletonList("textures/quest/decor.png"), settings.getDecorTextures());
        assertEquals(Integer.valueOf(0x9E808080), settings.getLinkColors().getLockedFill());
        assertNull(new MenuSettings.LinkColors().getLockedFill());
        assertEquals(0.1, settings.getMinScale(), 1e-9);
        assertEquals(1.4, settings.getMaxScale(), 1e-9);
        assertEquals(Integer.valueOf(0xFF3B6FE0), settings.getList().getSelectedColor());
        assertEquals(1.15, settings.getList().getSelectedScale(), 1e-9);
    }

    @Test
    void menuSettings_listDefaultsAreNullSafe() {
        MenuSettings settings = new MenuSettings(
                null, null, 0, 0, 0, null, 0, 0, false, null, 0, 0, null);

        assertNull(settings.getList());
    }

    @Test
    void payload_carriesMenuSettings() {
        QuestMenuPayload payload = new QuestMenuPayload(
                Collections.emptyList(), new MenuSettings());
        assertNotNull(payload.getSettings());
    }

    @Test
    void questData_noArgsSupportsSetters() {
        NodeSettings node = new NodeSettings();
        node.setRotation(new double[]{0.0, 0.0, 0.0});
        node.setTexture(texture("textures/quest/sun.png"));

        QuestMenuPayload.QuestData data = new QuestMenuPayload.QuestData();
        data.setNodeSettings(node);

        assertArrayEquals(new double[]{0.0, 0.0, 0.0}, data.getNodeSettings().getRotation());
        assertEquals("textures/quest/sun.png", data.getNodeSettings().getTexture().getPath());
        assertNull(data.getNodeSettings().getDefaultColor());
        assertNull(data.getDisplayName());
    }
}
