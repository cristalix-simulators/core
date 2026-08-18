package dev.matswuuu.simulator.wada;

import dev.matswuuu.simulator.AppModule;
import dev.matswuuu.wada.WadaAddons;
import gg.cristalix.wada.Wada;
import org.bukkit.plugin.Plugin;

public class WadaModule implements AppModule {

    private final Plugin plugin;
    private final boolean enableAddons;

    public WadaModule(Plugin plugin, boolean enableAddons) {
        this.plugin = plugin;
        this.enableAddons = enableAddons;
    }

    @Override
    public void init() {
        Wada wada = Wada.initialize(plugin);
        wada.getModLoader().loadModsFromFolder(true);
        if (enableAddons) {
            WadaAddons.initialize(wada);
        }
    }

}
