package org.fuin.porelo.agent.impl.pi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import org.fuin.porelo.agent.api.AgentException;
import org.fuin.porelo.agent.api.ContainerFile;
import org.fuin.porelo.agent.api.McpServer;
import org.fuin.porelo.agent.api.SetupContext;
import org.fuin.porelo.contracts.base.Json;
import org.junit.jupiter.api.Test;

/** Tests for {@link PiContainerSetup}. */
class PiContainerSetupTest {

    private static final String TOKEN = "porelo_pt_example";

    private List<ContainerFile> files(String endpoint) {
        return new PiContainerSetup()
                .files(
                        new org.fuin.porelo.agent.api.SetupContext(
                                TOKEN, "api-key", "/workspace", endpoint, "openrouter"));
    }

    /**
     * Returns one written file by its path, so a test says which file it means rather than counting
     * on the order they happen to be written in.
     */
    private static ContainerFile at(List<ContainerFile> files, String path) {
        return files.stream()
                .filter(file -> file.path().equals(path))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no file at " + path + " in " + files));
    }

    private static ContainerFile routing(List<ContainerFile> files) {
        return at(files, "/var/lib/pi/agent/extensions/porelo-route.ts");
    }

    private static ContainerFile status(List<ContainerFile> files) {
        return at(files, "/var/lib/pi/agent/extensions/porelo-status.ts");
    }

    @Test
    void writesExtensionsPiDiscoversOnItsOwn() {

        // Auto-discovered from the extensions of Pi's directory, which is why these are files
        // rather than
        // install commands.
        assertThat(files("http://127.0.0.1:9419"))
                .extracting(ContainerFile::path)
                .containsExactlyInAnyOrder(
                        "/var/lib/pi/agent/extensions/porelo-route.ts",
                        "/var/lib/pi/agent/extensions/porelo-status.ts",
                        "/var/lib/pi/agent/extensions/porelo-ask.ts",
                        PiWake.COMMAND,
                        PiWake.EXTENSION);
    }

    @Test
    void writesTheEndpointAndProviderItWasGiven() {

        // Neither is this agent's to decide any more. The dialect's path is already on the
        // endpoint - OpenRouter serves the OpenAI dialect under /api/v1, and a base without it
        // answers 404 - and the provider's name arrives with the task, so pointing Pi somewhere
        // else is no longer a change to this binary.
        assertThat(routing(files("http://127.0.0.1:9419/api/v1")).content())
                .contains("\"http://127.0.0.1:9419/api/v1\"")
                .contains("registerProvider(\"openrouter\"");
    }

    @Test
    void carriesTheTaskTokenRatherThanACredential() {

        assertThat(routing(files("http://127.0.0.1:9419")).content()).contains(TOKEN);
        assertThat(routing(files("http://127.0.0.1:9419")).ownerOnly())
                .as("it holds a token, so it is not world readable")
                .isTrue();
    }

    @Test
    void writesNoRoutingWhenNothingWasBrokered() {

        // An agent pointed at nothing would otherwise get an extension naming an endpoint that
        // does not exist, which fails later and further away.
        assertThat(files(""))
                .extracting(ContainerFile::path)
                .containsExactlyInAnyOrder(
                        "/var/lib/pi/agent/extensions/porelo-status.ts",
                        "/var/lib/pi/agent/extensions/porelo-ask.ts",
                        PiWake.COMMAND,
                        PiWake.EXTENSION);
    }

    @Test
    void survivesATokenWithCharactersThatWouldBreakTheFile() {

        final List<ContainerFile> files =
                new PiContainerSetup()
                        .files(
                                new org.fuin.porelo.agent.api.SetupContext(
                                        "tok\"en\\with\nquotes",
                                        "api-key",
                                        "/workspace",
                                        "http://127.0.0.1:9419",
                                        "openrouter"));

        assertThat(routing(files).content())
                .as("written as a JSON literal, so a stray quote cannot end the string")
                .contains("\"tok\\\"en\\\\with\\nquotes\"");
    }

    @Test
    void writesNoRoutingWhenThereIsNoTokenToPresent() {

        // The endpoint alone is half a wiring: the extension would carry an empty token, which
        // Pi rejects looking exactly like a wrong one.
        assertThat(
                        new PiContainerSetup()
                                .files(
                                        new org.fuin.porelo.agent.api.SetupContext(
                                                "  ",
                                                "api-key",
                                                "/workspace",
                                                "http://127.0.0.1:9419",
                                                "openrouter")))
                .extracting(ContainerFile::path)
                .containsExactlyInAnyOrder(
                        "/var/lib/pi/agent/extensions/porelo-status.ts",
                        "/var/lib/pi/agent/extensions/porelo-ask.ts",
                        PiWake.COMMAND,
                        PiWake.EXTENSION);
    }

    @Test
    void reportsWhatTheAgentIsDoingWhateverServesIt() {

        // The status extension is written for a brokered task and an unbrokered one alike:
        // whether the host can tell a thinking task from one waiting on a question is not a
        // property of who serves the model.
        assertThat(status(files("http://127.0.0.1:9419")).content())
                .isEqualTo(status(files("")).content());
        assertThat(status(files("")).ownerOnly())
                .as("it carries no credential, so it needs no secrecy")
                .isFalse();
    }

