package dev.matswuuu.simulator.logging;

import dev.matswuuu.simulator.AppModule;
import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AsyncAppender;
import org.apache.logging.log4j.core.appender.WriterAppender;
import org.apache.logging.log4j.core.config.AbstractConfiguration;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.ConfigurationSource;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.config.xml.XmlConfiguration;
import org.apache.logging.log4j.core.layout.PatternLayout;

import java.io.InputStream;
import java.net.URL;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Installs a plugin-scoped Log4j2 configuration without touching DiamondPaper's own.
 *
 * <p>The server resolves its Log4j2 configuration from the classpath root of the server jar before
 * any plugin class exists, and never reconfigures it afterwards. Replacing it from a plugin is
 * therefore only possible at the cost of the server's console appender and {@code logs/latest.log},
 * which is why this module grafts the plugin's appenders onto the live global {@link Configuration}
 * instead. A record logged under a logger this module owns reaches the plugin's own file, its own
 * console appender and the optional Loki appender, and nothing else: the grafted logger declares
 * {@code additivity="false"}, so the server's console and {@code logs/latest.log} keep only the
 * server's own records.
 *
 * <p>The console appender is built in code rather than declared in the XML, because on this server
 * {@code System.out} is a Log4j2 re-entry stream and a {@code Console} appender writing there renders
 * every plugin line twice. See {@link SimulatorConsoleAppender}.
 *
 * <p>The configuration is the {@code log4j2-simulator.xml} bundled in the plugin jar. There is no
 * on-disk override: editing it requires a rebuild, and a file dropped in the plugin data folder is
 * ignored.
 *
 * <p>Appender and logger names are fixed global identifiers in the one server-wide configuration, so
 * this assumes a single simulator plugin per server. A second instance finds its names taken, logs a
 * warning and leaves the first instance's logging alone.
 *
 * @see <a href="https://github.com/PaperMC/Paper/blob/ver/1.21.5/paper-server/src/main/resources/log4j2.xml">Paper log4j2.xml</a>
 */
@Slf4j
public class SimulatorLoggingModule implements AppModule {

    private static final String CONFIG_NAME = "log4j2-simulator.xml";
    private static final String LOKI_APPENDER = "SimulatorLoki";
    /**
     * The pattern Loki records are rendered with. Deliberately the configuration's own file pattern,
     * with a short throwable, so the remote sink cannot drift from the local one. Resolved against the
     * parsed configuration, not live: the <Properties> block belongs to the plugin's file.
     */
    static final String LOKI_LOG_PATTERN = "${FILE_LOG_PATTERN}";
    /**
     * The pattern console records are rendered with, and the only remaining reason the plugin's file
     * declares a {@code <Properties>} block of its own. Resolved against the parsed configuration, not
     * live, exactly like {@link #LOKI_LOG_PATTERN}.
     */
    static final String CONSOLE_LOG_PATTERN = "${CONSOLE_LOG_PATTERN}";

    /** Becomes the {@code app} label when REALM_TYPE or REALM_ID is unset. Null is fine. */
    private final String namespace;

    /** Appenders registered in the live configuration, unregistered and stopped in {@link #destroy()}. */
    private final List<Appender> graftedAppenders = new ArrayList<>();
    /** Logger names added to the live configuration, removed again in {@link #destroy()}. */
    private final List<String> graftedLoggers = new ArrayList<>();
    private Configuration live;
    private LokiAppender lokiAppender;

    public SimulatorLoggingModule(String namespace) {
        this.namespace = namespace;
    }

    @Override
    public void init() {
        if (live != null) {
            return;
        }
        URL config = SimulatorLoggingModule.class.getResource("/" + CONFIG_NAME);
        if (config == null) {
            log.error("Simulator logging not installed. config={} reason=not-found", CONFIG_NAME);
            return;
        }
        try {
            graft(config);
        } catch (Throwable t) {
            // A broken config must never take the server down, and must not leave a half-grafted
            // configuration behind either. Throwable rather than Exception: naming an appender plugin
            // the server jar does not carry fails with NoClassDefFoundError, not an exception.
            log.error("Simulator logging not installed. config={} reason=invalid", config, t);
            destroy();
        }
    }

