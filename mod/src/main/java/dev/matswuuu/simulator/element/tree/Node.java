package dev.matswuuu.simulator.element.tree;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class Node<T> {

    private String id;
    private Node<T> parent;
    private T data;
    private List<Node<T>> children = new ArrayList<>();

    public Node(String id) {
        this.id = id;
    }

    public void addChild(Node<T> child) {
        child.setParent(this);
        children.add(child);
    }

}
