package dev.matswuuu.simulator.logging;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.Layout;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.Serializable;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.GZIPOutputStream;

/**
 * Ships plugin log records to Grafana Loki over {@code POST /loki/api/v1/push}.
 *
 * <p>Hand written on purpose. A Log4j2 appender has to be declared to Log4j through {@code @Plugin}
 * plus a generated {@code META-INF/.../Log4j2Plugins.dat}, and that route does not work from a Bukkit
 * plugin jar: {@code PluginRegistry} is a JVM-wide singleton whose classpath cache is read once,
 * during server bootstrap, long before any plugin is loaded. Shading such a jar in also risks
 * overwriting the server's own plugin cache and leaving the server with no usable appenders at all.
 * Constructing the appender in code and registering it on the live configuration avoids both, and
 * needs no dependency beyond the JDK.
 *
 * <p>{@link #append} only offers to a bounded queue, so the calling thread never touches the network.
 * A single daemon thread batches and pushes. When Loki is slow, down, or missing, records are dropped
 * and counted rather than buffered without limit: the server's own {@code logs/latest.log} stays the
 * durable record, and a game server tick must never wait on a log sink.
 *
 * <p>Delivery is at-most-once. A request that Loki accepted but whose response was lost, or timed out,
 * is counted as dropped rather than retried, so records are never shipped twice; {@link #shipped()} and
 * {@link #dropped()} therefore partition what was appended, not what Loki stored.
 *
 * <p>Status messages go to a logger deliberately outside the {@code dev.matswuuu} package: this
 * appender is attached to that logger, so reporting failures through it would feed its own failures
 * back into the queue.
 */
public class LokiAppender extends AbstractAppender {

    /** Outside {@code dev.matswuuu} on purpose - see the class comment. */
    private static final org.apache.logging.log4j.Logger STATUS = LogManager.getLogger("LokiAppender");

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration BATCH_WAIT = Duration.ofSeconds(1);
    /**
     * Log4j calls {@code stop(0, MILLISECONDS)} on every registered appender at {@code LogManager.shutdown()},
     * and {@code AbstractConfiguration.removeAppender} does the same. {@code Thread.join(0)} waits forever,
     * so the caller's timeout is clamped to this rather than honoured literally - otherwise an unreachable
     * Loki would stall the server's shutdown.
     */
    private static final Duration DEFAULT_STOP_TIMEOUT = Duration.ofSeconds(5);
    private static final int MAX_ATTEMPTS = 3;
    private static final long MIN_BACKOFF_MILLIS = 500;
    private static final long MAX_BACKOFF_MILLIS = 30_000;

    /** Loki discards a line over 256 KB, so cap well below that. */
    private static final int MAX_LINE_BYTES = 128 * 1024;
    /** Comfortably under the 4 MiB distributor-to-ingester gRPC limit. */
    private static final int MAX_BATCH_BYTES = 1024 * 1024;
    private static final int MAX_BATCH_ENTRIES = 2048;
    private static final int MAX_QUEUE_ENTRIES = MAX_BATCH_ENTRIES * 4;
    /** Bounds queued memory; the entry count alone is not a memory bound once stack traces are logged. */
    private static final long MAX_QUEUE_BYTES = 8L * 1024 * 1024;

    private final LokiConfig config;
    private final HttpClient http;
    private final BlockingQueue<Entry> queue = new ArrayBlockingQueue<>(MAX_QUEUE_ENTRIES);
    private final AtomicLong queuedBytes = new AtomicLong();
    private final AtomicLong shipped = new AtomicLong();
    private final AtomicLong dropped = new AtomicLong();
    private final AtomicBoolean started = new AtomicBoolean();
    private final AtomicBoolean stopped = new AtomicBoolean();
    private final Thread pump;

    private volatile boolean running;

    private record Entry(long timestampNanos, String line, int bytes) {
    }

    public LokiAppender(String name, Filter filter, Layout<? extends Serializable> layout, LokiConfig config) {
        super(name, filter, layout, true, Property.EMPTY_ARRAY);
        this.config = config;
        this.http = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
        this.pump = new Thread(this::pump, "simulator-loki-push");
        this.pump.setDaemon(true);
    }

    @Override
    public synchronized void start() {
        // A Thread is single use, so this is deliberately not a restart. start() is reachable twice
        // through a plugin enable/disable cycle, and a second pump.start() would throw.
        if (!started.compareAndSet(false, true)) {
            return;
        }
        running = true;
        pump.start();
        super.start();
    }

