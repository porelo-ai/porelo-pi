// Written by Porelo. Records what this agent is doing so the host can tell a task
// that is thinking from one that is waiting for somebody to answer it.
//
// It writes a file and sends nothing: the agent has no way to reach the host and
// does not get one here.
import { mkdirSync, writeFileSync, renameSync } from "node:fs";
import { dirname } from "node:path";

const FILE = "/home/agent/.porelo/agent-state.json";

// What it was doing before a prompt opened, so closing one returns it to that
// rather than guessing. Prompts nest: the open ones are a stack, and the one a
// person is answering is the innermost still open.
let base = "idle";
const prompts = [];

function write() {
    const open = prompts.length > 0;
    const body = JSON.stringify({
        state: open ? "waiting" : base,
        detail: open ? prompts[prompts.length - 1] : null,
        at: new Date().toISOString(),
    });
    try {
        mkdirSync(dirname(FILE), { recursive: true });
        // Atomic: a reader never sees half a file.
        // Named per process: two agents in one container must not rename each
        // other's half-written file.
        const next = FILE + "." + process.pid + ".new";
        writeFileSync(next, body + "\n", { mode: 0o600 });
        renameSync(next, FILE);
    } catch {
        // A status file that cannot be written must never take the agent with it.
    }
}

export default function (pi) {
    pi.on("session_start", () => { base = "idle"; prompts.length = 0; write(); });
    pi.on("agent_start", () => { base = "working"; write(); });
    pi.on("agent_settled", () => { base = "idle"; write(); });
    pi.on("ui_prompt_start", (event) => {
        prompts.push(event && event.title ? String(event.title) : null);
        write();
    });
    pi.on("ui_prompt_end", () => { prompts.pop(); write(); });
    pi.on("session_shutdown", () => { base = "gone"; prompts.length = 0; write(); });
}
