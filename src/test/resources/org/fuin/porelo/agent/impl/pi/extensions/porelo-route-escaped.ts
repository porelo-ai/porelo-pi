// Written by Porelo for one task. The key here is a task-scoped token, not a
// credential: it is only accepted by the broker this baseUrl points at.
export default function (pi) {
    pi.registerProvider("provider\"\\\n", { baseUrl: "http://example.org/\"\\\n", apiKey: "tok\"en\\with\nquotes" });
}
