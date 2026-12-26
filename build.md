# Building

Nothing here needs a checkout of [Porelo](https://github.com/porelo-ai/porelo). This
repository compiles against the **published agent contract** - `porelo-agent-api`,
`porelo-contracts-base` and `porelo-wire-adapter` - resolved from Maven, and that is the
property worth keeping: if a build here ever needs the Porelo sources, the split
has been undone without anyone deciding to undo it.

```
./mvnw -s settings.xml verify                     # unit tests
./mvnw -s settings.xml -Pnative,dist verify       # + the binary, the .deb and the .rpm
```

`-s settings.xml` is not optional while the contract is a snapshot: it declares the
repository the snapshot comes from. The native build needs GraalVM as `JAVA_HOME`.

What the second command leaves in `target/`:

```
porelo-agent-pi                              native image, packaged as adapter
pi-tree.tar.gz                              Pi, a Node runtime, fd and ripgrep, ~74 MB
porelo-agent-pi_0.5.7~snapshot.0_amd64.deb
porelo-agent-pi-0.5.7~snapshot.0-1.x86_64.rpm
```

**The packages are for the machine that builds them**: `amd64` and `x86_64` on x86-64, `arm64` and `aarch64` on
arm64, each with the Node, `fd` and `ripgrep` of its own architecture; on any other the build fails. The Build makes
both, installs the arm64 ones beside Porelo's in its `arm64` job, and publishes the two together or neither. The
acceptance suites run on x86-64. The arm64 bill is published as `porelo-agent-pi-arm64.cdx.json`.

Both packages install `/usr/libexec/porelo/adapters/pi/adapter` and place
`pi-tree.tar.gz` beside it. Porelo finds the adapter by its describe.

**`-Pdist` needs podman**, because it builds `pi-tree.tar.gz` inside a pinned Node
container rather than on the build machine - so no Node toolchain has to be installed
here, and the toolchain is a stated version rather than whatever the machine has.
Without podman the script says so and skips, and the package is then incomplete - unless
`PI_TREE_DIRECT=1` is set, which builds the same tree directly with the pinned Node, as the
CI runners do.

That tree is why this build takes minutes where a single-binary agent takes seconds,
and why the package is about 79 MB. It is shipped rather than fetched so a task image
builds with no network access at all, and so the same package cannot install different
bytes on different days: `npm ci` against a lockfile that pins every dependency by
integrity hash, verified once here rather than on every image build.

**The package version is this agent's own**, not Porelo's. An agent released against
an unchanged CLI is still an upgrade, and a Porelo release does not move it. `~`
rather than `-` before `SNAPSHOT` because dpkg and rpm sort `~` below everything;
left as `-SNAPSHOT` it would sort *above* the release and apt would refuse the
upgrade.

The Pi version the image installs is carried in the package description
instead, so `dpkg -s porelo-agent-pi` and `rpm -qi` still answer it.

## Bumping the Pi version

Three places, and the lockfile is the one that is easy to forget:

1. `agent.cli.version` in `pom.xml` — filtered into `pi.yaml` and carried in the package
   description, so `dpkg -s` and `rpm -qi` answer which Pi an image runs.
2. The version in `src/main/npm/package.json`.
3. **`src/main/npm/package-lock.json`, regenerated** — that is what actually decides the
   bytes. Every dependency in it is pinned by integrity hash, and `npm ci` refuses to
   install anything that does not match, so the verification happens once here rather
   than on every image build.

```
cd src/main/npm && npm install --package-lock-only
```

Nothing is fetched at image-build time: the tree is inside the package, so a task image builds with no network
access at all. The Node runtime is pinned separately, by version and one SHA-256 per architecture, as
`pin.node.*` properties in the pom, which `build-pi-tree.sh` gets from Maven and keeps no default of. So are
`fd` and `ripgrep` (`pin.fd.*`, `pin.rg.*`), the musl builds Pi would otherwise download from GitHub at every
start - `fd` for `@`-file autocomplete, `rg` for its grep tool - and they are linked onto `PATH` in the image,
where Pi looks first.

`PinAgreementTest` fails the build when the first three do not name one version. The Node runtime,
its builder image (`pin.node.image.digest`) and the two tools are their own axis. The Node tarball is
checked against the digest nodejs.org publishes beside it, and `npm ci` - never `npm install` -
installs exactly the lockfile and refuses to update it.

`porelo agents --supply-chain` reports what is pinned, so "which version ran" is
answerable from the installed adapter rather than from a build log.

## The changelog

`CHANGELOG.md`, in [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) format.
**One sentence per change** - it is a compressed summary of the commits it covers, and
`git log` is where anyone who wants the reasoning goes.

A version bump is not written by hand: the `update` of Porelo's release tool writes its own line and replaces
the one it wrote last time. Everything else is by hand, and nothing checks for
it; requiring one is Porelo's changelog check - see [`doc/decisions.md`](doc/decisions.md).

## Following Pi without watching it

`.github/workflows/update.yml` runs once a week, on Tuesday at 05:17 UTC. It asks the npm registry what
`latest` points at and, if that is not what this module ships, does what a person would:
the release tool's `update`, rebuild, and prove the result on a real Ubuntu machine and a real Fedora one
**before anything is published**.

**A Pi bump is four files, not two**, which makes this agent the awkward one to automate:
the npm manifest, the regenerated lockfile, the `agent.cli.version` property, and the changelog.
The tool's `update` does all four, configured from the `porelo.release.*` properties in `pom.xml`;
`PinAgreementTest` keeps the image it relocks in the one the tree is built in.

**The lockfile is regenerated inside the pinned Node container**, the same one
`build-pi-tree.sh` installs from, with `npm install --package-lock-only`. A lockfile resolved by
one npm and installed by another is the thing `npm ci` exists to prevent. The old lockfile goes
in first, so unrelated dependencies keep the versions they had and the diff is the change that
was asked for.

**The Node runtime is a different axis and is not touched.** `pin.node.version`, `pin.node.sha256` and
`pin.node.arm64.sha256` pin what the tree is built against and shipped with; moving Pi is not a reason to move
Node, and doing both at once would make a failure ambiguous.

**The point is the stopping.** The run refuses to publish when an acceptance suite failed, when
the third-party component set or a license changed, or when the upstream **major** version moved.
`--expect-moved pi-coding-agent` excuses only the package being updated - **its dependencies
are not excused, which is the point**: measured once, a Pi release resolved two packages fewer
than the one before, and that is exactly the kind of change a person has to look at.

An update merges itself once it is green. The run opens its request with a one-hour token of the GitHub App
`porelo-update`, so the request's Build runs, and sets it to merge; GitHub squashes it onto `main` when the
checks *Build and unit tests* and *Build and unit tests on arm64* are green, and the push that makes publishes
Pi. A red request stays open, and one the run stopped is never set to merge: its text says why. A request left
behind by another push waits, and the next run replaces it.

**The pinned Ubuntu packages move the same way, once a day.** `packages.yml` resolves
`packages/ubuntu-24.04.list` and, on an arm64 runner, `packages/ubuntu-24.04-arm64.list` anew from the root
packages in the `.roots` file beside each and opens a request only for a list that installs in a fresh container. It and `package-list.sh` are copies of porelo-buildtools'
master, changed there first; `check-shared` refuses a copy that differs. Merging a package request starts no
Build on `main` and publishes nothing.

Switched on in this order:

1. The GitHub App `porelo-update` is installed on this repository, and the organization secrets
   `PORELO_UPDATE_APP_ID` and `PORELO_UPDATE_APP_PRIVATE_KEY` are available to it. Without them both jobs stop
   red.
2. *Settings > General*: auto-merge and squash merging are allowed.
3. A ruleset on `main` requires the status checks *Build and unit tests* and *Build and unit tests on arm64*
   and branches to be up to date, with squash as the only merge method, no required review and a bypass for
   whoever pushes to `main` directly, not for the app. Without that rule the package job stops red, and so
   does an update that would merge itself; the request stays open. Both ask only whether some check is required:
   with the arm64 one missing from the rule, a request whose arm64 job is red merges, and `main` publishes
   neither architecture. A request the Build ignores, of documents or of `.github/` alone, never gets that check and is merged by somebody with the bypass. A ruleset of the
   organization that asks for a review exempts the app.
4. *Propose the pinned Ubuntu packages* is dispatched once, and its request is watched until it has merged
   itself.
5. The repository variable `PORELO_UPDATE_AUTO_MERGE` is `true`. Until then an agent update waits for a person
   to merge it, and the run says so.

`PinAgreementTest` runs with the unit tests on every build and needs no network: the definition,
the pom, `package.json` and the lockfile must name one version, and the lockfile is the one that
decides, because `npm ci` installs the lockfile and ignores what the manifest asked for. It also
refuses a Node runtime overridden from the environment.

`BuiltTreeCheck` asks the tree itself, after `-Pdist` has built it: the Node runtime and the shipped
`fd` and `ripgrep` must report the versions `build-pi-tree.sh` pins, and the status extension runs on
that Node. Failsafe runs it at `integration-test`; the unit phase comes before the tree exists. A run
of that profile without a tree fails it rather than skipping it.

## Publishing

Where `PORELO_PUBLISH` is `true`, a push to `main` uploads the four packages, two for each architecture, to
Artifactory once both builds are green, into the **same repositories Porelo itself publishes to** -
`porelo-dist-deb` and `porelo-dist-rpm`. They belong together: this package declares `Depends: porelo`, so
split across repositories an operator would have to configure both for the dependency to resolve.

A pull request builds and packages but publishes nothing.

Three repository settings are needed, the same ones Porelo uses: the variable
`PORELO_PUBLISH`, `true` to publish and `false` to build without publishing (anything else
fails the build), the variable `JF_URL` (the platform url, **without** `/artifactory`) and
the secret `JF_ACCESS_TOKEN`. The
token needs Read, Deploy/Cache, **Annotate** and **Delete** on both repositories -
Annotate because the Debian index is driven by properties, Delete because the bill's
file names, `porelo-agent-pi.cdx.json` and `porelo-agent-pi-arm64.cdx.json`, are stable and every build
overwrites them.

`.github/workflows/artifactory-smoke.yml` checks all of that in about twenty seconds,
without building anything. Run it after rotating the token, or before wondering why a
publish failed.

**A release whose upload broke off is finished by *Re-run failed jobs* of its own run on GitHub**, which GitHub allows
for 30 days and only while it keeps that run's artifacts. The job asks for each package whether the channel holds it, and uploads only those it
lacks, with the bytes that run built. *Re-run all jobs* builds other bytes: a release that is published in part then
refuses them, since a published package is never replaced. A release that is published whole is refused too.

## Acceptance

The scenarios in `src/acceptance` are the last step, and the only one that installs what an
operator installs. Everything before it proves the code is right; this proves the
**package** is. It runs on a stock cloud image that has never seen this project -
never a prepared snapshot - so it exercises the package repository itself: the
signature, the index, and `Depends: porelo` resolving from the same place.

`org.fuin.porelo.machines.Main acceptance` provisions the machine, installs from Artifactory
the way [the README](README.md#install) says - on a publishing push to `main`; a tag, a dispatch
or a forge that does not publish installs the packages its run built (`--candidate`) - creates an unprivileged user (a task runs
rootless, so running the suite as root would prove less), runs the suite and destroys the
server in a `finally`. The smallest kind, `amd64`, is enough - one core and 2 GB, because this installs
packages and runs a single prompt.

Both distributions, because they differ in ways that break things: the `.deb`
path and AppArmor on Ubuntu against the `.rpm` path and SELinux enforcing on Fedora. Ubuntu
26.04, not 24.04 - Porelo needs podman 5, and 24.04 ships 4.9.3 for the whole of its life.

Two halves:

- **install** - the packages install, `porelo agents` lists an agent it was never linked
  against, `porelo setup` registers the hooks. No credential needed.
- **tier 2** - a task authenticates against OpenRouter and completes a prompt, and the
  real credential is then searched for in the container's environment and in every log
  the run produced. Needs `PORELO_E2E_OPENROUTER_API_KEY`, in CI from the secret `OPEN_ROUTER_API_KEY`;
  a CI leg whose secret is empty fails rather than skip this half and prove less.

**The model is set in the workflow**, `PORELO_E2E_MODEL` in `.github/workflows/build.yml`,
rather than in a repository setting - so it is visible in the diff, reviewable, and changes
with a commit rather than silently. Each agent picks its own: what is measured is that the
credential was accepted, so the model only has to be cheap and able to follow one instruction.
The same variable overrides a local run.

It is `z-ai/glm-5.3-flash`, about $0.00002 a run, chosen by measurement:
a `:free` variant returned `rate_limit_exceeded` on three consecutive attempts. Note that
this model id reaches OpenRouter's
OpenAI-compatible dialect, which is the one Pi reaches - it speaks whatever its provider
speaks rather than a fixed format. Watch out for reasoning
models with a small token budget: at `max_tokens=64` the GLM models return empty text with
`stop_reason: max_tokens`, having spent the budget before saying anything.

Those last two checks are worth having even when authentication fails. A credential
scheme that authenticates by handing the real key to the agent has not failed loudly -
it has failed quietly, and only a real credential makes the leak searchable.

Run it by hand with `workflow_dispatch`, or locally:

```
PORELO_MACHINES_API=... PORELO_MACHINES_SSH="$(cat key)" PORELO_E2E_OPENROUTER_API_KEY=... \
  java -cp "$(cat target/cp.txt)" org.fuin.porelo.machines.Main acceptance \
      --os fedora --kind amd64 --package porelo-agent-pi --cucumber .
```

`--candidate <dir>` in place of `--package` installs packages built locally rather than the
published ones - `porelo`'s among them, if the directory holds a build of each.

## What this repository still cannot check

That a real Pi CLI reaches only the hosts its definition declares. That is the
domain-coverage check, it needs the resolver log from inside a task, and it lives in the
Porelo repository as `buildtools/e2e-tier1.sh`.

## Acceptance, as a person at a terminal

`src/acceptance` holds Cucumber scenarios that drive a real machine over ssh - a pty for what a
person sees, no pty for what a script gets - through Porelo's published acceptance kit. They are
off unless a host is named, so an ordinary build neither resolves the kit nor compiles them:

```
./mvnw -s settings.xml verify \
    -Dporelo.acceptance.host=<machine with porelo and this agent's package installed> \
    -Dporelo.acceptance.user=acceptance \
    -Dporelo.acceptance.key=<a private key in your SSH folder>
```

The report lands in `target/acceptance.html`. The scenarios tagged `@credential` need
`PORELO_E2E_OPENROUTER_API_KEY` and `PORELO_E2E_MODEL` in the environment of the machine running the
suite - typed into the vault at a terminal, never on a command line - and are **skipped**, not
passed, without them. There is no glue class here: every step is the kit's, which is what keeps
this repository free of test code that knows about ssh.

**A scenario's vault passphrase must be a string no terminal prints.** Each scenario that needs a
vault brings its own - a temporary file and a passphrase the scenario states - and the kit then checks
the passphrase never appears on screen. The rented machine's account is named `acceptance`, and
Ubuntu 26.04's shell integration prints `user=acceptance` in its escape sequences, so a passphrase of
`acceptance` reads as echoed and fails every such scenario on a rented machine, while on a machine
whose account has another name the same scenario passes.

In CI the same suite runs from the runner against the rented machine on every push to `main`, unless a
run of this repository proved the same tree within a day; then the Build takes those legs instead.
A run that produces no scenarios fails rather than passing quietly.
