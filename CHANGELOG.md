# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

Headings name this package's version; Pi's version is what the package ships and appears as an
entry rather than a heading. One sentence per change - `git log` has the detail.

## [Unreleased]

### Added

- `porelo-agent-pi` is published for arm64 too, as a .deb and an .rpm beside the x86-64 ones, and a task there runs Pi at the pinned version with Node, `fd` and `ripgrep` built for arm64.
- A task's Pi knows the MCP servers the project grants it: the adapter writes each into its settings with the address of Porelo's gateway and the task's own token, never the server's key.
- A task may allow Pi sub-agents: Pi gets a tool `subagent` that starts one more Pi per call, never more at the same time than the task allows, and the task's record shows each by name with its tool calls and tokens.
- The adapter tells Porelo when Pi's provider answers that the usage limit is reached or the paid balance is spent, and when it resets where the answer names it; a short rate limit or any other error tells it nothing.
- The adapter reads its task's usage from the provider's answers Porelo's broker saw, with porelo-agent-wire, and declares which requests generate, so Porelo itself reads no provider's format.
- Pi gets a tool to ask the person, `ask_person`, whose dialog Porelo reads as waiting for a person; Pi is now woken for messages, handed-in files and build verdicts while it rests at its prompt, and a question it still writes as text reads as not waiting.
- A finished unattended run answers what Pi said last, the text of its last assistant message without its thinking, through the definition's `session.waiting.last_message`; Pi still declares no screen rule, so nothing is typed into its session.
- The adapter reports Pi's tool-call starts and ends with their IDs, kinds, shell command lines and durations; a shell call for which the model gave no command has an empty one, so the task's record stays readable.
- A task's skills are switched off, on any start, resumed or not.
- `vault import` takes Pi's sign-in for the provider asked for, from `auth.json`, and never a key given as a command or a variable.
- The adapter says what it finds of Pi on the host: which providers it is signed in to, by kind and with the path, from `auth.json` and `models.json`, never a value, and a key given as a command is reported and never run; the definition names `config_dir`.
- Each sign-in the adapter finds in Pi's `auth.json` that an import can take says, for a person choosing one to carry to a host, when its file last changed and, for Anthropic's subscription, when its access token expires, never a value or an account read from a token; a key given as a command or a variable, or in `models.json`, is not offered.
- The definition names how its sign-in is answered, `login.flow: device-code`, so a person granting GitHub Copilot on a host over SSH can be told to confirm the code on GitHub's page; the Porelo it builds against reads the key, and its agent listing names the flow.
- `porelo vault authorize github-copilot` grants GitHub Copilot through the OAuth app Pi itself signs in with, and the build stops when the pinned Pi signs in with another.
- The package carries the full license texts of what its executable compiles in from outside Porelo - SnakeYAML, JSpecify and the GraalVM runtime - in `THIRD-PARTY-NOTICES`, in its doc directory and as an RPM license file, and its Debian copyright names them.

### Security

- `porelo-agent-pi` is built by GraalVM CE 25.6, whose Base64 decoder no longer lets a malformed string from outside run code (CVE-2026-114938), and its build refuses a JDK below 25.0.5.1; a task's image on this repository installs the same GraalVM by its digest.
- A `/login` in a task leaves no key in Pi's stores: its directory is `/var/lib/pi/agent`, outside the home, and its `auth.json` and `mcp-auth.json` are root's and read-only.
- The packages need porelo 0.5.1~snapshot.317 or later, the first whose definition reader takes Pi's session directory outside the home.
- The log formatter drops terminal control characters but newline and tab from what it shows and from how a run ended, so an escape sequence in Pi's output, a provider's error or a tool's name no longer reaches the terminal.
- No checkout leaves the job's token in `.git/config`, where the build, the bill check and both acceptance legs could read it; the update job's push alone gets the token, through git's environment in that one step.

### Changed

