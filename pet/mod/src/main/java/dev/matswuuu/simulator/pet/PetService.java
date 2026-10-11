package dev.matswuuu.simulator.pet;

import com.google.common.collect.*;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings.Hide;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.xdark.clientapi.entity.*;
import dev.xdark.clientapi.event.entity.EntityDataChange;
import dev.xdark.clientapi.event.entity.EntityDespawn;
import dev.xdark.clientapi.event.entity.EntityInit;
import dev.xdark.clientapi.event.lifecycle.GameLoop;
import dev.xdark.clientapi.nbt.NBTTagCompound;
import dev.xdark.clientapi.nbt.NBTTagList;
import dev.xdark.clientapi.world.World;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.V3;
import lombok.Setter;

import java.util.*;

public class PetService implements Bean {

    private static final DataParameter<NBTTagCompound> PET_PARAMETER =
            DataParameter.of(101, DataSerializers.COMPOUND_TAG);
    private final Table<Integer, UUID, PetData> pets = HashBasedTable.create();

    @Setter
    private double offsetY = 1;
    private Hide hide = Hide.NONE;

    @Override
    public void init() {
        MessageService.registerListener(
                SimulatorPlayerSettings.class, "sim:ref-settings",
                settings -> this.hide = settings.getPets()
        );

        Enginex.getMinecraft().execute(() -> {
            for (Entity entity : Enginex.getWorld().getLoadedEntityList()) {
                if (entity instanceof EntityPlayer) {
                    registerDataWatcher(entity);
                    initPets(entity);
                }
            }

            EntityPlayerSP selfPlayer = Enginex.getPlayer();
            registerDataWatcher(selfPlayer);
            initPets(selfPlayer);
        });

        Enginex.registerEvent(EntityInit.class, event -> {
            Entity entity = event.getEntity();
            if (entity instanceof EntityPlayer) {
                registerDataWatcher(entity);
            }
        });
        Enginex.registerEvent(EntityDataChange.class, event -> {
            if (event.getParameter().getId() != PET_PARAMETER.getId()) return;

            Entity entity = event.getEntity();
            if (entity instanceof EntityPlayer) {
                removePets(entity.getEntityId());
                initPets(entity);
            }
        });
        Enginex.registerEvent(EntityDespawn.class, event -> {
            Entity entity = event.getEntity();
            if (entity instanceof EntityPlayer) {
                removePets(entity.getEntityId());
            }
        });
        Enginex.registerEvent(GameLoop.class, event -> {
            World world = Enginex.getWorld();
            for (Map.Entry<Integer, Map<UUID, PetData>> e : pets.rowMap().entrySet()) {
                Entity player = world.getEntity(e.getKey());
                if (player == null) continue;

                Collection<PetData> pets = e.getValue().values();
                movePets((EntityPlayer) player, new ArrayList<>(pets));
            }
        });
    }

    @Override
    public void destroy() {
        new ArrayList<>(pets.rowKeySet()).forEach(this::removePets);
    }

    private void registerDataWatcher(Entity entity) {
        try {
            entity.getDataManager().register(PET_PARAMETER, NBTTagCompound.of());
        } catch (Exception ignored) {
        }
    }

    private void initPets(Entity player) {
        NBTTagCompound nbtTag = player.getDataManager().get(PET_PARAMETER);
        NBTTagList pets = nbtTag.getList("pets", 10);
        for (int i = 0; i < pets.size(); i++) {
            NBTTagCompound petNbt = pets.getCompound(i);
            long idMost = petNbt.getLong("idMost");
            long idLeast = petNbt.getLong("idLeast");
            UUID id = new UUID(idMost, idLeast);
            String displayName = petNbt.getString("displayName");

            NBTTagCompound modelDisplayNbt = petNbt.getCompound("modelDisplay");
            ModelDisplay modelDisplay = new ModelDisplay();
            modelDisplay.setPath(modelDisplayNbt.getString("path"));
            modelDisplay.setTexturePath(modelDisplayNbt.getString("texturePath"));
            modelDisplay.setAnimation(modelDisplayNbt.getString("animation"));

            FakeEntityArmorStand petEntity = createPetEntity(displayName, modelDisplay);
            PetData oldPet = this.pets.put(player.getEntityId(), id, new PetData(petEntity));
            if (oldPet != null) {
                oldPet.entity.remove();
            }
        }
    }

    private void removePets(int playerId) {
        Map<UUID, PetData> pets = this.pets.rowMap().remove(playerId);
        if (pets != null) {
            pets.values().forEach(pet -> pet.entity.remove());
        }
    }

