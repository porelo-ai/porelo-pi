package org.fuin.porelo.agent.impl.pi;

import java.util.List;
import java.util.Map;
import org.fuin.porelo.agent.api.Finding;
import org.fuin.porelo.agent.impl.pi.PiFindings.JsonFile;
import org.jspecify.annotations.Nullable;

/**
 * Which providers Pi is configured for, whether Pi accepts its files, and the order in which Porelo
 * names what it finds: the default the person gave Pi first, then the ones Porelo has in the order
 * Pi prefers them, any other last.
 */
final class PiProviderRoutes {

    static final String COPILOT = "github-copilot";
    static final String OPENROUTER = "openrouter";
    static final String ANTHROPIC = "anthropic";

    /** Providers Porelo declares under Pi's same id, in the order of Pi's own default models. */
    static final List<String> PROVIDERS =
            List.of(ANTHROPIC, "openai", "google", COPILOT, OPENROUTER);

    /** One provider's finding, kept with its name only to put it in order. */
    record Route(Object provider, Finding finding) {}

    private PiProviderRoutes() {}

    static Map<?, ?> configuredProviders(final JsonFile models) {
        return models.root().get("providers") instanceof Map<?, ?> providers ? providers : Map.of();
    }

    /** Pi rejects the whole file for a key that is empty or no text. */
    static boolean isValidProvider(final Object entry) {
        return !(entry instanceof Map<?, ?> map)
                || !map.containsKey("apiKey")
                || PiFindings.isSet(map.get("apiKey"));
    }

    /**
     * Returns the name a credential goes by: a provider moved to another address is none Porelo
     * has, whichever file holds its key, which the empty name says.
     */
    static Object portable(final Object provider, final Map<?, ?> configured) {
        return configured.get(provider) instanceof Map<?, ?> map && map.containsKey("baseUrl")
                ? ""
                : provider;
    }

    /** Pi takes a default only with its model. */
    static @Nullable String preferredProvider(final JsonFile settings) {
        return settings.root().get("defaultProvider") instanceof String provider
                        && settings.root().get("defaultModel") instanceof String
                ? provider
                : null;
    }

    /** One entry that fails this makes Pi refuse the whole file, measured on 1.4.0. */
    static boolean isValid(final Object entry) {
        if (!(entry instanceof Map<?, ?> map)) {
            return false;
        }
        return switch (String.valueOf(map.get("type"))) {
            case "api_key" ->
                    (map.get("key") == null || map.get("key") instanceof String)
                            && (map.get("env") == null
                                    || map.get("env") instanceof Map<?, ?> env
                                            && env.values().stream()
                                                    .allMatch(String.class::isInstance));
            case "oauth" ->
                    map.get("access") instanceof String
                            && map.get("refresh") instanceof String
                            && map.get("expires") instanceof Number;
            default -> false;
        };
    }

    static int rank(final Object provider, final @Nullable String preferred) {
        if (provider.equals(preferred)) {
            return -1;
        }
        final int index = PROVIDERS.indexOf(provider);
        return index < 0 ? PROVIDERS.size() : index;
    }
}
