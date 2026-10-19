package dev.matswuuu.simulator.util;

import lombok.experimental.UtilityClass;

import java.util.Objects;

@UtilityClass
public class PropertyUtils {

    public String getPropertyOrEnv(String name) {
        String property = System.getProperty(name);
        if (property == null) {
            property = System.getenv(name);
        }

        Objects.requireNonNull(name);

        return property;
    }

}