    @Override
    public void append(LogEvent event) {
        if (!running) {
            // Log4j keeps calling append() on a stopped appender. Without this the record vanishes
            // with no counter, which is the silent loss this class exists to avoid.
            dropped.incrementAndGet();
            return;
        }
        // Rendered on the calling thread on purpose: under an AsyncLogger the event is a reusable
        // object and is only safe to read here, not on the pump.
        String line = new String(getLayout().toByteArray(event), StandardCharsets.UTF_8);
        int bytes = utf8Length(line);
        if (bytes > MAX_LINE_BYTES) {
            line = truncateUtf8(line, MAX_LINE_BYTES);
            bytes = utf8Length(line);
        }
        var instant = event.getInstant();
        // Loki wants integer nanoseconds as a string, and rejects the field as a JSON number.
        long nanos = instant.getEpochSecond() * 1_000_000_000L + instant.getNanoOfSecond();
        if (queuedBytes.get() + bytes > MAX_QUEUE_BYTES
                || !queue.offer(new Entry(nanos, line, bytes))) {
            dropped.incrementAndGet();
            return;
        }
        queuedBytes.addAndGet(bytes);
    }

    @Override
    public boolean stop(long timeout, TimeUnit timeUnit) {
        if (!stopped.compareAndSet(false, true)) {
            return true;
        }
        // Signal, do not interrupt. The pump may be mid-push, and an interrupt there makes a request
        // that Loki has already accepted look like a failure. Clearing the flag lets it finish the
        // in-flight push and drain what is queued before it exits.
        running = false;
        long millis = timeout > 0 ? timeUnit.toMillis(timeout) : DEFAULT_STOP_TIMEOUT.toMillis();
        try {
            pump.join(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (pump.isAlive()) {
            // Only now, past the deadline, is a sink that will not settle worth cutting loose.
            pump.interrupt();
            STATUS.warn("Loki pump did not stop within the timeout. timeoutMillis={}", millis);
        }
        http.shutdownNow();
        if (dropped.get() > 0) {
            STATUS.warn("Loki records dropped. dropped={} shipped={}", dropped.get(), shipped.get());
        }
        return super.stop(timeout, timeUnit);
    }

    private void pump() {
        List<Entry> batch = new ArrayList<>(MAX_BATCH_ENTRIES);
        int bytes = 0;
        try {
            while (running || !queue.isEmpty()) {
                try {
                    Entry first = queue.poll(BATCH_WAIT.toMillis(), TimeUnit.MILLISECONDS);
                    if (first == null) {
                        continue;
                    }
                    batch.add(first);
                    bytes += first.bytes();
                    // A batch of exception-carrying lines can blow past the entry cap on bytes alone,
                    // and Loki rejects the whole request past 4 MiB rather than trimming it. Draining
                    // entry by entry is what lets the byte budget actually bound the batch.
                    while (batch.size() < MAX_BATCH_ENTRIES && bytes < MAX_BATCH_BYTES) {
                        Entry next = queue.poll();
                        if (next == null) {
                            break;
                        }
                        batch.add(next);
                        bytes += next.bytes();
                    }
                    push(batch);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    // stop() only interrupts after its own deadline has passed, so anything still
                    // queued is beyond saving. Count it rather than lose it silently.
                    dropped.addAndGet(queue.size());
                    return;
                } catch (Throwable t) {
                    // Throwable, not RuntimeException: an Error here would otherwise kill the thread
                    // with running still true, and every later record would be queued and dropped
                    // with nothing written anywhere.
                    dropped.addAndGet(batch.size());
                    STATUS.error("Loki pump aborted, shipping disabled. reason={}", t.toString(), t);
                    running = false;
                    return;
                } finally {
                    for (Entry entry : batch) {
                        queuedBytes.addAndGet(-entry.bytes());
                    }
                    batch.clear();
                    bytes = 0;
                }
            }
        } finally {
            dropped.addAndGet(queue.size());
        }
    }

    private void push(List<Entry> batch) {
        byte[] body = gzip(renderBody(batch));
        long backoff = MIN_BACKOFF_MILLIS;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                int status = send(body);
                if (status == 204) {
                    shipped.addAndGet(batch.size());
                    return;
                }
                if (status < 500 && status != 429) {
                    // 4xx is permanent: the same payload will never be accepted. A 3xx means the URL is
                    // wrong too, so that is an error rather than a warning.
                    dropped.addAndGet(batch.size());
                    String detail = status >= 300 && status < 400
                            ? "Loki URL looks wrong. status={} batchSize={}" : "Loki rejected the batch. status={} batchSize={}";
                    if (status >= 300 && status < 400) {
                        STATUS.error(detail, status, batch.size());
                    } else {
                        STATUS.warn(detail + " firstLineBytes={}", status, batch.size(), batch.get(0).bytes());
                    }
                    return;
                }
                STATUS.warn("Loki push failed, retrying. status={} attempt={}", status, attempt);
            } catch (PushTimeout e) {
                // Loki may already hold this batch. Retrying would ship it twice, so count it once.
                dropped.addAndGet(batch.size());
                STATUS.warn("Loki push timed out, not retried. batchSize={}", batch.size());
                return;
            } catch (IOException e) {
                STATUS.warn("Loki push failed, retrying. reason={} attempt={}", e.toString(), attempt);
            }
            if (attempt == MAX_ATTEMPTS) {
                break;
            }
            if (!sleep(backoff)) {
                dropped.addAndGet(batch.size());
                return;
            }
            backoff = Math.min(backoff * 2, MAX_BACKOFF_MILLIS);
        }
        dropped.addAndGet(batch.size());
    }

