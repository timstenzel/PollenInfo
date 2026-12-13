# Closed test: feedback log

Google Play's production-access application asks how the closed test went: how testers were
recruited, what they reported and what changed. Keep one log per closed test, a copy of this
template (`testing/feedback-log-<yyyy-mm>.md`), filled in during the 14 days, without testers'
names or addresses — a tester is "T1", "T2", ….

## The test

| Item | Value |
| --- | --- |
| Track | Closed testing — `<track name>` |
| Countries | Switzerland, North Macedonia |
| Build | `<versionName> (<versionCode>)` |
| First day with at least 12 testers opted in | `<yyyy-mm-dd>` |
| Day 14 | `<yyyy-mm-dd>` |
| Testers opted in (day 1 / day 14) | `<n> / <n>` |
| Recruited through | `<e.g. paid testing service (number), friends and family (number)>` |

## Opt-ins per day

| Date | Testers opted in | Note |
| --- | --- | --- |
| `<yyyy-mm-dd>` | `<n>` | |

## Findings

One row per report or observation (a tester's message, a crash in Crashlytics, a Play pre-launch
report finding, the maintainer's own use).

| # | Date | Source | Platform, device, Android version | What happened | Severity | Decision | Fixed in |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | `<yyyy-mm-dd>` | `<T1 / Crashlytics / pre-launch report / maintainer>` | | | `<crash / bug / wording / idea>` | `<fixed / later / won't fix, why>` | `<versionName or commit>` |

## Builds during the test

| Date | versionName (versionCode) | What changed |
| --- | --- | --- |
| `<yyyy-mm-dd>` | | |

## For the production-access questions

Short answers, written from the tables above when the 14 days are over:

- **How did you recruit testers?** `<…>`
- **How easy was it to recruit testers?** `<…>`
- **Describe the engagement you received from testers.** `<…>`
- **Summarise the feedback you received and how you collected it.** `<…>`
- **Who is the intended audience of your app?** People in Switzerland with a pollen allergy who
  want their station's pollen levels, alarms and a diary of how they feel; 16 and over.
- **Describe how your app provides value to users.** `<…>`
- **How many installs do you expect in the first year?** `<…>`
- **What changes did you make based on the closed test?** `<…>`
- **How did you decide that the app is ready for production?** `<…>`
