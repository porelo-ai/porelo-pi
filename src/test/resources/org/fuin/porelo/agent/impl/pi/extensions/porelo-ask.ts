// Written by Porelo. Gives the model a tool to ask the person, through a dialog
// whose title the host reads as "waiting for a person".
const TITLE = "Pi asks you";

export default function (pi) {
    pi.registerTool({
        name: "ask_person",
        label: "Ask the person",
        description:
            "Ask the person attending this session a question and wait for the answer.",
        promptSnippet: "Ask the person attending this session a question and wait for the answer",
        promptGuidelines: [
            "To ask the person anything, use ask_person and never end your turn with a question in text.",
        ],
        parameters: {
            type: "object",
            properties: {
                question: { type: "string", description: "The question, complete in itself" },
            },
            required: ["question"],
        },
        async execute(toolCallId, params, signal, onUpdate, ctx) {
            let text;
            if (!ctx || !ctx.hasUI) {
                text = "no person is attending; decide yourself and say what you decided";
            } else {
                // The question stands in the tool call above the dialog; the title
                // stays fixed, since it is what the host reads. An aborted turn closes
                // the dialog with it.
                const question = params && params.question != null ? String(params.question) : "";
                const answer = await ctx.ui.input(TITLE, question, { signal });
                text = answer === undefined || answer === null || answer === ""
                    ? "no answer"
                    : String(answer);
            }
            return { content: [{ type: "text", text }], details: {} };
        },
    });
}
