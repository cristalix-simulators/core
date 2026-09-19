package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.config.RebirthLevelProperties;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.particle.data.ParticleEffect;
import gg.cristalix.wada.component.particle.data.preset.PresetTweak;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import gg.cristalix.wada.component.particle.data.shape.ParticleShape;
import gg.cristalix.wada.component.particle.data.shape.ShapeEffect;
import org.bukkit.entity.Player;

public abstract class RebornHandler<T extends SimulatorPlayer> {

    public void onReborn(T simulatorPlayer,
                         RebirthLevelProperties rebirthLevel) {
        Player player = simulatorPlayer.getPlayer();

        int rebirthPoints = 1;
        simulatorPlayer.setRebirthPoints(simulatorPlayer.getRebirthPoints() + rebirthPoints);

        ShapeEffect effect = ParticleShape.LEVEL_UP.create();
        Wada.get().getParticleManager().play(effect, player, player);
    }

}
