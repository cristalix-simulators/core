package dev.matswuuu.simulator.event.player;

import dev.matswuuu.simulator.number.BigNumber;

import java.util.function.Function;

public record StatisticsKey(String name,
                            String displayName,
                            Function<BigNumber, String> formatter) {

}
