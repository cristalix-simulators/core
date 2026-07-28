package dev.matswuuu.simulator.stat;

import java.util.Collection;
import java.util.Set;

@FunctionalInterface
public interface StatProvider {

    Collection<Stat> getStats();

}
