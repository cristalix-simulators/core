package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.event.block.FakeBlockBreakEvent;
import dev.matswuuu.simulator.util.PlayerUtils;
import dev.matswuuu.simulator.util.WorldUtils;
import dev.matswuuu.simulator.world.CustomBlockData;
import net.minecraft.server.v1_12_R1.BlockPosition;
import net.minecraft.server.v1_12_R1.PacketPlayInBlockDig;
import net.minecraft.server.v1_12_R1.PacketPlayOutBlockBreakAnimation;
import net.minecraft.server.v1_12_R1.PlayerConnectionUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.tinyprotocol.ProtocolInjector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class FakeMiningService {

    public static final int TICKS_INTERVAL = 2;
    private final Map<UUID, MiningSession> mining = new HashMap<>();

    public FakeMiningService() {
        ProtocolInjector.getInstance().register(PacketPlayInBlockDig.class, event -> {
            Player player = event.getPlayer();
            var packet = event.getPacket();
            BlockPosition pos = packet.a();
            PacketPlayInBlockDig.EnumPlayerDigType digType = packet.c();

            switch (digType) {
                case START_DESTROY_BLOCK -> startMining(player, pos);
                case ABORT_DESTROY_BLOCK, STOP_DESTROY_BLOCK -> stopMining(player);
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
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        UUID worldId = player.getWorld().getUID();
        simulatorPlayer.getWorldData(worldId)
                .flatMap(worldData -> worldData.getBlock(WorldUtils.getBlockKey(pos)))
                .ifPresent(blockData -> {
                    mining.put(player.getUniqueId(), new MiningSession(pos, blockData));
                });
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
