# Git workflow

## The flow

```
main ──●────────────●──────────────●────────►   (protected: pull requests only, squash merge)
        \          / squash         /
         ●──●──●──●  feature/fr-12  /
                     ●──●──●──●────●  feature/fr-36
```

1. Branch from the latest `main`.
2. Commit small steps on your branch.
3. `git pull origin main` into your branch at least once a day and before you push.
4. Push and open a pull request. CI must be green; an admin approves; squash merge.

## Commands

```bash
# start
git checkout main
git pull origin main
git checkout -b feature/fr-12-tree-approval

# work
git status
git add src/main/java/lk/timbertrack/site/fr12_tree_approval
git commit -m "feat(fr-12): approve and reject trees"

# update from main (merge, like the frontend repo)
git pull origin main
./mvnw verify

# publish
git push -u origin feature/fr-12-tree-approval
```

`git add .` is fine only after `git status` shows nothing unexpected (no `.env`, no `target/`, no editor folders).

## Merge conflicts

When `git pull origin main` says `CONFLICT`:

1. `git status` lists the files with conflicts.
2. Open each file. Keep the right code between `<<<<<<<`, `=======` and `>>>>>>>`, delete the markers.
3. If the conflict is in someone else's package or in a shared file, ask them or an admin before choosing.
4. `./mvnw verify`
5. `git add <file>` for each fixed file, then `git commit` (keep the default merge message).
6. `git push`.

Want to give up and start the merge again? `git merge --abort`.

Two new migrations with the same version? Rename yours to a later time (`V2026_12_16_1500__...`) and commit.

## Fixing a bug found after merge

```bash
git checkout main && git pull origin main
git checkout -b fix/fr-12-approve-returns-500
# write a test that fails, fix the code, test passes
git commit -m "fix(fr-12): approve no longer fails for trees without a lot"
git push -u origin fix/fr-12-approve-returns-500
```

## Undo

| Situation | Command |
| --- | --- |
| Throw away changes in a file | `git restore path/to/File.java` |
| Unstage a file | `git restore --staged path/to/File.java` |
| Change the last commit message (not pushed yet) | `git commit --amend` |
| Committed `.env` by mistake (not pushed) | `git reset --soft HEAD~1`, `git restore --staged .env`, commit again |
| Pushed a secret | Tell an admin now. The secret must be replaced |

Never `git push --force` to `main` (the ruleset blocks it). On your own branch, use `git push --force-with-lease` only
if an admin asks you to.

## Commit rules

- Format: `type(fr-NN): what you did` (CONTRIBUTING.md).
- Your own account, your own name and e-mail.
- **No AI signatures**: no `Co-Authored-By` lines for AI tools and no "Generated with" lines. Check with
  `git log origin/main..HEAD --format='%an <%ae>%n%B'` before you push.
