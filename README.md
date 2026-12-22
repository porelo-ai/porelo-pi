# porelo-pi

<img src="doc/images/crazy-chicken.svg" width="350" alt="Crazy chicken - just hatched">

> **Crazy chicken - just hatched.** Interfaces, formats and even the purpose may change any day. Use it only to try ideas, never to build on.

Runs [Pi](https://github.com/earendil-works/pi) inside [Porelo](https://github.com/porelo-ai/porelo).

- **A hardened container per task**, reaching only its provider.
- **Your credential stays on the machine**; the task never holds it.
- **Its work waits for your review.**
- **Pi, not Oh My Pi:** the coding agent published as `@earendil-works/pi-coding-agent`.

Store your OpenRouter API key once, then give Pi a repository to work on:

```
porelo vault put openrouter --type api-key
porelo project default add <address>
porelo task start <name> -p default -r <repository> --agent pi
```

Its documentation: **<https://porelo-ai.github.io/pi/>**.

## Install

Once Porelo's package repository is set up, as Porelo's
[getting started](https://github.com/porelo-ai/porelo/blob/main/doc/getting-started.md) describes:

```
sudo apt install porelo-agent-pi      # or: sudo dnf install porelo-agent-pi
```

## How it works

It is an adapter, not Porelo: it describes the agent and shapes in Java only what the agent cannot
express as data, and it depends on Porelo's published agent API, agent support, agent wire, wire and contracts
artifacts alone, never on Porelo's implementation; a test fails the build when its classes use any other Porelo package.

Using it: [doc/using.md](doc/using.md). In detail: [doc/details.md](doc/details.md).

## More

- [build.md](build.md) - building the package, and moving the pinned Pi version.
- [CONTRIBUTING.md](CONTRIBUTING.md) - how to change it, and [SECURITY.md](SECURITY.md) - how to report a vulnerability.
- [doc/decisions.md](doc/decisions.md) - why it works the way it does.

## Licence

GNU General Public License v3.0 or later. See [LICENSE](LICENSE).
