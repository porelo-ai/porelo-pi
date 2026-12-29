# Decisions

Settled reasoning that outlives the change that produced it. A decision is written here when
somebody would otherwise ask "why is it like this?" and find only code.

Accepted risks live here too. An accepted risk is not a forgotten one: it says what the exposure
is, why it is not being removed, and what would change the answer.

Ordered by what each decision covers; when one was taken, `git log` answers.

| What it covers | Decision |
|---|---|
| The agent in a task | [The endpoint is set by a file, not a variable](#the-endpoint-is-set-by-a-file-not-a-variable) - why an agent declares what shape of endpoint it can address; the one file the container gets |
| The agent in a task | [The broker is reached at a host address](#the-broker-is-reached-at-a-host-address) - it stays on the host and listens on the loopback only, which is mapped into the task |
| The agent in a task | [What is proven about brokering this agent](#what-is-proven-about-brokering-this-agent) - OpenRouter and GitHub Copilot, measured; a Copilot model must be one Pi lists |
| The agent in a task | [Pi does not check for a newer version in a task](#pi-does-not-check-for-a-newer-version-in-a-task) - the check could only fail, and never installs anything; pi.dev refused, no attribution sent to OpenRouter |
| The agent in a task | [Pi shows nothing before work in a task](#pi-shows-nothing-before-work-in-a-task) - no dialog with a credential, without one, or headless; the status extension loads without a token |
| The agent in a task | [Reaching work is checked by what the screen shows, not by the dialogs known](#reaching-work-is-checked-by-what-the-screen-shows-not-by-the-dialogs-known) - a declared marker, waited for attended; Pi draws it only after a question |
| The agent in a task | [Waiting for a person is Pi's ask dialog](#waiting-for-a-person-is-pis-ask-dialog) - a tool Porelo gives Pi asks through a dialog whose title is declared as waiting; a question in text reads as not waiting |
| The agent in a task | [A wake line is handed over, never typed](#a-wake-line-is-handed-over-never-typed) - an extension takes it; a person's half-written request stays in the input |
| The agent in a task | [The MCP servers of a task are named in the agent's own file](#the-mcp-servers-of-a-task-are-named-in-the-agents-own-file) - in `mcp.json` of Pi's directory; a repository's `.pi/mcp.json` is not read |
| The agent in a task | [Sub-agents are an extension of Porelo's own](#sub-agents-are-an-extension-of-porelos-own) - Pi has none; a tool starts one more Pi per call and queues what is over the task's number; its shell can start another uncounted |
| The agent in a task | [A task that comes back continues its conversation](#a-task-that-comes-back-continues-its-conversation) - the session id read from Pi's first record, unattended or attached |
| The agent in a task | [Pi's directory is outside the home, its sign-in stores root's](#pis-directory-is-outside-the-home-its-sign-in-stores-roots) - a `/login` leaves no key in Pi's stores |
| On the host | [What the adapter finds of Pi on the host](#what-the-adapter-finds-of-pi-on-the-host) - files only, never a value; which entry is importable, and what Pi says of each |
| Which project this is | [Three projects, two names](#three-projects-two-names) - Pi, and the different Pi that Oh My Pi forks |
| The build | [The release tooling is Porelo's, configured from the pom](#the-release-tooling-is-porelos-configured-from-the-pom) - data beside the pin, the relock image kept equal to the builder's by a test |
| The build | [A release is built from releases only](#a-release-is-built-from-releases-only) - on a tag no snapshot repository, Central's, the forge's or the upstream one, and a tag on a Porelo snapshot refused by the step itself |
| The build | [Accepted risk: a forge's snapshot can lose to the upstream's](#accepted-risk-a-forges-snapshot-can-lose-to-the-upstreams) - the newer timestamp wins for one version; nothing here builds against a snapshot it publishes |
| The build | [`build-pi-tree.sh` stays a shell script](#build-pi-treesh-stays-a-shell-script) - it orchestrates podman and npm, and Java would be the same calls in more lines |
| The build | [The tree builds without a container where none can start](#the-tree-builds-without-a-container-where-none-can-start) - `PI_TREE_DIRECT=1` runs the builder steps with the pinned Node under `umask 022`, making the same tree byte for byte |
| The build | [`follow-upstream.sh` is a shell script for the same reason](#follow-upstreamsh-is-a-shell-script-for-the-same-reason) - process calls and `git`, with no decision of its own |
| The build | [Actions run from a commit, and Dependabot moves them](#actions-run-from-a-commit-and-dependabot-moves-them) - every `uses:` by commit, GraalVM by Porelo's pin, checked by `check-actions` |
| The build | [What an update takes, and when](#what-an-update-takes-and-when) - three days old and still the newest, one pull request per run, a real model call |
| The build | [The bill generator is installed from its own lockfile, not resolved at build time](#the-bill-generator-is-installed-from-its-own-lockfile-not-resolved-at-build-time) - and neither it nor npm's cache is shipped |
| The build | [An acceptance leg rides out Central's rate limit](#an-acceptance-leg-rides-out-centrals-rate-limit) - the suite comes from the build job's cache, a leg asks nothing anew, and a 429 is retried eight times |
| The build | [NullAway comes from `porelo-parent`](#nullaway-comes-from-porelo-parent) - one compiler configuration for every repository; `.mvn/jvm.config` stays here |
| The build | [No check requires a changelog entry](#no-check-requires-a-changelog-entry) - requiring one belongs to Porelo's changelog check, on logchange |
| Accepted risk | [A key typed into `/login` in a task is the agent's](#pis-directory-is-outside-the-home-its-sign-in-stores-roots) - Pi receives it in memory before its store refuses it |
| Accepted risk | [The Node runtime digest was first read from the service that serves it](#accepted-risk-the-node-runtime-digest-was-first-read-from-the-service-that-serves-it) - reviewed and pinned, and the built runtime is asked its version |

## The endpoint is set by a file, not a variable

Pi cannot be pointed at a broker with an environment variable: its endpoint comes from an extension
it auto-discovers. That is the measured reason an agent definition declares **what shape of
endpoint it can address** rather than Porelo assuming a variable exists - a distinction the contract
makes for every agent because of this one.

Verified against OpenRouter and against GitHub Copilot, whose models use three APIs under one base
(below).

**What the container gets for its endpoint is one file**, `/var/lib/pi/agent/extensions/porelo-route.ts`, written
by `PiRoutingExtension`: a `pi.registerProvider(<provider>, { baseUrl, apiKey })` call whose key is
the task's token, not the credential. No environment variable carries either. Three things about it
are load-bearing:

- **It is a file, not a variable.** Only Azure has a base-URL variable in Pi; every other provider's
  endpoint is fixed unless an extension overrides it. Extensions are auto-discovered from
  the `extensions/*.ts` of Pi's directory, so this is something to place rather than something to run. It is
  also written after the container exists, by which time its environment is already fixed.
- **The dialect's path belongs to the provider, not to Pi.** OpenRouter serves the OpenAI dialect
  under `/api/v1`; a base URL without it answers 404, and one ending in `/v1` answers "model not
  found" to a client that appends its own version segment. The path arrives on the endpoint Porelo
  hands over, from the provider's definition.
- **The address is a name with one IPv4 entry.** `host.containers.internal` stands in the task's hosts
  file with an IPv4 address and no IPv6 one, so Node never tries an address the broker does not listen on.

## The broker is reached at a host address

Pi can only address a URL. It gets `http://host.containers.internal:<port>`, the port of the task's own
broker on the host, and Porelo places nothing in the task for it.

- **The broker listens on the host's loopback only**, never on every interface, so no other machine
  reaches it. The loopback is mapped into the task under that name; where it cannot be mapped, the task is
  refused.
- **It answers only this task**: a request carries the task's token, over a connection of the account that
  runs the task.
- **The broker stays on the host**, where it holds the real credential and uses the host's own name
  resolution and network. Inside the task its requests would be governed by the task's firewall.

`vault.log` shows every request that reached the broker. When it shows none, Pi's own output is what says why.

## What is proven about brokering this agent

Brokering is verified **against OpenRouter and against GitHub Copilot**, and for nothing else. How
many providers this agent supports is not verified here, which is why no figure is given.

**GitHub Copilot, measured on 0.85.0** with a real Copilot account, through Porelo on a VM:
`--provider github-copilot --model gpt-5-mini` answered, through the broker's `/responses`, and the
container held only the task's token. So Pi carries a subscription reached through a browser sign-in
too:

- **The sign-in stays on the host.** The GitHub token comes from GitHub's device flow, granted once by
  a person with `porelo vault authorize github-copilot`; Pi's own `/login` is never run, so its sign-in
  flows never refresh a token inside the container. Pi reads the task's token from
  `COPILOT_GITHUB_TOKEN`, the variable Porelo's provider names.
- **Redirection holds beyond the common dialect.** Copilot's models use three APIs in Pi's catalogue -
  `anthropic-messages`, `openai-completions`, `openai-responses` - all under one base, which the
  broker's endpoint replaces.
- **The model has to be one Pi lists for Copilot.** A bare id picks the provider the task is
  authenticated for, so `gpt-5-mini` alone works. `gpt-4.1` is not in 0.85.0's Copilot catalogue: Pi
  then guesses `/responses` for it, and Copilot answers 400.
- **A sign-in imported from Pi on the host serves a task** as a grant does, measured on 1.4.0 with a real account:
  `vault import pi --provider github-copilot`, then a start naming neither agent nor provider, `--model gpt-5.6-terra`.

## Pi does not check for a newer version in a task

**Read in the pinned 0.85.0, not run:** at start, Pi asks `https://pi.dev/api/latest-version` and
at most shows *"Update Available"* with the command to run. It installs nothing by itself. `pi update`
would need pi.dev and the npm registry, and this definition allows no host but the provider's, so
in a task the check can only fail.

**How it is stopped:** the launcher `/usr/local/bin/pi` exports `PI_SKIP_VERSION_CHECK=1` before it
starts Pi. Pi has no setting for it, only the variable. Not `PI_OFFLINE`, which also switches off
other things Pi fetches.

**Pi has no telemetry left to switch off:** the pinned version sends no install ping and knows no
`PI_TELEMETRY`. The definition still lists `pi.dev` under `refused_domains`, so the host is refused by
policy rather than merely absent from what is allowed.

**A task sends OpenRouter no attribution:** Pi adds `HTTP-Referer`, `X-OpenRouter-Title` and
`X-OpenRouter-Categories`, which name Pi, and has no setting against it. The extension that points Pi at
the broker takes the three out; a sub-agent's Pi loads it too. `User-Agent` stays and names Pi and its
version. A check of the built package runs the shipped Pi against a stand-in provider and reads the
headers it sent. Pi sends such headers to NVIDIA NIM and OpenCode as well, which no task can use.

**What is not covered:** `pi update` itself has no switch. What keeps it from changing the tree is
that the task reaches neither host.

**What would change it:** a Pi release that installs updates by itself, which the weekly update job
would have to catch before it is published.

## Pi shows nothing before work in a task

**A fresh task reaches Pi's prompt with no dialog**, measured on 0.85.0 at a terminal, a fresh task
per run:

- **With a credential:** Pi starts at its prompt, both extensions loaded (`porelo-route.ts`,
  `porelo-status.ts`). The one question Pi asks - whether to trust a workspace carrying `.pi` or
  `.agents/skills` - is answered by `--no-approve`.
- **Without one:** Porelo does not start the agent at all ("the agent would start without a credential
  and fail on its first request"). Started by hand in a task with a shell attached, Pi still asks
  nothing; it warns that no model is available, and **the status extension loads** - it needs no
  token, so a task without a credential still reports what Pi is doing. Only the routing extension
  is absent, as it should be with no endpoint to route to.
- **Headless:** a prompt run answers and exits; nothing waits.

**Pi looks for `fd` and `ripgrep` at every start** and downloads them from GitHub when they are
missing, which a task cannot reach. Interactive input waits for that attempt, and without `fd` the
`@`-file autocomplete offers nothing. So both ship in the tree, pinned by digest and in the bill,
linked onto `PATH`: measured, Pi then starts without the attempt and `@READ` offers `README.md`;
with them hidden from `PATH`, the attempt and its warnings return and the autocomplete is empty.

## Reaching work is checked by what the screen shows, not by the dialogs known

**The acceptance run fails when anything comes before Pi's prompt**, known or not. The definition
declares `Pi can explain its own features`, a line of the header Pi draws at its prompt; the kit's
step waits for it attended, typing nothing, and a second scenario requires an unattended run to end
within its bound. Both pass on the acceptance VM. **Why the check can fail:** with a workspace carrying a
skill and `--no-approve` left off, Pi's trust question is up, and the bytes it has written by then -
read while the question was on screen - hold the question and not the header: Pi draws its prompt
only after the question is answered. The kit's own failing step was not run for this, because its
fixture project carries no skill.

## Waiting for a person is Pi's ask dialog

Porelo tells a person an agent is waiting for them from a declaration in the agent's own YAML: literal
lines on the attached screen that only a question draws. Pi draws none of its own. It has no tool to ask
a person, and a question the model writes as text ends its turn like any other answer: measured on 0.85.0,
the rest of the screen is its idle screen byte for byte, and what Pi reports of itself (OSC 7501, read in
1.5.0) says `done` for it too.

**So Porelo gives Pi the tool.** `PiAskExtension` installs `ask_person`, whose guidelines tell the model to
ask the person only through it. Attached, it opens Pi's `input` dialog titled `Pi asks you`; unattended,
where Pi has no dialogs, it answers at once that nobody is attending, so a run never hangs on a question.
Measured on 1.5.0, outside a task at 80 by 24 and in the acceptance suite's task, the title stands alone
over the answer line and the dialog's keys, the footer with `(auto)` stays under the dialog, and the dialog
is gone once answered or cancelled. `pi.yaml`
declares the title as `waiting` in the last seven non-empty lines: in a task Pi draws rules around the dialog,
the title is the sixth, and the seventh is the rule above it. So the title quoted in the conversation is not
read as waiting unless it stands in the last three lines of an answer. `at_rest` lacks the dialog's keys line, `escape/ctrl+c cancel`, which every Pi dialog draws
and a conversation hardly quotes, so Pi is not woken while it asks. `WaitingDeclarationTest` reads the measured screens; `waiting.feature` and
`wake.feature` drive the pinned Pi to the dialog.

**A question still written as text reads as not waiting**, by the operator's decision of 2026-11-11. That
is the risk taken: Porelo may wake Pi under a question nobody sees. Declaring `waiting` is also what
makes Pi wakeable at all, since Porelo wakes only an agent that declares both `waiting` and `at_rest`.

## A wake line is handed over, never typed

Porelo wakes an agent at rest with one fixed line. Typed into the console, that line joined whatever a person had
half written there, and its Enter sent both. So the definition names `session.wake_command`, which Porelo runs in the
container as the agent's user, and nothing is typed.

**For Pi an extension takes it**, `porelo-wake.ts`, and calls `sendUserMessage`. Measured on 1.10.0 at a terminal: a turn
begins at once, and a two-line draft stays as it was. Only a Pi with a screen (`hasUI`) looks for a line, so a sub-agent
or an unattended run does not take it from the session.

**Only an agent at rest is given the line.** While it works or asks, a sent line would be queued, and Esc puts what is
queued into the input, before the person's draft: measured, that was the joined text again. So the command fails then,
and the message waits. The file goes only once the line is seen to start its turn, since sending answers nothing and is
refused without a word while the history is compacted.

The command lays the line down in a directory only the agent's user can read and waits until it is taken. After 5
seconds it takes the line back and fails, so Porelo tries again later: a line is not lost, and one left behind does not
arrive a second time.

## Three projects, two names

`earendil-works/pi` is this agent: the Pi Agent Harness, published as
`@earendil-works/pi-coding-agent`, run as `pi`. **Oh My Pi is a fork of a different Pi** by a
different author, published as `@oh-my-pi/pi-coding-agent` and run as `omp`. The names invite
confusing them, and work done against one is not work done against the other - so a requirement,
an issue or a measurement names which one it means.

## Pi's directory is outside the home, its sign-in stores root's

Pi has no switch to turn `/login` off, and an entry in its `auth.json` wins over the key the task is given.
So a person who signs in inside a task, with a browser on their side, would leave a key there that the agent
can read and use past the broker.

**How it is stopped:** a `/login` leaves no key in Pi's stores. The image's root steps make `/var/lib/pi`
root's, `/var/lib/pi/agent` root's and sticky (`1777`), and its two stores, `auth.json` and `mcp-auth.json`, root's and read-only, holding `{}`. The
root-owned wrapper `/usr/local/bin/pi` names that directory in `PI_CODING_AGENT_DIR`. The agent still writes
its sessions, settings and extensions there, but cannot write, remove or replace root's files.

- **Not under the home:** measured with `.pi` and `.pi/agent` in the home root's and the stores read-only, the agent
  could still move `.pi` aside, since it owns the home, and write a new `auth.json` where Pi reads it.
- **What moved with it:** the extension files and `session.session_id.directory`. An absolute
  `session.session_id.directory` needs a Porelo that reads one; an older one refuses the definition whole.

**Accepted risk: a key typed into `/login` in a task is the agent's.** Pi takes the key, or finishes the OAuth
exchange, in its own process's memory before the store refuses it, and Pi is the agent; an extension cannot
replace the built-in `/login`. So a person who signs in inside a task hands that key to the agent, which can use
it past the broker. It stays because Pi has no switch to turn `/login` off, and a sign-in belongs on the host,
through Porelo's broker (`porelo vault`), never in a task. What would change the answer: a Pi that lets `/login`
be switched off or replaced.

**Not yet stopped:** the agent can write the rest of Pi's directory - settings, models, MCP servers, extensions -
which the next Pi loads, and can put a `pi` of its own first on `PATH`.

## A task that comes back continues its conversation

Porelo records the session a task's agent ran and passes it back with `--session` when the task starts
again. Where the id is, `pi.yaml` declares under `session.session_id`. Measured on 0.85.0: an unattended
run's first record, `{"type":"session"}`, carries it as `id`, and `--session <id>` continues it. An
attached session is kept as `/var/lib/pi/agent/sessions/--workspace--/<timestamp>_<id>.jsonl`. Its name is not
the id, and `--session` does not find the session by it; its first record is the same `{"type":"session"}`,
and Porelo reads the id from inside the newest session file.

**Proven at the version it pins.** `SessionIdDeclarationTest` reads the declaration against the measured
records. `session.feature` drives it through Porelo on a VM: unattended, a word to remember in one run and
given back in the next although the second prompt never names it; attended, a message, the task stopped
and started again, and the earlier message back on its screen.

## What the adapter finds of Pi on the host

The adapter reads Pi's `auth.json` and `models.json` and nothing else: it runs no command a key names, resolves no
variable, reads no environment, and only names and kinds go out. `vault import` takes the entry for the provider asked for,
as the findings report it importable; Copilot stores `refresh`, the GitHub token, as `access-token`, the type `vault
authorize` keeps it under.

| Entry | Finding |
|---|---|
| `auth.json`, `api_key` with a literal key | `SIGNED_IN`, importable, `API_KEY` |
| `auth.json`, `oauth` for `anthropic` or `github-copilot` | `SIGNED_IN`, importable, `SUBSCRIPTION` |
| `auth.json`, `oauth` for `openrouter` | `SIGNED_IN`, importable, `API_KEY`: OpenRouter's flow ends in a key |
| `auth.json`, `oauth` for `github-copilot` without `refresh` | `SIGNED_IN`, not importable: `refresh` is the GitHub token Porelo keeps |
| `auth.json`, `oauth` for `github-copilot` with `enterpriseUrl` | `SIGNED_IN`, not importable, no `provider`: another host than Porelo's Copilot |
| a key `!command` | `SIGNED_IN`, not importable; never run |
| a key with `$`, a missing key, a shape not understood | `CANNOT_SAY`: it depends on Pi's environment, or cannot be told |
| a provider Porelo does not declare | `SIGNED_IN`, not importable, no `provider`; `kind` only for an API key |
| `models.json`, an `apiKey` for a provider `auth.json` does not hold | as a key above, never importable; no `provider` with a `baseUrl` |
| a file that is broken or cannot be read, or holds one entry Pi refuses | one `CANNOT_SAY` with its path: Pi then refuses the whole file |

The contract has no free-text field, so a provider Porelo has no name for is not named. The order of the findings is the
default Pi was given, then the providers Porelo declares in Pi's own order, then the rest; `enabledModels` and a session's
restored model are not followed.

Measured on the pinned Pi 1.4.0 on a VM, with made-up values, `pi auth check --provider <id> --no-refresh
--json`:

| In `auth.json` | Pi says |
|---|---|
| a literal key; `oauth`; `openrouter` as `oauth` with an empty `refresh`; `github-copilot` past `expires` | `ready` |
| a key `!command` | `ready`, and the command is not run by this check |
| a key `$UNSET`; no key; an empty key | `not_ready` |
| a key `$NAME` that the entry's `env` answers; a literal with `$$` | `ready` |
| a broken file; a list; one entry of an unknown type, or `oauth` without `refresh`, beside a good one | `invalid`, for every provider |
| a byte order mark | `ready` |

A key in `models.json` makes Pi `ready`, comments included; a keyless entry in `auth.json` wins over it, `not_ready`.
Read in the package and not measured: `enterpriseUrl` on Copilot, in `dist/auth/oauth/github-copilot.js`, which needs a
sign-in on such a host; and the order, in `dist/core/model-resolver.js`.

Declined: a file changed between the findings' read and the import's, an edit by the person in that instant, whose command
text would be stored and not run; a key with a raw newline, invalid to Pi and accepted by the wire's parser, which harms nobody.

## The release tooling is Porelo's, configured from the pom

The update, the pin and the bill are Porelo's `porelo-release`, shared by all three agent
repositories. Copies of the same tools in each repository drift apart.

**What differs between agents is data**, and it lives in `pom.xml` as `porelo.release.*`, beside
`agent.cli.version`: the label, the source definition, the npm registry and dist-tag, no digest,
the package name and the Node image the lockfile is resolved in. Flags on each call would put the
same facts on every workflow line, and the second copy is the one that goes stale.

**The relock image is the one fact written twice**, because the tool reads the pom uninterpolated:
`porelo.release.npm.image` spells out the builder that `pin.node.version` and `pin.node.image.digest`
name. `PinAgreementTest` fails when the two name different images, so a lockfile is never resolved by
one npm and installed by another; a Node move rewrites both in one write.

**At package time the tool is a plugin dependency of the exec plugin**, not a dependency of the
project, so it never reaches the bill of materials or the native image's classpath.

**Measured against the same inputs as the tools it replaces:** `merge-tree-bill` carries all 135 of
the tree's components under the same subject, identical except one description whose trailing
space the tool trims; `upstream-version` answers `rollback` for a dist-tag older than the pin;
`compare-bills` stops on a component nested in the tree that the update did not name. The relock
itself is not measured this way - it needs podman.


## A release is built from releases only

Between releases everything is built on snapshots: `porelo.version`, the parent, and with the parent the release
tooling. A tag's build takes none of them.

- **No snapshot repository on a tag.** The snapshot repositories are three profiles in `settings.xml`: `standard`
  (Central's snapshots, under the id `central.sonatype.snapshots`, asked only for `org.fuin.porelo`) wherever the
  filter's switch in `.mvn/maven.config` and its file in `.mvn/rrf/` are, on a forge too, `forge` where
  `MAVEN_SNAPSHOTS_URL` does, and `upstream` where `MAVEN_UPSTREAM_SNAPSHOTS_URL` names where the snapshots a forge's
  registry does not hold come from. On a forge Sonatype is so asked beside its registry: on the local Forgejo a newer
  snapshot of `main` on Sonatype can shadow one the forge published from a branch, and a forge that cannot reach
  Sonatype waits on it; on GitHub the forge's repository is Sonatype itself and unfiltered. Accepted with the filter,
  by the coordinator on 2026-11-12. A profile's activation takes one property only, so `build.yml` sets `MAVEN_ARGS`
  to `-P!standard,!forge,!upstream` on a tag and to `-U` elsewhere; a tag's run on GitHub proves that list. Measured: with it, a build from an empty local repository cannot resolve the
  snapshot parent, with `MAVEN_SNAPSHOTS_URL` set and without, and with both variables set; without it, it does in
  each case.
- **Nothing asked for again on a tag.** `-U` is in no command; `MAVEN_ARGS` carries it where it belongs, also into
  the `pinned-jdk` action.
- **A tag on a snapshot is refused.** "Which channel" refuses a `porelo.version` that names a snapshot, in the build
  job and in the release job. The tag's run on GitHub proves the refusal. `check-releases` then refuses any
  snapshot left in the effective pom.
- **Secrets only where a tool needs them.** The channel is decided in a step that holds no secret, and the tooling
  is resolved in steps that hold only the token that reads the forge's snapshots, as every step that calls Maven
  does. The other steps that hold one run only what needs it: the acceptance legs and their clean-up the cloud's key
  and the provider's, publishing the repository's token.

## Accepted risk: a forge's snapshot can lose to the upstream's

A forge's own registry holds only what its organization publishes, so the `upstream` profile reads every other Porelo
snapshot from the repository `MAVEN_UPSTREAM_SNAPSHOTS_URL` names, anonymously: its id has no `<server>`, so the
forge's token goes to the forge's registry alone, which porelo-release's `check-upstream-snapshots` holds.

**The exposure:** for one snapshot version, Maven reads the metadata of every repository and takes the newest
timestamp. Where the forge and the upstream repository both hold the same snapshot version, the upstream one can win,
and a build is made against what the central forge published instead of what the organization's own forge did.

**Why it stays:** this repository builds against no snapshot it publishes itself, and the snapshots it takes from
upstream are published by the central forge's builds of the same repositories.

**What would change it:** a forge that publishes a Porelo snapshot this repository builds against, under a version
the central forge also publishes. Then the upstream profile names only what the forge does not hold, or the forge
mirrors upstream itself.

## Actions run from a commit, and Dependabot moves them

Every `uses:` names a full commit with its release beside it, `@<commit> # vX.Y.Z`. A tag is a name its
owner may point anywhere, and these jobs hold the publishing token, the machine credentials and a
token that merges pull requests. GitHub's own actions are held to the same rule: the argument does not
depend on who publishes the action.

**Dependabot keeps the pins current**, in every repository. A
pin nobody moves rots, and a stale action with a known flaw is not safer than the current tag. Each
release arrives as a pull request with the new commit and its version, and nothing merges it
automatically: the review is what the pin buys.

**`porelo-release check-actions` fails the build on a step that names a tag, a branch, a bare hash or a
line of releases like `# v7`**, and says how to pin it, so a new workflow cannot bring a tag back. It is
Porelo's one check for this rule, run in the build job, and this repository keeps no second test for it.
A step of this repository and an image by digest pass. Measured against this repository's workflows,
with a tag, a `# v7`, a `setup-graalvm` at a commit and a Dependabot without `/.github/actions/*` each
put in: every one refused.

**Dependabot watches the local actions too, and waits three days.** `dependabot.yml` lists
`/.github/actions/*` beside `/`, because the pinned-JDK action pins its cache, and a Dependabot that
watches only the workflows never moves that pin. A release is taken after three days, as every other
pin here, and the week's moves come as one grouped pull request. `check-actions` fails when the local
actions are not watched.

**`mvnw` checks the Maven it downloads**: `distributionSha256Sum` in `.mvn/wrapper/maven-wrapper.properties`,
for 3.9.15 the digest Apache's own SHA-512 confirms. A wrong one stops the wrapper before Maven runs.

**Nothing else in these workflows is fetched by a name and run unchecked**: `curl` reads and writes
this product's own Artifactory, through `artifactory.sh`, - its index and whether a package is stored - and run nothing they read;
the one tool `curl` downloads, shfmt, is taken by its version and checked against the digest pinned in
the step. The setup actions download their tools themselves:

- **Publishing downloads no client.** `.github/scripts/artifactory.sh`, the agent adapters' copy of porelo's,
  speaks to Artifactory's REST interface with `curl`; the token reaches each call as its config on standard
  input, so neither `set -x` nor a process listing shows it and nothing is left on the runner's disk. The JFrog CLI
  and its setup action are gone. Each attempt is bounded by `--connect-timeout` and `--max-time`; no answer, an
  answer cut off midway, a 5xx, a 408 or a 429 is tried again by the pinned rule's pauses, or after the
  `Retry-After` Artifactory names, and any other refusal ends the step at once. A 404 is a refusal too, except
  where a read of an index takes it as "not there yet". A refusal prints Artifactory's status, the message of its error
  body and its `Retry-After` beside the step's own words, never the token. An upload cut off midway is finished
  by running it again, since each is a PUT to a fixed path.
- **GraalVM is the one Porelo pins, checked against its digest.** `setup-graalvm` with `'25'` resolves
  the newest 25.x at run time and checks nothing for community builds - and that JDK compiles the
  native binary this repository publishes. So every job uses `./.github/actions/pinned-jdk`: the
  runner's own Java 25 runs `porelo-machines jdk --github` once, which installs the GraalVM
  `porelo-machines` pins (`machines.graalvm.*`, moved by Porelo's Machines workflow under the same
  three-day rule), checks its digest before unpacking, and sets `JAVA_HOME`. The build and the
  acceptance machines use the same pin, by construction. `check-actions` refuses `setup-graalvm` and
  `setup-java` even at a pinned commit, because the commit fixes the action, not the JDK it fetches.
  Measured on a VM as a stand-in runner - an empty home, Temurin 25 in place of
  the runner's Java, Porelo's artifacts at `0bce03a`: GraalVM 25.0.2 installed and checked, and this
  repository's native build and packages made with it.

## What an update takes, and when

Porelo's release tool applies these rules, and its `upstream-version` refuses to run without a minimum age, which this pom sets to three days;
`UpdateRulesTest` fails when it sets another age or none.

**A release is taken once it is three days old, and still the newest**: `porelo.release.min-age` is
`3d`. A release withdrawn or patched within days never becomes a pull request, and the people who
install on the first day get the days to report what breaks. A younger release is not skipped for the
one before it: the job waits and says until when. A release whose date cannot be read is never old
enough.

**A pin move bumps the package's patch version**, `0.4.1-SNAPSHOT` to `0.4.2-SNAPSHOT`, so a package
version names what it installs and `apt` sees an upgrade.

**The verifying tier makes a real model call**, with its key in the workflow's secrets - intended, not
temporary. Published metadata proves the download is intact; only a real request proves the new
version still starts without a question, reads its credential variable, routes through the broker and
gets an answer.

**The CI machines are not kept current here.** GraalVM and the pre-pulled base images are Porelo's
machine tooling, under the same rule, once for every repository.

**Node, `fd` and `ripgrep` are followed by the same job, under the same rule.** Each is declared to the tool as `porelo.release.pin.<name>.*`: where a release is read - Node on its LTS
line 22, the two tools from their newest GitHub release - where its digest is read, and the properties
a move writes. A Node move also rewrites `porelo.release.npm.image`, which spells out its version and
image digest, so the relock image cannot part from the builder. `UpdateRulesTest` fails when a tree pin
is not declared to the tool, not followed by the job, or not offered when the job is dispatched. Each has
one digest per architecture, and a move reads both before it writes either, so a release that lacks one moves none.

**One run, one pull request, one commit per move.** A request per item, each verified on its own,
would build the tree and rent machines once per item, one after another, and the requests would
conflict on the module version and the changelog. So `buildtools/follow-upstream.sh` asks about all four, commits each move separately, and the job
verifies the result once. The cost is that one questionable move holds up the others; the commits are
what answer it - a person drops one and lets the build run again. On `main` they are one commit, since a request is
squashed there. The request lives on one branch,
`update/pi`, so a run while one is still open replaces it rather than opening a second. **The CLI
moves last**, because moving it regenerates the lockfile in the Node image the pom names, and that has
to be the one this run moved Node to.

**Measured against the tool with named pins:** Node 22.20.0 to 22.23.3 wrote the
digests Node's `SHASUMS256.txt` and Docker Hub give; `fd` and `ripgrep`, moved one release back and
forward again, came back to exactly the pinned digests; an asset pattern matching two files was refused.

**What would change the answer:** a release that cannot wait three days. Dispatching the job with the
version named takes it at once - that is the way round the rule, not a change to it.

## `build-pi-tree.sh` stays a shell script

The build is Java and Maven, and a file that is not says why. This one runs `npm ci` and the bill
generator inside a builder container pinned by digest through podman, validates the pins Maven passes
in and its own overrides, and packs the tree. Every step is a process call; a Java version would make the same calls
with more lines and hide them behind a process API. What matters in it is its input guards.

**Its regression matrix.** Each of these is refused with exit 2, executing nothing:

    TREE_PLATFORM=linux-arm64           (on x86_64; or any other pair but linux-x64 there and linux-arm64 on aarch64)
    NODE_VERSION='22.20.0; touch /tmp/pwned'
    NODE_VERSION='22.20.0$(id)'
    NODE_VERSION="'; rm -rf /out; '"
    NODE_SHA256=deadbeef
    PI_BUILDER_IMAGE='node:22; id'
    PI_BUILDER_IMAGE=node:22-slim       (a tag alone, no @sha256: digest)
    NODE_IMAGE_DIGEST=deadbeef
    NODE_IMAGE_DIGEST=<the 64 hex digits without sha256:>
    JAVA_CMD='java; id'
    FD_SHA256=deadbeef
    RG_VERSION='15; id'
    any pin unset (the script keeps no default)

**What would change the answer:** the tree build needing logic that is not a process call - parsing,
merging, deciding - which belongs in Java rather than grown into this file.

## The tree builds without a container where none can start

Inside a Porelo task (plain uid, default seccomp, `no-new-privileges`), `podman run` cannot start a
nested container: the task has no `newuidmap` and no subordinate ids of its own.

So `buildtools/build-pi-tree.sh` runs its four builder steps either in the pinned Node image through
podman, or - with `PI_TREE_DIRECT=1`, as `porelo.yml` sets it - directly under `env -i` with the
pinned Node on `PATH`. It refuses a direct build unless `node --version` is `v$NODE_VERSION`, and
`PinAgreementTest` holds `porelo.yml` to `pom.xml`'s `pin.node.version` and `pin.node.sha256`,
the x86-64 one, since that image is built on x86-64 alone.

**Both ways make the same tree.** The script sets `umask 022` at its start so the modes are the
build's rather than the caller's (a host's `002` otherwise leaves directories and files `775`/`664`
instead of `755`/`644`, `pi/` and `node/` included). Measured with the same lockfiles: all files are
identical by SHA-256, all entries carry the same modes and links, and the bill has the same components
and licenses.

## `follow-upstream.sh` is a shell script for the same reason

It calls Porelo's release tool once per item, commits, and writes a table: process calls and `git`,
with no decision of its own - what is asked, how old a release must be and what a move writes are the
tool's and the pom's. It is a script rather than workflow steps so it runs on a workstation too, where
it was measured against the published tool: all four followed (Node and Pi moved, in that order, the
Pi lockfile then resolved in the new Node image), one of them with a version by hand, and, through a
stand-in tool, an upstream that could not be asked, one older than the pin, and a move that failed
halfway - undone completely, the others still moved.

**Its regression matrix.** Each of these is refused with exit 2, executing nothing:

    WHAT=bogus
    WHAT=all VERSION=1.2.3          (one version for all of them)
    VERSION='1.2.3; id'
    CHANNEL='latest;id'
    PORELO_RELEASE=relative/path
    a working tree with changes     (every move is committed)

## The bill generator is installed from its own lockfile, not resolved at build time

The CycloneDX generator has its own `buildtools/sbom/package.json` and `package-lock.json`, is
installed with `npm ci --ignore-scripts`, and the directory is removed before anything is packaged.
So every byte of the generator is checked against a recorded hash, no install script runs next to
the tree that is about to be shipped, and the tool is a build input rather than part of the package.
Fetched with `npx --yes` instead, the tool that inspects the dependencies would be the one thing in
the build not pinned by a lockfile, running beside a writable payload.

**The tree's own install takes `--ignore-scripts` too.** A lifecycle script runs after the integrity
check, with the shipped tree writable, and Pi needs none: of the three packages that declare one,
`@google/genai`'s preinstall is a no-op, `protobufjs`'s postinstall prints a warning, and `esbuild`'s
postinstall copies a binary its JS API finds without it. `PinAgreementTest` fails on an `npm ci` in
`build-pi-tree.sh` without the flag.

**The cost, stated plainly:** a second lockfile to keep current. It is pinned deliberately - the
generator's version decides what the bill looks like, and that should change in a reviewed commit
rather than on the day the registry serves something newer.

**`glob` and `minimatch` are overridden to their fixed majors.** The generator's lock holds `glob`
10 and `minimatch` 9 only as optional packages under `libxmljs2`'s `node-gyp`, which never runs:
`--ignore-scripts` skips the native build that would call it. Both carry advisories fixed only in a
new major (`glob` 14.0.2, `minimatch` 11.0.1), so `overrides` in `buildtools/sbom/package.json` take
those; `cacache` asks for `^10.2.2` and gets 14, which needs Node 18, 20 or 22 and up, and the
pinned Node is 22. Measured: the generator installs from the new lock and writes the same bill. Drop
the overrides when the generator moves to `@cyclonedx/cyclonedx-npm` 7, which drops `libxmljs2` and
with it both packages.

## An acceptance leg rides out Central's rate limit

**A leg failed on HTTP 429 from Maven Central** while its Cucumber half, run by Maven on the runner,
fetched the suite's dependencies. Three things answer it:

- **The build job resolves the suite** (`-Pacceptance`, Failsafe loaded, no test run) before it saves
  the Maven cache that both legs restore, so each artifact is fetched once per run, not once per leg.
- **A leg runs Maven without `-U`.** The build job of the same run asked for everything anew; a leg
  asking again would send the metadata of every version range the suite's dependencies declare, such
  as the range in a BouncyCastle pom, to Central once more.
- **A 429 is retried eight times**, `aether.connector.http.retryHandler.count=8` in `.mvn/jvm.config`.
  Measured on Maven 3.9.15 (resolver 1.9.27) against a stand-in repository answering 429: by default the
  resolver retries a 429 three times, waiting 5, 10 and 15 seconds, and fails on the fourth; a
  `Retry-After` of one second was waited instead; with the count at 8, read from `.mvn/jvm.config`,
  five 429s in a row passed after waits of 5 to 25 seconds. Computed from that 5-second step, eight
  retries wait up to 180 seconds for one request, and an artifact and its checksum are two requests.

**What it costs:** the count holds for every Maven call of the repository, local and CI, not only a
leg's. A request Central refuses for longer than three minutes still fails the build, now after a wait
instead of at once. How a long `Retry-After` is bounded was not measured.

## NullAway comes from `porelo-parent`

The compiler configuration that runs NullAway - Error Prone with only NullAway, `OnlyNullMarked`, the
two processor paths - is `porelo-parent`'s, managed for every Porelo repository, so this pom declares no
compiler plugin. Only the `default-compile` execution runs it: tests pass `null` on purpose, and Error
Prone never sees them.

What stays here is `.mvn/jvm.config`: Error Prone runs inside javac in Maven's own JVM, and from JDK 16
on that JVM refuses it the compiler's internals - measured on JDK 25, an `IllegalAccessError` on
`com.sun.tools.javac.api` before a single file is checked.

## Sub-agents are an extension of Porelo's own

Pi has no sub-agents. For a task that allows some, `PiContainerSetup` writes `porelo-subagent.ts`, which registers the
tool `subagent`; with 0 there is no such tool.

- **One call starts one more Pi**, with a context of its own, the task's model, reasoning effort and endpoint, and what
  Porelo appended to the system prompt.
- **A call over the number waits for its turn** instead of being refused, so the agent asks for all at once and gets
  every answer. A cancel ends those that run and drops those that wait.
- **A sub-agent has no such tool**, so it starts none itself.
- **The record shows each sub-agent** by its name, with its start, end, tokens and every tool call it made. The
  extension tells them to the adapter in the call's progress updates, under ids of its own, since two Pis give their
  calls the same ids.

**Why not Pi's own example of such an extension:** the package this repository pins does not hold it, so every new pin
would need a comparison by hand; it limits only the tasks of one call, while Pi runs several calls of one message side
by side; and its sub-agents load every extension, so they could start their own.

**Accepted risk: the bound is the agent's own.** The agent has a shell, and a Pi it starts there is counted by nobody.
It stays because the container, not Pi, is the boundary of a task. What would change it: a bound Porelo enforces from
outside the agent, or a Pi with sub-agents of its own and a setting for their number.

## No check requires a changelog entry

The changelog is written by hand in the same commit, and nothing enforces it. Porelo is moving to
logchange - one YAML file per change, and a generated `CHANGELOG.md` - and a check for a hand-kept
file would have to be rebuilt the moment that reaches this repository. Requiring an entry returns as
Porelo's changelog check, proposed to logchange upstream first, keeping three lessons: a waiver answers for its own
commit only, documentation is not exempt, and a range that cannot be compared fails.

**What would change it:** Porelo's changelog check landing, or logchange being adopted here.

## Accepted risk: the Node runtime digest was first read from the service that serves it

The package ships a Node runtime downloaded from `nodejs.org` and checked against a SHA-256 that
lives in this repository. The pin is reviewed here, which is stronger than reading a digest from
the same response as the file - but the value was taken from that service, so its first recording
trusted that service.

**Why it is accepted:** the digest is a reviewed constant in a file that changes only through a
commit, `PinAgreementTest` refuses an environment override, and `BuiltTreeCheck` asks the runtime
that was actually built what version it is, in every package build. An attacker would have to have compromised nodejs.org at the
moment the pin was first recorded, and the pin would then still be stable and auditable.

**What would change it:** verifying the Node release signature (the project publishes signed
`SHASUMS256.txt`) in the build or the pin check.

## The MCP servers of a task are named in the agent's own file

Porelo hands the adapter the MCP servers a task may use, each with a name, the gateway's address and the task's own
token for it. The adapter writes them into `mcp.json` in Pi's directory, `/var/lib/pi/agent`, each with the address
and the token as an `Authorization` header. The address is the same for all; the token alone says which server is
meant. The server's real key never reaches the task. A file that names a server is readable by the agent alone, and
a task without servers gets exactly the files it got before.

Pi declares the tools to the model not one by one but through its script tool `codemode`, which it switches on by
itself when a server connects. That is its default and stays.

Measured on 1.10.0 with two servers at one address: it sent each server its own token, read both tool
lists and called a tool of each. Pi takes two names that differ only in `-` and `_` for one; Porelo refuses such a
pair in the project file.

**A repository's own entry with the same name:** Porelo starts Pi with `--no-approve`, and the repository's
`.pi/mcp.json` was not read; the address named there got no request.

**What would change it:** a release that reads its servers from another place, or ranks the two entries otherwise.
