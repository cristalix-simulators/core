package dev.matswuuu.simulator.logging;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.ConfigurationSource;
import org.apache.logging.log4j.core.config.xml.XmlConfiguration;
import org.apache.logging.log4j.core.impl.Log4jLogEvent;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.apache.logging.log4j.message.SimpleMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileWriter;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises the appender against a real HTTP endpoint, because the things that break it - JSON
 * structure, timestamp units, escaping, headers - are only observable in the bytes that go out.
 */
@Timeout(60)
class LokiAppenderTest {

    private HttpServer server;
    private PatternLayout layout;
    private final List<String> bodies = new CopyOnWriteArrayList<>();
    private final List<Map<String, List<String>>> headers = new CopyOnWriteArrayList<>();
    private volatile int status = 204;

    @BeforeEach
    void setUp() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/loki/api/v1/push", this::capture);
        server.start();

        LoggerContext context = new LoggerContext("test");
        File stub = File.createTempFile("loki-stub", ".xml");
        try (FileWriter writer = new FileWriter(stub)) {
            writer.write("<Configuration status=\"OFF\"><Appenders><Console name=\"C\">"
                    + "<PatternLayout pattern=\"%m\"/></Console></Appenders>"
                    + "<Loggers><Root level=\"info\"><AppenderRef ref=\"C\"/></Root></Loggers></Configuration>");
        }
        stub.deleteOnExit();
        Configuration configuration = new XmlConfiguration(context,
                new ConfigurationSource(new java.io.FileInputStream(stub), stub));
        configuration.initialize();        // The same pattern the module hands the appender.
        layout = PatternLayout.newBuilder().withConfiguration(configuration)
                .withPattern("%d{yyyy-MM-dd'T'HH:mm:ss.SSSXXX} %5p %pid --- [%t] %-40.40c{1.} : %msg%ex{short}%n")
                .build();
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    private void capture(HttpExchange exchange) throws java.io.IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (InputStream in = exchange.getRequestBody()) {
            in.transferTo(buffer);
        }
        String body = "gzip".equalsIgnoreCase(exchange.getRequestHeaders().getFirst("Content-Encoding"))
                ? new String(gunzip(buffer.toByteArray()), StandardCharsets.UTF_8)
                : buffer.toString(StandardCharsets.UTF_8);
        bodies.add(body);
        headers.add(exchange.getRequestHeaders());
        exchange.sendResponseHeaders(status, -1);
        exchange.close();
    }

    private LokiConfig config() {
        return new LokiConfig(
                URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/loki/api/v1/push"),
                "instance", "policy-token", "tenant-a", "simulator", Level.INFO);
    }

    private Log4jLogEvent event(String message, long millis) {
        return Log4jLogEvent.newBuilder()
                .setLoggerName("dev.matswuuu.simulator.Service")
                .setLoggerFqcn("dev.matswuuu.simulator.Service")
                .setLevel(Level.INFO)
                .setMessage(new SimpleMessage(message))
                .setTimeMillis(millis)
                .setThreadName("main")
                .build();
    }

    private String header(String name) {
        if (headers.isEmpty()) {
            return null;
        }
        for (var entry : headers.get(0).entrySet()) {
            if (entry.getKey().equalsIgnoreCase(name)) {
                return entry.getValue().get(0);
            }
        }
        return null;
    }

    private static byte[] gunzip(byte[] compressed) throws java.io.IOException {
        try (GZIPInputStream in = new GZIPInputStream(new java.io.ByteArrayInputStream(compressed));
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            in.transferTo(out);
            return out.toByteArray();
        }
    }

    @Test
    @DisplayName("pushes a well-formed Loki request with the expected headers")
    void pushesWellFormedRequest() throws Exception {
        LokiAppender appender = new LokiAppender("SimulatorLoki", null, layout, config());
        appender.start();
        try {
            appender.append(event("player joined. player=Steve \"quoted\" C:\\path\nsecond line", 1_700_000_000_000L));
            awaitRequest();

            assertEquals("application/json", header("Content-Type"));
            assertEquals("gzip", header("Content-Encoding"));
            assertEquals("tenant-a", header("X-Scope-OrgID"));
            assertEquals("Basic " + Base64.getEncoder().encodeToString("instance:policy-token".getBytes(StandardCharsets.UTF_8)),
                    header("Authorization"));

            String body = bodies.get(0);
            // The nesting matters: values must sit beside "stream", not inside it.
            assertTrue(body.startsWith("{\"streams\":[{\"stream\":{\"app\":\"simulator\"},\"values\":["), body);
            assertTrue(body.endsWith("]}]}"), body);
            // Nanoseconds as a decimal string. Loki rejects this field as a JSON number, and a
            // microsecond value is silently wrong rather than an error.
            assertTrue(body.matches("(?s).*\\[\\\"1[0-9]{18}\\\",.*"), body);
            assertTrue(body.contains("player=Steve \\\"quoted\\\""), body);
            assertTrue(body.contains("C:\\\\path"), body);
            assertTrue(body.contains("\\nsecond line"), body);
            assertEquals(1, appender.shipped());
            assertEquals(0, appender.dropped());
        } finally {
            appender.stop(5, TimeUnit.SECONDS);
        }
    }

    @Test
    @DisplayName("a permanent rejection is dropped, not retried into a duplicate")
    void permanentRejectionIsDropped() throws Exception {
        status = 400;
        LokiAppender appender = new LokiAppender("SimulatorLoki", null, layout, config());
        appender.start();
        try {
            appender.append(event("rejected", System.currentTimeMillis()));
            awaitRequest();
            Thread.sleep(1500);
            assertEquals(1, bodies.size(), "a 400 must not be retried");
            assertEquals(0, appender.shipped());
            assertEquals(1, appender.dropped());
        } finally {
            appender.stop(5, TimeUnit.SECONDS);
        }
    }

    @Test
    @DisplayName("an unreachable Loki never blocks the caller and eventually drops")
    void unreachableSinkDropsWithoutBlocking() throws Exception {
        LokiConfig dead = new LokiConfig(URI.create("http://127.0.0.1:1/loki/api/v1/push"),
                null, null, null, "simulator", Level.INFO);
        LokiAppender appender = new LokiAppender("SimulatorLoki", null, layout, dead);
        appender.start();
        try {
            long started = System.currentTimeMillis();
            appender.append(event("undeliverable", System.currentTimeMillis()));
            long elapsed = System.currentTimeMillis() - started;
            assertTrue(elapsed < 500, "append() must not touch the network, took " + elapsed + "ms");

            for (int i = 0; i < 40 && appender.dropped() == 0; i++) {
                Thread.sleep(250);
            }
            assertEquals(1, appender.dropped(), "an undeliverable record must be counted, not buffered forever");
        } finally {
            appender.stop(5, TimeUnit.SECONDS);
        }
    }

    @Test
    @DisplayName("stop flushes an in-flight push instead of losing it")
    void stopFlushesInFlight() throws Exception {
        LokiAppender appender = new LokiAppender("SimulatorLoki", null, layout, config());
        appender.start();
        appender.append(event("last words", System.currentTimeMillis()));
        // Stop immediately: the pump is most likely mid-push here. Interrupting it would report the
        // record as dropped and, on retry, push the same batch twice.
        appender.stop(10, TimeUnit.SECONDS);

        assertEquals(1, appender.shipped());
        assertEquals(0, appender.dropped());
        assertEquals(1, bodies.size(), "the batch must be sent exactly once");
    }

    @Test
    @DisplayName("stop is idempotent and the appender can be stopped without being started")
    void stopIsIdempotent() {
        LokiAppender appender = new LokiAppender("SimulatorLoki", null, layout, config());
        assertTrue(appender.stop(1, TimeUnit.SECONDS));
        assertTrue(appender.stop(1, TimeUnit.SECONDS));
    }

    @Test
    @DisplayName("every appended record is accounted for exactly once")
    void accountingIsAPartition() throws Exception {
        LokiAppender appender = new LokiAppender("SimulatorLoki", null, layout, config());
        appender.start();
        long appended = 0;
        for (int i = 0; i < 40; i++) {
            appender.append(event("record " + i, System.currentTimeMillis()));
            appended++;
        }
        appender.stop(10, TimeUnit.SECONDS);
        // Log4j keeps calling append() on a stopped appender, so post-stop records must be counted
        // rather than vanishing.
        appender.append(event("after stop", System.currentTimeMillis()));
        appended++;

        assertEquals(appended, appender.shipped() + appender.dropped(),
                "shipped + dropped must account for every appended record");
        // Exactly the one record appended after stop(), which Log4j would otherwise deliver to a
        // stopped appender and lose without a trace.
        assertEquals(1, appender.dropped());
        assertEquals(appended - 1, appender.shipped());
        // The post-stop record is counted as dropped and never reaches the wire.
        assertEquals(appended - 1, bodies.stream().mapToInt(b -> {
            int count = 0;
            int at = b.indexOf("[\"");
            while (at >= 0) {
                count++;
                at = b.indexOf("[\"", at + 1);
            }
            return count;
        }).sum());
    }

    @Test
    @DisplayName("a 5xx is retried and a 429 is retried, unlike a 4xx")
    void retryableStatusesAreRetried() throws Exception {
        for (int retryable : new int[]{500, 429}) {
            bodies.clear();
            status = retryable;
            LokiAppender appender = new LokiAppender("SimulatorLoki", null, layout, config());
            appender.start();
            appender.append(event("retry me", System.currentTimeMillis()));
            // Wait past MAX_ATTEMPTS and the exponential backoff, so a missing retry cannot hide.
            for (int i = 0; i < 120 && bodies.size() < 3; i++) {
                Thread.sleep(100);
            }
            appender.stop(5, TimeUnit.SECONDS);
            assertTrue(bodies.size() >= 3, "status " + retryable + " was not retried, saw " + bodies.size());
            assertEquals(0, appender.shipped());
            status = 204;
        }
    }

    @Test
    @DisplayName("a batch is never shipped twice, even when Loki then fails")
    void noDuplicateShipment() throws Exception {
        bodies.clear();
        status = 400;
        LokiAppender appender = new LokiAppender("SimulatorLoki", null, layout, config());
        appender.start();
        appender.append(event("doomed", System.currentTimeMillis()));
        awaitRequest();
        Thread.sleep(1500);
        assertEquals(1, bodies.size());
        assertEquals(0, appender.shipped());
    }

    private void awaitRequest() throws InterruptedException {
        for (int i = 0; i < 100 && bodies.isEmpty(); i++) {
            Thread.sleep(100);
        }
        assertFalse(bodies.isEmpty(), "no request reached the endpoint");
    }

    @Test
    @DisplayName("a long record is truncated rather than rejected by Loki")
    void truncatesOversizedRecord() throws Exception {
        LokiAppender appender = new LokiAppender("SimulatorLoki", null, layout, config());
        appender.start();
        try {
            appender.append(event("x".repeat(200_000), System.currentTimeMillis()));
            awaitRequest();
            assertTrue(bodies.get(0).contains("[truncated]"), "oversized line was not truncated");
        } finally {
            appender.stop(5, TimeUnit.SECONDS);
        }
    }

}
