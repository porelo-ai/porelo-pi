package org.fuin.porelo.agent.impl.pi;

import java.util.Map;
import org.fuin.porelo.contracts.base.Json;

/**
 * The command Porelo runs in the container to hand Pi one line without typing it.
 *
 * <p>The line goes into a file an extension takes. Exit 0 only once it is gone; a line nobody took
 * is taken back, so Porelo's next try hands it over once. Its {@code sh} runs in any image.
 */
final class PiWake {

    /** The script {@code pi.yaml} names as the wake command; the setup writes it without a mode. */
    static final String COMMAND = "/var/lib/pi/agent/porelo-wake-line";

    /** Auto-discovered by Pi; the name only has to be unique and end in {@code .ts}. */
    static final String EXTENSION = "/var/lib/pi/agent/extensions/porelo-wake.ts";

    private static final String DIRECTORY = "/var/lib/pi/agent/porelo-wake";

    private static final String SCRIPT =
            """
            #!/bin/sh
            # Written by Porelo. Hands one line to the running Pi: exit 0 once it took it, otherwise the line
            # is taken back, so Porelo can try again later.
            set -eu
            umask 077
            dir=/var/lib/pi/agent/porelo-wake
            mkdir -p "$dir"
            # A name of its own: of two commands at once, neither replaces nor takes back the other's line.
            line=$dir/line.$$
            printf '%s\\n' "$1" >"$dir/new.$$"
            # Renamed into place, so the reader never sees half a line.
            mv "$dir/new.$$" "$line"
            tries=0
            while [ -e "$line" ]; do
                if [ "$tries" -ge 20 ]; then
                    if rm "$line" 2>/dev/null; then
                        echo "Pi did not take the line within 5 seconds: it works, asks something, or does not run" >&2
                        exit 1
                    fi
                    exit 0
                fi
                tries=$((tries + 1))
                sleep 0.25
            done
            """;

    private PiWake() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Returns the command's script.
     *
     * @return File content.
     */
    static String script() {
        return SCRIPT;
    }

    /**
     * Returns the extension that takes the line and starts a turn with it.
     *
     * @return File content.
     */
    static String extension() {
        return PiExtensionResources.read(
                "agent/pi/extensions/porelo-wake.ts", Map.of("dir", Json.write(DIRECTORY)));
    }
}
