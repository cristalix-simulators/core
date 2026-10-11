package dev.matswuuu.simulator;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolves and reads the repository files that the guards in this module assert on.
 *
 * <p>{@code queue-plugin} classes reach {@code net.minecraft.server.v1_12_R1}, {@code ru.cristalix}
 * statics and the Bukkit scheduler, all of which are {@code compileOnly} here, so they cannot be
 * instantiated from a test. A guard for those invariants has to read the file instead, and the
 * resolution and comment-stripping machinery is shared by every such guard so it lives here once.
 */
final class JavaSource {

    private JavaSource() {
    }

    /**
     * Locates a repository file, given a path relative to a module or repository root.
     *
     * <p>Walking up from the working directory means a guard can name a path like
     * {@code src/main/java/dev/matswuuu/simulator/QueueModule.java} without knowing whether the
     * test task runs from the module directory or from the repository root.
     */
    static Path resolve(String relative) {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null) {
            Path candidate = dir.resolve(relative);
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException(
                "Could not locate " + relative + " walking up from " + Path.of("").toAbsolutePath());
    }

    /** Reads a repository file as UTF-8 text. See {@link #resolve(String)}. */
    static String read(String relative) {
        Path candidate = resolve(relative);
        try {
            return Files.readString(candidate);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read " + candidate, e);
        }
    }

    /**
     * Blanks out comments and string/char literals so that brace matching and identifier scans see
     * only real code.
     *
     * <p>The guards assert on calls that the code around them explains in prose, so scanning raw
     * text would happily match the prose and pass forever.
     */
    static String stripCommentsAndLiterals(String source) {
        StringBuilder out = new StringBuilder(source.length());
        int i = 0;
        while (i < source.length()) {
            char c = source.charAt(i);
            char next = i + 1 < source.length() ? source.charAt(i + 1) : '\0';
            if (c == '/' && next == '/') {
                i = skipTo(source, i + 2, '\n');
            } else if (c == '/' && next == '*') {
                int end = source.indexOf("*/", i + 2);
                i = end < 0 ? source.length() : end + 2;
            } else if (c == '"' || c == '\'') {
                out.append(' ');
                i = skipLiteral(source, i + 1, c);
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    private static int skipTo(String source, int from, char terminator) {
        int i = source.indexOf(terminator, from);
        return i < 0 ? source.length() : i + 1;
    }

    private static int skipLiteral(String source, int from, char quote) {
        int i = from;
        while (i < source.length()) {
            char c = source.charAt(i);
            if (c == '\\') {
                i += 2;
            } else if (c == quote || c == '\n') {
                return i + 1;
            } else {
                i++;
            }
        }
        return i;
    }

    /**
     * Returns the body of the first {@code void methodName(...)} whose declaration starts a line,
     * brace-matched so a nested or anonymous class cannot end the search early.
     *
     * @throws IllegalStateException if there is no such declaration, or its braces do not balance
     */
    static String methodBody(String source, String methodName) {
        Matcher matcher = Pattern
                .compile("^\\s*(?:(?:public|protected|private|static|final|abstract)\\s+)*void\\s+"
                        + Pattern.quote(methodName) + "\\s*\\(", Pattern.MULTILINE)
                .matcher(source);
        if (!matcher.find()) {
            throw new IllegalStateException(
                    "Could not find a declaration of 'void " + methodName + "()' in the source");
        }
        int open = source.indexOf('{', matcher.start());
        if (open < 0) {
            throw new IllegalStateException("Method '" + methodName + "' has no body");
        }
        int depth = 0;
        for (int i = open; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}' && --depth == 0) {
                return source.substring(open + 1, i);
            }
        }
        throw new IllegalStateException("Unbalanced braces in method '" + methodName + "'");
    }

}