    @Override
    public void destroy() {
        if (live != null) {
            for (String name : graftedLoggers) {
                live.removeLogger(name);
            }
            if (!graftedLoggers.isEmpty()) {
                live.getLoggerContext().updateLoggers();
            }
            // Configuration only exposes addAppender; unregistering is on AbstractConfiguration.
            // Leaving a stopped appender registered would make a later init() skip it as
            // "already registered by the server" and silently lose all plugin logging on reload.
            // Safe only because the collision guard in graft() guarantees these names are ours.
            if (live instanceof AbstractConfiguration registry) {
                live.getRootLogger().removeAppender(LOKI_APPENDER);
                for (Appender appender : graftedAppenders) {
                    registry.removeAppender(appender.getName());
                }
            }
        }
        for (Appender appender : graftedAppenders) {
            appender.stop();
        }
        if (lokiAppender != null) {
            log.info("Loki shipping stopped. shipped={} dropped={}", lokiAppender.shipped(), lokiAppender.dropped());
            lokiAppender = null;
        }
        int loggerCount = graftedLoggers.size();
        int appenderCount = graftedAppenders.size();
        graftedLoggers.clear();
        graftedAppenders.clear();
        live = null;
        if (loggerCount > 0 || appenderCount > 0) {
            log.info("Simulator logging removed. loggerCount={} appenderCount={}", loggerCount, appenderCount);
        }
    }

    private void graft(URL config) throws Exception {
        LoggerContext context = (LoggerContext) LogManager.getContext(false);
        Configuration parsed;
        try (InputStream in = config.openStream()) {
            parsed = new XmlConfiguration(context, new ConfigurationSource(in, config));
            // The constructor only parses the document. Without initialize() the plugin manager is
            // never asked to build the appenders, so every accessor below returns empty.
            parsed.initialize();
        }

        List<LoggerConfig> loggers = new ArrayList<>(parsed.getLoggers().values());
        // Guards the root logger, which is shared with the whole server. Log4j keeps the root out of
        // getLoggers() today, so this is a guard against a future structure rather than a live path.
        loggers.removeIf(logger -> logger.getName().isEmpty());

        if (loggers.isEmpty()) {
            log.warn("Simulator logging not installed. config={} reason=no-logger-declared", config);
            return;
        }

        // Transitive closure over the appenders the declared loggers dispatch to. An Async appender
        // dispatches to the appenders it wraps, and Log4j drops every record for an appender that is
        // not started, so the wrapped ones have to be started too. Only the closure is started and
        // registered: that is what keeps Log4j's synthetic "DefaultConsole-N" fallback, attached to
        // the unconfigured root, off the server. Anything outside the closure is never started at all,
        // and every appender inside it is either registered or stopped immediately.
        Set<Appender> reachable = startReachableAppenders(loggers);

        live = context.getConfiguration();

        for (Appender appender : reachable) {
            String name = appender.getName();
            if (live.getAppenders().containsKey(name)) {
                // startReachableAppenders already started it, and a started file appender holds an open
                // channel while a started Async appender holds a dispatcher thread. Nothing will ever
                // reference it again, so it has to be stopped here rather than leaked.
                log.warn("Appender skipped. name={} reason=already-registered-by-server", name);
                appender.stop();
                continue;
            }
            live.addAppender(appender);
            graftedAppenders.add(appender);
        }

        for (LoggerConfig logger : loggers) {
            String name = logger.getName();
            if (live.getLoggers().containsKey(name)) {
                log.warn("Logger skipped. name={} reason=already-registered-by-server", name);
                continue;
            }
            live.addLogger(name, logger);
            graftedLoggers.add(name);
        }
        attachConsole(parsed, live, loggers);
        attachLoki(parsed, loggers);
        context.updateLoggers(live);

        if (graftedLoggers.isEmpty()) {
            log.warn("Simulator logging not installed. config={} reason=names-already-taken", config);
            return;
        }
        log.info("Simulator logging installed. config={} loggerCount={} appenderCount={}",
                config, graftedLoggers.size(), graftedAppenders.size());
    }

