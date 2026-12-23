package org.fuin.porelo.agent.impl.pi;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.fuin.porelo.agent.api.AgentGrant;
import org.fuin.porelo.contracts.base.Json;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * What only the built tree can answer: the runtime and the tools the package ships, asked
 * themselves.
 *
 * <p><strong>Run by failsafe in the {@code dist} profile, after the tree is built</strong> at
 * {@code prepare-package}. As a unit test it ran at {@code test}, a phase earlier, so it skipped in
 * every run the pipeline made and read as covered. Here a missing tree fails the run: this profile
 * exists to build one, and a run that did not is not a run that passed.
 */
class BuiltTreeCheck {

    private static final Path TREE = Path.of("target/tree");

    private static final Path NODE = TREE.resolve("node/bin/node");

    private static final Path TREE_BILL = Path.of("target/pi-tree-sbom.cdx.json");

    private static final Pattern TARBALL_LICENSE =
            Pattern.compile(
                    "(?m)^Files: usr/libexec/porelo/adapters/pi/pi-tree\\.tar\\.gz\\n(?:[ A-Z].*\\n)*?License: (.+)$");

    private static final Pattern RPM_LICENSE = Pattern.compile("<license>([^<]+)</license>");

    private static final List<String> ATTRIBUTION =
            List.of("http-referer", "x-openrouter-title", "x-openrouter-categories");

    @TempDir Path dir;

    @Test
    void theBuiltRuntimeReportsThePinnedVersion() throws IOException, InterruptedException {

        // The runtime's digest is checked when it is fetched; this asks the one in the package what
        // it is.
        assertThat(
                        PinAgreementTest.reportDisagreements(
                                version(NODE),
                                PinAgreementTest.pinned(
                                        PinAgreementTest.pom(), "pin.node.version")))
                .isEmpty();
    }

    @Test
    void theCopilotAppPoreloGrantsIsTheOneTheShippedPiSignsInWith() throws IOException {

        // A Pi that moved to another app would be handed a token for an app it does not use: the
        // grant succeeds, and every Copilot task is then refused.
        final AgentGrant grant =
                Objects.requireNonNull(new PiAgent().definition().grantFor("github-copilot"));
        final String id = Objects.requireNonNull(grant.clientIdFor("github.com"));
        final Path file;
        try (Stream<Path> files = Files.walk(TREE.resolve("pi/node_modules"))) {
            file =
                    files.filter(
                                    path ->
                                            path.endsWith(
                                                    Path.of(
                                                            "pi-ai/dist/auth/oauth/github-copilot.js")))
                            .findFirst()
                            .orElseThrow(
                                    () ->
                                            new AssertionError(
                                                    "no pi-ai github-copilot.js in the tree"));
        }
        final String source = Files.readString(file);
        final String encoded =
                Base64.getEncoder().encodeToString(id.getBytes(StandardCharsets.UTF_8));
        assertThat(source.contains(id) || source.contains(encoded))
                .as("%s holds the client id pi.yaml grants, %s, plain or base64", file, id)
                .isTrue();
    }

    @Test
    void theShippedSearchToolsReportThePinnedVersions() throws IOException, InterruptedException {

        // Pi downloads them when they are missing, which a task cannot; these are the ones it
        // finds.
        final String pom = PinAgreementTest.pom();
        assertThat(version(TREE.resolve("tools/bin/fd")))
                .isEqualTo("fd " + PinAgreementTest.pinned(pom, "pin.fd.version"));
        assertThat(version(TREE.resolve("tools/bin/rg")))
                .startsWith("ripgrep " + PinAgreementTest.pinned(pom, "pin.rg.version") + " ");
    }

    @Test
    void theStatusExtensionNamesThePromptThatIsStillOpen()
            throws IOException, InterruptedException {

        // A opens, B opens over it, B closes: the person is now answering A, and the file must say
        // A.
        assertThat(
                        runStatusExtension(
                                """
                on.session_start();
                on.ui_prompt_start({ title: "A" });
                on.ui_prompt_start({ title: "B" });
                on.ui_prompt_end();
                """))
                .contains("\"state\":\"waiting\"")
                .contains("\"detail\":\"A\"");
    }

