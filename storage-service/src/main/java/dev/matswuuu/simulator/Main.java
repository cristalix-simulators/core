package dev.matswuuu.simulator;

import dev.matswuuu.simulator.storage.CdnPurgeUrls;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.List;

/**
 * One-shot entry point: connects to the tower, purges the CDN URLs given as arguments, and exits. The exit code
 * is the job result: 0 when the core accepted the purge, 1 when it failed, 2 on bad arguments.
 */
@Slf4j
public class Main {

    private static final int EXIT_SUCCESS = 0;
    private static final int EXIT_FAILURE = 1;
    private static final int EXIT_USAGE = 2;

    // The tower handshake waits forever and keeps reconnecting, so bad credentials would otherwise hang the job.
    private static final Duration DEADLINE = Duration.ofMinutes(2);

    static void main(String[] args) {
        System.exit(run(args));
    }

    private static int run(String[] args) {
        List<String> urls;
        try {
            urls = CdnPurgeUrls.parse(args);
        } catch (IllegalArgumentException e) {
            log.error("Invalid CDN purge arguments. reason={}", e.getMessage());
            return EXIT_USAGE;
        }
        if (urls.isEmpty()) {
            log.error("No CDN URLs to purge. Pass one or more URLs as arguments, folders ending with '/'.");
            return EXIT_USAGE;
        }

        startDeadline();

        StorageApp app = new StorageApp();
        try {
            app.init();
            return app.purge(urls) ? EXIT_SUCCESS : EXIT_FAILURE;
        } catch (RuntimeException e) {
            log.error("Storage service failed. urls={}", urls, e);
            return EXIT_FAILURE;
        } finally {
            try {
                app.destroy();
            } catch (RuntimeException e) {
                log.warn("Failed to stop storage service cleanly.", e);
            }
        }
    }

    private static void startDeadline() {
        Thread.ofVirtual().name("storage-service-deadline").start(() -> {
            try {
                Thread.sleep(DEADLINE);
            } catch (InterruptedException e) {
                return;
            }
            log.error("Storage service did not finish in time. deadline={}", DEADLINE);
            System.exit(EXIT_FAILURE);
        });
    }
}
