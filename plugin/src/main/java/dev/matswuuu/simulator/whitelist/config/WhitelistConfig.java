package dev.matswuuu.simulator.whitelist.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;

@Data
public class WhitelistConfig {

    private Set<@NotNull UUID> whitelistedPlayers = Collections.emptySet();
    private Set<@NotNull UUID> blacklistedPlayers = Collections.emptySet();
    private Set<@NotBlank String> whitelistedPermissions = Collections.emptySet();
    private Set<@NotBlank String> blacklistedPermissions = Collections.emptySet();

}
