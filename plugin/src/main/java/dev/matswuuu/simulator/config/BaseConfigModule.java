package dev.matswuuu.simulator.config;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.config.format.ConfigFormatRegistry;
import dev.matswuuu.config.provider.ConfigProvider;
import dev.matswuuu.config.provider.GitConfigProvider;
import dev.matswuuu.config.wada.WadaConfigModule;
import dev.matswuuu.config.wada.addons.WadaAddonsConfigModule;
import dev.matswuuu.simulator.AppModule;
import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.core.realm.RealmConfig;
import dev.matswuuu.simulator.permission.PermissionConfig;
import dev.matswuuu.simulator.resourcepack.ResourcePackConfig;
import dev.matswuuu.simulator.whitelist.config.WhitelistConfig;
import lombok.Getter;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.util.function.Predicate;

public abstract class BaseConfigModule implements AppModule {

    private final ObjectMapper objectMapper;
    private final String username;
    private final String token;
    private final String gitUrl;
    private final String branch;

    @Getter
    private final ConfigurationService configService;

    @Getter
    protected ConfigSupplier<RealmConfig> realmConfig;
    @Getter
    protected ConfigSupplier<PermissionConfig> permissionConfig;
    @Getter
    protected ConfigSupplier<WhitelistConfig> whitelistConfig;
    @Getter
    protected ConfigSupplier<ResourcePackConfig> resourcePackConfig;

    @Getter
    protected WadaConfigModule wadaConfigModule = new WadaConfigModule();
    @Getter
    protected WadaAddonsConfigModule wadaAddonsConfigModule = new WadaAddonsConfigModule();

    public BaseConfigModule(ObjectMapper objectMapper,
                            String username,
                            String token,
                            String gitUrl,
                            String branch) {
        this.objectMapper = objectMapper;
        this.username = username;
        this.token = token;
        this.gitUrl = gitUrl;
        this.branch = branch;

        ConfigFormatRegistry formatRegistry = ConfigFormatRegistry.defaultRegistry();
        this.configService = new ConfigurationService(objectMapper, formatRegistry);
    }

    public BaseConfigModule(ObjectMapper objectMapper) {
        this(
                objectMapper,
                System.getenv("CONFIG_GIT_USERNAME"),
                System.getenv("CONFIG_GIT_TOKEN"),
                System.getenv("CONFIG_GIT_URL"),
                System.getenv("CONFIG_GIT_BRANCH")
        );
    }

    public abstract Predicate<Path> getConfigFilter();

    protected void registerConfigs(ConfigurationService service) {
        wadaConfigModule.register(service);
        wadaAddonsConfigModule.register(service);

        this.realmConfig = service.registerConfig(RealmConfig.class, "core.realm");
        this.permissionConfig = service.registerConfig(PermissionConfig.class, "simulator.permission");
        this.whitelistConfig = service.registerConfig(WhitelistConfig.class, "simulator.whitelist");
        this.resourcePackConfig = service.registerConfig(ResourcePackConfig.class, "simulator.resourcePack");
    }

    protected ConfigProvider createConfigProvider(ConfigFormatRegistry formatRegistry) {
        return GitConfigProvider.builder()
                .formatRegistry(formatRegistry)
                .username(username)
                .token(token)
                .gitUrl(gitUrl)
                .branch(branch)
                .filter(getConfigFilter())
                .build();
    }

    @Override
    public void init() {
        configService.registerProvider(createConfigProvider(configService.getFormatRegistry()));
        configService.setProfiles(SimulatorPlugin.PROFILE);
        registerConfigs(configService);
        configService.reload();
    }

}
