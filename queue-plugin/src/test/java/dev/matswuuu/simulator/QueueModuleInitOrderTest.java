package dev.matswuuu.simulator;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Guards the init order of {@code QueueModule}.
 *
 * <p>{@code AbstractModule.init()} is the only place that runs {@code preInit()}, and that is
 * where {@code QueueModule} creates and assigns {@code realmService}, {@code queueService} and
 * {@code restartService}. An {@code init()} override that reads those fields before calling
 * {@code super.init()} sees {@code null} and dies on the first dereference during
 * {@code onEnable} - which is exactly how {@code RealmInitializer} used to throw a
 * NullPointerException on the queue server.
 *
 * <p>This is a source-level check rather than a behavioural one on purpose: {@code QueueModule}
 * reaches {@code CoreApi}, {@code IRealmService.get()} and the Bukkit scheduler statics from
 * {@code preInit()}, and {@code bukkit-api}/{@code diamondpaper} are {@code compileOnly} on this
 * module's classpath, so the class cannot be exercised from a test without dragging the server API
 * and its shaded Jackson into the test runtime.
 */
class QueueModuleInitOrderTest {

    private static final String RELATIVE_SOURCE = "src/main/java/dev/matswuuu/simulator/QueueModule.java";

    private static final String RELATIVE_QUEUE_SERVICE =
            "src/main/java/dev/matswuuu/simulator/queue/QueueService.java";

    /** {@code this.queueService = ...} or the equally idiomatic unqualified {@code queueService = ...}. */
    private static final Pattern ASSIGNMENT =
            Pattern.compile("(?:this\\s*\\.\\s*)?\\b(\\w+)\\s*=(?![=>])");

    /**
     * Instance field declarations of the class, excluding methods (a {@code (} after the name) and
     * static constants, which preInit cannot leave null.
     */
    private static final Pattern FIELD_DECLARATION = Pattern.compile(
            "^\\s*(?:(?:public|protected|private)\\s+)(?!static\\b)(?:final\\s+)?"
                    + "[\\w.<>,\\[\\]?]+\\s+(\\w+)\\s*(?:=[^;]*)?;", Pattern.MULTILINE);

    @Test
    void initDoesNotReadFieldsAssignedByPreInitBeforeSuperInit() {
        String source = stripCommentsAndLiterals(readSource());

        String preInit = methodBody(source, "preInit");
        String init = methodBody(source, "init");

        int superInit = init.indexOf("super.init()");
        if (superInit < 0) {
            fail("QueueModule.init() no longer calls super.init(), so preInit() never runs and every"
                    + " field it assigns stays null");
        }

        Set<String> declared = declaredFields(source);
        Set<String> assigned = assignedIn(preInit, declared);
        if (assigned.isEmpty()) {
            fail("QueueModule.preInit() no longer assigns any declared field, so this guard no longer"
                    + " covers anything - update it to match the new lifecycle");
        }

        for (String field : assigned) {
            // Only `this.<field>` counts as reading the field. A bare `<field>` may be a local of
            // the same name, which is the pattern SimulatorModule and EventModule use, so matching
            // on the identifier alone would forbid that valid shape.
            int firstUse = firstQualifiedUse(init, field);
            if (firstUse < 0) {
                continue;
            }
            assertTrue(firstUse > superInit,
                    () -> "QueueModule.init() reads 'this." + field + "' before super.init(), but that"
                            + " field is only assigned by preInit(), which super.init() is what runs. It"
                            + " is still null here, which is the NullPointerException reported from"
                            + " RealmInitializer.<init>.");
        }
    }

