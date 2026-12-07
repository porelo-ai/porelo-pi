package org.fuin.porelo.agent.impl.pi;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.fuin.porelo.agent.api.AnswerUsage;
import org.fuin.porelo.agent.wire.UsageReaders;
import org.junit.jupiter.api.Test;

/**
 * Porelo knows no provider's wire format: the usage of Pi's answers is read here, from what
 * Porelo's proxy saw. Pi speaks whatever its provider does. The answers are written from the
 * providers' documentation, with synthetic values.
 */
class PiUsageTest {

    private final PiAgent agent = new PiAgent();

    @Test
    void readsAChatCompletionsStreamThroughOpenRouter() {

        // The request as sent upstream, after Porelo's rewrite asked for the closing count.
        final AnswerUsage usage =
                agent.readUsage(
                        "/api/v1/chat/completions",
                        "{\"model\":\"asked-model\",\"stream\":true,"
                                + "\"stream_options\":{\"include_usage\":true}}",
                        true,
                        List.of(
                                "data: {\"model\":\"answered-model\",\"choices\":[{\"index\":0,"
                                        + "\"delta\":{\"tool_calls\":[{\"index\":0,\"function\":"
                                        + "{\"name\":\"re\"}}]}}]}",
                                "data: {\"choices\":[{\"index\":0,\"delta\":{\"tool_calls\":"
                                        + "[{\"index\":0,\"function\":{\"name\":\"ad\"}}]},"
                                        + "\"finish_reason\":\"tool_calls\"}]}",
                                "data: {\"choices\":[],\"usage\":{\"prompt_tokens\":100,"
                                        + "\"completion_tokens\":20,\"prompt_tokens_details\":"
                                        + "{\"cached_tokens\":30}}}",
                                "data: [DONE]"));

        assertThat(usage).as("a generating request is read").isNotNull();
        assertThat(usage.modelAsked())
                .as("the model the request asked for")
                .isEqualTo("asked-model");
        assertThat(usage.modelAnswered())
                .as("the model the answer names")
                .isEqualTo("answered-model");
        assertThat(Arrays.asList(usage.input(), usage.cacheRead(), usage.output()))
                .as("the counts the answer reports")
                .containsExactly(70L, 30L, 20L);
        assertThat(usage.tools()).as("the tools called").containsExactly(Map.entry("read", 1L));
        assertThat(usage.complete()).as("whether the answer ended").isTrue();
    }

    @Test
    void readsAMessagesAnswer() {

        final AnswerUsage usage =
                agent.readUsage(
                        "/v1/messages",
                        "{}",
                        false,
                        List.of(
                                "{\"model\":\"m\",\"usage\":{\"input_tokens\":7,"
                                        + "\"cache_creation_input_tokens\":3,\"output_tokens\":2}}"));

        assertThat(usage).as("a generating request is read").isNotNull();
        assertThat(Arrays.asList(usage.input(), usage.cacheWrite(), usage.output()))
                .as("the counts the answer reports")
                .containsExactly(7L, 3L, 2L);
    }

    @Test
    void readsNothingOfARequestThatGeneratesNothing() {

        assertThat(agent.readUsage("/v1/models", "{}", false, List.of("{}")))
                .as("a request that generates nothing is not read")
                .isNull();
    }

    @Test
    void declaresTheRequestsPoreloObservesAsTheReadersKnowThem() {

        // Without the declaration Porelo observes no request, and every usage is unknown.
        assertThat(agent.definition().usage())
                .as("the declaration is the readers' own")
                .isEqualTo(UsageReaders.declaration());
        assertThat(agent.definition().usage().paths())
                .as("the requests this agent sends are observed")
                .contains(
                        "/chat/completions",
                        "/responses",
                        "/v1/messages",
                        ":generateContent",
                        ":streamGenerateContent");
    }
}
