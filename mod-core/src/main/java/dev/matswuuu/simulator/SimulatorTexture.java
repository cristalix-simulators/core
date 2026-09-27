package dev.matswuuu.simulator;

import dev.xdark.clientapi.resource.ResourceLocation;
import dev.xdark.clientapi.texture.RenderEngine;
import dev.xdark.clientapi.texture.Texture;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.Image;
import lombok.experimental.UtilityClass;

import java.util.HashSet;
import java.util.Set;

@UtilityClass
public class SimulatorTexture {

    private final Set<ResourceLocation> TEXTURES = new HashSet<>();

    public final String BASE = "simulator:textures/";
    public final ResourceLocation WORLD_BIND = register(BASE + "hotbar/hotbar_swap.png");
    public final ResourceLocation INVENTORY_BIND = register(BASE + "hotbar/hotbar_bag.png");
    public final ResourceLocation INVENTORY_PROFILE = register(BASE + "menu/menu_profile.png");
    public final ResourceLocation INVENTORY_PET = register(BASE + "menu/menu_pet.png");
    public final ResourceLocation INVENTORY_AURA = register(BASE + "menu/menu_aura.png");
    public final ResourceLocation INVENTORY_OTHER = register(BASE + "menu/menu_other.png");
    public final ResourceLocation INVENTORY_BATTLE_PASS = register(BASE + "menu/battlepass.png");
    public final ResourceLocation INVENTORY_NOTIFICATIONS = register(BASE + "menu/menu_notify.png");
    public final ResourceLocation INVENTORY_SETTINGS = register(BASE + "menu/menu_settings.png");
    public final ResourceLocation BAN = register(BASE + "cases/ban.png");
    public final ResourceLocation SPIN = register(BASE + "cases/spin.png");
    public final ResourceLocation LOCK = register(BASE + "menu/lock.png");
    public final ResourceLocation BACKGROUND_0 = register(BASE + "menu/background/0.png");
    public final ResourceLocation BACKGROUND_1 = register(BASE + "menu/background/1.png");
    public final ResourceLocation BACKGROUND_2 = register(BASE + "menu/background/2.png");
    public final ResourceLocation BACKGROUND_3 = register(BASE + "menu/background/3.png");

    static {
        Enginex.getClientApi().resourceManager().registerReloadListener(resourceManager -> reload());
    }

    public ResourceLocation register(String texture) {
        ResourceLocation location = ResourceLocation.of(texture);
        TEXTURES.add(location);
        return location;
    }

    private void reload(ResourceLocation location) {
        if (location.getNamespace().equals("storage")) {
            return;
        }

        Enginex.getMinecraft().execute(() -> {
            RenderEngine renderEngine = Enginex.getClientApi().renderEngine();
            Texture texture = renderEngine.getTexture(location);
            if (texture != null) {
                renderEngine.deleteTexture(location);
            }

            Texture newTexture = renderEngine.newSimpleTexture(location);
            renderEngine.loadTexture(location, newTexture);
        });
    }

    public void reload() {
        TEXTURES.forEach(SimulatorTexture::reload);
    }

    public Image image(ResourceLocation location) {
        reload(location);
        return new Image(location);
    }

    public void setTexture(Image image, String texture) {
        if (texture.startsWith("http")) {
            String path = "storage:" + texture;
            Enginex.getMinecraft().execute(() ->
                    Enginex.getTextureManager().loadDynamicTextureFromUrl(texture, path).thenAccept(image::setTexture)
            );
        } else {
            image.setTexture(texture);
        }
    }

    /**
     * Resolves a texture path to a bindable location, starting the dynamic load
     * for remote textures. Use when the texture is drawn through a raw
     * {@link dev.xdark.clientapi.texture.RenderEngine#bindTexture(ResourceLocation)}
     * call instead of an {@link Image}.
     *
     * @param texture texture path, or {@code null}/empty when unset
     * @return the location to bind, or {@code null} when {@code texture} is unset
     */
    public ResourceLocation resolve(String texture) {
        if (texture == null || texture.isEmpty()) {
            return null;
        }
        if (texture.startsWith("http")) {
            String path = "storage:" + texture;
            Enginex.getMinecraft().execute(() ->
                    Enginex.getTextureManager().loadDynamicTextureFromUrl(texture, path)
            );
            return ResourceLocation.of(path);
        }
        return ResourceLocation.of(texture);
    }

}
