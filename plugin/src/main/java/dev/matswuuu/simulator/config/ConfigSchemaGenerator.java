package dev.matswuuu.simulator.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.config.schema.JsonSchemaGenerator;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public class ConfigSchemaGenerator {

    public static void generate(String name, BaseConfigModule configModule) {
        ConfigurationService configService = configModule.getConfigService();
        configModule.registerConfigs(configService);

        JsonSchemaGenerator generator = JsonSchemaGenerator.defaults();
        JsonObject schema = generator.generateSchema(configService);

        Gson gson = new GsonBuilder()
                .setPrettyPrinting()
                .create();

        try (Writer writer = Files.newBufferedWriter(Path.of(name + ".schema.json"))) {
            gson.toJson(schema, writer);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

}
