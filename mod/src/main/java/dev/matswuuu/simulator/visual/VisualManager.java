package dev.matswuuu.simulator.visual;

import dev.matswuuu.simulator.Bean;

import java.util.UUID;

public interface VisualManager<T extends VisualObjectData, V extends VisualObject> extends Bean {

    String getType();

    V getVisualObject(UUID id);

    void add(T visualData);

    void remove(V visualObject);

    void update(V visualObject, T visualData);

}
