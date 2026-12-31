package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.event.block.FakeBlockBreakEvent;
import dev.matswuuu.simulator.util.PlayerUtils;
import dev.matswuuu.simulator.util.WorldUtils;
import dev.matswuuu.simulator.world.CustomBlockData;
import net.minecraft.server.v1_12_R1.*;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import ru.cristalix.core.tinyprotocol.ProtocolInjector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class FakeMiningService {

    public static final int TICKS_INTERVAL = 2;
    public static int MAX_DISTANCE = 8;
    private final Map<UUID, MiningSession> mining = new HashMap<>();

    public FakeMiningService() {
        ProtocolInjector.getInstance().register(PacketPlayInBlockDig.class, event -> {
            Player player = event.getPlayer();
            var packet = event.getPacket();
            BlockPosition pos = packet.a();
            PacketPlayInBlockDig.EnumPlayerDigType digType = packet.c();

            switch (digType) {
                case START_DESTROY_BLOCK -> MinecraftServer.SERVER.postToMainThread(() ->
                        startMining(player, pos)
                );
                case ABORT_DESTROY_BLOCK -> MinecraftServer.SERVER.postToMainThread(() -> {
                    MiningSession session = mining.get(player.getUniqueId());
                    if (session != null && !session.blockData.usesControlledMiningInput()) {
                        stopMining(player);
                    }
                });
                // Deliberately not a stop. STOP_DESTROY_BLOCK is the client reporting that its own
                // prediction of the break ran out, and it gets there off the real block and the held
                // tool, neither of which is what this service times against: breakTicks comes from
                // the simulator's own hardness field. Reading the two as one signal dropped the
                // session whenever the client won the race, so FakeBlockBreakEvent - and with it the
                // drop, the loot and any requirement credit - never fired. Which blocks lost that
                // race varied per block, because a respawned ore is re-rolled with a random
                // definition and material, so it read as progress that was only sometimes counted.
                // ABORT is the signal that means the player stopped: it arrives when the button is
                // released or the crosshair leaves the block. A session still ends on its own at
                // breakTicks, so ignoring STOP cannot leave one running forever.
                case STOP_DESTROY_BLOCK -> {
                }
            }
        }, 0);
    }

    private void sendBreakAnimation(Player player, BlockPosition pos, int stage) {
        PlayerUtils.send(player, new PacketPlayOutBlockBreakAnimation(pos.hashCode(), pos, stage));
    }

    public void tick() {
        mining.entrySet().removeIf(e -> {
            Player player = Bukkit.getPlayer(e.getKey());
            if (player == null || !player.isOnline()) {
                return true;
            }

            MiningSession session = e.getValue();
            session.elapsedTicks += TICKS_INTERVAL;

            int stage = Math.min(9, (session.elapsedTicks * 10) / session.breakTicks);
            if (stage != session.lastStage) {
                session.lastStage = stage;
                sendBreakAnimation(player, session.position, stage);
            }

            if (session.elapsedTicks >= session.breakTicks) {
                var event = new FakeBlockBreakEvent(player, session.position, session.blockData);
                event.callEvent();
                if (!event.isCancelled()) {
                    sendBreakAnimation(player, session.position, -1);
                }
                return true;
            }

            return false;
        });
    }

    private void startMining(Player player, BlockPosition pos) {
        MiningSession current = mining.get(player.getUniqueId());
        if (current != null && current.blockData.usesControlledMiningInput()) {
            return;
        }

        Location playerLocation = player.getLocation();
        World world = playerLocation.getWorld();
        Location blockLocation = new Location(world, pos.getX(), pos.getY(), pos.getZ());

        if (playerLocation.distanceSquared(blockLocation) > MAX_DISTANCE * MAX_DISTANCE) {
            throw new IllegalStateException("Block is out of mining range");
        }

        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (simulatorPlayer == null) {
            return;
        }
        UUID worldId = world.getUID();

        simulatorPlayer.getWorldData(worldId)
                .flatMap(worldData -> worldData.getBlock(WorldUtils.getBlockKey(pos)))
                .filter(blockData -> !blockData.usesControlledMiningInput())
                .ifPresent(blockData -> beginMining(player, pos, blockData));
    }

    /**
     * Updates a target whose input is supplied by the simulator. A null target
     * clears only a session controlled by the simulator.
     */
    public void updateControlledTarget(Player player, CustomBlockData blockData) {
        MiningSession current = mining.get(player.getUniqueId());
        if (blockData == null) {
            if (current != null && current.blockData.usesControlledMiningInput()) {
                stopMining(player);
            }
            return;
        }
        beginMining(player, new BlockPosition(blockData.getX(), blockData.getY(), blockData.getZ()), blockData);
    }

    private void beginMining(Player player, BlockPosition position, CustomBlockData blockData) {
        UUID playerId = player.getUniqueId();
        MiningSession current = mining.get(playerId);
        if (current != null && current.position.equals(position) && current.blockData == blockData) {
            return;
        }
        stopMining(player);
        mining.put(playerId, new MiningSession(position, blockData));
    }

    private void stopMining(Player player) {
        MiningSession session = mining.remove(player.getUniqueId());
        if (session != null) {
            sendBreakAnimation(player, session.position, -1);
        }
    }

    private static class MiningSession {

        private final BlockPosition position;
        private final CustomBlockData blockData;
        private final int breakTicks;

        private int elapsedTicks;
        private int lastStage = -1;

        private MiningSession(BlockPosition position, CustomBlockData blockData) {
            this.position = position;
            this.blockData = blockData;
            this.breakTicks = Math.max(1, Math.round(blockData.getHardness() * 30F));
        }

    }

}
