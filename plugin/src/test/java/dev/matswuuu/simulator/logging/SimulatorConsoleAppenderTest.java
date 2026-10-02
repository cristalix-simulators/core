package dev.matswuuu.simulator.logging;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.WriterAppender;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.ConfigurationSource;
import org.apache.logging.log4j.core.config.xml.XmlConfiguration;
import org.apache.logging.log4j.core.impl.Log4jLogEvent;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.apache.logging.log4j.message.SimpleMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises the console appender against an injected stream, because the only thing that distinguishes
 * it from a stock {@code <Console>} appender is which stream it writes to, and an injected stream is
 * the only one a test can read. {@link #productionOverloadIgnoresSystemOut()} is the one test that
 * takes the real target, and can therefore only assert what that target is not.
 *
 * <p>{@link SimulatorLoggingModule} itself cannot be tested here: it needs Bukkit on the test runtime
 * classpath, which {@code plugin/build.gradle.kts} deliberately keeps out. This class deliberately
 * holds no Bukkit dependency either, so it stays constructible.
 */
class SimulatorConsoleAppenderTest {

    private static final String CONFIG = "/log4j2-simulator.xml";

    private static Configuration parsed;
    private static String consolePattern;

    /**
     * Every appender this class builds. Log4j builds the manager as soon as the appender is created
     * and only releases it from a stop, so one left running stays in a JVM-global registry for the
     * life of the test JVM.
     */
    private final List<WriterAppender> appenders = new ArrayList<>();

    @AfterEach
    void stopAppenders() {
        appenders.forEach(WriterAppender::stop);
        appenders.clear();
    }

    /** Starts the appender so it would actually dispatch, and remembers it for {@link #stopAppenders()}. */
    private WriterAppender started(WriterAppender appender) {
        appender.start();
        appenders.add(appender);
        return appender;
    }

    @BeforeAll
    static void parse() throws Exception {
        URL config = SimulatorConsoleAppenderTest.class.getResource(CONFIG);
        assertNotNull(config, CONFIG + " is missing from the plugin resources");
        LoggerContext context = new LoggerContext("test");
        try (InputStream in = config.openStream()) {
            parsed = new XmlConfiguration(context, new ConfigurationSource(in, config));
            // Without this the plugin manager never builds the appenders and every accessor is empty.
            parsed.initialize();
        }
        // Exactly what SimulatorLoggingModule#attachConsole does before handing the pattern over.
        consolePattern = parsed.getStrSubstitutor().replace(SimulatorLoggingModule.CONSOLE_LOG_PATTERN);
    }

    @Test
    @DisplayName("is a WriterAppender named SimulatorConsole rendering the resolved console pattern")
    void rendersTheResolvedConsolePattern() {
        WriterAppender appender = started(
                SimulatorConsoleAppender.create(parsed, consolePattern, new ByteArrayOutputStream()));
        assertEquals("SimulatorConsole", appender.getName());

        PatternLayout layout = assertInstanceOf(PatternLayout.class, appender.getLayout());
        // An unset ${sys:CONSOLE_LOG_CHARSET} makes Log4j answer an unresolvable charset with an
        // IllegalCharsetNameException, so the charset is pinned rather than looked up.
        assertEquals(StandardCharsets.UTF_8, layout.getCharset());

        String line = layout.toSerializable(event()).stripTrailing();
        // Spring's console shape: dim ISO-8601 timestamp, coloured level right-padded to 5, the pid in
        // magenta, the thread padded to 15, the logger abbreviated to one letter per package and
        // truncated to 40, a dim colon, then the message. The ANSI escapes sit around those fields and
        // the values themselves (offset, pid) are machine specific, so assert the shape without them
        // and separately assert that they are there at all.
        String plain = line.replaceAll("\u001b\\[[0-9;]*m", "");
        assertFalse(plain.contains("${"), "unresolved pattern: " + plain);
        assertTrue(line.contains("\u001b["), "the console pattern must emit ANSI: " + line);
        assertTrue(plain.matches("^\\S+\\s+INFO\\s+\\d+\\s+\\[\\s{0,11}Server thread]\\s+"
                + "d\\.m\\.s\\.l\\.LeaderboardService\\s+:\\s+Updated leaderboard 'lb-money4'\\.$"), plain);
    }

    @Test
    @DisplayName("writes the line to the injected stream")
    void writesToTheInjectedTarget() {
        ByteArrayOutputStream target = new ByteArrayOutputStream();
        WriterAppender appender = started(SimulatorConsoleAppender.create(parsed, consolePattern, target));

        appender.append(event());

        // Only this seam can say where the line went; productionOverloadIgnoresSystemOut says where
        // it did not.
        String line = target.toString(StandardCharsets.UTF_8).stripTrailing();
        assertTrue(line.contains("Updated leaderboard 'lb-money4'."), line);
    }

    @Test
    @DisplayName("writes to file descriptor 1 and never through System.out")
    void productionOverloadIgnoresSystemOut() {
        CountingStream counting = new CountingStream();
        PrintStream original = System.out;
        try {
            // Swapped before the appender is built, not just before the write: a target derived from
            // System.out captures the stream as it stands when the writer is made, so swapping later
            // would hide exactly the mistake this guards against.
            System.setOut(new PrintStream(counting, true, StandardCharsets.UTF_8));
            WriterAppender appender = started(SimulatorConsoleAppender.create(parsed, consolePattern));
            appender.append(event());
        } finally {
            System.setOut(original);
        }

        // The one assertion the tests above cannot make, and the regression guard for the actual bug:
        // they inject their own stream, so they pass whatever the 2-arg overload really targets. The
        // rendered line therefore lands on the real fd 1, which is what this test costs the build log.
        assertEquals(0, counting.count(), "the production appender wrote through System.out");
    }

    @Test
    @DisplayName("stop() leaves the target open, because it is the process' stdout")
    void stopDoesNotCloseTheTarget() throws IOException {
        CloseTracking target = new CloseTracking();
        WriterAppender appender = started(SimulatorConsoleAppender.create(parsed, consolePattern, target));
        appender.append(event());
        int written = target.sink.size();
        assertTrue(written > 0, "nothing reached the target before stop");

        appender.stop();

        // WriterManager.releaseSub() calls Writer.close() unconditionally, and destroy() stops every
        // grafted appender on plugin disable. A closed descriptor would take stdout down with it, so
        // the wrapper downgrades close to a flush.
        assertFalse(target.closed, "stop() closed the target");
        target.write("after stop".getBytes(StandardCharsets.UTF_8));
        assertEquals(written + "after stop".length(), target.sink.size(), "the target is unusable");
    }

    private static Log4jLogEvent event() {
        return Log4jLogEvent.newBuilder()
                .setLoggerName("dev.matswuuu.simulator.logging.LeaderboardService")
                .setLoggerFqcn("test")
                .setLevel(Level.INFO)
                .setMessage(new SimpleMessage("Updated leaderboard 'lb-money4'."))
                .setTimeMillis(1_755_734_140_447L)
                .setThreadName("Server thread")
                .build();
    }

    /**
     * Counts writes instead of refusing them, because the server's real {@code System.out} logs the
     * line rather than throwing. Only the count matters.
     */
    private static final class CountingStream extends OutputStream {

        private final ByteArrayOutputStream counted = new ByteArrayOutputStream();

        private int count() {
            return counted.size();
        }

        @Override
        public void write(int b) {
            counted.write(b);
        }

        @Override
        public void write(byte[] b, int off, int len) {
            counted.write(b, off, len);
        }
    }

    private static final class CloseTracking extends FilterOutputStream {

        private final ByteArrayOutputStream sink;
        private boolean closed;

        private CloseTracking() {
            this(new ByteArrayOutputStream());
        }

        private CloseTracking(ByteArrayOutputStream sink) {
            super(sink);
            this.sink = sink;
        }

        @Override
        public void close() throws IOException {
            closed = true;
            super.close();
        }
    }
}