    @Test
    void subscribesToThePromptEventsThatMeanSomebodyIsBeingAsked() {

        // Pi emits these around every blocking prompt it puts to a person, and its own
        // documentation names reporting "waiting for user" as what they are for. They are the
        // only thing that separates a question from a long silence.
        assertThat(status(files("")).content())
                .contains("ui_prompt_start")
                .contains("ui_prompt_end")
                .contains("agent_start")
                .contains("agent_settled");
    }

    @Test
    void offersTheStateInAFileRatherThanSendingItAnywhere() {

        // The agent must not gain a way to write to the host. It writes inside its own container
        // and the host reads when it wants to; nothing is pushed.
        assertThat(status(files("")).content())
                .contains("\"/home/agent/.porelo/agent-state.json\"")
                .as("replaced atomically, so a reader never sees half a state")
                .contains("renameSync");
        assertThat(status(files("")).content())
                .as("no network of any kind")
                .doesNotContain("fetch(")
                .doesNotContain("http");
    }

    @Test
    void refusesABrokeredTaskWithoutAProvider() {

        // Porelo never sends one: no provider chosen means no endpoint either. A file naming the
        // provider "" would override nothing and fail as a wrong credential, so a blank one is
        // Porelo's regression, and saying so is what would find it.
        assertThatThrownBy(
                        () ->
                                new PiContainerSetup()
                                        .files(
                                                new SetupContext(
                                                        "porelo_pt_x",
                                                        "api-key",
                                                        "/workspace",
                                                        "http://127.0.0.1:9419",
                                                        " ")))
                .isInstanceOf(AgentException.class)
                .hasMessageContaining("empty provider");
    }

    // Harm: a task started with none gets sub-agents, or one started with some gets none or more.
    @Test
    void installsTheSubAgentToolOnlyForATaskThatAllowsSomeAndWithItsNumber() {
        final String file = "/var/lib/pi/agent/extensions/porelo-subagent.ts";

        assertThat(allowing(0)).extracting(ContainerFile::path).doesNotContain(file);
        assertThat(at(allowing(3), file).content()).contains("const LIMIT = 3;");
    }

    private static List<ContainerFile> allowing(int subagents) {
        return new PiContainerSetup()
                .files(
                        new SetupContext(
                                TOKEN,
                                "api-key",
                                "/workspace",
                                "http://127.0.0.1:9419",
                                "openrouter",
                                subagents));
    }

    private static final String GATEWAY = "http://127.0.0.1:9420/mcp";

    private static final List<McpServer> SERVERS =
            List.of(
                    new McpServer("tickets", GATEWAY, "porelo_pt_tickets"),
                    new McpServer("wiki", GATEWAY, "porelo_pt_wiki"));

    private static List<ContainerFile> withServers(
            String token, String endpoint, List<McpServer> servers) {
        return new PiContainerSetup()
                .files(
                        new SetupContext(
                                token,
                                "api-key",
                                "/workspace",
                                endpoint,
                                "openrouter",
                                0,
                                servers));
    }

    // Harm: a server the task may use is missing, or one is asked with the other's token.
    @Test
    void namesEachServerWithItsOwnTokenWhateverModelProviderTheTaskHas() {
        for (final List<ContainerFile> files :
                List.of(
                        withServers("", "", SERVERS),
                        withServers("porelo_pt_model", "http://127.0.0.1:9419/v1", SERVERS))) {
            final ContainerFile file =
                    files.stream()
                            .filter(f -> f.path().equals("/var/lib/pi/agent/mcp.json"))
                            .findFirst()
                            .orElseThrow();
            assertThat(file.ownerOnly()).as("it holds the task's tokens").isTrue();
            final Map<?, ?> servers =
                    (Map<?, ?>) ((Map<?, ?>) Json.parse(file.content())).get("mcpServers");
            assertThat(servers).hasSize(2);
            assertServer(servers.get("tickets"), "porelo_pt_tickets");
            assertServer(servers.get("wiki"), "porelo_pt_wiki");
        }
    }

    private static void assertServer(Object entry, String token) {
        final Map<?, ?> server = (Map<?, ?>) entry;
        assertThat(server.get("url")).isEqualTo(GATEWAY);
        assertThat(((Map<?, ?>) server.get("headers")).get("Authorization"))
                .isEqualTo("Bearer " + token);
    }

    @Test
    void writesNoServerFileForATaskWithoutServers() {
        assertThat(withServers("", "", List.of()))
                .extracting(ContainerFile::path)
                .doesNotContain("/var/lib/pi/agent/mcp.json");
    }

    // Harm: a value that leaves its place in the file, or a token repeated in an error.
    @Test
    void refusesAServersBadAddressOrTokenWithoutRepeatingIt() {
        for (final McpServer bad :
                List.of(
                        new McpServer("tickets", "ftp://marker.example/mcp", "porelo_pt_x"),
                        new McpServer("tickets", GATEWAY, "marker\"\nx"))) {
            assertThatThrownBy(() -> withServers("", "", List.of(bad)))
                    .as("the refused value must not be in the message")
                    .isInstanceOf(AgentException.class)
                    .hasMessageNotContaining("marker");
        }
    }
}
