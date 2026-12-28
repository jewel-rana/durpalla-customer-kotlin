---
trigger: always_on
description: "Commit changes and open a pull request to master after finishing any task"
---

# Commit and open a PR to master after every task

After finishing any task that modifies files (once verification/tests pass), commit the changes and open a pull request to `master` (or `main` if the repository does not have a `master` branch). Read-only questions do not need a commit or PR.

## Order (mandatory)

1. If you are currently on `master` or `main`, create a descriptive branch first:
   ```bash
   git checkout -b <type>/<short-description>
   ```
2. Stage and commit only the changes for the task with a clear commit message.
3. Push the branch to `origin`:
   ```bash
   git push -u origin HEAD
   ```
4. Open a pull request targeting `master` (fall back to `main` only when `origin/master` does not exist):
   ```bash
   gh pr create --base master --fill
   ```
   (If a PR for the current branch already exists, pushing the new commits updates it.)

## Guardrails

- Never force-push (`--force`) or commit secrets, `.env` files, or local database files.
- Report the commit hash and PR URL in your final response.
