# Play Console: compliance answers

Copy these answers into Play Console. Keep them in sync with `website/privacy.html` and the app. If one changes, update the others.

## URLs
| Field | Value |
|---|---|
| Privacy policy | `https://okkala-mitra.web.app/privacy` |
| Account deletion (App content → Data deletion) | `https://okkala-mitra.web.app/delete-account` |

Publish them (after filling in the `__CONTACT_EMAIL__` / `__OPERATOR_NAME__` placeholders):

```
firebase deploy --only hosting --project okkala-mitra
```

## Data safety form

**Does your app collect or share any of the required user data types?** Yes
**Is all user data encrypted in transit?** Yes (HTTPS / Firebase)
**Do you provide a way for users to request that their data is deleted?** Yes: in-app (Profile → Delete my account) and the web URL above.

### Data types
| Category → type | Collected | Shared* | Optional? | Purposes |
|---|---|---|---|---|
| Personal info → **Name** | Yes | No | Required | App functionality, Account management |
| Personal info → **Phone number** | Yes | No | Required | App functionality, Account management |
| Personal info → **Address** (village/taluk/district) | Yes | No | Required | App functionality |
| Personal info → **Other info** (age, gender, skills, experience, farm size/crop) | Yes | No | Required | App functionality |
| Financial info → **Other financial info** (UPI ID, wage, payment records) | Yes | No | UPI ID optional | App functionality |
| Location → **Precise location** | Yes | No | Optional (user can type the location instead) | App functionality |
| App activity → **Other user-generated content** (job posts, applications, ratings and review comments, reports) | Yes | No | Required | App functionality |
| App activity → **App interactions** | Yes | No | Required | Analytics |
| Audio → **Voice or sound recordings** (posting a job by voice; the phone's speech service hears it, and only text reaches our server and Sarvam AI) | Yes | No | Optional | App functionality |
| App info and performance → **Crash logs**, **Diagnostics** | Yes | No | Required | Analytics |
| Device or other IDs → **Device or other IDs** (FCM token, Firebase installation ID) | Yes | No | Required | App functionality (notifications), Analytics |

\* In Play's terms, showing profile details to other users of the app, and sending data to service providers that process it for us (Google Firebase), **is not "sharing"**. Select "No" for shared.

**Ephemeral processing:** No. **Data collected in the background:** No (location is foreground only).

## Other App content declarations
- **Target audience:** 18+ only. The app is not designed for children.
- **Ads:** No ads.
- **Content rating questionnaire:** Utility/productivity. Users can communicate (phone calls initiated outside the app), so answer "Yes" to users interacting. No other sensitive content.
- **User-generated content:** Yes: job posts and review comments. Job posts, people and reviews can each be **reported** with a reason. Reports land in the `reports` collection in the Firebase console: `targetType` and `targetId` give the document in `jobs`, `users` or `reviews`. Check it regularly. Remove a bad job by setting its `status` to `CANCELLED`, delete a bad review, and disable a bad account under Authentication. Delete the report once handled. Users can **block** each other from a job, an application or a contract.
- **Financial features:** The app does **not** provide payments, loans or banking. It opens the user's own UPI app with the amount filled in, and records that a payment happened. Declare "My app doesn't provide any financial features" unless that changes. Store builds must be made **without** `-PtestPayments=true`, which adds a Razorpay test checkout that moves no real money.
- **Government apps:** No.
- **News apps:** No.
- **Health apps:** No.
- **Permissions:** `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` are foreground only, used to find jobs nearby and set job location. `POST_NOTIFICATIONS` is used for job and payment alerts. `RECORD_AUDIO` is asked for only when a farmer taps the microphone to post a job by voice.

## Before production
- [ ] Placeholders filled in and hosting deployed; both URLs open in a browser
- [ ] Deletion tested end to end on a test account (login gone, profile and posts gone, completed contracts still visible to the other party)
- [ ] Upload key and Play App Signing SHA-1/SHA-256 added to the Firebase Android app (otherwise OTP fails in Play builds)
- [ ] Closed test with 12+ testers running for 14 days
