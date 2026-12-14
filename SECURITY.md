# Security Policy

## Reporting a vulnerability

Please **do not** open a public issue for security problems.

Use **Security → Report a vulnerability** on this repository (private vulnerability reporting). Only the maintainers can see the report.

## Rules for contributors

- Never commit secrets: passwords, API keys, tokens, `.env` or `deploy/.env`. Use `.env.example` for names only.
- Never download or run files linked in issues, comments or PRs from people outside the team, even if they look like a "fix".
- Don't add a new library to `pom.xml`. Admins add libraries after checking their age, downloads, maintainer and exact name.
- Don't add Maven repositories, Maven extensions (`.mvn/extensions.xml`), JVM agents, or plugins that run programs (`exec-maven-plugin`, `maven-antrun-plugin`). The "Repo safety scan" fails the pull request.
- Never commit editor or IDE folders (`.vscode/`, `.idea/`, `.devcontainer/`), AI assistant files (`CLAUDE.md`, `AGENTS.md`, `.claude/`, `.cursor/`), program or script files (`.bat`, `.ps1`, `.sh`, `.exe`, `.jar`), or a file named `init`/`init.js`. The only scripts allowed are the official Maven wrappers `mvnw` and `mvnw.cmd`.
- Library versions are changed only by an admin. Dependabot opens security-fix pull requests only.
- Turn on two-factor authentication (2FA) on your GitHub account.
- Do not change `pom.xml`, `.mvn/`, `mvnw`, `core/`, `application*.yml`, `Dockerfile`, `deploy/` or `.github/` in a feature pull request. If a feature really needs it, say so in the PR and an admin reviews that file line by line.
- Java code must not start programs or load code at runtime (`Runtime.exec`, `ProcessBuilder`, `URLClassLoader`). Only the FR-58 backup job may run `pg_dump`, after admin review.

## Check your own machine

- Turn on **file name extensions** in Windows Explorer (View → Show → File name extensions), so `report.pdf.exe` cannot hide as `report.pdf`.
- Before you open a branch you did not write, look at its file list on GitHub. If it adds `.vscode/`, `.idea/`, `.mvn/extensions.xml`, a script or a `.jar`, do not open it in your editor.
- VS Code asks "Do you trust the authors of the files in this folder?": choose **No** (Restricted Mode) for any branch you have not read. Details: [docs/11-vscode-setup.md](docs/11-vscode-setup.md).

## If a pull request adds editor files, scripts or build changes

1. Do not open the branch in an editor. Reviewers read it on GitHub.
2. Close the pull request and ask the author to remove the files (`git rm -r --cached .vscode` and push).
3. Anyone who already pulled it deletes the local folders (`.vscode`, `.idea`, `.devcontainer`), runs `git checkout main && git pull`, and tells an admin.
