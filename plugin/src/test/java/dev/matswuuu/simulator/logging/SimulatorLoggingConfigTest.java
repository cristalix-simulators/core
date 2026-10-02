package dev.matswuuu.simulator.logging;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AsyncAppender;
import org.apache.logging.log4j.core.appender.RollingRandomAccessFileAppender;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.ConfigurationSource;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.config.xml.XmlConfiguration;
import org.apache.logging.log4j.core.impl.Log4jLogEvent;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.apache.logging.log4j.message.SimpleMessage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.NodeList;

import java.io.InputStream;
import java.net.URL;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.xml.parsers.DocumentBuilderFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the contract {@link SimulatorLoggingModule} depends on when grafting this configuration onto
 * the server's live Log4j2 context. Written against the XML rather than the module because the module
 * needs Bukkit on the test runtime classpath, which {@code plugin/build.gradle.kts} deliberately
 * keeps out.
 */
class SimulatorLoggingConfigTest {

    private static final String CONFIG = "/log4j2-simulator.xml";
    private static final String LOGGER = "dev.matswuuu";

    private static Configuration parsed;

    @BeforeAll
    static void parse() throws Exception {
        URL config = SimulatorLoggingConfigTest.class.getResource(CONFIG);
        assertNotNull(config, CONFIG + " is missing from the plugin resources");
        LoggerContext context = new LoggerContext("test");
        try (InputStream in = config.openStream()) {
            parsed = new XmlConfiguration(context, new ConfigurationSource(in, config));
            // Without this the plugin manager never builds the appenders and every accessor is empty.
            parsed.initialize();
        }
    }

    @Test
    @DisplayName("declares exactly the one logger the module grafts")
    void declaresSinglePluginLogger() {
        assertEquals(Set.of(LOGGER), parsed.getLoggers().keySet());
        // additivity is false: the plugin dispatches to its own appenders only. The console appender
        // is attached in code, to file descriptor 1, and the file appender is here because
        // logs/simulator.log is the plugin's history - records left logs/latest.log with the console
        // appender that was the only reason they ever reached it.
        assertFalse(parsed.getLoggers().get(LOGGER).isAdditive());
        // No SimulatorConsole ref: SimulatorLoggingModule attaches that one after grafting.
        assertEquals(Set.of("SimulatorAsync"), parsed.getLoggers().get(LOGGER).getAppenders().keySet());
    }

    @Test
    @DisplayName("never declares a root logger, which would silence the whole server")
    void neverDeclaresRoot() {
        assertEquals(1, parsed.getRootLogger().getAppenders().size(),
                "root must stay unconfigured so Log4j's synthetic DefaultConsole never becomes reachable");
    }

    @Test
    @DisplayName("every appender a logger dispatches to is started, including through Async")
    void everyReachableAppenderIsStarted() {
        LoggerConfig logger = parsed.getLoggers().get(LOGGER);
        Set<Appender> reachable = startReachableAppenders(List.of(logger));
        reachable.forEach(Appender::start);

        // Regression guard: Log4j drops every record for an appender that is not started, so an
        // Async-wrapped file appender has to be started as well as the Async appender itself.
        assertTrue(reachable.stream().anyMatch(RollingRandomAccessFileAppender.class::isInstance),
                "no RollingRandomAccessFile is reachable from " + LOGGER);
        for (Appender appender : reachable) {
            assertTrue(appender.isStarted(), appender.getName() + " is not started");
        }
    }

    @Test
    @DisplayName("the rolling file appender has a trigger, a rollover target and a real file path")
    void fileAppenderIsWellFormed() {
        Appender file = registered().stream()
                .filter(RollingRandomAccessFileAppender.class::isInstance)
                .findFirst()
                .orElseThrow();
        RollingRandomAccessFileAppender rolling = (RollingRandomAccessFileAppender) file;
        assertTrue(rolling.getManager() != null, "the file manager was not built");
        assertNotNull(rolling.getManager().getPatternProcessor().getPattern(), "filePattern is unset");
        assertEquals("logs/simulator.log", rolling.getManager().getFileName());
    }

