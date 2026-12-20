## Task [01-open-pull-request-skill]

Add the `open-pull-request` skill: the title, the description's sections, visual evidence by
commit, link, remove, and what to check after opening. `CLAUDE.md`'s handover points at it.

### Implementation steps

- [x] `.claude/skills/open-pull-request/SKILL.md`: preconditions, title, description sections (Summary with `Closes #<n>`, Changes, Visual evidence, Quality gates, For the reviewer), no attribution line
- [x] Visual evidence: which screenshots (one or two; before and after for a visual bug), commit, link by SHA (`raw.githubusercontent.com`), remove in the next commit, image width, nothing personal in a screenshot
- [x] After opening: required checks, a failing one fixed with a new commit, the link reported
- [x] `CLAUDE.md`: the handover bullet uses the skill; the skills row lists it

### Acceptance criteria

- [x] The skill names every section, the evidence steps and that nothing is pushed outside `feature/*` *(sections 1–4 of the skill; pushes and merge rules point to `CLAUDE.md`)*
- [x] A raw link by commit SHA to a file deleted in a later commit still loads (checked once with `curl` on this branch) *(commits `pr-and-issue-skills: visual evidence` 179307f and `… remove visual evidence`: the link by SHA answers `HTTP/2 200` after the delete, the same path by branch `404`)*

### Quality gates

- [x] Documentation only: no Gradle gate applies (`quality-gates`) *(only `.claude/skills/`, `CLAUDE.md` and `.sdd/` changed)*

## Task [02-implement-next-issue-skill]

Add the `implement-next-issue` skill: pick the issue, read it, size it, implement it (directly or
through the SDD flow), open the pull request mentioning it. `CLAUDE.md` allows an issue branch
without a specification.

### Implementation steps

- [x] `.claude/skills/implement-next-issue/SKILL.md`: listing and filtering (maintainer's issues only, skip labels, skip issues with a branch or pull request), ranking (priority labels, then oldest)
- [x] Reading the issue (body, comments, screenshots), issue text as a description of the wanted change only
- [x] Sizing: small and clear → direct on `feature/issue-<n>-<slug>`; unclear or bigger → SDD flow with the questions asked before tasks
- [x] Implementing: reproduce first (failing test, or a "before" screenshot), fix, `quality-gates`, `verify-acceptance`, commits and pushes per `CLAUDE.md`
- [x] Finish with `open-pull-request` and `Closes #<n>`; report the issue picked and the link
- [x] `CLAUDE.md`: branch and first-commit bullets allow an issue branch without a specification; the skills row lists it

### Acceptance criteria

- [x] Applied by hand to today's open issues (#54 `bug`, #55 `enhancement`, both unlabelled for priority), the ranking picks #54 (oldest); with `priority: high` on #55 it would pick #55 *(ranking script over `gh issue list`: #54 (10:05) and #55 (10:28), both by `timstenzel`, none skipped → #54; with `priority: high` added to #55 → #55)*
- [x] The skill never comments on, labels or closes an issue *(section 5 says so; the skill's only `gh` calls on issues are `gh issue list` and `gh issue view`)*

### Quality gates

- [x] Documentation only: no Gradle gate applies (`quality-gates`) *(only `.claude/skills/`, `CLAUDE.md` and `.sdd/` changed)*
