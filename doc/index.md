# Pi for Porelo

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

## Install

Set Porelo's package repository up once, as Porelo's
[getting started](https://github.com/porelo-ai/porelo/blob/main/doc/getting-started.md) describes,
then:

```
sudo apt install porelo-agent-pi      # or: sudo dnf install porelo-agent-pi
```

Setting a machine up from Porelo's interface offers it too. `porelo agents` lists it at once; nothing
has to be registered.

## How it works

- **The package carries Pi itself**, unlike a single-binary agent: its npm tree, a Node runtime, `fd`
  and `ripgrep`, about 79 MB, copied into the task's image under `/opt` and run as
  `/usr/local/bin/pi`, so the image build downloads nothing.
- **The task never holds your credential:** it gets a token that works for this task only, and
  Porelo's broker swaps the real credential in on the way to the provider.
- **The task reaches its provider only**; nothing else resolves.

- Using it: [sign in, start a task and more](using.md).
- In detail: [how it works inside](details.md).
- Why it works the way it does: [the decisions](https://github.com/porelo-ai/porelo-pi/blob/main/doc/decisions.md).
