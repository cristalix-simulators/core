package dev.matswuuu.simulator.stat;

import dev.matswuuu.simulator.number.BigNumber;

@FunctionalInterface
public interface StatNormalizer {

    BigNumber getNormalizedValue(Stat stat, BigNumber value);

}
