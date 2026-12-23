// Written by Porelo. Gives the model a tool that starts sub-agents, never more
// at the same time than the task allows. A sub-agent is a Pi of its own, without
// this extension, so it starts none itself.
import { spawn } from "node:child_process";
import { existsSync } from "node:fs";

const LIMIT = ${limit};
const ROUTE = ${route};

let running = 0;
let started = 0;
const waiting = [];

// A call over the limit waits for its turn; one cancelled meanwhile never takes it.
function place(signal) {
    if (signal?.aborted) return Promise.resolve(false);
    if (running < LIMIT) {
        running++;
        return Promise.resolve(true);
    }
    return new Promise((resolve) => {
        const turn = () => {
            signal?.removeEventListener("abort", cancelled);
            resolve(true);
        };
        const cancelled = () => {
            waiting.splice(waiting.indexOf(turn), 1);
            resolve(false);
        };
        waiting.push(turn);
        signal?.addEventListener("abort", cancelled, { once: true });
    });
}

// The place goes straight to the next in line, so no call slips in between.
function free() {
    const next = waiting.shift();
    if (next) next();
    else running--;
}

function stop(child) {
    child.kill("SIGTERM");
    setTimeout(() => child.kill("SIGKILL"), 5000).unref();
}

// What Porelo appended to this Pi's system prompt holds for its sub-agents too.
function appendedPrompts() {
    const found = [];
    for (let i = 2; i < process.argv.length - 1; i++) {
        if (process.argv[i] === "--append-system-prompt") {
            found.push(process.argv[i], process.argv[++i]);
        }
    }
    return found;
}

function result(text, isError, details, usage) {
    return { content: [{ type: "text", text }], details, isError, ...(usage ? { usage } : {}) };
}

// The host reads the updates' details: when the sub-agent really starts and ends, and
// each tool call it makes. They get ids of their own: those of two Pis repeat, and a
// provider's may be longer than the host takes.
function run(pi, params, signal, onUpdate, ctx) {
    const began = Date.now();
    const id = "subagent-" + ++started;
    const tell = (text, porelo) => onUpdate?.({ content: [{ type: "text", text }], details: { porelo } });
    tell("started", { event: "started", id, name: params.name });

    const args = [process.argv[1], "--print", "--mode", "json", "--no-session", "--no-approve"];
    args.push("--no-skills", "--no-extensions");
    if (existsSync(ROUTE)) args.push("-e", ROUTE);
    args.push(...appendedPrompts(), "--model", ctx.model.provider + "/" + ctx.model.id);
    args.push("--thinking", pi.getThinkingLevel());

    const calls = new Map();
    let made = 0;
    let usage;
    let last;
    let errors = "";
    const read = (line) => {
        let event;
        try {
            event = JSON.parse(line);
        } catch {
            return;
        }
        if (event.type === "tool_execution_start") {
            const call = id + "/" + ++made;
            calls.set(event.toolCallId, call);
            const command = event.args?.command;
            tell(event.toolName, { event: "call", parent: id, id: call, tool: event.toolName, command });
        } else if (event.type === "tool_execution_end") {
            const call = calls.get(event.toolCallId);
            const { toolName: tool, durationMs } = event;
            tell(tool, { event: "returned", parent: id, id: call, tool, durationMs });
        } else if (event.type === "message_end" && event.message.role === "assistant") {
            last = event.message;
            usage = added(usage, last.usage);
        }
    };

    return new Promise((resolve) => {
        const child = spawn(process.execPath, args, { cwd: ctx.cwd, stdio: ["pipe", "pipe", "pipe"] });
        const abort = () => stop(child);
        signal?.addEventListener("abort", abort, { once: true });
        const ended = (failure) => {
            signal?.removeEventListener("abort", abort);
            const text = (last?.content ?? []).filter((part) => part.type === "text").map((part) => part.text).join("");
            let reason = failure || (last ? "" : errors || "no answer");
            // Pi ends with exit code 0 in JSON mode whatever became of its last answer.
            if (last?.stopReason === "error" || last?.stopReason === "aborted") reason = last.errorMessage || last.stopReason;
            if (last?.stopReason === "length") reason = "the answer was cut off at the model's output limit: " + text;
            if (signal?.aborted) reason = "cancelled";
            tell("ended", { event: "ended", id, durationMs: Date.now() - began, usage });
            resolve(result(reason || text, reason !== "", {}, usage));
        };
        let rest = "";
        child.stdout.setEncoding("utf8");
        child.stdout.on("data", (data) => {
            const lines = (rest + data).split("\n");
            rest = lines.pop();
            lines.forEach(read);
        });
        child.stderr.on("data", (data) => {
            errors = (errors + data).slice(-2000);
        });
        child.on("error", (error) => ended(String(error)));
        child.on("close", (code) => ended(code === 0 ? "" : errors || "ended with exit code " + code));
        // On standard input, since an argument that starts with "-" or "@" is no text to Pi.
        child.stdin.on("error", () => {});
        child.stdin.end(String(params.task));
    });
}

function added(sum, usage) {
    if (!usage) return sum;
    const total = sum ?? { input: 0, output: 0, cacheRead: 0, cacheWrite: 0, totalTokens: 0,
        cost: { input: 0, output: 0, cacheRead: 0, cacheWrite: 0, total: 0 } };
    for (const kind of ["input", "output", "cacheRead", "cacheWrite", "totalTokens"]) total[kind] += usage[kind] ?? 0;
    for (const kind of Object.keys(total.cost)) total.cost[kind] += usage.cost?.[kind] ?? 0;
    return total;
}

export default function (pi) {
    pi.registerTool({
        name: "subagent",
        label: "Sub-agent",
        description:
            "Start a sub-agent with a context of its own on one piece of work and wait for its answer."
            + " It sees only the task you write. To run several side by side, call this several times in"
            + " one message; at most " + LIMIT + " run at the same time and the others wait their turn.",
        promptSnippet: "Start a sub-agent on one piece of work and wait for its answer",
        parameters: {
            type: "object",
            properties: {
                name: { type: "string", description: "A short name, such as the id of the issue it works on" },
                task: { type: "string", description: "The task, complete in itself, and what to answer" },
            },
            required: ["name", "task"],
        },
        async execute(toolCallId, params, signal, onUpdate, ctx) {
            if (!(await place(signal))) return result("cancelled", true, {});
            try {
                return await run(pi, params, signal, onUpdate, ctx);
            } finally {
                free();
            }
        },
    });
}
