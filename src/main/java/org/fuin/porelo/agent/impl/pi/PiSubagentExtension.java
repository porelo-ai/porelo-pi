package org.fuin.porelo.agent.impl.pi;

import java.util.Map;
import org.fuin.porelo.contracts.base.Json;

/**
 * The extension that lets Pi start sub-agents, up to the number the task allows.
 *
 * <p>Pi has none of its own. The extension registers a tool that starts one more Pi per call and
 * lets a call over the number wait for its turn. It is written only for a task that allows some, so
 * with 0 there is no such tool.
 */
final class PiSubagentExtension {

    /** Auto-discovered by Pi; the name only has to be unique and end in {@code .ts}. */
    static final String FILE = "/var/lib/pi/agent/extensions/porelo-subagent.ts";

    /** The tool's name, by which {@link PiToolEvents} knows its calls. */
    static final String TOOL = "subagent";

    private PiSubagentExtension() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Returns the extension that registers the tool.
     *
     * @param limit The most sub-agents at the same time, 1 or more.
     * @return File content.
     */
    static String document(int limit) {
        return PiExtensionResources.read(
                "agent/pi/extensions/porelo-subagent.ts",
                Map.of(
                        "limit",
                        Integer.toString(limit),
                        "route",
                        Json.write(PiRoutingExtension.FILE)));
    }
}
