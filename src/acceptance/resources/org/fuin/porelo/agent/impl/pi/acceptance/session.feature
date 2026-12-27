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
    Scenario: a task that allows no subagents has no tool to start one
        Given a vault of this scenario's own, unlocked with the passphrase "scenario-vault-passphrase"
        And the vault holds the value of "PORELO_E2E_OPENROUTER_API_KEY" as "openrouter" of kind "api-key"
        And a project called "alone" of class "guarded" with a file in it
        When a script runs "timeout 300 porelo task start solo --project alone --repository alone --agent pi --provider openrouter --model ${PORELO_E2E_MODEL} --prompt 'If you have a tool named subagent, call it once with the name one and the task: answer OK. Then answer STARTED. If you have no such tool, answer MISSING and do nothing else.'"
        Then it exits zero
        And its output contains "MISSING"
        # Judged by what the task ran, not only by the word the model answers.
        When a script runs:
            """
            log=$(porelo task logs solo task.log) || exit 1
            printf '%s\n' "$log" | grep -q '"type":"agent_end"' || { echo "task.log holds no finished run"; exit 1; }
            ! printf '%s\n' "$log" | grep '"toolName":"subagent"'
            """
        Then it exits zero
        When a script runs "porelo project remove alone --force"
        Then it exits zero

    @slow
    Scenario: a task that allows two subagents never runs three at the same time
        Given a vault of this scenario's own, unlocked with the passphrase "scenario-vault-passphrase"
        And the vault holds the value of "PORELO_E2E_OPENROUTER_API_KEY" as "openrouter" of kind "api-key"
        And a project called "pair" of class "guarded" with a file in it
        # Counted from outside while they run: each runs a sleep of a length nothing else in the container has.
        # The command prints what nobody can guess, and the prompt does not say so, since a model that knows the
        # answer gives it without running anything. One that still skips a command does not fail this: the record is
        # held to the sleeps seen, and three sub-agents that ran one, asked for at the same time, show the limit. The
        # sleeps alone would miss a third sub-agent that is slow to start its own, so the recorded lives count too.
        # A sub-agent is a Pi started by the agent's Pi, so its sleep has two above it; one the agent runs itself has one.
        # A take in which the model asked for too little proves nothing and is made again; three such are red.
        When a script runs:
            """
            set -u
            seen=$(mktemp); watch=; trap 'kill $watch 2>/dev/null; rm -f "$seen" "$seen.status" "$seen.records" "$seen.log"' EXIT
            for take in 1 2 3; do
                task=duo$take
                since=$(date -u +%Y-%m-%dT%H:%M:%SZ)
                theirs='{ up[$1] = $2; name[$1] = $3 } NF == 4 && $3 == "sleep" && $4 == "9" { found[$1] } END { for (p in found) { pis = 0; for (a = up[p]; a in up; a = up[a]) pis += name[a] == "pi"; if (pis > 1) print p } }'
                (while :; do podman top "porelo-pair_$task" pid ppid args 2>/dev/null | awk "$theirs"; echo sample; sleep 1; done) >"$seen" 2>/dev/null &
                watch=$!
                timeout 400 porelo task start "$task" --project pair --repository pair --subagents 2 --agent pi --provider openrouter --model ${PORELO_E2E_MODEL} --prompt 'Start four sub-agents with your subagent tool named one, two, three and four, all in one message. Each runs the shell command "sleep 9; cat /proc/sys/kernel/random/uuid" in the foreground and answers with its output. Answer DONE when all four have answered.'
                echo "start exit $?"
                kill $watch; porelo task status "$task" --json > "$seen.status"; porelo task logs "$task" task.log > "$seen.log"; porelo task records --project pair --since "$since" --json > "$seen.records"
                python3 - "$seen.status" "$seen.records" "$seen.log" "$seen" "$task" <<'P'
            import json, sys
            from datetime import datetime
            found = json.load(open(sys.argv[2]))
            calls = [c for r in (found["records"] if isinstance(found, dict) else found) if r["name"] == sys.argv[5] for c in r["toolCalls"]]
            subs = [c for c in calls if c["kind"] == "sub-agent"]
            print("sub-agents in the record:", sorted(str(c["subAgent"]) for c in subs))
            seconds = lambda at: datetime.fromisoformat(at[:19] + "+00:00").timestamp() + float("0" + at[19:].rstrip("Z"))
            # Half a second off each end, since a start is worked out from the end's arrival and the next one follows at once.
            lives = [(seconds(s["start"]), seconds(s["end"]) - 0.5) for s in subs if s["end"]]
            alive = max((sum(a <= start < b for a, b in lives) for start, _ in lives), default=0)
            ids = [s["id"] for s in subs]
            shells = [c["command"] for c in calls if c["parent"] in ids and c["kind"] == "shell"]
            recorded = sum("sleep 9" in (c or "") for c in shells)
            sleepers = len({c["parent"] for c in calls if c["parent"] in ids and "sleep 9" in (c["command"] or "")})
            own = sum((s["tokens"] or {}).get("output") or 0 for s in subs)
            total = json.load(open(sys.argv[1]))["usage"]["totals"]["output"]["tokens"]
            # The parent's own answers are the only ones in its log; the task's usage must hold the sub-agents' too.
            parent = asked = waiting = together = 0
            for line in open(sys.argv[3]):
                try:
                    event = json.loads(line)
                except ValueError:
                    continue
                if not isinstance(event, dict):
                    continue
                if event.get("type") == "message_end" and event["message"].get("role") == "assistant":
                    parent += event["message"].get("usage", {}).get("output", 0)
                if event.get("toolName") == "subagent" and event.get("type") == "tool_execution_start":
                    asked, waiting = asked + 1, waiting + 1
                    together = max(together, waiting)
                if event.get("toolName") == "subagent" and event.get("type") == "tool_execution_end":
                    waiting -= 1
            samples = [[row.split()[0] for row in s.splitlines()] for s in open(sys.argv[4]).read().split("sample\n")]
            most, ran = max(map(len, samples)), len({pid for s in samples for pid in s})
            print("the most sleeps at the same time:", most, "sleeps seen:", ran, "recorded:", recorded, "of sub-agents:", sleepers)
            print("the most sub-agents alive at the same time in the record:", alive)
            print("sub-agents asked for:", asked, "at the same time:", together)
            print("their shell commands:", shells, "output tokens: theirs", own, "the parent's", parent, "the task's", total)
            wrong = []
            # The sleeps of two that run together need not overlap, so fewer than two of them say nothing.
            if most > 2 or alive > 2:
                wrong.append("the limit is 2 at the same time")
            if recorded != ran:
                wrong.append("the record does not hold the sleeps seen")
            if len(subs) != asked or not all(s["subAgent"] and s["end"] for s in subs):
                wrong.append("the record does not hold each sub-agent with its name and end")
            if not all((s["tokens"] or {}).get("output") for s in subs) or total < parent + own:
                wrong.append("the task's usage does not hold the sub-agents' tokens")
            proof = min(ran, sleepers, together) >= 3 and alive == 2
            print("wrong:", wrong, "three ran their sleep, two at a time, of three or more asked for at once:", proof)
            sys.exit(1 if wrong else 0 if proof else 3)
            P
                checked=$?
                [ "$checked" -eq 3 ] || break
                echo "take $take proves nothing"; porelo task stop "$task"
            done
            [ "$checked" -eq 0 ]
            """
        Then it exits zero
        When a script runs "porelo project remove pair --force"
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
