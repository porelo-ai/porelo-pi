package org.fuin.porelo.agent.impl.pi;

import java.util.Map;
import org.fuin.porelo.contracts.base.Json;

/**
 * The extension that gives Pi a way to ask the person, one the host can see.
 *
 * <p><strong>Why this exists at all.</strong> Pi has no tool to ask a person. A question the model
 * writes as text ends its run like any other answer, so nothing on Pi's screen or in what it
 * reports tells a question waiting for an answer from a turn that is done. Pi does tell its own
 * dialogs apart: it draws their title on the screen. So this extension gives the model a tool that
 * asks through a dialog with a fixed title, and {@code pi.yaml} declares that title as waiting.
 *
 * <p>Without a person - an unattended run, where Pi has no dialogs - the tool answers at once and
 * tells the model to decide itself, so the run never hangs on a question nobody sees.
 */
final class PiAskExtension {

    /** Auto-discovered by Pi; the name only has to be unique and end in {@code .ts}. */
    static final String FILE = "/var/lib/pi/agent/extensions/porelo-ask.ts";

    /** The dialog's title, which {@code pi.yaml} reads as waiting. */
    static final String TITLE = "Pi asks you";

    private PiAskExtension() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Returns the extension that registers the tool to ask the person.
     *
     * @return File content.
     */
    static String document() {
        return PiExtensionResources.read(
                "agent/pi/extensions/porelo-ask.ts", Map.of("title", Json.write(TITLE)));
    }
}