    /**
     * Attaches the plugin's console appender to the live configuration.
     *
     * <p>It cannot be declared in the XML at all: {@code System.out} is a Log4j2 re-entry stream on
     * this server, so a {@code Console} appender writing there renders every record twice. See
     * {@link SimulatorConsoleAppender}, which also explains why there is no XML spelling of it.
     *
     * <p>A failure here must cost the console line and nothing else, so this swallows rather than
     * propagates: the file appender is already grafted by the time it runs. {@link LinkageError} is
     * caught for the reason {@link #init()} catches {@link Throwable} at all - a class the server jar
     * does not carry fails to link, and init() answers that by tearing the whole graft down.
     */
    private void attachConsole(Configuration parsed, Configuration live, List<LoggerConfig> loggers) {
        List<LoggerConfig> targets = loggers.stream()
                .filter(logger -> live.getLoggers().containsKey(logger.getName()))
                .toList();
        if (targets.isEmpty()) {
            log.warn("Simulator console disabled. reason=no-plugin-logger-to-attach-to");
            return;
        }
        // Resolved against the parsed configuration, not live: the <Properties> block belongs to the
        // plugin's own file. live is the server's configuration and knows nothing about it.
        String pattern = parsed.getStrSubstitutor().replace(CONSOLE_LOG_PATTERN);
        if (pattern.contains("${")) {
            log.warn("Simulator console disabled. reason={} did not resolve to a pattern", CONSOLE_LOG_PATTERN);
            return;
        }
        if (live.getAppenders().containsKey(SimulatorConsoleAppender.NAME)) {
            log.warn("Console appender skipped. name={} reason=already-registered-by-server",
                    SimulatorConsoleAppender.NAME);
            return;
        }
        WriterAppender appender = null;
        try {
            appender = SimulatorConsoleAppender.create(live, pattern);
            // Bookkeeping before start(), not after: a started appender holds a manager in Log4j's
            // JVM-global registry, so a failure from here on has to leave destroy() something to stop.
            graftedAppenders.add(appender);
            appender.start();
            live.addAppender(appender);
            for (LoggerConfig logger : targets) {
                logger.addAppender(appender, Level.ALL, null);
            }
        } catch (Exception | LinkageError e) {
            // Harmless on an appender that was never started, which is the likely case here.
            if (appender != null) {
                appender.stop();
            }
            log.warn("Simulator console disabled. reason=attach-failed error={}", e.toString());
        }
    }

    /**
     * Builds and attaches the Loki appender when the environment configures one, and warns once when it
     * does not. The appender is built here rather than declared in the XML because a Log4j2 appender
     * living in a plugin jar cannot be resolved from XML on this server - see {@link LokiAppender}.
     */
    private void attachLoki(Configuration parsed, List<LoggerConfig> loggers) {
        Optional<LokiConfig> resolved = LokiConfig.fromEnvironment(namespace);
        if (resolved.isEmpty()) {
            log.warn("Loki shipping disabled. reason={} is not set", LokiConfig.URL);
            return;
        }
        LokiConfig lokiConfig = resolved.get();
        if (lokiConfig.hasPartialCredentials()) {
            log.warn("Loki credentials are incomplete, every push will be rejected with 401. reason=set only one of {}/{}",
                    LokiConfig.USER, LokiConfig.TOKEN);
        }
        if (lokiConfig.hasCredentials() && lokiConfig.isPlaintext()) {
            log.warn("Loki URL is plaintext, credentials will cross the network unencrypted. url={}", lokiConfig.pushUri());
        }
        List<LoggerConfig> targets = loggers.stream()
                .filter(logger -> live.getLoggers().containsKey(logger.getName()))
                .toList();
        if (targets.isEmpty()) {
            log.warn("Loki shipping disabled. reason=no-plugin-logger-to-attach-to");
            return;
        }
        // Resolved against the parsed configuration, not live: the <Properties> block belongs to the
        // plugin's own file. live is the server's configuration and knows nothing about it.
        String pattern = parsed.getStrSubstitutor().replace(LOKI_LOG_PATTERN);
        if (pattern.contains("${")) {
            log.warn("Loki shipping disabled. reason={} did not resolve to a pattern", LOKI_LOG_PATTERN);
            return;
        }
        attachLokiTo(targets, lokiConfig, pattern);
    }

