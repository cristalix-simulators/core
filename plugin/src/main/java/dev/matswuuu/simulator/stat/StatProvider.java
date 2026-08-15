package dev.matswuuu.simulator.stat;

import java.util.Collection;

@FunctionalInterface
public interface StatProvider {

    Collection<Stat> getStats();

}
