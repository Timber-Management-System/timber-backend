# Team rules (read this first)

How to build your FR step by step: [16-developer-guide.md](16-developer-guide.md).

These rules apply to all 24 developers for the whole week (Monday 14 to Sunday 20 December 2026).
The admins are **@chathuka55** and **@Pasinduteshan7**. When in doubt, ask them before you push.

## Your account and your commits

1. **Use your own GitHub account** in Git Bash. Never push with someone else's account or token.
2. Set your own name and e-mail once:

   ```bash
   git config --global user.name "your-github-username"
   git config --global user.email "your-github-email@example.com"
   git config --global --list      # check before your first commit
   ```

3. **No AI signatures, ever.** Commits and pull requests must not contain:
   - `Co-Authored-By:` lines for an AI tool (Claude, Copilot, ChatGPT, Cursor, ...)
   - "Generated with ..." or "Created by ..." lines, robot emojis, or links to AI tools
   - commit messages written in the name of a tool

   Before every push, check your messages:

   ```bash
   git log origin/main..HEAD --format='%an <%ae>%n%B'
   ```

   If you find a line like that, fix it before pushing:

   ```bash
   git commit --amend               # last commit: edit the message, remove the line
   ```

   For older commits on your branch, ask an admin. Never force-push to `main`.

4. **AI assistant files stay on your machine.** `CLAUDE.md`, `AGENTS.md`, `.claude/`, `.cursor/`, `.cursorrules`,
   `.github/copilot-instructions.md` are in `.gitignore`. Never `git add -f` them. The safety scan fails the PR if you do.

## What you may change

| You may | Only admins may |
| --- | --- |
| Files in your own FR package (`src/main/java/lk/timbertrack/<module>/<your FR>/`) | `core/`, `businessrules/` (propose a change in an issue) |
| Your tests in `src/test/java/lk/timbertrack/<module>/<your FR>/` | `pom.xml`, `.mvn/`, `mvnw`, `mvnw.cmd` |
| **New** migration files (`db/migration/V..._fr12_....sql`) | Old migration files (never edit one that is on `main`) |
| Your package `README.md` | `application*.yml`, `Dockerfile`, `compose.dev.yml`, `deploy/`, `render.yaml` |
| | `.github/`, `.gitignore`, `.gitattributes`, `SECURITY.md` |

Another FR's package belongs to its owner. If you need something from it, call its **service** (never its repository),
or ask the owner to add a method. The architecture test fails if a module uses another module's repository.

## Every day

1. Start of day: `git checkout main && git pull origin main`, then `git checkout your-branch && git pull origin main`.
2. Small commits, each one builds. Push at least once a day so the admins can see progress.
3. Before you push: `./mvnw verify` must pass.
4. One FR = one branch = one pull request. Keep a pull request small enough to review in 15 minutes.
5. Answer review comments the same day.
6. Blocked for more than 30 minutes? Ask in the team chat with the error message and the `traceId`.

## Never

- Never commit `.env`, passwords, tokens, database dumps or files from `storage/`.
- Never delete rows (BR-09). Use a status: cancel, void, deactivate, or an adjustment row.
- Never put business logic in a controller, or call a repository from a controller.
- Never catch an exception and ignore it. Never return a stack trace to the client.
- Never disable a test or the safety scan to get a green build.
- Never install a VS Code extension that is not on the allow-list in [11-vscode-setup.md](11-vscode-setup.md).
- Never run a file someone sent you in a chat, issue or pull request.

## Definition of done for an FR

- All TODOs in your package README are done and ticked.
- No `NotImplementedYetException` left in your package.
- Tests for every endpoint you changed (happy path and each error).
- `./mvnw verify` green locally and in the pull request.
- The frontend screen for your FR works against your API on your machine.
- Pull request approved by an admin and squash-merged.
