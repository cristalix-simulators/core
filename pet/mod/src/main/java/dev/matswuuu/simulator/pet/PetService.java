package dev.matswuuu.simulator.pet;

import com.google.gson.JsonObject;
import dev.matswuuu.simulator.Bean;
import dev.xdark.clientapi.entity.DataParameter;
import dev.xdark.clientapi.entity.DataSerializers;
import dev.xdark.clientapi.entity.Entity;
import dev.xdark.clientapi.entity.EntityPlayer;
import gg.cristalix.enginex.Enginex;

public class PetService implements Bean {

//    private final DataParameter<JsonObject> PET_PARAMETER = DataParameter.of(101, )

    @Override
    public void init() {
        Enginex.getMinecraft().execute(() -> {
            for (Entity entity : Enginex.getWorld().getLoadedEntityList()) {
                if (entity instanceof EntityPlayer) {

                }
            }
        });
    }

    private void registerDataWatcher(Entity entity) {
//        entity.getDataManager().register();
    }

}
