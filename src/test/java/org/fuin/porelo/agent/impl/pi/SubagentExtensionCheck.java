package org.fuin.porelo.agent.impl.pi;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.fuin.porelo.agent.api.ToolEvent;
import org.fuin.porelo.contracts.base.Json;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Runs the sub-agent extension under the Node the package ships, with a stand-in for the Pi it
 * starts. Run by failsafe in the {@code dist} profile, after the tree is built.
 */
class SubagentExtensionCheck {

    private static final int LIMIT = 2;

    @TempDir Path dir;

    // Harm: more sub-agents run at the same time than the task allows.
    @Test
    void neverRunsMoreAtTheSameTimeThanTheTaskAllowsAndRunsThemAll() throws Exception {
        final Map<?, ?> run = run("five");

        assertThat(most(run)).as("the most at the same time, from " + run).isEqualTo(LIMIT);
        assertThat(texts(run))
                .as("each answer, one task beginning like an option")
                .containsExactly("did: a", "did: b", "did: c", "did: d", "did: - e");
    }

    // Harm: calls of two sub-agents share an id, and Porelo drops the second without a word.
    @Test
    void tellsEachSubAgentAndEachCallUnderAnIdOfItsOwn() throws Exception {
        final Set<Object> started = new HashSet<>();
        for (final Object said : (List<?>) run("five").get("said")) {
            final Map<?, ?> event = (Map<?, ?>) said;
            final String line =
                    Json.write(
                            Map.of(
                                    "type",
                                    "tool_execution_update",
                                    "toolCallId",
                                    "functions.subagent:0",
                                    "toolName",
                                    "subagent",
                                    "partialResult",
                                    Map.of("details", Map.of("porelo", event))));
            final List<ToolEvent> read = PiToolEvents.read(line);
            assertThat(read).as("what the adapter reads of " + event).hasSize(1);
            if (read.getFirst().phase() == ToolEvent.Phase.START) {
                started.add(read.getFirst().id());
            }
        }
        assertThat(started).as("five sub-agents with one call each").hasSize(10);
    }

    // Harm: a cancelled turn hangs on sub-agents that go on, or their places are lost for good.
    @Test
    void aCancelEndsWhatRunsStartsNothingThatWaitsAndFreesThePlaces() throws Exception {
        final Map<?, ?> run = run("cancel");

        assertThat(run.get("runs"))
                .as("two ran and ended, then two at the same time")
                .isEqualTo("++--++--");
        assertThat(texts(run))
                .containsExactly("cancelled", "cancelled", "cancelled", "did: x", "did: y");
    }

    // Harm: the agent takes a sub-agent that failed for one that is done.
    @Test
    void aSubAgentWhoseProviderRefusedIsAnErrorWithItsReason() throws Exception {
        final Map<?, ?> run = run("fail");

        assertThat(texts(run)).containsExactly("the provider refused");
        assertThat(((Map<?, ?>) ((List<?>) run.get("results")).getFirst()).get("isError"))
                .isEqualTo(true);
    }

    // Harm: the agent builds on half an answer.
    @Test
    void anAnswerCutOffAtTheOutputLimitIsAnErrorThatSaysSo() throws Exception {
        final Map<?, ?> run = run("long");

        assertThat(String.valueOf(texts(run).getFirst())).contains("cut off", "half");
        assertThat(((Map<?, ?>) ((List<?>) run.get("results")).getFirst()).get("isError"))
                .isEqualTo(true);
    }

    private static int most(Map<?, ?> run) {
        int now = 0;
        int most = 0;
        for (final char sign : ((String) run.get("runs")).toCharArray()) {
            now += sign == '+' ? 1 : -1;
            most = Math.max(most, now);
        }
        return most;
    }

    private static List<Object> texts(Map<?, ?> run) {
        return ((List<?>) run.get("results"))
                .stream()
                        .<Object>map(
                                result ->
                                        ((Map<?, ?>)
                                                        ((List<?>)
                                                                        ((Map<?, ?>) result)
                                                                                .get("content"))
                                                                .getFirst())
                                                .get("text"))
                        .toList();
    }

    private Map<?, ?> run(String wanted) throws IOException, InterruptedException {
        final Path extension = dir.resolve("porelo-subagent.ts");
        Files.writeString(extension, PiSubagentExtension.document(LIMIT), StandardCharsets.UTF_8);
        final Path out = dir.resolve("out.json");
        final Path err = dir.resolve("err.txt");
        final ProcessBuilder builder =
                new ProcessBuilder(
                                Path.of("target/tree/node/bin/node").toAbsolutePath().toString(),
                                resource("driver.mjs"),
                                extension.toString(),
                                resource("child.mjs"),
                                wanted)
                        .directory(dir.toFile())
                        .redirectOutput(out.toFile())
                        .redirectError(err.toFile());
        builder.environment().put("RUNS", dir.resolve("runs").toString());
        final Process process = builder.start();
        if (!process.waitFor(30, TimeUnit.SECONDS)) {
            process.descendants().forEach(ProcessHandle::destroyForcibly);
            process.destroyForcibly();
            throw new AssertionError("no end after 30 s, stderr: " + Files.readString(err));
        }
        assertThat(process.exitValue()).as(Files.readString(err)).isZero();
        return (Map<?, ?>) Json.parse(Files.readString(out));
    }

    private String resource(String name) throws IOException {
        try (final var stream =
                SubagentExtensionCheck.class.getResourceAsStream("subagent/" + name)) {
            assertThat(stream).as(name).isNotNull();
            final Path file = dir.resolve(name);
            Files.write(file, stream.readAllBytes());
            return file.toString();
        }
    }
}
