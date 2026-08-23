package dev.matswuuu.simulator.config;

import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.util.function.Predicate;

public class QueueConfigModule extends ConfigModule {

    public QueueConfigModule(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    public Predicate<Path> getConfigFilter() {
        return _ -> true;
    }

}
