package org.fuin.porelo.agent.impl.pi;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import org.fuin.porelo.agent.api.AgentException;
import org.junit.jupiter.api.Test;

/** Guards against silently shipping an absent or incomplete executable extension. */
class PiExtensionResourcesTest {

    @Test
    void refusesAMissingExtensionResource() {
        assertThatThrownBy(() -> PiExtensionResources.read("missing-extension.ts", Map.of()))
                .as("a missing packaged extension stops setup with its resource name")
                .isInstanceOf(AgentException.class)
                .hasMessage("Missing Pi extension resource: missing-extension.ts");
    }

    @Test
    void refusesAMissingPlaceholderValue() {
        assertThatThrownBy(
                        () ->
                                PiExtensionResources.read(
                                        "agent/pi/extensions/porelo-ask.ts", Map.of()))
                .as("an unresolved value must not reach an executable extension")
                .isInstanceOf(AgentException.class)
                .hasMessage(
                        "Missing Pi extension value: title in agent/pi/extensions/porelo-ask.ts");
    }
}
