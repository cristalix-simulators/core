package dev.matswuuu.simulator.permission;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Data
public class PermissionConfig {

    private Map<@NotNull UUID, @NotEmpty Set<@NotBlank String>> permissions = Collections.emptyMap();
    private Set<@NotBlank String> globalPermissions = Collections.emptySet();

}
