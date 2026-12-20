## Task [01-git-workflow-rules]

Rewrite the "Git workflow" section of the root `CLAUDE.md`: the assistant opens its feature pull
requests into `develop`, comments on and reviews pull requests into `develop`, and pushes to feature
branches; merging, closing, `main` and releases stay the maintainer's.

### Implementation steps

- [x] Intro paragraph: who opens, comments, reviews and merges
- [x] Replace the "never open, edit or merge a pull request (no `gh pr …`)" rule with what the assistant may do on pull requests into `develop` and what it never does (merge, auto-merge, merging Dependabot commands, close/reopen, anything on `main`) *(two bullets: "Pull requests into `develop`" and "Never merge …")*
- [x] Pushes: feature branches only; never `develop`, `main` or someone else's branch (Dependabot's included); force-push rule unchanged
- [x] Handover: open the pull request (`gh pr create`, base `develop`, title `feature: <name>`, the four sections, no attribution line) and report its link

### Acceptance criteria

- [x] `grep -n 'no \`gh pr' CLAUDE.md` finds nothing, and no other instruction file (`*/CLAUDE.md`, `.claude/`) still says the assistant may not open or comment on pull requests *(the old "no `gh pr …`" rule is gone; the only `gh pr` mentions left are the new permission, `gh pr merge` under "Never" and `gh pr create` in the handover; no rule in `*/CLAUDE.md`, `.claude/rules`, `.claude/skills` or `store/README.md`)*
- [x] The section names: opening into `develop`, commenting (Dependabot commands included), reviewing, pushing to feature branches; never merge, auto-merge, merging Dependabot commands, close/reopen, `main`

### Quality gates

- [x] Documentation only: no Gradle gate applies (`quality-gates`) *(only `CLAUDE.md` and `.sdd/` changed)*
