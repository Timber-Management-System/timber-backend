# Contributing

This guide is for every developer on the TimberTrack backend. Read [docs/00-team-rules.md](docs/00-team-rules.md) first.

## 1. Set up your environment (once)

1. Install JDK 17, Git and Docker Desktop (or PostgreSQL 16): [docs/01-getting-started.md](docs/01-getting-started.md).
2. Sign in to GitHub in Git Bash **with your own account**, and set your own name and e-mail:

   ```bash
   git config --global user.name "your-github-username"
   git config --global user.email "your-github-email@example.com"
   ```

3. Clone and run:

   ```bash
   git clone https://github.com/Timber-Management-System/timber-backend.git
   cd timber-backend
   cp .env.example .env
   docker compose -f compose.dev.yml up -d
   ./mvnw verify
   ./mvnw spring-boot:run
   ```

4. Set up your editor safely: [docs/11-vscode-setup.md](docs/11-vscode-setup.md).

## 2. Pick your task

- Find your name and FRs in [docs/12-team-plan-1-week.md](docs/12-team-plan-1-week.md).
- Open an issue with the **FR task** template, assign it to yourself.
- Read [docs/16-developer-guide.md](docs/16-developer-guide.md): the step-by-step guide for building an FR.
- Open your package README, for example `src/main/java/lk/timbertrack/site/fr12_tree_approval/README.md`. It lists every TODO.

## 3. Branch names

Small letters and dashes only. One branch per FR.

| Type | Format | Example |
| --- | --- | --- |
| New feature | `feature/fr-<number>-<short-name>` | `feature/fr-12-tree-approval` |
| Bug fix | `fix/fr-<number>-<short-name>` | `fix/fr-12-approve-returns-500` |
| Business rule | `feature/br-<number>-<short-name>` | `feature/br-05-no-negative-stock` |
| Docs only | `docs/<short-name>` | `docs/api-conventions-paging` |
| Refactor | `refactor/fr-<number>-<short-name>` | `refactor/fr-36-order-service` |

## 4. Work on your branch

```bash
git checkout main
git pull origin main
git checkout -b feature/fr-12-tree-approval
# ... write code and tests ...
./mvnw verify
git add src/main/java/lk/timbertrack/site/fr12_tree_approval src/test/java/lk/timbertrack/site/fr12_tree_approval
git commit -m "feat(fr-12): approve and reject trees"
git pull origin main          # get the latest main before you push
./mvnw verify                 # run again after the pull
git push -u origin feature/fr-12-tree-approval
```

Only change files in **your own FR package**, your tests, and **new** migration files.
`core/`, `businessrules/`, `pom.xml`, `application*.yml`, old migrations and `.github/` belong to the admins:
if you need a change there, ask in the team chat and say why.

## 5. Open a pull request

- Title: `type(fr-number): what you did`, for example `feat(fr-12): approve and reject trees`.
- Fill every part of the template. Link the issue with `Closes #123`.
- The checks **Lint & Build**, **Dependency Review** and **scan** must be green.
- An admin (code owner) approves. Answer every review comment, then resolve it.
- Merging is **squash only**. After a new push, the approval must be given again.

## 6. After the merge

```bash
git checkout main
git pull origin main
git branch -d feature/fr-12-tree-approval
```

## 7. Commit messages

```
type(scope): short description in the present tense
```

| Type | When |
| --- | --- |
| `feat` | new endpoint, rule or behaviour |
| `fix` | bug fix |
| `test` | tests only |
| `docs` | documentation only |
| `refactor` | code change with the same behaviour |
| `chore` | build, config (admins) |

Scope is the FR or BR: `fr-12`, `br-05`. Examples: `feat(fr-36): confirm order checks credit limit`, `fix(fr-20): depart sets departed_at`.

**No AI signatures**: no `Co-Authored-By` lines for AI tools, no "Generated with ..." lines, in commits or pull requests.
Commit and push only from your own GitHub account.

## 8. Adding something new

- **A new endpoint in your FR**: controller method in `api/`, DTO records in `api/dto/`, logic in `service/`, test in `src/test/java`.
- **A new column or table**: a new migration file (docs/06-database-guide.md), then entity, DTOs, mapper.
- **A new library**: ask an admin. Never add it to `pom.xml` yourself.
- **A new FR package**: only admins create these, using the same layout as the others.