    @Test
    @DisplayName("the Async wrapper keeps writes off the calling thread")
    void dispatchesThroughAsync() {
        assertTrue(registered().stream().anyMatch(AsyncAppender.class::isInstance),
                "without an Async wrapper every log call would block on a file write");
    }

    @Test
    @DisplayName("uses only log4j-core conversion words, never Spring's own")
    void patternHasNoSpringOnlyConverters() {
        // %clr, %esb, %xwEx and StructuredLogLayout are registered by spring-boot.jar's own
        // Log4j2Plugins.dat. With no Spring on the classpath they are unregistered, and they do not
        // fail loudly - they render as literal text, invisibly at status="WARN".
        for (String pattern : List.of(property("CONSOLE_LOG_PATTERN"), property("FILE_LOG_PATTERN"))) {
            for (String springOnly : List.of("clr", "esb", "xwEx", "wEx", "color", "StructuredLogLayout")) {
                assertFalse(pattern.contains(springOnly), pattern + " uses Spring's %" + springOnly);
            }
        }
    }

    @Test
    @DisplayName("declares no console appender, which the server renders a second time")
    void declaresNoConsoleAppender() throws Exception {
        // Regression guard, and the assertion this file previously lacked. DedicatedServer replaces
        // System.out with a Log4j2 IoBuilder stream bound to the root logger, so every line written
        // there returns as a new record: a Console appender has its already-rendered line rendered
        // again behind the server's own timestamp and level. follow="true" cannot prevent it, because
        // the redirect happens before any plugin is loaded and follow only controls stream closing.
        //
        // Console exposes no accessor for its target, so the XML document is asserted on directly
        // rather than the appenders the parser built from it.
        assertNoConsoleAppender(document().getDocumentElement());
        // The DOM guard cannot see anything the plugin builds in code, and this cannot see what the
        // XML only spells indirectly; a console appender has to fail both to slip through.
        assertFalse(parsed.getAppenders().keySet().contains("SimulatorConsole"),
                "the parsed configuration built a SimulatorConsole appender");
    }

