package dev.matswuuu.simulator.event.block;

import dev.matswuuu.simulator.world.CustomBlockData;
import lombok.Data;
import lombok.EqualsAndHashCode;
import net.minecraft.server.v1_12_R1.BlockPosition;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerEvent;

@EqualsAndHashCode(callSuper = true)
@Data
public class FakeBlockBreakEvent extends PlayerEvent implements Cancellable {

    public static final HandlerList handlers = new HandlerList();

    private final BlockPosition position;
    private final CustomBlockData blockData;
    private boolean cancelled;

    public FakeBlockBreakEvent(Player who, BlockPosition position, CustomBlockData blockData) {
        super(who);
        this.position = position;
        this.blockData = blockData;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

}
