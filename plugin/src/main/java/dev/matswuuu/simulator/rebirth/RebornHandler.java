package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.config.RebirthConfig;
import dev.matswuuu.simulator.rebirth.config.RebirthLevelProperties;
import dev.matswuuu.simulator.util.SoundUtils;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.particle.data.shape.ParticleShape;
import gg.cristalix.wada.component.particle.data.shape.ShapeEffect;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public abstract class RebornHandler<T extends SimulatorPlayer> {

    private final ConfigSupplier<RebirthConfig> rebirthConfig;

    protected RebornHandler(ConfigSupplier<RebirthConfig> rebirthConfig) {
        this.rebirthConfig = rebirthConfig;
    }

    public void onReborn(T simulatorPlayer,
                         RebirthLevelProperties rebirthLevel) {
        RebirthConfig config = rebirthConfig.get();
        Player player = simulatorPlayer.getPlayer();

        int rebirthPoints = 1;
        simulatorPlayer.setRebirthPoints(simulatorPlayer.getRebirthPoints() + rebirthPoints);

        SoundUtils.play(player, config.getOnRebornSound());

        ShapeEffect effect = ParticleShape.LEVEL_UP.create();
        Wada.get().getParticleManager().play(effect, player, player);
    }

}