    private FakeEntityArmorStand createPetEntity(String displayName, ModelDisplay modelDisplay) {
        World world = Enginex.getWorld();
        FakeEntityArmorStand entity = Enginex.getClientApi().entityProvider().newFakeArmorStand(world);
        entity.setEntityId((int) (-Math.random() * 100_000));
        entity.setUniqueId(UUID.randomUUID());
        entity.setNoGravity(true);
        entity.setInvisible(true);
        entity.setSmall(true);
        entity.setSize(0.3F, 0.3F);
        entity.setCustomNameTag(displayName);
        entity.setAlwaysRenderNameTag(true);
        entity.updateCustomNbt(nbt -> {
            nbt.put("bedrockModel2", modelDisplay.getPath());
            if (modelDisplay.getTexturePath() != null) {
                nbt.put("bedrockTexture", modelDisplay.getTexturePath());
            }
            if (modelDisplay.getAnimation() != null) {
                nbt.put("animation", modelDisplay.getAnimation());
            }
        });
        entity.spawn();
        return entity;
    }

    private void movePets(EntityPlayer player, List<PetData> pets) {
        EntityPlayer client = Enginex.getPlayer();
        if (client == null) {
            return;
        }

        boolean isMain = player.getEntityId() == client.getEntityId();
        if (hide == Hide.ALL || (hide == Hide.SELF && isMain) || (hide == Hide.OTHER && !isMain)) {
            for (PetData pet : pets) {
                pet.entity.teleport(0, 0, 0);
            }
            return;
        }

        double playerX = player.getX();
        double playerY = player.getY();
        double playerZ = player.getZ();

        double distanceSquared = isMain ?
                0 :
                Math.pow(playerX - client.getX(), 2) + Math.pow(playerY - client.getY(), 2) + Math.pow(playerZ - client.getZ(), 2);

        if (distanceSquared > 32 * 32
                || (Enginex.getGameSettings().getThirdPersonView() == 0 && isMain)) {
            for (PetData pet : pets) {
                pet.entity.teleport(0, 0, 0);
            }
            return;
        }

        float partialTicks = Enginex.getRenderPartialTicks();
        float totalYaw = isMain ? player.getRotationYawHead() : player.getRotationYaw();
        float prevYaw = isMain ? player.getPrevRotationYawHead() : player.getPrevRotationYaw();

        double prevX = player.getPrevX();
        double prevY = player.getPrevY();
        double prevZ = player.getPrevZ();

        double x = (playerX - prevX) * partialTicks + prevX;
        double y = (playerY - prevY) * partialTicks + prevY;
        double z = (playerZ - prevZ) * partialTicks + prevZ;

        float yaw = (totalYaw - prevYaw) * partialTicks + prevYaw;

        int size = pets.size();

        for (int i = 0; i < size; i++) {
            float petYaw = normalizeYaw((yaw + 205 - (25 * size) + (50 * i)) % 360);

            PetData pet = pets.get(i);
            V3 direction = getDirection(petYaw, 0);
            V3 sideOffset = direction.multiply(1.65);

            if (pet.animationProgress >= Math.PI * Math.PI * 2) {
                pet.animationProgress = 1.0;
            } else {
                pet.animationProgress += 0.01;
            }

            double currentX = x + sideOffset.getX();
            double currentY = y + sideOffset.getY() + offsetY + sinusoid(pet);
            double currentZ = z + sideOffset.getZ();

            pet.entity.setRotationYawHead(petYaw);
            pet.entity.teleport(currentX, currentY, currentZ);
        }
    }

    private V3 getDirection(float yaw, float pitch) {
        double y = -Math.sin(Math.toRadians(pitch));
        double xz = Math.cos(Math.toRadians(pitch));
        double x = -xz * Math.sin(Math.toRadians(yaw));
        double z = xz * Math.cos(Math.toRadians(yaw));
        return new V3(x, y, z);
    }

    private float normalizeYaw(float yaw) {
        yaw %= 360;
        if (yaw > 180) {
            return yaw - 360;
        } else if (yaw < -180) {
            return yaw + 360;
        }
        return yaw;
    }

    private double sinusoid(PetData pet) {
        return Math.sin(pet.animationProgress / 3D) * 0.5;
    }

    private static class PetData {

        private final FakeEntityArmorStand entity;
        private double animationProgress;

        private PetData(FakeEntityArmorStand entity) {
            this.entity = entity;
        }

    }

}
