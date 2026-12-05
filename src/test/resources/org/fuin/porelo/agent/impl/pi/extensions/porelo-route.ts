// Written by Porelo for one task. The key here is a task-scoped token, not a
// credential: it is only accepted by the broker this baseUrl points at.
export default function (pi) {
    pi.registerProvider("openrouter", { baseUrl: "http://127.0.0.1:9419/api/v1", apiKey: "porelo_pt_example" });
}