    @Test
    void theStatusExtensionReturnsToWhatItWasDoingWhenTheLastPromptCloses()
            throws IOException, InterruptedException {

        assertThat(
                        runStatusExtension(
                                """
                on.session_start();
                on.agent_start();
                on.ui_prompt_start({ title: "A" });
                on.ui_prompt_end();
                """))
                .contains("\"state\":\"working\"")
                .contains("\"detail\":null");
    }

    @Test
    void theAskToolPutsTheQuestionInItsDialogAndReturnsTheAnswer()
            throws IOException, InterruptedException {

        // The dialog's title is what pi.yaml reads as waiting, so it must be the fixed one.
        assertThat(runAskExtension(true, "use main"))
                .contains("asked: " + PiAskExtension.TITLE + " | Which branch? | signal true")
                .contains("answer: use main");
    }

    @Test
    void theAskToolSaysSoWhenTheDialogIsCancelled() throws IOException, InterruptedException {

        assertThat(runAskExtension(true, null)).contains("answer: no answer");
    }

    @Test
    void theAskToolAnswersAtOnceWhereNobodyIsAttending() throws IOException, InterruptedException {

        // An unattended run has no dialog to open; waiting for one would hang the run.
        assertThat(runAskExtension(false, "never asked"))
                .doesNotContain("asked:")
                .contains("answer: no person is attending");
    }

    // Harm: a task's requests count for Pi at the provider though a person was told they do not.
    @Test
    void aTasksPiSendsTheProviderNoAttribution() throws IOException, InterruptedException {
        assertThat(requestHeaders("openrouter", "z-ai/glm-5.3-flash"))
                .as("the headers of a task's request")
                .contains("authorization")
                .doesNotContainAnyElementsOf(ATTRIBUTION);
        // A sub-agent's Pi finds no extension by itself; it is given the route's alone.
        assertThat(
                        requestHeaders(
                                "openrouter",
                                "z-ai/glm-5.3-flash",
                                "--no-extensions",
                                "-e",
                                dir.resolve("agent/extensions/porelo-route.ts").toString()))
                .as("the headers of a sub-agent's request")
                .contains("authorization")
                .doesNotContainAnyElementsOf(ATTRIBUTION);
        assertThat(requestHeaders("github-copilot", "gpt-5.6-terra"))
                .as("the headers of a request to a provider Pi sends no attribution")
                .contains("authorization")
                .doesNotContainAnyElementsOf(ATTRIBUTION);
    }

    @Test
    void everyLicenseInTheTreeIsDeclaredByBothPackages() throws IOException {

        // A dependency that brings a new license changes what the packages may claim; the bill
        // knows first.
        assertThat(Files.isRegularFile(TREE_BILL))
                .as("%s - build-pi-tree.sh ran?", TREE_BILL)
                .isTrue();
        final Set<String> inTree = new TreeSet<>();
        licenses(Json.parse(Files.readString(TREE_BILL, StandardCharsets.UTF_8)), inTree);
        assertThat(inTree).as("license ids in %s", TREE_BILL).isNotEmpty();

        final Matcher deb =
                TARBALL_LICENSE.matcher(Files.readString(Path.of("src/deb/copyright/copyright")));
        assertThat(deb.find()).as("the tarball's stanza in src/deb/copyright/copyright").isTrue();
        assertThat(Arrays.asList(deb.group(1).strip().split(" and ")))
                .as("the deb's copyright stanza")
                .containsAll(inTree);

        final Matcher rpm = RPM_LICENSE.matcher(PinAgreementTest.pom());
        assertThat(rpm.find()).as("the rpm's <license> in pom.xml").isTrue();
        assertThat(Arrays.asList(rpm.group(1).strip().split(" AND ")))
                .as("the rpm's <license>")
                .containsAll(inTree);
    }

