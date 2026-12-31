# Pi for Porelo in detail

## What the agent describes

The adapter describes its `agent` service at contract version 8.0, naming every function it serves and
the `api-key`, `oauth` and `access-token` credential kinds it takes.

- **The adapter name is `pi`.** `Describe` of the common `Adapter` contract answers the service's
  contract, version, functions and credential kinds.
- **The functions are `definition`, `build-command`, `extract-credential`, `find`, `container-setup`,
  `format-log`, `ended`, `tool-events`, `image-layer`, `headless` and `read-usage`.** A function the describe leaves
  out is refused without calling the adapter.
- **Porelo refuses an agent describing a major of the contract it does not speak, older or newer.** Both
  packages therefore depend on exactly `porelo-agent-protocol` 8.

The package installs `/usr/libexec/porelo/adapters/pi/adapter`, found by Porelo by its
describe. Its tree, `pi-tree.tar.gz`, is resolved relative to the executable. An account-local
copy at `$XDG_DATA_HOME/porelo/adapters/pi/adapter` shadows the packaged adapter and uses
its own tree beside it.

## The providers

- **OpenRouter and GitHub Copilot are the two providers measured with Pi.**
- **A Copilot model Pi's catalogue does not list is answered with `400`.**
- **`porelo vault import pi --provider <provider>` copies the API key Pi holds for one provider** as that
  provider's `api-key` record; the key an OpenRouter sign-in ends in is one too.
- **An Anthropic subscription or a GitHub Copilot sign-in is not copied:** it stays Pi's own session, and a copy
  of it could not be renewed. The import stores nothing and names the way to sign in.
- **For GitHub Copilot** that is `porelo vault authorize github-copilot`; **for Anthropic** the login of an installed
  agent that signs in to it, such as `porelo vault login claude`. The record is the provider's, so Pi uses it too.

## The GitHub Copilot grant

- **Whose app you grant:** the OAuth app Pi itself signs in with, `Iv1.b507a08c87ecfe98`, as its source holds
  it. Pi's source does not name the app's owner.
- **It is widely cited as GitHub's own Copilot app for editors**, and Pi presents itself to GitHub as that
  editor (`Editor-Version: vscode/…`, `Copilot-Integration-Id: vscode-chat`). Neither is verified.
- **Withdrawing it:** on GitHub under Settings → Applications → Authorized GitHub Apps, where it is listed as
  "GitHub Copilot Plugin". The id is a GitHub App's, not an OAuth App's.
- **Pi's own `/login` is never run.** Porelo keeps the token on the machine.

## What the task holds

- **Not your credential.** The container gets a token that works for this task only.
- **Porelo's broker swaps the real credential in** on the way to the provider.

## Sub-agents

- **None by default.** Where `limits.subagents` or `--subagents` allows some, Pi gets a tool `subagent`, an extension
  Porelo writes into the task, that starts one more Pi per call.
- **Never more at the same time than the task allows**; a call over the number waits for its turn.
- **In the task's record** each stands by its name, with its start, end, tokens and tool calls.
- **Not counted:** a Pi the agent starts from its shell.

## What the task reaches

- **Reachable:** the provider only, `openrouter.ai`, or `api.githubcopilot.com` with
  `--provider github-copilot`. Pi needs nothing else to start.
- **Not reached:** Pi's version check is switched off, and `pi.dev`, where it goes, is refused.
- **Shipped instead of downloaded:** `fd` and `ripgrep`, which Pi would otherwise download from GitHub, are
  in the image.
- **Nothing else resolves.**

`porelo agents --verbose` shows all of it for the installed version.

## The task's usage

Porelo's broker sees every request the task sends its provider and every answer, and counts what each answer
reports, with the model and the tools called. It reads no provider's format itself. The adapter declares which
requests generate, and reads each answer with `read-usage`, from what the broker saw, never from the agent's own
output. Pi speaks whatever its provider does: Chat Completions, Responses, Messages or Gemini's
generateContent. Messages report input, cache reads and writes, and output, with no reasoning count; the other three report input, cache reads, output and
reasoning, with no cache writes.
`porelo task status <task>` shows the sums.

## The broker's log

`vault.log` in `/run/user/<uid>/porelo/<container>/` logs every request of the task that reached the broker;
one that never arrived leaves no line there, and only Pi's own output says why. A `401 from the provider`
means the request reached the provider, which refused the credential. Every message and what to do about it:
[when it does not work](using.md#when-it-does-not-work).

Why it works the way it does:
[the decisions](https://github.com/porelo-ai/porelo-pi/blob/main/doc/decisions.md).
