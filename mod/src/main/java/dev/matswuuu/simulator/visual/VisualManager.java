package dev.matswuuu.simulator.visual;

import java.util.UUID;

public interface VisualManager<T extends VisualObjectData, V extends VisualObject> {

    String getType();

    V getVisualObject(UUID id);

    void add(T visualData);

    void remove(V visualObject);

    void update(V visualObject, T visualData);

}
