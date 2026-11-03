package dev.matswuuu.simulator.mongo;

import com.mongodb.MongoClientSettings;
import com.mongodb.MongoCredential;
import com.mongodb.ServerAddress;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.commons.lang3.StringUtils;
import org.bson.UuidRepresentation;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

import static org.bson.codecs.configuration.CodecRegistries.fromProviders;
import static org.bson.codecs.configuration.CodecRegistries.fromRegistries;

@Data
public class MongoConfig {

    public static final String CONNECTION_STRING = "mongodb://%s:%s@%s/%s";

    @NotBlank
    private String user;
    @NotBlank
    private String password;
    @NotBlank
    private String database;
    @NotBlank
    private String playerCollection;
    @NotNull
    private Set<String> hosts = Collections.emptySet();

    private String replicaSet;

    public void setHosts(Set<String> hosts) {
        this.hosts = hosts.stream()
                .flatMap(host -> Arrays.stream(host.split(",")))
                .collect(Collectors.toSet());
    }

    public String getConnectionString() {
        String hosts = String.join(",", this.hosts);
        String connectionString = CONNECTION_STRING.formatted(user, password, hosts, database);

        if (!StringUtils.isEmpty(replicaSet)) {
            connectionString = connectionString + "?replicaSet=" + replicaSet;
        }

        return connectionString;
    }

    public MongoClientSettings getClientSettings() {
        CodecRegistry codecRegistry = fromRegistries(
                MongoClientSettings.getDefaultCodecRegistry(),
                fromProviders(PojoCodecProvider.builder().automatic(true).build())
        );
        return MongoClientSettings.builder()
                .uuidRepresentation(UuidRepresentation.STANDARD)
                .codecRegistry(codecRegistry)
                .credential(MongoCredential.createCredential(user, database, password.toCharArray()))
                .applyToClusterSettings(builder -> {
                    builder.hosts(hosts.stream()
                            .map(host -> host.split(":"))
                            .map(host -> new ServerAddress(
                                    host[0],
                                    Integer.parseInt(host[1])
                            ))
                            .toList());

                    if (replicaSet != null && !replicaSet.isBlank()) {
                        builder.requiredReplicaSetName(replicaSet);
                    }
                })
                .build();
    }

}
