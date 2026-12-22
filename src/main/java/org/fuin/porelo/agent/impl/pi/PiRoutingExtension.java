package org.fuin.porelo.agent.impl.pi;

import java.util.Map;
import org.fuin.porelo.contracts.base.Json;

/**
 * The extension that points Pi at Porelo's broker.
 *
 * <p>Pi cannot be redirected with an environment variable: only Azure has one, and every other
 * provider's endpoint is fixed unless an extension overrides it. Extensions are auto-discovered
 * from the {@code extensions} of Pi's directory, so this is a file to place rather than a command
 * to run.
 *
 * <p><strong>Neither the provider's name nor its path is written here any more.</strong> Both were
 * constants, and changing them meant rebuilding this binary - which is exactly what pointing Pi at
 * a second provider once cost. The name arrives with the task and the path is already on the
 * endpoint Porelo hands over.
 */
final class PiRoutingExtension {

    /** Auto-discovered by Pi; the name only has to be unique and end in {@code .ts}. */
    static final String FILE = "/var/lib/pi/agent/extensions/porelo-route.ts";

    private PiRoutingExtension() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Returns the extension that sends Pi's requests to the broker instead of the provider.
     *
     * @param provider Name of the provider, as Pi already knows it.
     * @param endpoint Base URL Porelo is listening on, inside this container's namespace, with the
     *     dialect's path already on it.
     * @param token Task-scoped token to present, standing in for the real credential.
     * @return File content.
     */
    static String document(String provider, String endpoint, String token) {
        // JSON literals keep quotes and backslashes in task values from becoming source code.
        return PiExtensionResources.read(
                "agent/pi/extensions/porelo-route.ts",
                Map.of(
                        "provider", Json.write(provider),
                        "endpoint", Json.write(endpoint),
                        "token", Json.write(token)));
    }
}
