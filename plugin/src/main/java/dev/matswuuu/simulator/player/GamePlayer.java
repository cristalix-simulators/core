package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.world.CustomWorldHolder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

public interface GamePlayer extends CustomWorldHolder, VisualViewer {

    UUID getId();

    default Player getPlayer() {
        return Bukkit.getPlayer(getId());
    }

}
