package net.modcrafters.minecraft.barnyardromance;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Every log call gives as many arguments as its message has {}, so no line in the log shows a bare {} or drops a
// value, plus at most one more for a Throwable, logged as the stack trace. Every version's sources are read, core's,
// the loaders' and the disabled branches of version comments included, so a call is checked on every version.
class LogCallsScanTest {
    private static final List<String> SOURCES = List.of(SourceScan.CORE, "src/main/java", "src/gametest/java",
            "fabric/src", "neoforge/src", "forge/src");
    private static final Pattern CALL = Pattern.compile("\\b(?:LOG|LOGGER)\\.(trace|debug|info|warn|error)\\(|\\b(warnOnce)\\(");
    private static final Pattern STRING = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern THROWABLE = Pattern.compile(
            "(?:e|ex|t|error|exception|throwable|cause|problem|failure|\\w*(?:Exception|Error))|new \\w*(?:Exception|Error)\\(.*",
            Pattern.DOTALL);
    // Files with log calls whose message isn't written out in the call, so it can't be checked here.
    private static final Map<String, String> UNCHECKED = Map.of(
            "look/AnimalLooks", "warnOnce passes on its caller's message, and its callers are checked"
    );

    @Test
    void everyPlaceholderHasAnArgument() throws IOException {
        Path root = SourceScan.repoRoot();
        List<Path> dirs = new ArrayList<>();
        for (String dir : SOURCES) {
            dirs.add(root.resolve(dir));
        }
        dirs.addAll(SourceScan.versionSources(root));

        List<String> wrong = new ArrayList<>();
        Set<String> unchecked = new TreeSet<>();
        int checked = 0;
        for (Path dir : dirs) {
            for (Path file : SourceScan.javaFiles(dir)) {
                String text = Files.readString(file);
                String name = root.relativize(file).toString().replace('\\', '/');
                Matcher call = CALL.matcher(text);
                while (call.find()) {
                    int formatIndex = call.group(2) != null ? 1 : 0;
                    List<String> args = arguments(text, call.end());
                    String message = args.size() > formatIndex ? literal(args.get(formatIndex)) : null;
                    if (message == null) {
                        unchecked.add(SourceScan.modPath(dir, file));
                        continue;
                    }
                    checked++;
                    int placeholders = count(message);
                    int given = args.size() - 1 - formatIndex;
                    boolean fits = given == placeholders
                            || given == placeholders + 1 && THROWABLE.matcher(args.get(args.size() - 1)).matches();
                    if (!fits) {
                        int line = text.substring(0, call.start()).split("\n", -1).length;
                        wrong.add(name + ":" + line + " has " + placeholders + " {} and " + given + " arguments: " + message);
                    }
                }
            }
        }

        assertTrue(checked > 50, "the scan should find the mod's log calls, found " + checked);
        assertTrue(wrong.isEmpty(), "Log calls whose arguments don't match their {}:\n" + String.join("\n", wrong));
        assertEquals(new TreeSet<>(UNCHECKED.keySet()), unchecked,
                "Log calls whose message isn't a string written in the call (add a file to UNCHECKED only if its callers are checked)");
    }

    // The call's arguments as source text, from just after its opening bracket to the matching closing one.
    private static List<String> arguments(String text, int from) {
        List<String> args = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int depth = 0;
        int i = from;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '"' || c == '\'') {
                int end = i + 1;
                while (end < text.length() && text.charAt(end) != c) {
                    end += text.charAt(end) == '\\' ? 2 : 1;
                }
                current.append(text, i, end + 1);
                i = end + 1;
                continue;
            }
            if (c == '(' || c == '[' || c == '{') {
                depth++;
            } else if (c == ')' || c == ']' || c == '}') {
                if (depth == 0) {
                    break;
                }
                depth--;
            } else if (c == ',' && depth == 0) {
                args.add(current.toString().strip());
                current.setLength(0);
                i++;
                continue;
            }
            current.append(c);
            i++;
        }
        String last = current.toString().strip();
        if (!last.isEmpty() || !args.isEmpty()) {
            args.add(last);
        }
        return args;
    }

    // The message when it's one string, or strings joined with +, written in the call; null when it's anything else.
    private static String literal(String arg) {
        StringBuilder message = new StringBuilder();
        for (String part : arg.split("\\s*\\+\\s*(?=\")|(?<=\")\\s*\\+\\s*")) {
            Matcher string = STRING.matcher(part.strip());
            if (!string.matches()) {
                return null;
            }
            message.append(string.group(1));
        }
        return message.toString();
    }

    private static int count(String message) {
        int count = 0;
        for (int i = message.indexOf("{}"); i >= 0; i = message.indexOf("{}", i + 2)) {
            count++;
        }
        return count;
    }
}
