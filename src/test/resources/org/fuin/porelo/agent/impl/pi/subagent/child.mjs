// Stands in for the Pi a sub-agent is: notes when it runs and prints what Pi prints in JSON mode.
import { appendFileSync, readFileSync } from "node:fs";

const task = readFileSync(0, "utf8");
const say = (event) => process.stdout.write(JSON.stringify(event) + "\n");
const note = (sign) => appendFileSync(process.env.RUNS, sign);
const usage = { input: 5, output: 2, cacheRead: 1, cacheWrite: 0, totalTokens: 8 };

process.on("SIGTERM", () => {
    note("-");
    process.exit(143);
});
// Only now, since the driver stops it as soon as it reads this.
note("+");
if (task === "hang") {
    setInterval(() => {}, 1000);
} else {
    // The id every Pi begins with.
    say({ type: "tool_execution_start", toolCallId: "functions.bash:0", toolName: "bash", args: { command: "echo marker" } });
    await new Promise((resolve) => setTimeout(resolve, 200));
    say({ type: "tool_execution_end", toolCallId: "functions.bash:0", toolName: "bash", durationMs: 200 });
    // Pi ends with exit code 0 even when its provider refused.
    const message = task === "fail"
        ? { role: "assistant", content: [], stopReason: "error", errorMessage: "the provider refused" }
        : task === "long"
        ? { role: "assistant", content: [{ type: "text", text: "half" }], stopReason: "length", usage }
        : { role: "assistant", content: [{ type: "text", text: "did: " + task }], stopReason: "stop", usage };
    say({ type: "message_end", message });
    note("-");
}
