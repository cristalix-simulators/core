package dev.matswuuu.simulator.config;

import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.function.Predicate;

/**
 * The simulator's config directory in the config repository.
 *
 * <p>The repository keeps the shared configs in its root (database, permissions, storage) and the
 * configs of one simulator in a directory of its own. The {@code CONFIG_DIR} environment variable
 * names that directory, so a deployment reads exactly one simulator's configs: every service and
 * every plugin filters the repository down to the root and that directory.</p>
 */
public final class ConfigDirectory {

    public static final String VARIABLE = "CONFIG_DIR";

    private static final PathMatcher ROOT_MATCHER =
            FileSystems.getDefault().getPathMatcher("glob:git/*/*");

    private ConfigDirectory() {
    }

    /**
     * @return the config directory name in the config repository
     * @throws IllegalStateException when the environment does not name it
     */
    public static String require() {
        String configDir = System.getenv(VARIABLE);
        if (configDir == null || configDir.isBlank()) {
            throw new IllegalStateException(
                    "Environment variable %s is required: it names the simulator config directory in the config repository"
                            .formatted(VARIABLE));
        }
        return configDir.trim();
    }

    /**
     * @return the matcher for the config repository root files
     */
    public static PathMatcher rootMatcher() {
        return ROOT_MATCHER;
    }

    /**
     * @param configDir the config directory name
     * @return the matcher for the files in the config directory
     */
    public static PathMatcher matcher(String configDir) {
        return FileSystems.getDefault().getPathMatcher("glob:git/*/%s/**".formatted(configDir));
    }

    /**
     * @param configDir the config directory name
     * @param subPath the path inside the config directory
     * @return the matcher for the files in that path
     */
    public static PathMatcher matcher(String configDir, String subPath) {
        return FileSystems.getDefault().getPathMatcher("glob:git/*/%s/%s".formatted(configDir, subPath));
    }

    /**
     * Reads the config repository root and the simulator's config directory.
     *
     * @return the filter for the config files a service or plugin reads
     * @throws IllegalStateException when the environment does not name the config directory
     */
    public static Predicate<Path> filter() {
        PathMatcher configDirMatcher = matcher(require());
        return path -> rootMatcher().matches(path) || configDirMatcher.matches(path);
    }

}