    private void attachLokiTo(List<LoggerConfig> loggers, LokiConfig lokiConfig, String pattern) {
        if (live.getAppenders().containsKey(LOKI_APPENDER)) {
            log.warn("Loki appender skipped. name={} reason=already-registered-by-server", LOKI_APPENDER);
            return;
        }
        try {
            // One source of truth for the line format: the pattern this very configuration file used
            // for the file appender.
            PatternLayout layout = PatternLayout.newBuilder()
                    .withConfiguration(live)
                    .withPattern(pattern)
                    .build();
            lokiAppender = new LokiAppender(LOKI_APPENDER, null, layout, lokiConfig);
            // Bookkeeping before start(), not after: a started appender holds a manager in Log4j's
            // JVM-global registry, so a failure from here on has to leave destroy() something to stop.
            graftedAppenders.add(lokiAppender);
            lokiAppender.start();
            live.addAppender(lokiAppender);
            for (LoggerConfig logger : loggers) {
                logger.addAppender(lokiAppender, lokiConfig.minLevel(), null);
            }
            // Records logged outside the plugin's own loggers only reach Log4j's root logger, so
            // without this ref they never arrive. additivity="false" on the plugin's loggers keeps
            // their records out of the root, so the two attach points do not double-ship.
            live.getRootLogger().addAppender(lokiAppender, lokiConfig.minLevel(), null);
            // append() is a queue offer, so unlike the file appender this needs no Async wrapper.
            // Only the level on the appender matters: raising the LoggerConfig would widen the
            // dedicated file too, which is not what an operator asking for a Loki knob wants.
            log.info("Loki shipping enabled. config={} minLevel={}", lokiConfig, lokiConfig.minLevel());
        } catch (Exception | LinkageError e) {
            // Harmless on an appender that was never started, which is the likely case here.
            if (lokiAppender != null) {
                lokiAppender.stop();
            }
            log.warn("Loki shipping disabled. reason={} error={}", lokiConfig, e.toString());
        }
    }

    /**
     * Collects and starts the appenders {@code loggers} dispatch to, following {@link AsyncAppender}
     * wrappers, and returns them.
     *
     * <p>Each appender is started as it is discovered, because {@link AsyncAppender#getAppenders()}
     * only works once the appender has been started - it reads the event dispatcher that {@code start}
     * creates - so a walk performed before starting would fail.
     *
     * <p>{@code RewriteAppender} is deliberately not followed: it exposes no public accessor for the
     * appenders it wraps, so a config that nests a {@code Rewrite} cannot be supported here.
     */
    private static Set<Appender> startReachableAppenders(List<LoggerConfig> loggers) {
        Set<Appender> seen = new LinkedHashSet<>();
        Deque<Appender> pending = new ArrayDeque<>();
        for (LoggerConfig logger : loggers) {
            pending.addAll(logger.getAppenders().values());
        }
        while (!pending.isEmpty()) {
            Appender appender = pending.poll();
            if (appender == null || !seen.add(appender)) {
                continue;
            }
            appender.start();
            if (appender instanceof AsyncAppender async) {
                pending.addAll(async.getAppenders());
            }
        }
        return seen;
    }

}
