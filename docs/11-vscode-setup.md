# VS Code and IntelliJ setup (safely)

Editor folders are **never** committed (`.vscode/`, `.idea/`, `*.code-workspace` are in `.gitignore` and the safety scan
fails a PR that adds them). A committed `tasks.json` or extension recommendation can run code on your machine the moment
you open the folder. Set your editor up locally with the steps below.

## Windows first

Turn on **file name extensions**: File Explorer → View → Show → **File name extensions**.
Now `invoice.pdf.exe` shows its real name, and you will notice a program pretending to be a document.

## VS Code

1. Install VS Code from https://code.visualstudio.com (or `winget install Microsoft.VisualStudioCode`).
2. Keep **Workspace Trust** on (Settings → `security.workspace.trust.enabled` = true).
   When VS Code asks "Do you trust the authors?", choose **Yes** only for `main` and your own branches.
   For a branch from someone else that you have not read on GitHub, choose **No** (Restricted Mode).
3. Install only these extensions (check the publisher name and the blue verified tick):

| Extension | ID | Publisher |
| --- | --- | --- |
| Extension Pack for Java | `vscjava.vscode-java-pack` | Microsoft |
| Spring Boot Extension Pack | `vmware.vscode-boot-dev-pack` | VMware / Broadcom |
| EditorConfig for VS Code | `EditorConfig.EditorConfig` | EditorConfig |
| GitLens (optional) | `eamodio.gitlens` | GitKraken |
| Docker (optional) | `ms-azuretools.vscode-docker` | Microsoft |
| SQLTools + PostgreSQL driver (optional) | `mtxr.sqltools`, `mtxr.sqltools-driver-pg` | Matheus Teixeira |

   Install from the terminal to be sure of the exact id: `code --install-extension vscjava.vscode-java-pack`.
   Look-alike extensions with similar names exist: never install one from a link in a chat or an issue.
4. Point VS Code at JDK 17: Settings (JSON, **user** settings, not workspace):

   ```json
   "java.jdt.ls.java.home": "C:\\Program Files\\Eclipse Adoptium\\jdk-17...",
   "java.configuration.updateBuildConfiguration": "automatic"
   ```

5. Run the app from the terminal (`./mvnw spring-boot:run`) or from the Spring Boot Dashboard.
   Run tests from the Testing panel or `./mvnw test`.

## IntelliJ IDEA (Community is enough)

1. File → Open → choose `pom.xml` → Open as Project.
2. File → Project Structure → SDK: 17.
3. Settings → Build Tools → Maven → "Maven home path": **Use Maven wrapper**.
4. Run `TimberTrackApplication` (the dev profile is the default).
5. Install plugins only from JetBrains Marketplace, verified vendors only.

## AI assistants

If you use an AI coding assistant, its files (`CLAUDE.md`, `AGENTS.md`, `.claude/`, `.cursor/`, `.cursorrules`,
`.github/copilot-instructions.md`) stay on your machine: they are in `.gitignore`. Its suggestions are your
responsibility: read and test them. Commits are yours, under your account, with **no AI signature lines**
(docs/00-team-rules.md).
