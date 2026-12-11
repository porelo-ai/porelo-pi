@credential
Feature: A task that comes back continues the conversation it was having

    Pi declares in its YAML where it names the session it runs. Porelo records that session, and
    starting the task again passes it back, so the agent continues instead of starting over. This proves it
    at the version this package pins: a word to remember in one run, asked for in the next.

    Background:
        Given the suite runs as an unprivileged user
        And the environment variable "PORELO_E2E_OPENROUTER_API_KEY" is set
        And the environment variable "PORELO_E2E_MODEL" is set

    @slow
    Scenario: a task nobody watches, started again, continues its session and remembers
        Given a vault of this scenario's own, unlocked with the passphrase "scenario-vault-passphrase"
        And the vault holds the value of "PORELO_E2E_OPENROUTER_API_KEY" as "openrouter" of kind "api-key"
        And a project called "cont" of class "guarded" with a file in it
        When a script runs "timeout 300 porelo task start talk --project cont --repository cont --agent pi --provider openrouter --model ${PORELO_E2E_MODEL} --prompt 'Remember the word PAPAYA. Reply with OK only.'"
        Then it exits zero
        And porelo says task "talk" of "cont" has a session to continue
        # Porelo reads no provider's format: the run's usage is read by this adapter from what its proxy saw.
        When a script runs:
            """
            porelo task status talk --json | python3 -c 'import json, sys; text = sys.stdin.read(); print(text); usage = json.loads(text)["usage"]; print("usage", usage["state"], "input", usage["totals"]["input"]["tokens"])'
            """
        Then its output has a line matching "usage [a-z]+ input [1-9][0-9]*"
        When a script runs "porelo task stop talk"
        And a script runs "porelo task status talk --json | python3 -c 'import json, sys; print(json.load(sys.stdin)[\"session\"])' > \"${TMPDIR:-/tmp}/porelo-acceptance-session-talk\""
        Then it exits zero
        When a script runs "timeout 300 porelo task start talk --project cont --repository cont --agent pi --provider openrouter --model ${PORELO_E2E_MODEL} --prompt 'Which word did I ask you to remember? Reply with the word only.'"
        Then it exits zero
        # The second prompt does not name the word: only the session it continued does.
        And its output contains "PAPAYA"
        When a script runs:
            """
            set -u
            before=$(cat "${TMPDIR:-/tmp}/porelo-acceptance-session-talk"); rm -f "${TMPDIR:-/tmp}/porelo-acceptance-session-talk"
            porelo task status talk --json | python3 -c 'import json, sys; t = json.load(sys.stdin); print("sessionContinued", t["sessionContinued"], "session", t["session"], "before", sys.argv[1]); sys.exit(0 if t["sessionContinued"] is True and t["session"] == sys.argv[1] != "" else 1)' "$before"
            """
        Then it exits zero
        When a script runs "porelo project remove cont --force"
        Then it exits zero

    @slow
    Scenario: an attached agent stopped and started again continues its conversation
        Given a vault of this scenario's own, unlocked with the passphrase "scenario-vault-passphrase"
        And the vault holds the value of "PORELO_E2E_OPENROUTER_API_KEY" as "openrouter" of kind "api-key"
        And a project called "back" of class "guarded" with a file in it
        And a terminal on the machine
        When I run "porelo task start back --project back --repository back --agent pi --provider openrouter --model ${PORELO_E2E_MODEL} --clearance deny"
        Then the "pi" agent in task "back" of "back" reaches work without being asked anything
        # Typed, then Enter once the text is on its screen, so it is never taken as a paste.
        When I type "Remember the word PAPAYA. Reply with OK only."
        Then the screen of task "back" of "back" shows "Remember the word PAPAYA"
        When I press Enter
        # Stopped once its answer is on the screen, not after a guessed time: the session is the agent's to
        # write during its first turn, and a stop before the turn ends leaves none to continue.
        Then within 120 seconds this script exits zero:
            """
            container=$(porelo task status back --json | python3 -c 'import json, sys; print(json.load(sys.stdin)["container"])') || { echo "task status back --json names no container"; exit 1; }
            podman exec --user root "$container" tmux -S /run/porelo-tmux/tmux capture-pane -p -t porelo | grep -v 'Reply with OK' | grep -qw OK
            """
        When a script runs "sleep 3; porelo task stop back"
        Then porelo says task "back" of "back" has a session to continue
        Given a terminal on the machine
        When I run "porelo task start back --project back --repository back --agent pi --provider openrouter --model ${PORELO_E2E_MODEL} --clearance deny"
        # A fresh session does not know the word; the continued one does. Asked rather than looked for: a first turn
        # that fills the screen pushes its own text off it. Neither the question nor the first turn's own line counts
        # as the answer.
        Then the "pi" agent in task "back" of "back" reaches work without being asked anything
        When I type "Which word did I ask you to remember? Reply with that word only."
        Then the screen of task "back" of "back" shows "Which word did I ask you to remember"
        When I press Enter
        Then within 180 seconds this script exits zero:
            """
            container=$(porelo task status back --json | python3 -c 'import json, sys; print(json.load(sys.stdin)["container"])') || { echo "task status back --json names no container"; exit 1; }
            podman exec --user root "$container" tmux -S /run/porelo-tmux/tmux capture-pane -p -J -t porelo | grep -v -e 'Which word did I ask' -e 'Remember the word PAPAYA' | grep -q PAPAYA
            """
        When a script runs "porelo project remove back --force"
        Then it exits zero
