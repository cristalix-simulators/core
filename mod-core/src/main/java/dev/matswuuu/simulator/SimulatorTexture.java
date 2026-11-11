package dev.matswuuu.simulator;

import dev.matswuuu.message.LoggerUtils;
import dev.xdark.clientapi.resource.ResourceLocation;
import dev.xdark.clientapi.texture.RenderEngine;
import dev.xdark.clientapi.texture.Texture;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.Image;
import lombok.experimental.UtilityClass;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

@UtilityClass
public class SimulatorTexture {

    private final Set<ResourceLocation> TEXTURES = new HashSet<>();
    private final Map<String, List<Consumer<ResourceLocation>>> LOADING = new ConcurrentHashMap<>();
    private final Set<String> LOADED = ConcurrentHashMap.newKeySet();

    public final String BASE = "simulator:textures/";
    public final ResourceLocation WORLD_BIND = register(BASE + "hotbar/hotbar_swap.png");
    public final ResourceLocation INVENTORY_BIND = register(BASE + "hotbar/hotbar_bag.png");
    public final ResourceLocation INVENTORY_PROFILE = register(BASE + "menu/menu_profile.png");
    public final ResourceLocation INVENTORY_PET = register(BASE + "menu/menu_pet.png");
    public final ResourceLocation INVENTORY_AURA = register(BASE + "menu/menu_aura.png");
    public final ResourceLocation INVENTORY_OTHER = register(BASE + "menu/menu_other.png");
    public final ResourceLocation INVENTORY_BATTLE_PASS = register(BASE + "menu/battlepass.png");
    public final ResourceLocation INVENTORY_RANK = register(BASE + "menu/rank.png");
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
        loadRemote(texture, image::setTexture);
    }

    /**
     * Resolves a texture path into a location the render engine can bind. A remote
     * ({@code http}) path is registered as {@code storage:<url>} and downloaded in the
     * background; the location comes back right away, so a caller may bind it before the
     * download finishes and the texture shows up as soon as it lands. Anything else is a
     * plain resource path and resolves immediately, silently.
     *
     * <p>Unlike {@link #loadRemote(String, Consumer)} nothing is deferred to a callback
     * and no chat line is sent: this is for the paths a renderer binds on every frame.
     *
     * @param texture texture path, local or remote
     * @return the location, or {@code null} when there is no path to resolve
     */
    public ResourceLocation resolve(String texture) {
        if (texture == null || texture.isEmpty()) {
            return null;
        }
        if (!texture.startsWith("http")) {
            return ResourceLocation.of(texture);
        }

        String path = "storage:" + texture;
        ResourceLocation location = register(path);
        Enginex.getMinecraft().execute(() ->
                Enginex.getTextureManager().loadDynamicTextureFromUrl(texture, path)
        );
        return location;
    }

    /**
     * Resolves a texture path to a bindable location, downloading it first when it
     * points at storage. A storage path is a remote URL, registered under
     * {@code storage:<url>} and handed to {@code onLoaded} only once the download
     * completes, so a caller never binds a location the render engine does not know
     * yet. Anything else is not storage and resolves immediately.
     *
     * @param texture texture path; {@code null}/empty invokes nothing
     * @param onLoaded receives the location
     */
    public void loadRemote(String texture,
                           int frames,
                           int fps,
                           Consumer<ResourceLocation> onLoaded) {
        if (texture == null || texture.isEmpty()) {
            onLoaded.accept(null);
            return;
        }

        if (!texture.startsWith("http")) {
            LoggerUtils.debug("Texture '%s' is not remote, using it directly", texture);
            onLoaded.accept(ResourceLocation.of(texture));
            return;
        }

        String path = "storage:" + texture;
        if (LOADED.contains(texture)) {
            onLoaded.accept(ResourceLocation.of(path));
            LoggerUtils.debug("Skipping already loaded texture '%s'", texture);
            return;
        }

        if (LOADING.containsKey(texture)) {
            LOADING.get(texture).add(onLoaded);
            LoggerUtils.debug("Added load listener for '%s'", texture);
            return;
        }

        List<Consumer<ResourceLocation>> listeners = new ArrayList<>();
        listeners.add(onLoaded);
        LOADING.put(texture, listeners);

        Enginex.getMinecraft().execute(() -> {
            LoggerUtils.debug("Loading texture %s", texture);

            CompletableFuture<ResourceLocation> future = frames > 0 && fps > 0
                    ? Enginex.getTextureManager().loadAnimatedDynamicTextureFromUrl(texture, path, frames, fps)
                    : Enginex.getTextureManager().loadDynamicTextureFromUrl(texture, path);
            future.thenAccept(location -> {
                List<Consumer<ResourceLocation>> toCall = LOADING.remove(texture);
                toCall.forEach(listener -> listener.accept(location));
                LOADED.add(texture);
            });
        });
    }

    public void loadRemote(String texture, Consumer<ResourceLocation> onLoaded) {
        loadRemote(texture, 0, 0, onLoaded);
    }

}
