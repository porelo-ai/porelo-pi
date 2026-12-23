package org.fuin.porelo.agent.impl.pi;

import java.util.List;
import java.util.Map;
import org.fuin.porelo.agent.api.ToolEvent;
import org.fuin.porelo.agent.api.ToolEvent.Kind;
import org.fuin.porelo.agent.api.ToolEvent.Phase;
import org.fuin.porelo.agent.api.ToolEvent.Usage;
import org.fuin.porelo.contracts.base.Json;
import org.jspecify.annotations.Nullable;

/** Reads Pi's tool-call events without keeping state between output lines. */
public final class PiToolEvents {

    private PiToolEvents() {}

    /**
     * Maps one raw output line to its tool event, a sub-agent's own calls among them.
     *
     * @param line One line from Pi's JSON mode.
     * @return Its tool event, or an empty list for unreadable or unrelated output.
     */
    public static List<ToolEvent> read(String line) {
        final String trimmed = line.strip();
        if (!trimmed.startsWith("{")) {
            return List.of();
        }
        final Object parsed;
        try {
            parsed = Json.parse(trimmed);
        } catch (RuntimeException ex) {
            return List.of();
        }
        if (!(parsed instanceof Map<?, ?> event)
                || !(event.get("toolCallId") instanceof String id)
                || id.isBlank()
                || !(event.get("toolName") instanceof String tool)
                || tool.isBlank()) {
            return List.of();
        }
        if (PiSubagentExtension.TOOL.equals(tool)) {
            return subagent(event);
        }

        final Phase phase;
        final @Nullable String command;
        final @Nullable Long durationMs;
        if ("tool_execution_start".equals(event.get("type"))) {
            phase = Phase.START;
            // A start without its input is still a call; only its command line is unknown.
            command =
                    "bash".equals(tool)
                                    && event.get("args") instanceof Map<?, ?> args
                                    && args.get("command") instanceof String shellCommand
                            ? shellCommand
                            : null;
            durationMs = null;
        } else if ("tool_execution_end".equals(event.get("type"))) {
            phase = Phase.END;
            command = null;
            durationMs =
                    event.get("durationMs") instanceof Number duration
                            ? Long.valueOf(duration.longValue())
                            : null;
        } else {
            return List.of();
        }
        return List.of(
                new ToolEvent(
                        0,
                        id,
                        phase,
                        tool,
                        kind(tool),
                        command,
                        false,
                        null,
                        null,
                        null,
                        null,
                        durationMs));
    }

    /**
     * A sub-agent's call. Pi reports its start before it has a place to run, so what the extension
     * says in its updates counts instead, under ids of its own: when it runs and when it has ended,
     * and each tool call it makes.
     */
    private static List<ToolEvent> subagent(Map<?, ?> event) {
        final Map<?, ?> said =
                map(map(map(event.get("partialResult")).get("details")).get("porelo"));
        final String id = text(said.get("id"));
        if (!"tool_execution_update".equals(event.get("type")) || id == null) {
            return List.of();
        }
        final String tool = text(said.get("tool"));
        final Long durationMs = count(said.get("durationMs"));
        return switch (String.valueOf(said.get("event"))) {
            case "started" ->
                    List.of(
                            event(
                                    id,
                                    Phase.START,
                                    PiSubagentExtension.TOOL,
                                    Kind.SUB_AGENT,
                                    null,
                                    name(said.get("name")),
                                    null,
                                    null,
                                    null));
            case "ended" ->
                    List.of(
                            event(
                                    id,
                                    Phase.END,
                                    PiSubagentExtension.TOOL,
                                    Kind.SUB_AGENT,
                                    null,
                                    null,
                                    null,
                                    durationMs,
                                    usage(map(said.get("usage")))));
            case "call" ->
                    tool == null
                            ? List.of()
                            : List.of(
                                    event(
                                            id,
                                            Phase.START,
                                            tool,
                                            kind(tool),
                                            "bash".equals(tool) ? command(said) : null,
                                            null,
                                            text(said.get("parent")),
                                            null,
                                            null));
            case "returned" ->
                    tool == null
                            ? List.of()
                            : List.of(
                                    event(
                                            id,
                                            Phase.END,
                                            tool,
                                            kind(tool),
                                            null,
                                            null,
                                            text(said.get("parent")),
                                            durationMs,
                                            null));
            default -> List.of();
        };
    }

    private static ToolEvent event(
            String id,
            Phase phase,
            String tool,
            Kind kind,
            @Nullable String command,
            @Nullable String name,
            @Nullable String parent,
            @Nullable Long durationMs,
            @Nullable Usage usage) {
        return new ToolEvent(
                0,
                id,
                phase,
                tool,
                kind,
                command,
                false,
                null,
                null,
                name,
                parent,
                durationMs,
                usage);
    }

    /** Never null: a reader of the record refuses a shell call without a command line. */
    private static String command(Map<?, ?> said) {
        return said.get("command") instanceof String command ? command : "";
    }

    /** The name as Porelo keeps one, printable ASCII of at most 128 characters. */
    private static @Nullable String name(@Nullable Object given) {
        final String name = text(given);
        if (name == null) {
            return null;
        }
        final String printable = name.replaceAll("[^ -~]", "?");
        return printable.substring(0, Math.min(printable.length(), 128));
    }

    private static @Nullable Usage usage(Map<?, ?> usage) {
        return usage.isEmpty()
                ? null
                : new Usage(
                        count(usage.get("input")),
                        count(usage.get("cacheRead")),
                        count(usage.get("cacheWrite")),
                        count(usage.get("output")),
                        null);
    }

    private static Map<?, ?> map(@Nullable Object value) {
        return value instanceof Map<?, ?> map ? map : Map.of();
    }

    private static @Nullable String text(@Nullable Object value) {
        return value instanceof String text && !text.isBlank() ? text : null;
    }

    private static @Nullable Long count(@Nullable Object value) {
        return value instanceof Number number && number.longValue() >= 0
                ? Long.valueOf(number.longValue())
                : null;
    }

    private static Kind kind(String tool) {
        return switch (tool) {
            case "bash" -> Kind.SHELL;
            case "edit", "write" -> Kind.EDIT;
            case "read" -> Kind.READ;
            case "grep", "find", "ls" -> Kind.SEARCH;
            default -> Kind.OTHER;
        };
    }
}
