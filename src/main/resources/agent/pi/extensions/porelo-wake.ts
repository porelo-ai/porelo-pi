// Written by Porelo. Takes the line porelo-wake hands over and starts a turn with it, so nothing is
// typed into the input, where a person may have half a request.
import { existsSync, readFileSync, readdirSync, rmSync } from "node:fs";

const DIR = ${dir};

const text = (content) =>
    typeof content === "string" ? content : (content ?? []).map((part) => part.text ?? "").join("");

export default function (pi) {
    let timer;
    // Sent, but not yet seen to be taken: sending answers nothing, and is refused while it compacts.
    let sent;
    const stop = () => {
        clearInterval(timer);
        timer = undefined;
        sent = undefined;
    };
    const taken = () => {
        rmSync(sent.file, { force: true });
        sent = undefined;
    };
    pi.on("message_start", (event) => {
        if (sent && event.message.role === "user" && text(event.message.content).trim() === sent.line) {
            taken();
        }
    });
    pi.on("session_start", (event, ctx) => {
        stop();
        // Without a person's screen it is a sub-agent or an unattended run, which must not take the line.
        if (!ctx || !ctx.hasUI) {
            return;
        }
        timer = setInterval(() => {
            if (sent) {
                if (!existsSync(sent.file)) {
                    // porelo-wake took it back.
                    sent = undefined;
                }
                return;
            }
            try {
                const name = readdirSync(DIR).find((each) => each.startsWith("line."));
                // At work it would be queued, and Esc puts what is queued into the input, before a person's draft.
                if (!name || !ctx.isIdle()) {
                    return;
                }
                const file = DIR + "/" + name;
                sent = { file, line: readFileSync(file, "utf8").trim() };
                pi.sendUserMessage(sent.line);
            } catch {
                // Left where it is: porelo-wake takes it back and says so.
            }
        }, 250);
        timer.unref?.();
    });
    pi.on("session_shutdown", stop);
}