    /** Signals a response that never arrived, which must not be retried. */
    private static final class PushTimeout extends IOException {
        private PushTimeout(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private int send(byte[] body) throws IOException {
        HttpRequest.Builder request = HttpRequest.newBuilder(config.pushUri())
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .header("Content-Encoding", "gzip")
                .POST(HttpRequest.BodyPublishers.ofByteArray(body));
        if (config.tenantId() != null) {
            request.header("X-Scope-OrgID", config.tenantId());
        }
        if (config.hasCredentials()) {
            String pair = config.basicUser() + ':' + config.basicToken();
            request.header("Authorization", "Basic "
                    + Base64.getEncoder().encodeToString(pair.getBytes(StandardCharsets.UTF_8)));
        }
        CompletableFuture<HttpResponse<Void>> future =
                http.sendAsync(request.build(), HttpResponse.BodyHandlers.discarding());
        try {
            return future.get(REQUEST_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS).statusCode();
        } catch (TimeoutException e) {
            future.cancel(true);
            throw new PushTimeout("Loki request timed out", e);
        } catch (ExecutionException e) {
            throw new IOException("Loki request failed", e.getCause() == null ? e : e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PushTimeout("interrupted", e);
        }
    }

    private static boolean sleep(long millis) {
        try {
            Thread.sleep(millis);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private byte[] renderBody(List<Entry> batch) {
        StringBuilder json = new StringBuilder(batch.size() * 160 + 128);
        json.append("{\"streams\":[{\"stream\":{\"app\":");
        quote(config.appLabel(), json);
        json.append("},\"values\":[");
        for (int i = 0; i < batch.size(); i++) {
            Entry entry = batch.get(i);
            if (i > 0) {
                json.append(',');
            }
            json.append('[');
            quote(Long.toString(entry.timestampNanos()), json);
            json.append(',');
            quote(entry.line(), json);
            json.append(']');
        }
        json.append("]}]}");
        return json.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] gzip(byte[] body) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(body.length / 4 + 64);
        try (OutputStream gz = new GZIPOutputStream(out)) {
            gz.write(body);
        } catch (IOException e) {
            throw new IllegalStateException("in-memory gzip failed", e);
        }
        return out.toByteArray();
    }

    private static int utf8Length(String value) {
        int length = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < 0x80) {
                length += 1;
            } else if (c < 0x800) {
                length += 2;
            } else if (Character.isHighSurrogate(c) && i + 1 < value.length()
                    && Character.isLowSurrogate(value.charAt(i + 1))) {
                length += 4;
                i++;
            } else {
                length += 3;
            }
        }
        return length;
    }

    /** Cuts on a character boundary so the result is never a half surrogate. */
    private static String truncateUtf8(String value, int maxBytes) {
        int used = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            int size;
            if (c < 0x80) {
                size = 1;
            } else if (c < 0x800) {
                size = 2;
            } else if (Character.isHighSurrogate(c) && i + 1 < value.length()
                    && Character.isLowSurrogate(value.charAt(i + 1))) {
                size = 4;
            } else {
                size = 3;
            }
            if (used + size > maxBytes) {
                return value.substring(0, i) + "...[truncated]";
            }
            used += size;
        }
        return value;
    }

    /** Minimal JSON string escaping. The payload is the only place a record can break the request. */
    private static void quote(String value, StringBuilder out) {
        out.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                case '\b' -> out.append("\\b");
                case '\f' -> out.append("\\f");
                default -> {
                    if (c < 0x20) {
                        out.append("\\u%04x".formatted((int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        out.append('"');
    }

    /** Records shipped so far, for the install and shutdown summaries. */
    public long shipped() {
        return shipped.get();
    }

    /** Records dropped so far. Together with {@link #shipped()} this accounts for everything appended. */
    public long dropped() {
        return dropped.get();
    }

    @Override
    public String toString() {
        return "LokiAppender[name=" + getName() + ", running=" + running
                + ", queued=" + queue.size() + ", shipped=" + shipped.get() + ", dropped=" + dropped.get() + ']';
    }
}
