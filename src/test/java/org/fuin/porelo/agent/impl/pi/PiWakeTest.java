package org.fuin.porelo.agent.impl.pi;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.fuin.porelo.agent.api.ContainerFile;
import org.fuin.porelo.agent.api.SetupContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

/** Harm: a wake reported as handed over that nobody took, so the message is never read. */
@Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class PiWakeTest {

    private static final String LINE = "A message waits - read it; \"now\" & $(echo x)";

    @TempDir Path home;

    @Test
    void theDefinitionNamesTheCommandTheSetupWrites() {
        assertThat(new PiAgent().definition().wakeCommandFor(LINE))
                .as("through sh, since the file carries no mode, and the line as one argument")
                .containsExactly("/bin/sh", PiWake.COMMAND, LINE);
        assertThat(
                        new PiContainerSetup()
                                .files(new SetupContext("", "api-key", "/workspace", "", "p")))
                .as("a command that is not in the container would leave the agent asleep")
                .contains(ContainerFile.of(PiWake.COMMAND, PiWake.script()));
    }

    @Test
    void endsWithZeroOnceTheLineWasTaken() throws Exception {
        final Process wake = wake();
        while (wake.isAlive() && waiting().isEmpty()) {
            Thread.sleep(20);
        }
        final Path line = waiting().getFirst();
        final String handed = Files.readString(line);
        Files.delete(line);

        assertThat(ended(wake).code()).as("the line was taken").isZero();
        assertThat(handed).as("the line as Porelo gave it").isEqualTo(LINE + "\n");
    }

    @Test
    void takesBackALineNobodyTookAndFails() throws Exception {
        final Ended wake = ended(wake());

        assertThat(wake.code()).as("nobody took the line").isEqualTo(1);
        assertThat(wake.err()).contains("did not take the line");
        try (var left = Files.list(home.resolve("porelo-wake"))) {
            assertThat(left).as("a line left behind would be handed over twice").isEmpty();
        }
    }

    @Test
    void ofTwoLinesAtOnceTheOneNobodyTookIsReported() throws Exception {
        final Process first = wake();
        final Process second = wake();
        while (waiting().size() < 2) {
            Thread.sleep(20);
        }
        Files.delete(waiting().getFirst());

        assertThat(List.of(ended(first).code(), ended(second).code()))
                .as("one line was taken, the other was not")
                .containsExactlyInAnyOrder(0, 1);
    }

    private List<Path> waiting() throws Exception {
        final Path directory = home.resolve("porelo-wake");
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        try (var files = Files.list(directory)) {
            return files.filter(file -> file.getFileName().toString().startsWith("line.")).toList();
        }
    }

    private Process wake() throws Exception {
        final Path script = home.resolve("wake");
        // Once: a second run would otherwise empty the script the first still reads.
        if (!Files.exists(script)) {
            Files.writeString(
                    script, PiWake.script().replace("/var/lib/pi/agent", home.toString()));
        }
        return new ProcessBuilder("/bin/sh", script.toString(), LINE).start();
    }

    private record Ended(int code, String out, String err) {}

    private static Ended ended(final Process process) throws Exception {
        final String out = new String(process.getInputStream().readAllBytes(), UTF_8);
        final String err = new String(process.getErrorStream().readAllBytes(), UTF_8);
        assertThat(process.waitFor(20, TimeUnit.SECONDS)).as("the script ends").isTrue();
        return new Ended(process.exitValue(), out, err);
    }
}
