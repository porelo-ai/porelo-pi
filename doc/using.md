# Using Pi

## Sign in with an OpenRouter API key

You want Pi to work through OpenRouter.

1. Run `porelo vault put openrouter --type api-key`.
2. Type the key. It is not shown.

## Sign in with GitHub Copilot

You want Pi to work with your GitHub Copilot subscription.

1. Run `porelo vault authorize github-copilot`.
2. Open the link it shows in any browser.
3. Enter the code it shows.
4. Start tasks with `--provider github-copilot` and a model Pi lists for Copilot, such as
   `--model gpt-5-mini`.

You grant it once; Porelo keeps the token on this machine. Which app you grant, and how to withdraw the
grant: [in detail](details.md#the-github-copilot-grant).

## Start a task

You want Pi to work on one of your repositories.

```
porelo project default add <address>
porelo task start <name> -p default -r <repository> --agent pi
```

- **The address** is where the repository is cloned from and where its approved work goes.
- **The name after `-r`** is shown by `porelo project default list`.
- **Inside a checkout**, `porelo task start` adds that checkout's repository by itself.
- **No project file is needed.** A project of your own, with a `project.yml`, is for settings beyond that.

## See what a task may reach

You want to know which hosts Pi can reach from its task.

```
porelo agents --verbose
```

It lists them for the installed version.

## When it does not work

You want to know why Pi gets no answer.

1. Open `vault.log` in `/run/user/<uid>/porelo/<container>/`. It logs every request of the task.
2. Find the message in this table:

| What it says | What to do |
|---|---|
| `401 from the provider` | The provider refused the credential: it is wrong or out of credit. Store the right one. |
| `401 token not accepted` | A request came without this task's token. |
| `401 this task's token expired at …` | The task outlived `--token-hours`. Start it with a longer one. |
| `503` | The vault is locked or the entry was removed. Run `porelo vault unlock`. |
| no `request` line at all | Pi never reached the broker. Check that `upstream` at the top of the log names the provider you meant, and read what Pi itself printed. |

In detail: [the Copilot grant and what a task reaches](details.md).
