package org.fuin.porelo.agent.impl.pi;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Runs a script as the runner does, so a test proves what the script does rather than that its text
 * is there.
 */
final class ScriptRuns {

    private ScriptRuns() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Runs a script in a directory with {@code bash -e}, the stubs' directory first on the {@code
     * PATH}.
     *
     * @param script The script, holding no {@code ${{ }}} expression.
     * @param dir Where it runs.
     * @param stubs Directory of stand-ins for the commands it must not really run.
     * @param env What the environment adds.
     * @return What it printed and how it exited.
     * @throws IOException The script cannot be written or started.
     * @throws InterruptedException The wait was interrupted.
     */
    static Processes.Result run(
            final String script, final Path dir, final Path stubs, final Map<String, String> env)
            throws IOException, InterruptedException {
        assertThat(script)
                .as("a step's script that the runner, not bash, would expand")
                .doesNotContain("${{");
        final Path file = dir.resolve("step.sh");
        Files.writeString(file, script);
        final ProcessBuilder builder =
                new ProcessBuilder("bash", "--noprofile", "--norc", "-e", file.toString())
                        .directory(dir.toFile());
        builder.environment().putAll(env);
        builder.environment().put("PATH", stubs + ":" + System.getenv("PATH"));
        return Processes.run(builder, Duration.ofSeconds(60));
    }

    /**
     * Writes a stub command that records each call's arguments, one line per call, to {@code
     * <name>.calls} beside it, then runs the given body.
     *
     * @param stubs The stubs' directory.
     * @param name The command.
     * @param body What it does after recording, as bash.
     * @throws IOException It cannot be written.
     */
    static void stub(final Path stubs, final String name, final String body) throws IOException {
        Files.createDirectories(stubs);
        final Path file = stubs.resolve(name);
        Files.writeString(
                file,
                "#!/usr/bin/env bash\n"
                        + "printf '%s\\n' \"$*\" >> \""
                        + stubs.resolve(name + ".calls")
                        + "\"\n"
                        + body
                        + "\n");
        assertThat(file.toFile().setExecutable(true)).as("%s made executable", file).isTrue();
    }

    /**
     * Returns the calls a stub recorded.
     *
     * @param stubs The stubs' directory.
     * @param name The command.
     * @return One entry per call, its arguments joined by spaces; empty when it was never called.
     * @throws IOException The record cannot be read.
     */
    static List<String> calls(final Path stubs, final String name) throws IOException {
        final Path file = stubs.resolve(name + ".calls");
        return Files.exists(file) ? Files.readAllLines(file) : List.of();
    }
}
