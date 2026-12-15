# Google Play: Health apps declaration

Play Console → *Policy* → *App content* → *Health apps* → *Start*. Every app with a closed, open or
production release must file it, also one without health features.

## What the app does, for this question

- Shows public pollen measurements per station (MeteoSwiss), and notifies about them.
- The **Diary**: once a day the user notes how they feel (one of four answers) and sees the answers
  drawn against the pollen levels. People with a pollen allergy use it to see how their
  symptoms follow the pollen; it is declared as *Health info* in Data safety.
- **No** diagnosis, treatment or medication advice, no symptom checker, no connection to a medical
  device or Health Connect, no health-care service, no research study. The listing and the Diary
  say that PollenInfo gives no medical advice.

## Answers

| Question | Answer |
| --- | --- |
| Health features | **My app doesn't have any health features** |
| Medical (incl. Diseases and Conditions Management, Medical Device Apps) | **Not selected** |
| Health and fitness (activity, nutrition, period, sleep, stress) | **Not selected** |
| Research studies, clinical trials, and patient communities | **Not selected** |
| Government-affiliated app | **No** (independent of MeteoSwiss) |

**Never select a Medical feature.** Google lets only organization accounts publish apps with
Medical health features (*Play Console Requirements* policy); PollenInfo is published from a
personal account. The first review (2026-12-14) rejected the app for exactly that, when this file
said **Diseases and Conditions Management**.

Why "no health features" is right: PollenInfo shows public measurements and keeps a diary of how
one feels; it does not manage a disease — no diagnosis, treatment, medication or care plan. Why it
does not contradict Data safety: Data safety lists the **data** the app collects (the diary answers
stay *Health info* there, see `data-safety.md`); this form asks which **features** the app offers.
Why not "Medical Reference and Education" or "Disease Prevention and Public Health": both are
Medical, and the app gives no medical information and is no public-health (contact tracing,
status) app.

If the console offers a non-medical option that fits the diary better than "no health features",
it may be chosen instead — update this file. If a review rejects the app again, appeal with the
description above.

Option names as on Google's help page "Health apps declaration" (support.google.com, answer
14738291, checked 2026-12-13); if the console words them differently, choose by the description
above and update this file.
