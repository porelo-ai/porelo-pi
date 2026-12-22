package org.fuin.porelo.agent.impl.pi;

import java.util.Map;
import org.fuin.porelo.contracts.base.Json;

/**
 * The extension that lets the host see whether Pi is working, idle, or waiting for a person.
 *
 * <p><strong>Why this exists at all.</strong> Whether an agent is blocked on a question nobody
 * noticed is the one thing about a task that cannot be observed from outside: output stops either
 * way. Pi knows the answer exactly - it emits an event when it puts a prompt to somebody and
 * another when that prompt closes - but those events reach extensions only. They are not on the
 * stream its machine-readable modes serialize, so nothing outside the process can see them.
 *
 * <p><strong>Why a file rather than a message.</strong> The agent must not gain a way to write to
 * the host: that would be a third path out of the container beside the vault socket and the gate,
 * and the first one pointing outwards. So this writes a file <em>inside</em> the container, and the
 * host reads it when it wants to know. The direction of the boundary is unchanged - nothing is
 * pushed, something is offered.
 *
 * <p>The file is replaced atomically, because a reader that catches a half-written file would see a
 * state that never existed.
 */
final class PiStatusExtension {

    /** Auto-discovered by Pi; the name only has to be unique and end in {@code .ts}. */
    static final String FILE = "/var/lib/pi/agent/extensions/porelo-status.ts";

    /** Where the state is offered. Inside the container, and read by the host, never written. */
    static final String STATE_FILE = "/home/agent/.porelo/agent-state.json";

    private PiStatusExtension() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Returns the extension that records what Pi is doing.
     *
     * @return File content.
     */
    static String document() {
        return PiExtensionResources.read(
                "agent/pi/extensions/porelo-status.ts", Map.of("file", Json.write(STATE_FILE)));
    }
}
