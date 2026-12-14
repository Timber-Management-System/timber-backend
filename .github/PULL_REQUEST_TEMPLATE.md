<!--
Title format: type(fr-number): what you did    e.g.  feat(fr-12): approve and reject trees
Branch format: type/fr-number-short-name        e.g.  feature/fr-12-tree-approval
Guide: CONTRIBUTING.md and docs/10-git-workflow.md
-->

## What does this PR do?

<!-- One or two sentences. -->

Closes #<!-- issue number -->

## Requirement and folder

- Requirement: <!-- e.g. FR-12 Tree approval -->
- Package: <!-- e.g. src/main/java/lk/timbertrack/site/fr12_tree_approval -->
- New migration (if any): <!-- e.g. V2026_12_16_1030__fr12_tree_approval_notes.sql -->

## How I tested it

<!-- Which tests you added, and what you tried in Swagger UI (http://localhost:8080/swagger-ui.html). -->

## Checklist

- [ ] I pulled the latest `main` into my branch (`git pull origin main`) before pushing
- [ ] I only changed files in my own FR package (and a new migration), or asked an admin about shared files
- [ ] `./mvnw verify` passes on my machine (build, architecture rules and tests)
- [ ] I added or updated tests for my endpoints and business rules
- [ ] I did not edit an old migration file, and I did not change `pom.xml`, `core/` or `.github/`
- [ ] No `.env`, passwords, `CLAUDE.md`, `AGENTS.md`, `.vscode/` or `target/` committed, and no AI signatures in commits
