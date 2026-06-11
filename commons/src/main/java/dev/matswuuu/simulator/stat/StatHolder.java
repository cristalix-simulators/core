package dev.matswuuu.simulator.stat;

public interface StatHolder {

    void registerStat(Stat stat);

    double getValue(String statName);

    default long calculate(long value, String... statNames) {
        double multiplier = 1;
        for (String statName : statNames) {
            multiplier *= getValue(statName);
        }
        return (long) (value * multiplier);
    }

}
