package dev.matswuuu.simulator.util;

import dev.matswuuu.config.wada.sound.SoundProperties;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.soundplayer.data.Sound;
import lombok.experimental.UtilityClass;
import org.bukkit.entity.Player;

import java.util.concurrent.TimeUnit;

@UtilityClass
public class SoundUtils {

    public void play(Player player, SoundProperties soundProperties) {
        if (soundProperties == null) return;

        CooldownUtils.execute(soundProperties.getUrl(), () -> {
            Sound sound = soundProperties.create(player.getLocation());
            Wada.get().getSoundPlayer().play(sound, player);
        }, 100, TimeUnit.MILLISECONDS);
    }

}
