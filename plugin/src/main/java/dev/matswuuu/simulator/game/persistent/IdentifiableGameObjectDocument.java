package dev.matswuuu.simulator.game.persistent;

import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.game.aura.persistent.AuraDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.SneakyThrows;

import java.util.UUID;

@EqualsAndHashCode(callSuper = true)
@Data
public abstract class IdentifiableGameObjectDocument<T extends IdentifiableGameObject> extends GameObjectDocument<T> {

    private UUID id;

    @Override
    protected void write(T object) {
        super.write(object);
        setId(object.getId());
    }

}
