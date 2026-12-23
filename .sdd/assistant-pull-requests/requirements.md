# Assistant pull requests — Requirements

## Problem Statement

The project instructions forbid the assistant to open, edit or comment on pull requests ("no
`gh pr …`"); the maintainer opens, reviews and merges every one. So the assistant hands over a
compare link and a description to paste, and the maintainer has to post even routine comments such
as `@dependabot rebase` by hand. On 2026-12-20 the maintainer decided to hand that work to the
assistant: it may open pull requests, comment on them, push changes and review them, but only on
`develop` and feature branches. Merging stays the maintainer's.

## Solution

Rewrite the "Git workflow" section of the root `CLAUDE.md`:

- The assistant may open pull requests from its `feature/<name>` branches into `develop`, update the
  title and description of the ones it opened, comment on and review any pull request into
  `develop` (its own, Dependabot's — including Dependabot commands such as `@dependabot rebase` or
  `@dependabot recreate` — and the maintainer's), and push to feature branches.
- The maintainer merges every pull request. The assistant never merges, never enables auto-merge,
  never uses a Dependabot command that merges (`@dependabot merge`, `squash and merge`), and never
  closes or reopens a pull request.
- Nothing on `main`: no pull request into `main`, no comment or review on one; releases stay the
  maintainer's.
- Pushes stay limited to feature branches: never `develop` or `main` (their rulesets require a pull
  request anyway), never someone else's branch (Dependabot's included: a commit there stops
  Dependabot from rebasing it), never force-push except as today.
- The handover after the last task opens the pull request itself (`feature: <name>`, the same four
  description sections, still without an attribution line) and reports its link.

## User Stories

1. As the maintainer, I want the assistant to open the feature's pull request into `develop` at the handover, so that I only review and merge.
2. As the maintainer, I want the assistant to comment on pull requests into `develop`, including Dependabot commands, so that I need not post routine comments by hand.
3. As the maintainer, I want the assistant to review pull requests into `develop`, so that I get its findings on the pull request.
4. As the maintainer, I want every merge to stay mine, so that nothing reaches `develop` or `main` without my decision.
5. As the maintainer, I want `main` and releases left alone by the assistant, so that releases stay entirely in my hands.
6. As the maintainer, I want the assistant to push only to feature branches, so that `develop`, `main` and Dependabot's branches change only through pull requests and Dependabot.

## User Acceptance Tests

1. Given the updated `CLAUDE.md`, when the assistant finishes a feature's last task, then it opens the pull request into `develop` titled `feature: <name>` with Summary, Changes, Quality gates and For the reviewer, and reports its link.
2. Given a Dependabot pull request into `develop` whose checks need a rebase, when asked, then the assistant comments `@dependabot rebase` itself.
3. Given any pull request, when it is ready, then the assistant does not merge it, enable auto-merge or ask Dependabot to merge it.
4. Given a pull request into `main`, when asked to act on it, then the assistant declines and leaves it to the maintainer.

## Out of Scope

- Rulesets and repository settings (unchanged; `deploy/README.md`, "Repository setup").
- The finished specifications in `.sdd/` that describe the old rule; they record history.
