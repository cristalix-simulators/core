package dev.matswuuu.simulator.game.persistent;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.awakening.AwakeningProtectionCatalyst;
import dev.matswuuu.simulator.awakening.persistent.AwakeningProtectionCatalystDocument;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.aura.persistent.AuraDocument;
import dev.matswuuu.simulator.game.booster.StatBoosterItem;
import dev.matswuuu.simulator.game.booster.persistent.StatBoosterItemDocument;
import dev.matswuuu.simulator.game.pet.persistent.PetDocument;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.game.resource.persistent.GameResourceDocument;
import dev.matswuuu.simulator.pet.Pet;
import lombok.Data;
import lombok.SneakyThrows;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "type"
)
@Data
public abstract class GameObjectDocument<T extends GameObject> {

    @SuppressWarnings({"rawtypes"})
    public static final TypeRegistry<GameObjectDocument> REGISTRY = new TypeRegistry<>(GameObjectDocument.class, map -> {
        map.put(GameResource.TYPE, GameResourceDocument.class);
        map.put(Aura.TYPE, AuraDocument.class);
        map.put(Pet.TYPE, PetDocument.class);
        map.put(StatBoosterItem.TYPE, StatBoosterItemDocument.class);
        map.put(AwakeningProtectionCatalyst.TYPE, AwakeningProtectionCatalystDocument.class);
    });

    private String name;

    protected GameObjectDocument() {

    }

    protected abstract T read();

    protected abstract void bind(T object);

    protected void write(T object) {
        setName(object.getName());
    }

    @SneakyThrows
    @SuppressWarnings("unchecked")
    public static <T extends GameObject, D extends GameObjectDocument<T>> D from(T object) {
        String type = GameObject.REGISTRY.getSubtype(object.getClass());
        Class<D> subclass = (Class<D>) REGISTRY.getSubclass(type);
        if (subclass == null) {
            throw new IllegalStateException("Unknown object type: " + type);
        }
        D document = subclass.getConstructor().newInstance();
        document.write(object);
        return document;
    }

    @SneakyThrows
    public static <T extends GameObject, D extends GameObjectDocument<T>> T to(D document) {
        T object = document.read();
        document.bind(object);
        return object;
    }

}
