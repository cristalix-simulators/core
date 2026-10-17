package dev.matswuuu.simulator.stat;

import dev.matswuuu.simulator.number.BigNumber;

public interface StatHolder {

    void registerStat(Stat stat);

    void registerStatProvider(StatProvider statProvider);

    void setStatNormalizer(StatNormalizer statNormalizer);

    BigNumber getStatValue(String statName);

    default BigNumber calculate(BigNumber value, String... statNames) {
        BigNumber multiplier = new BigNumber(1);
        for (String statName : statNames) {
            multiplier = multiplier.multiply(getStatValue(statName));
        }
        return value.multiply(multiplier);
    }

}