    @Test
    void realmInfoIsConfiguredBeforeTheQueuePushesIt() {
        String init = methodBody(stripCommentsAndLiterals(readSource()), "init");

        int realmInitializer = init.indexOf("new RealmInitializer(");
        int queueInit = init.indexOf("queueService.init()");

        if (realmInitializer < 0) {
            fail("QueueModule.init() no longer constructs a RealmInitializer, so the realm info is"
                    + " never populated from config");
        }
        if (queueInit < 0) {
            fail("QueueModule.init() no longer calls queueService.init(), so the configured realm info"
                    + " is never pushed to the socket");
        }

        int setStatus = init.indexOf("setStatus(");
        if (setStatus < 0) {
            fail("QueueModule.init() no longer sets the realm status, so the queue would advertise a"
                    + " realm that still reports its pre-start status");
        }

        // QueueService.init() calls realmService.forceUpdate(), which is the only push of this
        // realm's info anywhere in the codebase. Anything that mutates RealmInfo has to happen
        // before it, or the backend keeps the unconfigured values with nothing to correct them.
        assertTrue(realmInitializer < queueInit,
                "RealmInitializer must run before queueService.init(), because QueueService.init()"
                        + " calls realmService.forceUpdate() and would push realm info that is still"
                        + " unconfigured");
        assertTrue(setStatus < queueInit,
                "The realm status must be set before queueService.init(), because"
                        + " QueueService.init() calls realmService.forceUpdate() and would push the"
                        + " realm with its pre-start status");
    }

    @Test
    void queueServiceInitStillPushesTheConfiguredRealm() {
        // The ordering above only matters while this push exists; drop it and the two ordering
        // assertions become vacuous rather than protecting anything.
        String source = stripCommentsAndLiterals(
                readSource("src/main/java/dev/matswuuu/simulator/queue/QueueService.java"));

        assertTrue(methodBody(source, "init").contains("forceUpdate()"),
                "QueueService.init() no longer calls realmService.forceUpdate(), so the configured"
                        + " realm info is never pushed to the backend");
    }

    private static String readSource() {
        return readSource(RELATIVE_SOURCE);
    }

    private static String readSource(String relative) {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null) {
            Path candidate = dir.resolve(relative);
            if (Files.isRegularFile(candidate)) {
                try {
                    return Files.readString(candidate);
                } catch (IOException e) {
                    throw new UncheckedIOException("Failed to read " + candidate, e);
                }
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException(
                "Could not locate " + relative + " walking up from " + Path.of("").toAbsolutePath());
    }

    private static Set<String> declaredFields(String source) {
        Set<String> fields = new LinkedHashSet<>();
        Matcher matcher = FIELD_DECLARATION.matcher(stripCommentsAndLiterals(source));
        while (matcher.find()) {
            fields.add(matcher.group(1));
        }
        return fields;
    }

    private static Set<String> assignedIn(String methodBody, Set<String> declaredFields) {
        Set<String> fields = new LinkedHashSet<>();
        Matcher matcher = ASSIGNMENT.matcher(methodBody);
        while (matcher.find()) {
            // Restricting to declared fields drops local variables and method parameters, which
            // preInit assigning them is normal and says nothing about init() ordering.
            String name = matcher.group(1);
            if (declaredFields.contains(name)) {
                fields.add(name);
            }
        }
        return fields;
    }

    /** First read of the field as {@code this.<identifier>}, or -1 if it is never qualified. */
    private static int firstQualifiedUse(String methodBody, String identifier) {
        Matcher matcher = Pattern
                .compile("\\bthis\\s*\\.\\s*" + Pattern.quote(identifier) + "\\b")
                .matcher(methodBody);
        return matcher.find() ? matcher.start() : -1;
    }

    private static String methodBody(String source, String methodName) {
        // Anchored to a declaration at the start of a line so a nested or anonymous class with its
        // own `void init()` earlier in the file cannot retarget the match.
        Matcher matcher = Pattern
                .compile("^\\s*(?:(?:public|protected|private|static|final|abstract)\\s+)*void\\s+"
                        + Pattern.quote(methodName) + "\\s*\\(", Pattern.MULTILINE)
                .matcher(source);
        if (!matcher.find()) {
            return fail("Could not find a declaration of 'void " + methodName + "()' in the source");
        }
        int signature = matcher.start();
        int open = source.indexOf('{', signature);
        if (open < 0) {
            fail("Method '" + methodName + "' has no body in QueueModule.java");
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
        return fail("Unbalanced braces in method '" + methodName + "' of QueueModule.java");
    }

    /**
     * Blanks out comments and string/char literals so that brace matching and identifier scans see
     * only real code.
     */
    private static String stripCommentsAndLiterals(String source) {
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

}
