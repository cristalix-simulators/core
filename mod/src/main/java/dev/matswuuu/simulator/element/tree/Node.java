package dev.matswuuu.simulator.element.tree;

import gg.cristalix.enginex.math.V3;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class Node<T> {

    private String id;
    private List<String> children = new ArrayList<>();

    private T data;
    private V3 pos = new V3();
    private V3 size = new V3();
    private V3 rotation = new V3();

}
