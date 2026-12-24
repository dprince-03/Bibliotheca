---
name: git-workflow
description: Git and GitHub workflow conventions — Conventional Commit messages, branch naming, pull request titles and descriptions, changelogs, semantic versioning, release notes, tagging, and resolving merge/rebase situations. Use this skill whenever the user asks to write a commit message, name a branch, draft or describe a PR, prepare a release, write release notes or a changelog, bump a version, or asks how to handle a Git situation (rebase, squash, revert, cherry-pick, conflict).
---

# Git workflow

**Authority:** `docs/GIT_WORKFLOW.md` and `docs/CONTRIBUTING.md` win over this skill.

**Claude does not stage, commit, push or run destructive Git commands in this repository** (`.claude/settings.json` blocks them; the owner commits). Claude writes commit messages, branch names, pull request text and changelog lines for the owner to use, and may run read-only Git commands.

## Branches

`<prefix>/<short-kebab-description>`: `feat/borrow-renewals`, `fix/store-fee-rounding`, `docs/api-errors`, `chore/upgrade-spring`, `contract/borrow-v1-renewal-field`.
Prefixes: `feat`, `fix`, `docs`, `chore`, `contract` (a contract-only change).

Trunk-based: `main` is always deployable and protected (CI must pass, at least one approval). Short-lived branches, merged within a few days.

## Commit messages (Conventional Commits)

```
<type>(<scope>): <imperative summary, ≤ 72 chars, no period>

<body: what and why, wrapped at 72; not how>

<footer: BREAKING CHANGE: ..., Refs: #123>
```

Types: `feat`, `fix`, `docs`, `refactor`, `test`, `chore`, `perf`, `build`, `ci`. Scope: the service or client folder name (`borrow`, `web`, `mobile`, `contracts`). A breaking contract change adds `!` and a `BREAKING CHANGE:` footer.

Examples:
- `feat(borrow): allow renewals when no reservation exists`
- `fix(auth): revoke the session family when an old refresh token is reused`
- `feat(contracts)!: add v2 of borrow.loan.started with branch_id`
- `docs(api): describe problem-details codes`

When generating from a diff: summarise the *intent* (why), group unrelated changes into separate commits, and never invent ticket numbers.

## Pull requests

Title = the main Conventional Commit line. Body from `assets/pull_request_template.md`:
- What & why
- How (key decisions)
- Screenshots/recordings for UI
- Testing done
- Security/migration/config impact
- Checklist

Keep PRs small (ideally under 400 changed lines). One service or client per pull request, unless it is a contract change; contract changes merge before the code that uses them. Changes to `auth`, `payments`, `ledger`, `audit`, `classroom` or children's data need a second reviewer. Squash-merge: the PR title becomes the commit message.

## Versions and changelog

- Services deploy from commits and have no version numbers. Contracts carry versions in their names (`v1`, `v2`).
- Desktop and mobile apps use semantic versions with app tags: `desktop-v1.4.0`, `mobile-v1.4.0`.
- `docs/CHANGELOG.md`: one line per change under today's date (`## 2026-12-24`), newest date first, plain sentences. Not the Keep a Changelog format.
- Release notes for users: plain language, user-facing impact first, no internal jargon.

## Common situations

| Situation | Command / approach |
|---|---|
| Update branch with main | `git fetch origin && git rebase origin/main` (or merge if branch is shared) |
| Squash local commits | `git rebase -i origin/main` |
| Undo a pushed commit safely | `git revert <sha>` |
| Undo last local commit, keep changes | `git reset --soft HEAD~1` |
| Bring one fix to another branch | `git cherry-pick <sha>` |
| Recover lost work | `git reflog` |
| Committed a secret | Revoke/rotate the secret first, then purge history (git filter-repo) — rotation matters more than deletion |

Never force-push to `main` or shared branches. In this repository the commands that rewrite history (`reset --hard`, `clean`, `branch -D`, force pushes) are blocked for Claude; suggest them to the owner only when needed, with what they will discard.