    /**
     * Collects every SPDX id a CycloneDX document's "licenses" lists name, as an id, a name or an
     * expression.
     */
    private static void licenses(final Object node, final Set<String> ids) {
        if (node instanceof Map<?, ?> map) {
            for (final Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey().equals("licenses") && entry.getValue() instanceof List<?> list) {
                    for (final Object choice : list) {
                        final Map<?, ?> c = choice instanceof Map<?, ?> m ? m : Map.of();
                        final Map<?, ?> license =
                                c.get("license") instanceof Map<?, ?> m ? m : Map.of();
                        for (final Object text :
                                Arrays.asList(
                                        c.get("expression"),
                                        license.get("id"),
                                        license.get("name"))) {
                            if (text instanceof String value) {
                                for (final String token : value.split("[\\s()]+")) {
                                    if (!token.isEmpty()
                                            && !List.of("AND", "OR", "WITH").contains(token)) {
                                        ids.add(token);
                                    }
                                }
                            }
                        }
                    }
                } else {
                    licenses(entry.getValue(), ids);
                }
            }
        } else if (node instanceof List<?> list) {
            list.forEach(element -> licenses(element, ids));
        }
    }

    /** The names of the headers the shipped Pi sends with its first request in a task. */
    private Set<String> requestHeaders(
            final String provider, final String model, final String... options)
            throws IOException, InterruptedException {
        final AtomicReference<@Nullable Set<String>> sent = new AtomicReference<>();
        final HttpServer server =
                HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext(
                "/",
                exchange -> {
                    final Set<String> names = new TreeSet<>();
                    exchange.getRequestHeaders()
                            .keySet()
                            .forEach(name -> names.add(name.toLowerCase(Locale.ROOT)));
                    sent.compareAndSet(null, names);
                    // Pi ends at a refusal; what it sent is all that is asked here.
                    exchange.sendResponseHeaders(400, -1);
                    exchange.close();
                });
        server.start();
        try {
            final Path extension = dir.resolve("agent/extensions/porelo-route.ts");
            Files.createDirectories(extension.getParent());
            Files.writeString(
                    extension,
                    PiRoutingExtension.document(
                            provider,
                            "http://127.0.0.1:" + server.getAddress().getPort() + "/v1",
                            "porelo_pt_example"));
            final List<String> command =
                    new ArrayList<>(
                            List.of(
                                    NODE.toAbsolutePath().toString(),
                                    TREE.resolve(
                                                    "pi/node_modules/@earendil-works/pi-coding-agent/dist/bundle/cli.js")
                                            .toAbsolutePath()
                                            .toString(),
                                    "--print",
                                    "--mode",
                                    "json",
                                    "--no-session"));
            command.addAll(List.of(options));
            command.addAll(List.of("--model", provider + "/" + model, "say marker"));
            final Path log = dir.resolve("pi.log");
            final ProcessBuilder builder =
                    new ProcessBuilder(command)
                            .directory(dir.toFile())
                            .redirectInput(Path.of("/dev/null").toFile())
                            .redirectErrorStream(true)
                            .redirectOutput(log.toFile());
            builder.environment().clear();
            builder.environment()
                    .putAll(
                            Map.of(
                                    "PATH",
                                    "/usr/bin:/bin",
                                    "HOME",
                                    dir.toString(),
                                    "PI_OFFLINE",
                                    "1",
                                    "PI_CODING_AGENT_DIR",
                                    dir.resolve("agent").toString()));
            final Process pi = builder.start();
            if (!pi.waitFor(60, TimeUnit.SECONDS)) {
                pi.destroyForcibly();
                throw new AssertionError("no end after 60 s: " + Files.readString(log));
            }
            final Set<String> names = sent.get();
            if (names == null) {
                throw new AssertionError("Pi sent no request: " + Files.readString(log));
            }
            return names;
        } finally {
            server.stop(0);
        }
    }

    /** The first line a binary of the tree prints for {@code --version}. */
    private String version(final Path binary) throws IOException, InterruptedException {
        assertThat(Files.isExecutable(binary))
                .as("%s in the built tree - build-pi-tree.sh ran?", binary)
                .isTrue();
        // To a file rather than a pipe: reading a pipe to its end would wait out a hang, not the
        // timeout.
        final Path out = dir.resolve(binary.getFileName() + ".version");
        final Process process =
                new ProcessBuilder(binary.toAbsolutePath().toString(), "--version")
                        .redirectErrorStream(true)
                        .redirectOutput(out.toFile())
                        .start();
        if (!process.waitFor(30, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new AssertionError(binary + " --version did not finish within 30 seconds");
        }
        return Files.readString(out, StandardCharsets.UTF_8).strip().lines().findFirst().orElse("");
    }

    private String runStatusExtension(final String events)
            throws IOException, InterruptedException {
        assertThat(Files.isExecutable(NODE))
                .as("%s in the built tree - build-pi-tree.sh ran?", NODE)
                .isTrue();
        final Path state = dir.resolve("status.json");
        final Path extension = dir.resolve("extension.mjs");
        Files.writeString(
                extension,
                PiStatusExtension.document()
                        .replace(
                                Json.write(PiStatusExtension.STATE_FILE),
                                Json.write(state.toString())));
        final Path harness = dir.resolve("harness.mjs");
        Files.writeString(
                harness,
                """
                import extension from %s;
                const on = {};
                extension({ on: (name, handler) => { on[name] = handler; } });
                %s
                """
                        .formatted(Json.write(extension.toUri().toString()), events));
        final Process node =
                new ProcessBuilder(NODE.toAbsolutePath().toString(), harness.toString())
                        .redirectErrorStream(true)
                        .redirectOutput(dir.resolve("node.log").toFile())
                        .start();
        if (!node.waitFor(30, TimeUnit.SECONDS)) {
            node.destroyForcibly();
            throw new AssertionError("node did not finish within 30 seconds");
        }
        assertThat(node.exitValue()).as(Files.readString(dir.resolve("node.log"))).isZero();
        return Files.readString(state, StandardCharsets.UTF_8);
    }

    private String runAskExtension(final boolean hasUi, final @Nullable String reply)
            throws IOException, InterruptedException {
        assertThat(Files.isExecutable(NODE))
                .as("%s in the built tree - build-pi-tree.sh ran?", NODE)
                .isTrue();
        final Path extension = dir.resolve("ask.mjs");
        Files.writeString(extension, PiAskExtension.document());
        final Path harness = dir.resolve("ask-harness.mjs");
        Files.writeString(
                harness,
                """
                import extension from %s;
                const tools = {};
                extension({ registerTool: (tool) => { tools[tool.name] = tool; } });
                const ctx = {
                    hasUI: %s,
                    ui: { input: async (title, text, opts) => { console.log("asked: " + title + " | " + text + " | signal " + (opts && opts.signal === signal)); return %s; } },
                };
                const signal = new AbortController().signal;
                const result = await tools.ask_person.execute("call-1", { question: "Which branch?" }, signal, undefined, ctx);
                console.log("answer: " + result.content[0].text);
                """
                        .formatted(
                                Json.write(extension.toUri().toString()),
                                hasUi,
                                reply == null ? "undefined" : Json.write(reply)));
        final Path log = dir.resolve("ask.log");
        final Process node =
                new ProcessBuilder(NODE.toAbsolutePath().toString(), harness.toString())
                        .redirectErrorStream(true)
                        .redirectOutput(log.toFile())
                        .start();
        if (!node.waitFor(30, TimeUnit.SECONDS)) {
            node.destroyForcibly();
            throw new AssertionError("node did not finish within 30 seconds");
        }
        assertThat(node.exitValue()).as(Files.readString(log)).isZero();
        return Files.readString(log, StandardCharsets.UTF_8);
    }
}
