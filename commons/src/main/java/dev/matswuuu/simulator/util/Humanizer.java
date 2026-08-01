package dev.matswuuu.simulator.util;

import lombok.experimental.UtilityClass;

@UtilityClass
public class Humanizer {

    public String plural(long number, String one, String few, String many) {
        long n = Math.abs(number);
        long lastTwo = n % 100;
        if (lastTwo >= 11 && lastTwo <= 14) {
            return many;
        }
        switch ((int) (n % 10)) {
            case 1:
                return one;
            case 2:
            case 3:
            case 4:
                return few;
            default:
                return many;
        }
    }


}
