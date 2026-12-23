// Calls the extension's tool as Pi does. Arguments: the extension, the stand-in child, the case.
import { readFileSync, writeFileSync } from "node:fs";
import { pathToFileURL } from "node:url";

const [, , extension, child, wanted] = process.argv;
process.argv[1] = child;
let tool;
const pi = {
    registerTool: (given) => { tool = given; },
    getThinkingLevel: () => "low",
};
(await import(pathToFileURL(extension).href)).default(pi);
writeFileSync(process.env.RUNS, "");

const said = [];
const ctx = { cwd: process.cwd(), model: { provider: "p", id: "m" } };
const call = (task, signal) =>
    tool.execute("functions.subagent:0", { name: task, task }, signal, (update) => said.push(update.details.porelo), ctx);
const pause = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

let results;
if (wanted === "five") {
    results = await Promise.all(["a", "b", "c", "d", "- e"].map((task) => call(task)));
} else if (wanted === "cancel") {
    const one = new AbortController();
    const calls = ["hang", "hang", "hang"].map((task) => call(task, one.signal));
    while (readFileSync(process.env.RUNS, "utf8") !== "++") await pause(20);
    one.abort();
    results = [...(await Promise.all(calls)), ...(await Promise.all(["x", "y"].map((task) => call(task))))];
} else {
    results = [await call(wanted)];
}
process.stdout.write(JSON.stringify({ results, said, runs: readFileSync(process.env.RUNS, "utf8") }));
