# Pull request and issue skills — Requirements

## Problem Statement

Since `feature: assistant-pull-requests` (#57) the assistant opens its own pull requests into
`develop`, but how it writes them lives in one bullet of `CLAUDE.md`, and a visual fix has no way to
show its evidence in the pull request: `gh` cannot upload images and `/captures` is git-ignored.
Work also only starts when the maintainer describes it in the conversation; the GitHub issues the
maintainer files (for example #54, #55) are not picked up on their own, and the repository has no
way to say which issue matters most.

## Solution

Two project skills in `.claude/skills/`, decided with the maintainer on 2026-12-20:

1. **`open-pull-request`** — how the assistant opens a pull request into `develop`: title, then a
   description with **Summary** (what changed and why, and `Closes #<n>` for an issue),
   **Changes** (per task), **Visual evidence** when something visible changed (one or two
   screenshots; for a visual bug "before" and "after"), **Quality gates** (what ran, with results)
   and **For the reviewer** (manual checks, settings to apply by hand). No attribution line.
   Screenshots reach the description by **commit, link, remove**: the PNGs are committed to the
   feature branch, linked in the description by that commit's SHA, and deleted again in the next
   commit — the links keep working through the pull request's commits, and the squash merge leaves
   no image in `develop`.
2. **`implement-next-issue`** — take the next GitHub issue and carry it to a pull request: list the
   open issues the maintainer opened, take the highest priority (labels `priority: high`,
   `priority: medium`, `priority: low`, created on 2026-12-20; an issue without one ranks below all
   prioritised ones), the oldest first within the same priority; skip issues that already have a
   branch or pull request and those labelled `wontfix`, `duplicate`, `invalid` or `question`. Read
   the issue with its comments and screenshots. A small, clear change is implemented directly on
   `feature/issue-<n>-<slug>` without a specification; when something is unclear or the change is
   bigger and needs the maintainer's decision, the SDD flow runs (requirements with the open
   questions asked, then tasks, then one task at a time). At the end it opens the pull request with
   `open-pull-request`, mentioning the issue (`Closes #<n>`).

`CLAUDE.md` names both skills, points the handover at `open-pull-request`, and allows an issue
branch without a specification.

## User Stories

1. As the maintainer, I want every pull request the assistant opens to have the same sections, so that I can review them quickly.
2. As the maintainer, I want a visual fix to show one or two screenshots in the pull request, before and after for a visual bug, so that I see it is fixed without building the app.
3. As the maintainer, I want screenshots not to land in `develop`, so that the repository does not grow with images.
4. As the maintainer, I want to file an issue and have the assistant pick the most important one, so that I steer work by labels.
5. As the maintainer, I want issues without a priority taken oldest first, so that nothing waits forever.
6. As the maintainer, I want only my own issues picked, so that a stranger's issue on the public repository cannot steer the assistant.
7. As the maintainer, I want a small issue fixed without a specification, and a bigger or unclear one to go through the SDD flow with my decisions asked first, so that the effort fits the issue.
8. As the maintainer, I want the issue's pull request to mention the issue, so that merging it closes the issue.

## User Acceptance Tests

1. Given a finished feature, when the assistant opens its pull request with `open-pull-request`, then the description has Summary, Changes, Quality gates and For the reviewer, and no attribution line.
2. Given a fix of a visual bug, when the pull request is opened, then its description shows a "before" and an "after" screenshot that load on GitHub, and `develop` after the squash merge contains no screenshot.
3. Given open issues with and without priority labels, when `implement-next-issue` runs, then it takes the highest-priority issue the maintainer opened, the oldest first among equals, and an unlabelled one only when no prioritised one is left.
4. Given an issue opened by someone else, when `implement-next-issue` runs, then the issue is skipped.
5. Given a small, clear issue, when it is implemented, then the branch is `feature/issue-<n>-<slug>`, there is no `.sdd/` folder, and the pull request says `Closes #<n>`.
6. Given an issue that needs a decision, when `implement-next-issue` runs, then it writes the requirements, asks the open questions and continues only after the answers.

## Out of Scope

- Commenting on, labelling, assigning or closing issues (the assistant's GitHub permissions cover pull requests into `develop` only; the issue closes through the merge).
- Working on more than one issue per run.
- Pull requests into `main` and releases.
