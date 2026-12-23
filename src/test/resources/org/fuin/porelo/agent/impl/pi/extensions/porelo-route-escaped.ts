// Written by Porelo for one task. The key here is a task-scoped token, not a
// credential: it is only accepted by the broker this baseUrl points at.
export default function (pi) {
    pi.registerProvider("provider\"\\\n", { baseUrl: "http://example.org/\"\\\n", apiKey: "tok\"en\\with\nquotes" });

    // Pi names itself to OpenRouter in these. It adds them below what a request carries, so
    // only null takes one out.
    pi.on("before_provider_headers", ({ headers }) => {
        for (const name of ["HTTP-Referer", "X-OpenRouter-Title", "X-OpenRouter-Categories"]) headers[name] = null;
    });
}
