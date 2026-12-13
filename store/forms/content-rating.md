# Content rating (Google Play) and age rating (App Store)

PollenInfo shows public pollen measurements, a private diary of how one feels and notifications.
It has no violence, sexual content, language, drugs, gambling, purchases, ads, chat or content
shared between users. Answer honestly as below; if a console computes a rating other than the
expected one, keep the answers and record the result here.

## Google Play: IARC questionnaire

Play Console → *Policy* → *App content* → *Content rating* → *Start new questionnaire*.

| Question | Answer |
| --- | --- |
| Email address (for the rating certificate) | `app.dev.t3s@gmail.com` |
| Category | **All other app types** (not a game, not social or communication, not news) |
| Violence, blood, fear or horror | **No** to every question |
| Sexuality, nudity, sexual references | **No** to every question |
| Language (profanity, crude humour) | **No** to every question |
| Controlled substances (drugs, alcohol, tobacco) | **No** to every question |
| Gambling, simulated gambling, contests | **No** |
| Does the app allow users to interact or exchange content with each other? | **No** (the diary is private; nothing is shown to other users) |
| Does the app share the user's current physical location with other users? | **No** (the location never leaves the phone) |
| Does the app allow users to purchase digital goods? | **No** |
| Does the app contain unrestricted internet access (e.g. a web browser)? | **No** (links open the phone's browser; the app has none) |
| Does the app contain AI-generated content, or generate it? | **No** |

Expected: **PEGI 3**, **Everyone** (ESRB), and the equivalents (USK 0, ClassInd L …).

## App Store: age rating

App Store Connect → the app → *App Information* → *Age Rating* → *Edit*.

| Group → question | Answer |
| --- | --- |
| In-app controls → Parental controls | **No** |
| In-app controls → Age assurance | **No** |
| Capabilities → Unrestricted web access | **No** |
| Capabilities → User-generated content | **No** (diary answers are visible only to their author) |
| Capabilities → Messaging and chat | **No** |
| Capabilities → Advertising | **No** |
| Capabilities → Shared location (from 16 November 2026) | **No** |
| Mature themes → Profanity or crude humour; Horror or fear themes; Alcohol, tobacco or drug use or references; Mature or suggestive themes | **None** |
| Medical or wellness → Medical or treatment information | **None** (pollen levels and a personal diary; PollenInfo gives no diagnosis, medication or treatment guidance — the listing and the Diary say so) |
| Medical or wellness → Health or wellness topics | **No** (no self-care or lifestyle recommendations: the app records how one feels and shows measurements) |
| Sexuality or nudity → every question | **None** |
| Violence → every question (cartoon, realistic, prolonged, graphic, weapons) | **None** |
| Chance-based activities → Gambling, simulated gambling, contests, loot boxes | **No** / **None** |
| Made for Kids | **No** |
| Age rating override | **None** |

Expected: **4+**.

The regulated-medical-device declaration (App Store Connect → *App Information*) is required only
for apps offered in the EU/EEA, the UK or the USA with a Health & Fitness or Medical category; PollenInfo is offered in Switzerland
only. If the console asks anyway: **not a regulated medical device**.
