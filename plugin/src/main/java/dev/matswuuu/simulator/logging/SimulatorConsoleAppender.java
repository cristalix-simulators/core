package dev.matswuuu.simulator.logging;

import org.apache.logging.log4j.core.appender.WriterAppender;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.layout.PatternLayout;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;

/**
 * Builds the plugin's console appender onto file descriptor 1, bypassing {@code System.out}.
 *
 * <p>{@code net.minecraft.server.v1_12_R1.DedicatedServer} replaces the JVM streams during boot with
 * {@code IoBuilder.forLogger(LogManager.getRootLogger())}, so every line written to {@code System.out}
 * is re-emitted as a <em>new</em> record on the root logger. A {@code <Console target="SYSTEM_OUT">}
 * appender therefore hands its fully rendered line straight back to Log4j, which renders it a second
 * time and glues the server's own {@code [HH:mm:ss LEVEL]: } prefix in front of it. Declaring such an
 * appender anywhere the redirect is visible is enough to double every plugin line, and
 * {@code follow="true"} cannot prevent it: the redirect happens long before any plugin is loaded and
 * {@code follow} only controls whether Log4j closes the stream. Writing to the descriptor renders the
 * line exactly once and keeps the ANSI codes {@code CONSOLE_LOG_PATTERN} produces.
 *
 * <p>Built in code rather than declared in {@code log4j2-simulator.xml} because there is no XML
 * spelling of this appender: {@code Console} can only target the two JVM streams, and both are
 * re-entry streams here, while {@link WriterAppender}'s target is a {@link Writer} instance that no
 * attribute can produce. Free of Bukkit, so unlike {@link SimulatorLoggingModule} it is unit
 * testable; {@code plugin/build.gradle.kts} keeps Bukkit off the test runtime classpath.
 *
 * <p>One consequence of writing to the descriptor rather than through the stream: the plugin's
 * console records are no longer serialised against the server's own console appender the way writes to
 * {@code System.out} would be, so two independently buffered writers share one descriptor and could in
 * principle interleave inside a line. Benign in practice, because each record is a single small write
 * far below {@code PIPE_BUF}, but new all the same.
 */
final class SimulatorConsoleAppender {

    static final String NAME = "SimulatorConsole";

    private SimulatorConsoleAppender() {
    }

    static WriterAppender create(Configuration pluginConfig, String pattern) {
        return build(pluginConfig, pattern, StandardOut.WRITER);
    }

    /**
     * @param target the stream the rendered lines go to, wrapped so that it can never be closed.
     *               Exists so the tests can observe what the appender writes.
     */
    static WriterAppender create(Configuration pluginConfig, String pattern, OutputStream target) {
        return build(pluginConfig, pattern, new PrintWriter(
                new OutputStreamWriter(new Unclosable(target), StandardCharsets.UTF_8), true));
    }

    private static WriterAppender build(Configuration pluginConfig, String pattern, Writer target) {
        PatternLayout layout = PatternLayout.newBuilder()
                .withConfiguration(pluginConfig)
                .withPattern(pattern)
                .withCharset(StandardCharsets.UTF_8)
                .build();
        return WriterAppender.newBuilder()
                .setName(NAME)
                .setConfiguration(pluginConfig)
                .setLayout(layout)
                .setTarget(target)
                .build();
    }

    /**
     * The process' stdout, one stream for the life of the JVM.
     *
     * <p>Static because it is the descriptor the whole process shares, not anything the plugin owns:
     * {@link FileOutputStream#FileOutputStream(FileDescriptor)} attaches every instance it opens to
     * {@code FileDescriptor.otherParents}, a list only a real close ever prunes, so a stream per
     * appender would grow a JVM-global list on every init cycle. Never closed because closing fd 1
     * would take stdout down for the rest of the run, the server's own console included.
     */
    private static final class StandardOut {

        private static final PrintWriter WRITER = new PrintWriter(new OutputStreamWriter(
                new Unclosable(new FileOutputStream(FileDescriptor.out)), StandardCharsets.UTF_8), true);

        private StandardOut() {
        }
    }

    /**
     * A closed {@link FileDescriptor#out} makes every later write throw {@code Stream Closed}, and
     * {@link SimulatorLoggingModule#destroy()} stops every grafted appender on plugin disable, so the
     * descriptor has to survive that. Log4j 2.25.3 already shields it - {@code WriterAppender} wraps
     * the target in a {@code CloseShieldWriter} before {@code WriterManager.closeWriter()} ever sees
     * it - but that is a Log4j internal, and the plugin does not depend on it holding across versions.
     */
    private static final class Unclosable extends FilterOutputStream {

        private Unclosable(OutputStream target) {
            super(target);
        }

        @Override
        public void close() throws IOException {
            flush();
        }
    }
}