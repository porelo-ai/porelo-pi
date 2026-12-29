@credential
Feature: Pi is woken at rest, and never while its ask dialog is open

    Porelo hands a wake line - for a message, a handed-in file or a build verdict - by the wake_command only to an agent
    that declares both at_rest and waiting, and only while at_rest matches its screen. Pi's waiting is the dialog of
    the ask tool this package gives it, and its at_rest lacks that dialog's title, so a message that arrives
    while Pi asks is announced only once the question is answered and Pi rests at its prompt. A line typed into
    the dialog would have become the answer. These scenarios leave a task running while they wait, so they are in a
    file of their own that runs after every other. Without PORELO_E2E_OPENROUTER_API_KEY and PORELO_E2E_MODEL it
    is skipped.

    Background:
        Given the suite runs as an unprivileged user
        And the environment variable "PORELO_E2E_OPENROUTER_API_KEY" is set
        And the environment variable "PORELO_E2E_MODEL" is set

    @slow
    Scenario: a message that arrives while Pi asks types nothing into the dialog, and wakes Pi once it is answered
        Given a vault of this scenario's own, unlocked with the passphrase "scenario-vault-passphrase"
        And the vault holds the value of "PORELO_E2E_OPENROUTER_API_KEY" as "openrouter" of kind "api-key"
        # A wake comes from the daemon's passes, which a leased machine's account does not run by itself.
        And a daemon of this scenario's own
        And a project called "wake" of class "guarded" with a file in it
        And a terminal on the machine
        When I run "porelo task start answered --project wake --repository wake --agent pi --provider openrouter --model ${PORELO_E2E_MODEL} --clearance deny"
        Then the "pi" agent in task "answered" of "wake" reaches work without being asked anything
        When I type "Use your ask_person tool to ask me whether I prefer red or blue. Do nothing else."
        And I press Enter
        # A run where the dialog never comes shows what Pi showed instead.
        Then within 120 seconds this script exits zero:
            """
            container=$(porelo task status answered --json | python3 -c 'import json, sys; print(json.load(sys.stdin)["container"])') || { echo "task status answered --json names no container"; exit 1; }
            screen=$(podman exec --user root "$container" tmux -S /run/porelo-tmux/tmux capture-pane -p -t porelo)
            printf '%s\n' "$screen" | tail -n 12 | grep -qF 'Pi asks you' && exit 0
            printf 'screen, last lines:\n'; printf '%s\n' "$screen" | grep -v '^ *$' | tail -25
            exit 1
            """
        When a script runs "echo 'Which city is the capital of France? Reply with its name only.' | porelo talk tell answered"
        Then it exits zero
        Then within 60 seconds this script exits zero:
            """
            container=$(porelo task status answered --json | python3 -c 'import json, sys; print(json.load(sys.stdin)["container"])') || { echo "task status answered --json names no container"; exit 1; }
            podman exec "$container" sh -c 'find /run/porelo/mail/inbox/new /run/porelo/mail/inbox/cur -type f | grep -q .'
            """
        # The daemon's message watcher passes every 5 seconds while idle: three of its passes go by with the dialog
        # open before the screen is read.
        When a script runs "sleep 15"
        Then the terminal does not show "A message for you waits"
        When I type "red"
        And I press Enter
        # Answered, Pi finishes its turn and rests at its prompt: the message is announced then.
        Then within 180 seconds the terminal shows "A message for you waits"
        When a script runs "porelo task remove answered --force"
        And a script runs "porelo project remove wake --force"
        Then it exits zero

    @slow
    Scenario: an agent at rest is woken by a message for it, and answers it
        # Porelo hands the session its one wake line when a message for the task arrives and the agent's
        # declared at_rest matches its screen. The message does not hold its answer, so what
        # shows is the agent's own, not the message read back.
        Given a vault of this scenario's own, unlocked with the passphrase "scenario-vault-passphrase"
        And the vault holds the value of "PORELO_E2E_OPENROUTER_API_KEY" as "openrouter" of kind "api-key"
        # The wake comes from the daemon's passes, which a leased machine's account does not run by itself.
        And a daemon of this scenario's own
        And a project called "wake" of class "guarded" with a file in it
        And a terminal on the machine
        When I run "porelo task start wake --project wake --repository wake --agent pi --provider openrouter --model ${PORELO_E2E_MODEL} --clearance deny"
        Then the "pi" agent in task "wake" of "wake" reaches work without being asked anything
        When I type "Reply with the single word PONG."
        And I press Enter
        # The model's answer, not the typed line, which has the word in it too.
        Then within 120 seconds this script exits zero:
            """
            container=$(porelo task status wake --json | python3 -c 'import json, sys; print(json.load(sys.stdin)["container"])') || { echo "task status wake --json names no container"; exit 1; }
            podman exec --user root "$container" tmux -S /run/porelo-tmux/tmux capture-pane -p -t porelo | grep -v 'single word PONG' | grep -qw PONG
            """
        # An answer is on the screen a moment before its turn ends. At rest is what pi.yaml's at_rest reads, so the
        # message below comes to an agent at rest, not to one still finishing its turn.
        Then within 60 seconds this script exits zero:
            """
            container=$(porelo task status wake --json | python3 -c 'import json, sys; print(json.load(sys.stdin)["container"])') || { echo "task status wake --json names no container"; exit 1; }
            screen=$(podman exec --user root "$container" tmux -S /run/porelo-tmux/tmux capture-pane -p -t porelo)
            printf '%s\n' "$screen" | grep -qF '(auto)' && ! printf '%s\n' "$screen" | grep -qF 'Working ─'
            """
        # What a person has half written stands in the input while the message comes.
        When I type "half a request, never sent"
        When a script runs "echo 'Which city is the capital of France? Reply with its name only.' | porelo talk tell wake"
        Then it exits zero
        And within 120 seconds the terminal shows "A message for you waits"
        # A note from the person is answered in the agent's own output, never with a message, as its card says: the
        # answer is read from the task's screen, where one sent only as a message to the person never shows.
        # The kit stops the wait at once when the agent loops.
        Then within 240 seconds this script exits zero:
            """
            container=$(porelo task status wake --json | python3 -c 'import json, sys; print(json.load(sys.stdin)["container"])') || { echo "task status wake --json names no container"; exit 1; }
            screen=$(podman exec --user root "$container" tmux -S /run/porelo-tmux/tmux capture-pane -p -S - -t porelo) || { echo "the task's screen could not be read"; exit 1; }
            printf '%s\n' "$screen" | grep -qF 'Paris' && exit 0
            printf 'screen, last lines:\n'; printf '%s\n' "$screen" | grep -v '^ *$' | tail -15
            exit 1
            """
        # The half-written request still stands in the input, once and unsent: a line typed into the console would
        # have joined it and sent both.
        Then within 30 seconds this script exits zero:
            """
            container=$(porelo task status wake --json | python3 -c 'import json, sys; print(json.load(sys.stdin)["container"])') || { echo "task status wake --json names no container"; exit 1; }
            screen=$(podman exec --user root "$container" tmux -S /run/porelo-tmux/tmux capture-pane -p -S - -t porelo) || { echo "the task's screen could not be read"; exit 1; }
            [ "$(printf '%s\n' "$screen" | grep -cF 'half a request, never sent')" -eq 1 ] &&
              [ "$(printf '%s\n' "$screen" | grep -v '^ *$' | grep -F -B 1 -A 1 'half a request, never sent' | grep -cF '────')" -eq 2 ] && exit 0
            printf 'screen, last lines:\n'; printf '%s\n' "$screen" | grep -v '^ *$' | tail -25
            exit 1
            """
        When a script runs "porelo task remove wake --force"
        And a script runs "porelo project remove wake --force"
        Then it exits zero
