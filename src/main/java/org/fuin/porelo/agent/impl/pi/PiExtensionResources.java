package org.fuin.porelo.agent.impl.pi;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.fuin.porelo.agent.api.AgentException;

/** Loads extension templates without interpreting placeholders inside task values. */
final class PiExtensionResources {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([a-z]+)\\}");

    private PiExtensionResources() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Reads a UTF-8 extension and replaces its placeholders in one pass.
     *
     * @param resource Classpath resource name.
     * @param values JSON literals keyed by placeholder name.
     * @return File content.
     */
    static String read(String resource, Map<String, String> values) {
        try (final var stream =
                PiExtensionResources.class.getClassLoader().getResourceAsStream(resource)) {
            if (stream == null) {
                throw new AgentException("Missing Pi extension resource: " + resource);
            }
            final String template = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            return PLACEHOLDER
                    .matcher(template)
                    .replaceAll(
                            match -> {
                                final String value = values.get(match.group(1));
                                if (value == null) {
                                    throw new AgentException(
                                            "Missing Pi extension value: "
                                                    + match.group(1)
                                                    + " in "
                                                    + resource);
                                }
                                return Matcher.quoteReplacement(value);
                            });
        } catch (IOException ex) {
            throw new AgentException("Cannot read Pi extension resource: " + resource, ex);
        }
    }
}
