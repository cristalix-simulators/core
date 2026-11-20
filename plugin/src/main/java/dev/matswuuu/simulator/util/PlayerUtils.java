package dev.matswuuu.simulator.util;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import dev.matswuuu.simulator.world.CustomBlockData;
import dev.matswuuu.simulator.world.CustomChunkData;
import lombok.experimental.UtilityClass;
import net.minecraft.server.v1_12_R1.Chunk;
import net.minecraft.server.v1_12_R1.EntityPlayer;
import net.minecraft.server.v1_12_R1.Packet;
import net.minecraft.server.v1_12_R1.PacketPlayOutMultiBlockChange;
import org.bukkit.craftbukkit.v1_12_R1.entity.CraftPlayer;
import org.bukkit.entity.Player;
import ru.cristalix.core.display.IDisplayService;
import ru.cristalix.core.display.messages.MovementInput;
import ru.cristalix.core.permissions.IPermissionContext;
import ru.cristalix.core.permissions.IPermissionService;

import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@UtilityClass
public class PlayerUtils {

    public EntityPlayer getPlayer(Player player) {
        return ((CraftPlayer) player).getHandle();
    }

    public GameProfile getGameProfile(Player player) {
        return getPlayer(player).g;
    }

    public String getProfileProperty(Player player, String key) {
        return getGameProfile(player).properties.get(key).stream()
                .findFirst()
                .orElse(new Property("", ""))
                .getValue();
    }

    public Map<String, String> getProfileProperties(Player player) {
        Map<String, String> properties = new HashMap<>();
        for (Map.Entry<String, Property> entry : getGameProfile(player).properties.entries()) {
            properties.put(entry.getKey(), entry.getValue().getValue());
        }
        return properties;
    }

    public void changeLockState(Player player, boolean locked) {
        EntityPlayer nmsPlayer = getPlayer(player);
        nmsPlayer.setFrozen(locked);

        boolean canMove = !locked;
        MovementInput movementInput = MovementInput.builder()
                .allowForward(canMove)
                .allowBackwards(canMove)
                .allowLeft(canMove)
                .allowRight(canMove)
                .allowJumps(canMove)
                .allowShift(canMove)
                .allowSprint(canMove)
                .build();
        IDisplayService.get().sendMovementInput(player.getUniqueId(), movementInput);
    }

    public void send(Player player, Packet<?> packet) {
        getPlayer(player).playerConnection.sendPacket(packet);
    }

    public void sendBlockChanges(Player player, org.bukkit.World world, Collection<CustomBlockData> blocks) {
        if (blocks == null || blocks.isEmpty()) {
            return;
        }

        Map<Long, List<CustomBlockData>> byChunk = new HashMap<>();
        for (CustomBlockData block : blocks) {
            long key = WorldUtils.getChunkKeyByBlock(block.getX(), block.getZ());
            byChunk.computeIfAbsent(key, _ -> new ArrayList<>()).add(block);
        }

        for (Map.Entry<Long, List<CustomBlockData>> entry : byChunk.entrySet()) {
            long key = entry.getKey();
            int chunkX = (int) (key >> 32);
            int chunkZ = (int) key;
            List<CustomBlockData> chunkBlocks = entry.getValue();

            Chunk baseChunk = WorldUtils.getNMSWorld(world).getChunkAt(chunkX, chunkZ);
            Chunk overlay = CustomChunkData.copyChunkWithOverrides(baseChunk, chunkBlocks);

            short[] packed = new short[chunkBlocks.size()];
            for (int i = 0; i < chunkBlocks.size(); i++) {
                CustomBlockData block = chunkBlocks.get(i);
                packed[i] = block.getPacked();
            }

            send(player, new PacketPlayOutMultiBlockChange(packed.length, packed, overlay));
        }
    }

    public String getDisplayName(Player player) {
        IPermissionService iPermissionService = IPermissionService.get();
        UUID playerId = player.getUniqueId();
        try {
            IPermissionContext context = iPermissionService.getPermissionContext(playerId).get(3, TimeUnit.SECONDS);
            return context.toDisplayName();
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            return player.getName();
        }
    }

}
