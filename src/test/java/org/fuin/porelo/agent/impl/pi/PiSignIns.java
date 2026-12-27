package org.fuin.porelo.agent.impl.pi;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** One sign-in of Pi for each kind of credential, so every test reads the same ones. */
enum PiSignIns {

    /** An API key. */
    API_KEY("openrouter", "{\"type\":\"api_key\",\"key\":\"" + PiSignIns.KEY + "\"}"),

    /** An Anthropic subscription. */
    ANTHROPIC("anthropic", PiSignIns.OAUTH),

    /** A Copilot sign-in. */
    COPILOT("github-copilot", PiSignIns.OAUTH);

    static final String KEY = "fixture-key-value";
    static final String ACCESS = "fixture-access-value";
    static final String REFRESH = "fixture-refresh-value";
    private static final String OAUTH =
            "{\"type\":\"oauth\",\"access\":\""
                    + ACCESS
                    + "\",\"refresh\":\""
                    + REFRESH
                    + "\",\"expires\":1234}";

    private final String provider;
    private final String entry;

    PiSignIns(final String provider, final String entry) {
        this.provider = provider;
        this.entry = entry;
    }

    /** Pi's id of the provider signed in to. */
    String provider() {
        return provider;
    }

    /** The provider's entry in {@code auth.json}. */
    String entry() {
        return entry;
    }

    /**
     * Writes an {@code auth.json} that holds this sign-in alone.
     *
     * @param directory Pi's config directory.
     * @throws IOException If it cannot be written.
     */
    void write(final Path directory) throws IOException {
        Files.writeString(directory.resolve("auth.json"), "{\"" + provider + "\":" + entry + "}");
    }
}
