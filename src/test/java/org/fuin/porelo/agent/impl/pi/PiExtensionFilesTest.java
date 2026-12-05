package org.fuin.porelo.agent.impl.pi;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.fuin.porelo.agent.api.ContainerFile;
import org.fuin.porelo.agent.api.SetupContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Guards against changes to the executable extensions when loading them from resources. */
class PiExtensionFilesTest {

    @TempDir Path directory;

    @Test
    void preservesTheAskExtensionBytes() throws IOException {
        assertWrittenBytes(files(), PiAskExtension.FILE, "porelo-ask.ts");
    }

    @Test
    void preservesTheStatusExtensionBytes() throws IOException {
        assertWrittenBytes(files(), PiStatusExtension.FILE, "porelo-status.ts");
    }

    @Test
    void preservesTheRoutingExtensionBytes() throws IOException {
        assertWrittenBytes(files(), PiRoutingExtension.FILE, "porelo-route.ts");
    }

    @Test
    void preservesJsonEscapingInTheRoutingExtension() throws IOException {
        assertWrittenBytes(
                files("provider\"\\\n", "http://example.org/\"\\\n", "tok\"en\\with\nquotes"),
                PiRoutingExtension.FILE,
                "porelo-route-escaped.ts");
    }

    @Test
    void preservesPlaceholderLikeValuesInTheRoutingExtension() throws IOException {
        assertWrittenBytes(
                files("${endpoint}", "http://example.org/${token}", "${provider}"),
                PiRoutingExtension.FILE,
                "porelo-route-placeholders.ts");
    }

    private static List<ContainerFile> files() {
        return files("openrouter", "http://127.0.0.1:9419/api/v1", "porelo_pt_example");
    }

    private static List<ContainerFile> files(String provider, String endpoint, String token) {
        return new PiContainerSetup()
                .files(new SetupContext(token, "api-key", "/workspace", endpoint, provider));
    }

    private void assertWrittenBytes(List<ContainerFile> files, String destination, String fixture)
            throws IOException {
        final ContainerFile file =
                files.stream()
                        .filter(candidate -> candidate.path().equals(destination))
                        .findFirst()
                        .orElseThrow();
        final Path written = directory.resolve(fixture);
        Files.writeString(written, file.content(), StandardCharsets.UTF_8);
        try (final var expected =
                PiExtensionFilesTest.class.getResourceAsStream("extensions/" + fixture)) {
            assertThat(expected).as("captured output for %s is available", destination).isNotNull();
            assertThat(Files.readAllBytes(written))
                    .as("%s retains the captured executable bytes", destination)
                    .containsExactly(expected.readAllBytes());
        }
    }
}
