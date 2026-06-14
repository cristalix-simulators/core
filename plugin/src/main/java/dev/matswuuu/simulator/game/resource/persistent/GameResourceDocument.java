package dev.matswuuu.simulator.game.resource.persistent;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.aura.persistent.AuraDocument;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.stat.StatDocument;
import lombok.Data;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Data
public class GameResourceDocument {

    private String name;
    private double value;

    public static GameResourceDocument from(GameResource resource) {
        GameResourceDocument document = new GameResourceDocument();
        document.setName(resource.getName());
        document.setValue(resource.getValue());
        return document;
    }

    public static GameResource to(GameResourceDocument document) {
        GameResource resource = new GameResource();
        resource.setName(document.getName());
        resource.setValue(document.getValue());
        return resource;
    }

}
