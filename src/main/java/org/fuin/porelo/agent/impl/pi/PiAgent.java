package org.fuin.porelo.agent.impl.pi;

import java.util.List;
import java.util.Map;
import org.fuin.porelo.agent.api.AgentContracts;
import org.fuin.porelo.agent.api.AgentEnd;
import org.fuin.porelo.agent.api.AnswerUsage;
import org.fuin.porelo.agent.api.ContainerSetup;
import org.fuin.porelo.agent.api.CredentialExtractor;
import org.fuin.porelo.agent.api.Finder;
import org.fuin.porelo.agent.api.HeadlessCommandBuilder;
import org.fuin.porelo.agent.api.HeadlessFlags;
import org.fuin.porelo.agent.api.ImageLayer;
import org.fuin.porelo.agent.api.LogFormatter;
import org.fuin.porelo.agent.api.RunRequest;
import org.fuin.porelo.agent.api.ToolEvent;
import org.fuin.porelo.agent.api.YamlAgent;
import org.fuin.porelo.agent.support.PiFamilyJsonFormatter;
import org.fuin.porelo.agent.wire.UsageReaders;
import org.fuin.porelo.wire.adapter.AdapterDescription;
import org.jspecify.annotations.Nullable;

/**
 * Pi.
 *
 * <p>The endpoint and the token go into an extension Pi discovers, because it has no variable for
 * either; its JSON events are rendered for the log, because a raw one can hold a whole file; and
 * what it finds of itself on the host, and what an import takes, depend on what Pi's files hold.
 * The usage of a run is read from the provider's answers its proxy saw, in the formats Pi speaks.
 * Everything else is {@code pi.yaml}. The describe names every function this class answers,
 * including those it reads from the definition.
 */
public final class PiAgent extends YamlAgent {

    /** Constructor. */
    public PiAgent() {
        super("pi", UsageReaders.declaration());
    }

    /**
     * Names the agent service, every function it serves and the credential kinds it takes.
     *
     * @return The adapter description.
     */
    @Override
    public AdapterDescription describe() {
        return AdapterDescription.of(
                "pi",
                List.of(),
                AdapterDescription.Service.of(
                        AgentContracts.AGENT,
                        List.of(
                                PiCredentialExtractor.API_KEY,
                                PiCredentialExtractor.OAUTH,
                                PiCredentialExtractor.ACCESS_TOKEN),
                        "definition",
                        "build-command",
                        "extract-credential",
                        "find",
                        "container-setup",
                        "format-log",
                        "ended",
                        "tool-events",
                        "image-layer",
                        "headless",
                        "read-usage"));
    }

    /**
     * Builds a non-interactive command from Pi's definition.
     *
     * @param request What to run.
     * @return Command and arguments.
     */
    @Override
    public List<String> headlessCommand(final RunRequest request) {
        return HeadlessCommandBuilder.build(definition(), request);
    }

    /** {@inheritDoc} */
    @Override
    public @Nullable AnswerUsage readUsage(
            String target,
            String request,
            boolean stream,
            List<String> events,
            int status,
            Map<String, String> headers) {
        return UsageReaders.read(target, request, stream, events, status, headers);
    }

    /**
     * Returns the container-build fragments from Pi's definition.
     *
     * @return Image layer.
     */
    @Override
    public ImageLayer imageLayer() {
        return definition().imageLayer();
    }

    /**
     * Returns the non-interactive flags from Pi's definition.
     *
     * @return Headless flags.
     */
    @Override
    public HeadlessFlags headless() {
        return definition().headless();
    }

    /**
     * Says what Pi finds of itself on the host; overrides the agent API's default once Porelo
     * publishes it.
     *
     * @return Finder reading Pi's own files.
     */
    @Override
    public Finder finder() {
        return new PiFindings();
    }

    @Override
    public CredentialExtractor credentialExtractor() {
        return new PiCredentialExtractor();
    }

    @Override
    public ContainerSetup containerSetup() {
        return new PiContainerSetup();
    }

    @Override
    public LogFormatter logFormatter() {
        return new PiFamilyJsonFormatter();
    }

    @Override
    public @Nullable AgentEnd ended(String line) {
        return PiFamilyJsonFormatter.ended(line);
    }

    /**
     * Reads the tool calls Pi starts or ends in one output line.
     *
     * @param line One raw line of output.
     * @return The line's tool events.
     */
    @Override
    public List<ToolEvent> toolEvents(String line) {
        return PiToolEvents.read(line);
    }

    /**
     * Entry point of the Pi {@code adapter} binary.
     *
     * @param args Command line arguments.
     */
    public static void main(String[] args) {
        org.fuin.porelo.agent.api.AgentMain.run(new PiAgent(), args);
    }
}