- A task's Pi, a sub-agent's among them, sends OpenRouter no attribution headers again: the pinned Pi no longer reads `PI_TELEMETRY`, so the extension that points it at the broker takes them out.
- The adapter answers Porelo over HTTP in the contract Agent 8.1 from porelo-contracts, no longer over varlink, and both packages require a Porelo that speaks it, `porelo-agent-protocol` 8.
- The adapter builds against `porelo-wire-adapter`, since Porelo moved the adapter protocol into an artifact of its own; the package's copyright names it and `porelo-wire`, under Apache-2.0.
- ripgrep pinned to 16.0.0 (was 15.2.0).
- Both packages depend on Porelo 0.5.2~snapshot.779 or later, the first that speaks Agent 8.2 and so wakes the agent by its command, so the package manager refuses an older Porelo.
- The adapter installs as `/usr/libexec/porelo/adapters/pi/adapter`, found by Porelo by its describe.
- The adapter describes its `agent` service in the contract Agent 8.1, naming every function it serves and the `api-key`, `oauth` and `access-token` credential kinds it takes.
- Both packages depend, beside `porelo`, on `porelo-agent-protocol` 8, the major of the agent contract this adapter describes, so the package manager refuses a pairing Porelo would refuse at the first task.
- The definition says how Pi takes a reasoning effort - `--thinking {effort}` with off, minimal, low, medium, high, xhigh, max - for a Porelo that offers it at a start; an older Porelo skips it.
- An unattended task's log shows each tool call with its key input - a command's first line, a file's path, a search's pattern - and each result by whether it failed, with its first line or its size - a failure with its first three lines, so its cause shows - never the whole output; no other argument, which may be a file's content or a secret, is shown.
- An unattended task's log shows what Pi says and does and no event as raw JSON: an event it does not know is left out, and one that reports an error or a warning - by its type, level, status or a flag, or an error it carries - is always shown as such, on one line.
- The bill generator's lock takes `fast-uri` 3.1.9 and, by `overrides`, `glob` 14.0.2 and `minimatch` 11.0.1, closing their advisories; the bill it writes is unchanged.
- The acceptance legs run on every forge, the host's lending each a machine of its kind from its pool through `PORELO_POOL_SSH`, and a leg takes the packages its run built from the Actions cache, keyed by the run; GitHub's artifact stays for the release job.
- Central's snapshots (`central.sonatype.snapshots`) are asked only for `org.fuin.porelo`, the group listed in `.mvn/rrf/`, through the switch in the now committed `.mvn/maven.config`, on a forge too, where they are read beside its registry and the newest wins; the forge's own repository stays unfiltered. The daily shared rules check refuses a filter that would let another name out.
- fd pinned to 10.5.2 (was 10.5.0).
- The package says that the `porelo-wire` classes in its executable are under Apache-2.0, in its
  Debian copyright and its RPM license, with the license's text beside the GPL's in the RPM.
- Pi pinned to 1.12.0 (was 0.85.0).
- Node pinned to 22.24.0 (was 22.20.0).
- The code is in the shared style, google-java-format in its AOSP variant, with YAML and Gherkin at four spaces, and `validate` refuses code that is not; `.git-blame-ignore-revs` lets `git blame` skip the commit that reformatted it.
- The acceptance suite allows the agent 120 seconds to reach work and an unattended run 120 seconds to end, about four times what the adapters' rented test machine measured, so a run stuck at a question fails in minutes, not half an hour.
- The log formatter cuts a long line after 300 characters counted as code points, so an emoji at the cut is no longer split in half.
- The update job neither calls its pull request green nor merges it when a step before ended in anything but success, a step killed by its limit or a cancel included.
- A release upload stops when the Debian index cannot be read or Artifactory cannot say whether the `.rpm` is there, and the `.rpm` is checked as well as the `.deb`.
- A publish is believed only once the Debian index lists the exact version built, not merely the package's name.
- Every job that validates installs shfmt 3.12.0, checked against its release's digest, since Spotless checks the shell scripts with it.
- The update job fails when deleting its rented machines fails, instead of going on as if they were gone.
- Built on the snapshot of `porelo-parent` (0.2.2-SNAPSHOT, with the release tooling 0.5.2-SNAPSHOT), against Porelo 0.5.2-SNAPSHOT.

### Fixed

- A message that wakes Pi no longer joins and sends what a person has half written in its input: the definition's `session.wake_command` hands the line over instead of having it typed.

## [0.5.0] - 2026-10-17

### Changed

- The adapter is renamed with the product it serves: it is `org.fuin.porelo:porelo-agent-pi`, its packages `porelo-agent-pi` depend on `porelo`, provide `porelo-agent` and install into `/usr/libexec/porelo/agents`, and its repository is `porelo-ai/porelo-pi`.
- Every workflow's token reads only at its top; only the update job may push the pin's branch and open its pull request, and only the job that deletes old runs may delete them.
- A tag's build takes nothing from Central's snapshots and asks for nothing again, and a tag on a Porelo snapshot is seen refused by the channel step itself, run in a test.
- The wake scenario reads the model's answer rather than the typed line, waits for Pi at rest and for the message and file to arrive instead of fixed pauses, and watches 15 seconds rather than 60 for a wake line.
- Built against Porelo 0.5.0 and on `porelo-parent` 0.2.0, which brings the release tooling 0.5.0.
- Every workflow run is titled by its workflow, the branch or tag and the commit; the shared rules run as `Shared rules check`, the weekly pin move as `Agent version update`.

## [0.4.1] - 2026-10-08

### Added

- The build reads the version from the `.deb` and `.rpm` it made and fails unless it is the project's, as the packages map it.

### Changed

- A push that changes only documents - Markdown, `mkdocs.yml`, `doc/` or `issues/` - no longer starts the build.

## [0.4.0] - 2026-10-05

- Initial public version.
