package dev.matswuuu.simulator.storage;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Parses purge targets from program arguments. Like the Ayzek {@code /cdn purge} command, one argument may hold
 * several URLs separated by commas or whitespace. Domain and path rules are left to the core, which rejects the
 * whole batch on any bad URL; only absolute http(s) URLs are checked here, so a relative path fails before the
 * tower connection is opened.
 */
public final class CdnPurgeUrls {

    private static final Pattern SEPARATOR = Pattern.compile("[,\\s]+");

    private CdnPurgeUrls() {
    }

    public static List<String> parse(String... args) {
        Set<String> urls = new LinkedHashSet<>();
        for (String arg : args) {
            for (String token : SEPARATOR.split(arg.strip())) {
                if (!token.isEmpty()) {
                    urls.add(requireHttpUrl(token));
                }
            }
        }
        return List.copyOf(urls);
    }

    private static String requireHttpUrl(String url) {
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Malformed URL: " + url, e);
        }

        String scheme = uri.getScheme();
        boolean http = "https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme);
        if (!http || uri.getHost() == null) {
            throw new IllegalArgumentException("Expected an absolute http(s) URL: " + url);
        }
        return url;
    }
}
