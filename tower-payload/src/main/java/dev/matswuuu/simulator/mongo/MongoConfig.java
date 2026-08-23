package dev.matswuuu.simulator.mongo;

import com.mongodb.MongoClientSettings;
import com.mongodb.MongoCredential;
import com.mongodb.ServerAddress;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.bson.UuidRepresentation;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;

import java.util.Collections;
import java.util.Set;

import static org.bson.codecs.configuration.CodecRegistries.fromProviders;
import static org.bson.codecs.configuration.CodecRegistries.fromRegistries;

@Data
public class MongoConfig {

    private static final String REPLICA_SET_NAME = "cri0";
    public static final String CONNECTION_STRING = "mongodb://%s:%s@%s/%s?replicaSet=%s";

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

    public String getConnectionString() {
        String hosts = String.join(",", this.hosts);
        return CONNECTION_STRING.formatted(user, password, hosts, database, REPLICA_SET_NAME);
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
                .applyToClusterSettings(builder -> builder
                        .hosts(hosts.stream()
                                .map(s -> s.split(":"))
                                .map(s -> new ServerAddress(s[0], Integer.parseInt(s[1])))
                                .toList())
                        .requiredReplicaSetName(REPLICA_SET_NAME)
                )
                .build();
    }

}