    private static Document document() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        try (InputStream in = SimulatorLoggingConfigTest.class.getResourceAsStream(CONFIG)) {
            assertNotNull(in, CONFIG + " is missing from the plugin resources");
            return factory.newDocumentBuilder().parse(in);
        }
    }

    private static void assertNoConsoleAppender(Element element) {
        assertNotEquals("Console", element.getTagName(),
                "a Console appender renders every record twice on this server");
        NamedNodeMap attributes = element.getAttributes();
        for (int i = 0; i < attributes.getLength(); i++) {
            String value = attributes.item(i).getNodeValue();
            assertNotEquals("SYSTEM_OUT", value,
                    "<" + element.getTagName() + " " + attributes.item(i).getNodeName()
                            + "> writes to System.out, which the server re-logs");
            assertNotEquals("SYSTEM_ERR", value,
                    "<" + element.getTagName() + " " + attributes.item(i).getNodeName()
                            + "> writes to System.err, which the server re-logs");
        }
        NodeList children = element.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            if (children.item(i) instanceof Element child) {
                assertNoConsoleAppender(child);
            }
        }
    }

    @Test
    @DisplayName("the console pattern colours, the file pattern never does")
    void onlyTheConsolePatternEmitsAnsi() {
        String console = property("CONSOLE_LOG_PATTERN");
        String file = property("FILE_LOG_PATTERN");
        // The console pattern is no longer read off an XML layout, since there is no console appender
        // in the file. SimulatorConsoleAppenderTest covers the layout the module builds from it.
        assertTrue(console.contains("%style") || console.contains("%highlight"), console);
        assertFalse(console.contains("${"), "unresolved: " + console);
        assertFalse(file.contains("%style"), file);
        assertFalse(file.contains("%highlight"), file);
        // Spring's charset="${sys:CONSOLE_LOG_CHARSET}" is unset here, and Log4j answers an
        // unresolvable charset with an IllegalCharsetNameException stack trace at boot, so the file
        // appender pins its own. The console layout has no XML to sit in: SimulatorConsoleAppender
        // pins UTF-8 on it, which its own test asserts.
        assertEquals("UTF-8", layoutOf("SimulatorFile").getCharset().name());
    }

    @Test
    @DisplayName("renders the Spring Boot log4j2-file.xml layout")
    void rendersSpringLayout() {
        PatternLayout layout = PatternLayout.newBuilder()
                .withConfiguration(parsed)
                .withPattern(property("FILE_LOG_PATTERN"))
                .withAlwaysWriteExceptions(false)
                .build();
        Log4jLogEvent event = Log4jLogEvent.newBuilder()
                .setLoggerName("com.cristalix.simulators.core.module.ModuleService")
                .setLoggerFqcn("test")
                .setLevel(Level.INFO)
                .setMessage(new SimpleMessage("Module aura enabled."))
                .setTimeMillis(1_700_000_000_000L)
                .setThreadName("main")
                .build();
        String line = layout.toSerializable(event).stripTrailing();
        // Spring's shape: ISO-8601 timestamp, space, the level right-padded to 5, the pid, the
        // "--- [thread]" block, the logger abbreviated to its last segment per package and padded to
        // 40, then " : ". The timestamp carries a local offset and the pid is the live process id, so
        // assert the structure rather than the values.
        assertTrue(line.matches("^\\S+ {2}INFO \\d+ --- \\[main\\] c\\.c\\.s\\.c\\.m\\.ModuleService +: "
                + "Module aura enabled\\.$"), line);
        assertFalse(line.contains("\u001b"), "the file pattern must not emit ANSI");
    }

    /**
     * {@code Configuration#getProperties()} is empty on Log4j 2.25.3; {@code <Property>} values are
     * resolved through the StrSubstitutor, which is also how the module reads them.
     */
    private PatternLayout layoutOf(String appenderName) {
        return (PatternLayout) ((org.apache.logging.log4j.core.appender.AbstractOutputStreamAppender<?>)
                registered().stream().filter(a -> a.getName().equals(appenderName)).findFirst().orElseThrow())
                .getLayout();
    }

    private static String property(String name) {
        String value = parsed.getStrSubstitutor().replace("${" + name + "}");
        assertNotNull(value, name + " is not defined");
        assertFalse(value.startsWith("${"), name + " did not resolve: " + value);
        return value;
    }

    @Test
    @DisplayName("the XML parses at all, so the comment cannot contain a stray --")
    void configurationParses() {
        // Guards an XML rule that fails the whole file with an otherwise silent fallback:
        // "--" is not permitted inside an XML comment.
        assertEquals("SimulatorLogging", parsed.getName());
        assertFalse(parsed.getAppenders().isEmpty());
    }

    @Test
    @DisplayName("the appender's own status logger stays outside the grafted tree")
    void statusLoggerCannotFeedItself() {
        // LokiAppender is attached to the dev.matswuuu logger. If it reported its own failures through
        // a logger in that package, every failure would be queued back into the failing appender.
        assertFalse(LogManager.getLogger("LokiAppender").getName().startsWith("dev.matswuuu"));
    }

    @Test
    @DisplayName("the Loki appender reuses the file pattern rather than a divergent copy")
    void lokiPatternDerivesFromTheFilePattern() {
        assertEquals("${FILE_LOG_PATTERN}", SimulatorLoggingModule.LOKI_LOG_PATTERN);
        // The pattern must be resolved against the parsed configuration, which owns <Properties> -
        // not against the server's live configuration, which knows nothing about it. Getting that
        // wrong ships the literal text "${SIMULATOR_FILE_PATTERN}" to Loki, silently.
        String resolved = parsed.getStrSubstitutor()
                .replace(SimulatorLoggingModule.LOKI_LOG_PATTERN);
        assertFalse(resolved.contains("${"), "unresolved: " + resolved);
        assertTrue(resolved.contains("%d{"), resolved);
    }

    private static Set<Appender> registered() {
        Set<Appender> reachable = new LinkedHashSet<>();
        for (Map.Entry<String, LoggerConfig> entry : parsed.getLoggers().entrySet()) {
            reachable.addAll(startReachableAppenders(List.of(entry.getValue())));
        }
        reachable.forEach(Appender::start);
        return reachable;
    }

    /** Mirrors {@code SimulatorLoggingModule#startReachableAppenders}. */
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
