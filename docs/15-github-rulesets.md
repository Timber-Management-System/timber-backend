# GitHub rulesets and repository settings (admins)

The backend uses the same protection as timber-frontend.

## 1. Import the ruleset

Settings → Rules → **Rulesets** → New ruleset → **Import a ruleset** → choose
`.github/rulesets/protect-main.json` from this repo. It contains:

| Rule | Setting |
| --- | --- |
| Target | the default branch (`main`) |
| Restrict deletions | on |
| Block force pushes | on |
| Require linear history | on |
| Require a pull request | 1 approval, code owner review, dismiss stale approvals on push, approval of the most recent push, all conversations resolved, squash merge only |
| Require status checks | `Lint & Build`, `Dependency Review`, `scan` (from GitHub Actions), branch must be up to date |
| Code scanning | CodeQL: block on security alerts **high or higher** and on **errors** |

Bypass list: **Repository admin** role, mode **pull requests only** (same as timber-frontend). An admin can merge a pull request
that does not meet every rule (for example an urgent fix), but nobody can push straight to `main`.

## 2. Turn on code scanning (CodeQL default setup)

Settings → Code security → Code scanning → **CodeQL analysis** → Set up → **Default**.
Languages: Java/Kotlin and GitHub Actions. Query suite: Default. Do this **before** importing the ruleset: the code scanning
rule waits for CodeQL results, and without default setup every pull request would be blocked.
(There is no CodeQL workflow file: workflows in this repo may not have `security-events: write`.)

## 3. Other settings

| Where | Setting |
| --- | --- |
| Settings → General → Pull Requests | allow **squash merging** only; "Automatically delete head branches" on |
| Settings → Code security | Dependency graph, Dependabot alerts, Dependabot security updates, Secret scanning, Push protection: **on**. Private vulnerability reporting: **on** |
| Settings → Actions → General | "Allow Timber-Management-System, and select non-Timber-Management-System, actions": allow `actions/checkout`, `actions/setup-java`, `actions/dependency-review-action`. Workflow permissions: **Read repository contents**. Do not allow Actions to create or approve pull requests |
| Settings → Collaborators and teams | developers: **Write**; admins: **Admin**. Everyone uses 2FA |
| Organization → Settings | Require two-factor authentication |

## 4. Check it works

1. Open a test pull request that changes a comment.
2. The three checks run: `Lint & Build`, `Dependency Review`, `scan`, and CodeQL.
3. Merging is blocked until a code owner approves.
4. Push a file named `test.sh` on a test branch: the `scan` check must fail.
