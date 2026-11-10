package dev.matswuuu.simulator.permission;

import dev.matswuuu.simulator.permission.config.CustomProfileProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;
import ru.cristalix.core.HashMapPropertiesContainer;
import ru.cristalix.core.IPropertiesContainer;
import ru.cristalix.core.permissions.CustomProfile;
import ru.cristalix.core.permissions.IGroup;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

@EqualsAndHashCode(callSuper = true)
@Data
public class CustomGroup extends HashMapPropertiesContainer implements IGroup {

    @NotBlank
    private String name;
    @NotBlank
    private String fullName;
    @NotBlank
    private String prefix;
    @NotBlank
    private String tabPrefix;
    @NotBlank
    private String nameColor;
    @NotBlank
    private String prefixColor;
    @NotBlank
    private String chatMessageColor;
    @NotBlank
    private boolean staffGroup;
    private int priority;
    private Set<@NotBlank String> permissions = Collections.emptySet();
    private Map<@NotBlank String, Object> payload = Collections.emptyMap();
    @Valid
    private CustomProfileProperties customProfile;

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getFullName() {
        return fullName;
    }

    @Override
    public String getPrefix() {
        return prefix;
    }

    @Override
    public String getTabPrefix() {
        return tabPrefix;
    }

    @Override
    public String getNameColor() {
        return nameColor;
    }

    @Override
    public String getPrefixColor() {
        return prefixColor;
    }

    @Override
    public String getTabPrefixColor() {
        return tabPrefix;
    }

    @Override
    public String getChatMessageColor() {
        return chatMessageColor;
    }

    @Override
    public boolean isStaffGroup() {
        return staffGroup;
    }

    @Override
    public int getPriority() {
        return priority;
    }

    @Override
    public boolean isDefault() {
        return false;
    }

    @Override
    public Set<String> getPermissions() {
        return permissions;
    }

    @Override
    public Map<String, Object> getPayload() {
        return payload;
    }

}
