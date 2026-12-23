---
name: open-pull-request
description: Open the pull request of a finished feature or issue branch into develop — title, Summary, Changes, Visual evidence (screenshots for anything visible, before and after for a visual bug), Quality gates, For the reviewer — then watch its required checks. Use at the handover after a feature's last task, at the end of implement-next-issue, or whenever asked to open a pull request.
---

# Open a pull request

The rules around it are in `CLAUDE.md`, "Git workflow": pull requests go **into `develop`** from the
own `feature/<name>` branch, pushes go to `feature/*` only, and the maintainer merges. Never open a
pull request into `main`, never merge, never enable auto-merge.

## 1. Before opening

- Every task is committed (`<name>: <task title>`) and pushed; `git status` is clean.
- The quality gates of every task ran (`quality-gates`), and the acceptance criteria have their
  evidence (`verify-acceptance`). Collect the commands and results for the description.
- No pull request is open for the branch yet: `gh pr list --head feature/<name> --state open`.
  If one is, update its description (`gh pr edit`) instead of opening a second.

## 2. Visual evidence (only when something visible changed)

One or two screenshots that prove the change, looked at with `Read` before using them. For a
**visual bug**: a **before** (the bug, built from `origin/develop` or taken while reproducing) and an
**after** (the fix, from the branch), same screen, same state, same device and theme. For a new or
changed screen: the screen in the state the change is about. iOS changes use a Simulator
screenshot, Android changes an emulator screenshot; a change to both shows one of each.

Nothing personal in a screenshot: throwaway accounts on the local backend, no real email, token or
location.

`gh` cannot upload images, and `/captures` is git-ignored, so they reach the description by
**commit, link, remove**:

1. Copy the PNGs to `pr-evidence/<name>/` with plain names (`before.png`, `after.png`), commit them
   alone as `<name>: visual evidence`, push.
2. Note that commit's SHA (`git rev-parse HEAD`). The link is
   `https://raw.githubusercontent.com/timstenzel/PollenInfo/<sha>/pr-evidence/<name>/<file>.png`.
3. `git rm -r pr-evidence/<name>`, commit as `<name>: remove visual evidence`, push.

The pull request keeps both commits, so the links by SHA keep loading after the files are deleted,
and the squash merge brings no image into `develop`. Check each link before opening:
`curl -sI <link> | head -1` must say `200`.

In the description, a phone screenshot is shown narrow, side by side for before and after:

```markdown
| Before | After |
| --- | --- |
| <img src="<before link>" width="280"> | <img src="<after link>" width="280"> |
```

## 3. Title and description

- **Title:** `feature: <name>` (the squash commit on `develop`), `<name>` being the branch name
  without `feature/` — for an issue `issue-<n>-<slug>`.
- **Description**, in this order, plain Markdown, **no attribution line**:
  - **Summary** — what changed and why, in two to four sentences a reviewer can read without the
    diff. For an issue, the first line is `Closes #<n>` (`develop` is the default branch, so the
    merge closes it).
  - **Changes** — per task (`**<task id>:** …`), naming files or areas and any decision taken with
    the maintainer; for a change without tasks, per area.
  - **Visual evidence** — the table from step 2, with one line per image saying what it shows.
    Leave the section out when nothing visible changed.
  - **Quality gates** — each command that ran locally and its result (tests run and failures,
    "no warning", lint findings), plus anything skipped and why.
  - **For the reviewer** — manual checks worth doing, settings to apply by hand (rulesets,
    secrets, consoles), follow-ups; "Nothing to do by hand." when there is none.

Write the description to a file in the scratchpad and pass it with `--body-file`, so Markdown
survives the shell:

```sh
gh pr create --base develop --head feature/<name> --title "feature: <name>" --body-file <file>
```

## 4. After opening

- Report the link.
- Wait for the required checks (`Test, build and scan`, `android-tests`, `ios-tests`, `web-check`,
  `store-check`; gates for untouched components are skipped and count as passed):
  `gh pr checks <number> --watch --required`.
- A failing check is fixed with a new commit on the branch (its own quality gates run first), never
  by re-running until it passes; a failure that is clearly not caused by the change (a download
  timing out, a registry answering 429) may be re-run once with `gh run rerun <id> --failed` — say
  so in the report.
- Report the final state of the checks. The merge is the maintainer's.
