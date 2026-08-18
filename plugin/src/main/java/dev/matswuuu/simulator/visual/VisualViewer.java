package dev.matswuuu.simulator.visual;

import org.bukkit.entity.Player;

import java.util.UUID;

public interface VisualViewer {

    UUID getId();

    Player getPlayer();

    boolean isModsLoaded();

}
