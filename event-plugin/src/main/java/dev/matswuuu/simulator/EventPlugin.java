package dev.matswuuu.simulator;

import dev.matswuuu.simulator.config.ConfigModule;
import dev.matswuuu.simulator.database.MongoModule;
import dev.matswuuu.simulator.jackson.ObjectMapperModule;
import dev.matswuuu.simulator.wada.WadaModule;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.jsontype.NamedType;

public abstract class EventPlugin extends SimulatorPlugin {

    public abstract ObjectMapper getObjectMapper();

    public abstract ConfigModule getConfigModule();

}
