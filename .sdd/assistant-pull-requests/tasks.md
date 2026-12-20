## Task [01-git-workflow-rules]

Rewrite the "Git workflow" section of the root `CLAUDE.md`: the assistant opens its feature pull
requests into `develop`, comments on and reviews pull requests into `develop`, and pushes to feature
branches; merging, closing, `main` and releases stay the maintainer's.

### Implementation steps

- [ ] Intro paragraph: who opens, comments, reviews and merges
- [ ] Replace the "never open, edit or merge a pull request (no `gh pr …`)" rule with what the assistant may do on pull requests into `develop` and what it never does (merge, auto-merge, merging Dependabot commands, close/reopen, anything on `main`)
- [ ] Pushes: feature branches only; never `develop`, `main` or someone else's branch (Dependabot's included); force-push rule unchanged
- [ ] Handover: open the pull request (`gh pr create`, base `develop`, title `feature: <name>`, the four sections, no attribution line) and report its link

### Acceptance criteria

- [ ] `grep -n 'no \`gh pr' CLAUDE.md` finds nothing, and no other instruction file (`*/CLAUDE.md`, `.claude/`) still says the assistant may not open or comment on pull requests
- [ ] The section names: opening into `develop`, commenting (Dependabot commands included), reviewing, pushing to feature branches; never merge, auto-merge, merging Dependabot commands, close/reopen, `main`

### Quality gates

- [ ] Documentation only: no Gradle gate applies (`quality-gates`)
