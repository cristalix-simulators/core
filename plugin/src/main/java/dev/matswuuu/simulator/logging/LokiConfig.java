package dev.matswuuu.simulator.logging;

import org.apache.logging.log4j.Level;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;

/**
 * Loki push target resolved from environment variables.
 *
 * <p>Nothing here is required. {@link #fromEnvironment} returns empty when {@link #URL} is absent, and
 * the caller is expected to warn and carry on - a missing log sink must never stop a server booting.
 *
 * <table>
 *   <caption>Environment variables</caption>
 *   <tr><th>Variable</th><th>Required</th><th>Purpose</th></tr>
 *   <tr><td>{@code LOKI_URL}</td><td>yes</td>
 *       <td>Base URL of the Loki instance, e.g. {@code http://loki:3100} or
 *           {@code https://logs-prod-eu-west-0.grafana.net}. The {@code /loki/api/v1/push} path is
 *           appended.</td></tr>
 *   <tr><td>{@code LOKI_USER}</td><td>no</td>
 *       <td>Basic-auth user. Grafana Cloud wants the instance ID here.</td></tr>
 *   <tr><td>{@code LOKI_TOKEN}</td><td>no</td>
 *       <td>Basic-auth password. Grafana Cloud wants the access-policy token here. Only sent when
 *           {@link #USER} is also set.</td></tr>
 *   <tr><td>{@code LOKI_TENANT}</td><td>no</td>
 *       <td>Sent as the {@code X-Scope-OrgID} header. Required by a self-hosted Loki left in its
 *           default multi-tenant mode, where the header is otherwise rejected with 401.</td></tr>
 *   <tr><td>{@code REALM_TYPE}, {@code REALM_ID}</td><td>no</td>
 *       <td>Value of the {@code app} label, as {@code <REALM_TYPE>-<REALM_ID>}, e.g. {@code YAS-1}.
 *           Falls back to the simulator namespace when either is unset.</td></tr>
 *   <tr><td>{@code LOKI_MIN_LEVEL}</td><td>no</td>
 *       <td>Lowest level shipped to Loki, e.g. {@code WARN} to keep volume down. Defaults to
 *           {@link Level#INFO}.</td></tr>
 * </table>
 */
public record LokiConfig(URI pushUri, String basicUser, String basicToken, String tenantId,
                         String appLabel, Level minLevel) {

    public static final String URL = "LOKI_URL";
    public static final String USER = "LOKI_USER";
    public static final String TOKEN = "LOKI_TOKEN";
    public static final String TENANT = "LOKI_TENANT";
    public static final String REALM_TYPE = "REALM_TYPE";
    public static final String REALM_ID = "REALM_ID";
    public static final String MIN_LEVEL = "LOKI_MIN_LEVEL";

    private static final String PUSH_PATH = "/loki/api/v1/push";

    /** True when both halves of a basic-auth pair are present; the server rejects a lone user or token. */
    public boolean hasCredentials() {
        return basicUser != null && basicToken != null;
    }

    /**
     * True when exactly one half of the credential pair is set. That configuration cannot authenticate
     * and produces nothing but 401s, so it is worth calling out rather than shipping silently.
     */
    public boolean hasPartialCredentials() {
        return (basicUser == null) != (basicToken == null);
    }

    /** True when the endpoint is not TLS, which matters only because credentials travel over it. */
    public boolean isPlaintext() {
        return "http".equalsIgnoreCase(pushUri.getScheme());
    }

    /**
     * Reads the configuration from the process environment.
     *
     * @param defaultApp label used when {@link #REALM_TYPE} or {@link #REALM_ID} is unset, normally the
     *                   simulator namespace
     * @return the configuration, or empty when {@link #URL} is unset or unusable. Never throws.
     */
    public static Optional<LokiConfig> fromEnvironment(String defaultApp) {
        return fromEnvironment(defaultApp, System::getenv);
    }

    /** Seam so the environment contract can be tested without mutating the real environment. */
    static Optional<LokiConfig> fromEnvironment(String defaultApp, Function<String, String> env) {
        String url = read(URL, env);
        if (url == null) {
            return Optional.empty();
        }
        URI pushUri;
        try {
            pushUri = resolvePushUri(url);
        } catch (URISyntaxException | IllegalArgumentException e) {
            return Optional.empty();
        }
        // A typo'd or scheme-less URL would otherwise fail inside the request builder, once per
        // batch, for the life of the server. Refuse it here instead.
        if (pushUri.getScheme() == null || !pushUri.isAbsolute()
                || !(pushUri.getScheme().equalsIgnoreCase("http") || pushUri.getScheme().equalsIgnoreCase("https"))
                || pushUri.getHost() == null) {
            return Optional.empty();
        }
        String realmType = read(REALM_TYPE, env);
        String realmId = read(REALM_ID, env);
        String app = realmType != null && realmId != null
                ? realmType.toUpperCase(Locale.ROOT) + '-' + realmId
                : null;
        return Optional.of(new LokiConfig(
                pushUri,
                read(USER, env),
                read(TOKEN, env),
                read(TENANT, env),
                app != null ? app : (defaultApp != null ? defaultApp : "simulator"),
                readLevel(env)
        ));
    }

    /**
     * Tolerates the operator pasting either the base URL or the full push endpoint, because both are
     * what a Loki Cloud dashboard hands out. Rejects anything carrying userinfo, so a credential
     * pasted into the URL cannot reach {@link #toString} or a log line.
     */
    private static URI resolvePushUri(String url) throws URISyntaxException {
        String trimmed = url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        URI uri = new URI(trimmed.endsWith(PUSH_PATH) ? trimmed : trimmed + PUSH_PATH);
        if (uri.getUserInfo() != null) {
            throw new URISyntaxException(uri.toString(), "credentials must not be embedded in LOKI_URL");
        }
        return uri;
    }

    private static Level readLevel(Function<String, String> env) {
        String raw = read(MIN_LEVEL, env);
        if (raw == null) {
            return Level.INFO;
        }
        Level level = Level.getLevel(raw.toUpperCase(Locale.ROOT));
        return level != null ? level : Level.INFO;
    }

    private static String read(String name, Function<String, String> env) {
        String value = env.apply(name);
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /** A log-safe description; the token is reduced to a present/absent flag. */
    @Override
    public String toString() {
        return "LokiConfig[pushUri=" + pushUri
                + ", app=" + appLabel
                + ", minLevel=" + minLevel
                + ", tenantId=" + (tenantId == null ? "<none>" : "<set>")
                + ", credentials=" + (hasCredentials() ? "<set>" : hasPartialCredentials() ? "<partial>" : "<none>")
                + ']';
    }
}
