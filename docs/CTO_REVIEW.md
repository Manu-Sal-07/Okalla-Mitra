# Okalla Mitra: CTO Technical Review and Path to the Play Store

_Review date: 2026-12-04 · Scope: everything in `okalla_Mitra/` (about 8.7k lines of Kotlin, Firestore rules and indexes, Gradle config)_

> **Note:** There's no PRD file in the repo. I worked out the product intent below from the code. If a PRD exists, add it at `docs/PRD.md` so the team and future reviews work from the same document.

---

## Progress tracker

| Item | Status |
|---|---|
| B1 applicationId | ✅ `com.okallamitra.app`, registered in Firebase with `google-services.json` |
| B2 signing + AAB | ✅ `keystore.properties` signing config; run `./gradlew bundleRelease` |
| B3 R8 | ✅ minify + resource shrinking, keep rules |
| B4 app name / icon | ✅ name "Okalla Mitra" / "ಒಕ್ಕಲ ಮಿತ್ರ"; ⏳ real icon still needed |
| B5 git | ✅ github.com/Manu-Sal-07/Okalla-Mitra, plus CI |
| B6 privacy policy, account deletion | ✅ `website/` pages (Firebase Hosting), in-app deletion, Data Safety answers in `docs/PLAY_STORE_COMPLIANCE.md`; ⏳ fill in contact placeholders and deploy |
| B8 notification permission | ✅ requested on dashboard (Android 13+) |
| B9 PII in logs | ✅ debug/info logs stripped from release by R8; OTP and payload logs removed |
| R1–R7 rules | ✅ rewritten, with 27 emulator tests in `firestore-tests/` |
| P1–P4 payments | ✅ Razorpay removed; direct UPI / cash, labourer confirms receipt; amount = wage × days |
| F1–F6 | ✅ phones on applications, `read`/`available` field mapping, no profile overwrite, OTP auto-verify, accept guards, one application per job |
| F11 | ✅ partly: toasts and disabled buttons for contract and applicant actions |
| F7 job expiry | ✅ on the client (free tier): past-dated jobs are hidden from the feed and labelled EXPIRED for the farmer. A scheduled function can replace this once the project is on Blaze |
| F12 withdraw | ✅ labourers can withdraw a PENDING application (with a confirmation dialog) |
| F13 profile tab | ✅ real name and role, real stats (no fake rating), Edit profile, Share app; dead Language and Verification items removed |
| F8 feed | ✅ paginated: the server returns only open, upcoming jobs, soonest first, 50 then doubling on scroll. ⏳ geohash/district query once volume needs it |
| 4.3 language switch | ✅ Kannada by default, English via the login, role and Profile screens; the choice is saved. Text uses `tr("ಕನ್ನಡ", "English")` in code; move to `strings.xml` when a third language is added. ⏳ TTS, voice search, large-font check |
| §5 ratings and reviews | ✅ 1–5 stars plus an optional comment, both sides, only after a completed contract; shown on job details, applicants and Profile; Report button. A worker still unpaid 7 days after the work can rate the farmer; that review is marked "not paid" and removed once they confirm payment |
| §5 block / report | ✅ Blocking, enforced in the rules: no new applications, hiring or alerts between the two; existing contracts continue. ✅ Reporting job posts, people and reviews, with a reason. ⏳ admin screen (reports are read in the Firebase console) |
| F10 tabs | ✅ each tab creates its ViewModel on first open, so each role runs only its own listeners; back button returns to the home tab |

---

## 1. What we're building (as I understand it)

**Okalla Mitra** ("farm-work friend") is a Kannada-first, two-sided marketplace that connects **farmers** who need daily-wage farm labour with **labourers** looking for work nearby.

| Flow | Farmer | Labourer |
|---|---|---|
| Onboarding | Phone OTP, pick role "Farmer", farm profile (district/taluk/village, farm size, crop, GPS) | Phone OTP, pick role "Labourer", profile (age, gender, skills, expected wage, experience, GPS) |
| Core loop | Post a job (title, category, wage/day, workers needed, date, duration, location) | Browse open jobs with filters (search, category, district, min wage, distance) and apply |
| Matching | See applicants, then accept or reject; a contract is created on accept | Track application status, call the farmer |
| Fulfilment | Approve the labourer's completion request, then pay through Razorpay | Request "work completed" |
| Engagement | In-app notifications, FCM push | Same |

**Stack:** Kotlin, Jetpack Compose (Material 3), Hilt, Navigation-Compose, Firebase (Auth phone OTP, Firestore, FCM, Crashlytics, Analytics), Play Services Location, Razorpay Checkout.

**Verdict:** The concept is strong and the architecture is a good start: a feature-based package layout, repository interfaces, Hilt and StateFlow. It's still a **demo-grade prototype**, though. Several core flows **don't work against the security rules in the repo**, payments are **trusted from the client**, and the project has **hard Play Store blockers**. None of this is hard to fix. The sections below are ordered by priority.

---

## 2. P0: Release blockers (must fix before any Play upload)

### 2.1 Play Store / build
| # | Problem | Where | Fix |
|---|---|---|---|
| B1 | `applicationId = "com.example.okalla_mitra"`. **Play Console rejects `com.example.*`** | `app/build.gradle.kts` | Change it to something like `in.okallamitra.app`. It can never be changed after the first upload, so pick carefully. Rename `namespace`/packages to match. |
| B2 | No release signing config. You must upload an **AAB**, not an APK | `app/build.gradle.kts` | Create an upload keystore, add `signingConfigs` that read from `keystore.properties` (gitignored), enroll in Play App Signing, then `./gradlew bundleRelease`. |
| B3 | R8 is off (`optimization { enable = false }`). The release build is large and leaks log strings | `app/build.gradle.kts` | Turn on minify and resource shrinking. Add keep rules for Firestore models (`-keep class ...data.model.** { *; }`) and Razorpay's published ProGuard rules. |
| B4 | App name is `okalla_Mitra`, and the launcher icon is the template default | `res/values/strings.xml`, `mipmap/` | Set a real name ("Okalla Mitra" / "ಒಕ್ಕಲ ಮಿತ್ರ") and a real adaptive icon. |
| B5 | **The project isn't under version control** | root | Run `git init`, write a proper `.gitignore` (`.env`, `keystore.properties`, `*.jks`, `/app/release`, `build_log*.txt`), and push to a private GitHub repo. This comes first. |
| B6 | Play policy needs a **privacy policy URL**, a **Data Safety form**, and **in-app account deletion plus a web deletion link** (you collect phone, location, age and gender) | none yet | Host a privacy policy and deletion page on GitHub Pages (free). Add a "Delete my account" button in Profile, backed by a Cloud Function that wipes the user's docs. |
| B7 | New personal developer accounts must run a **closed test with ≥12 testers for 14 days** before production | Play Console | Start closed testing **as soon as P0 is done**. It's the critical path, so recruit farmers and labourers from 1–2 villages. |
| B8 | `POST_NOTIFICATIONS` is declared but never requested at runtime, so **no push on Android 13+** | `MainActivity` | Request it after login. |
| B9 | Release logs print PII and payment payloads (phone numbers, OTP codes, Razorpay options, full profile payloads) | `AuthViewModel`, `UserRepositoryImpl`, `DashboardScreen` | Switch to Timber with a no-op tree in release, or strip `Log.d` with R8 `-assumenosideeffects`. |

### 2.2 Backend correctness: the code and `firestore.rules` disagree
If the `firestore.rules` file in the repo is what's deployed, these core flows **fail in production**. If it isn't deployed, the database is probably in test mode and **open to anyone**. Either way, fix it.

| # | Problem | Effect |
|---|---|---|
| R1 | There are **no rules for `contracts` or `payments`**, so access is denied by default | `acceptApplication` (one transaction that writes a contract) fails, and so does every contract or payment read and write. **The matching flow breaks.** |
| R2 | The `notifications` rule says `allow write: if false`, but the **client writes notifications** | No in-app notifications get created. `markAsRead` also fails. |
| R3 | The application update rule allows `hasOnly(['status'])`, but the code also writes `updatedAt` | Farmer accept and reject are denied. |
| R4 | `deleteJob()` calls `.delete()`, but the rule has `allow delete: if false` | The "Delete" button silently fails. |
| R5 | `users/{uid}` lets the owner **change their own `role`** at any time | A user can switch roles and bypass role checks. Lock `role` after creation. |
| R6 | All `users`, `farmers` and `labourers` docs are **readable by every signed-in user**, including phone numbers and FCM tokens | Privacy leak. One script can scrape every phone number. Split public and private fields. |
| R7 | Reviews: anyone can review anyone, with no job link | Fake ratings once you build reviews. |

**Fix:** Rewrite the rules per collection, move all "system" writes (notifications, contracts, payments, counters) to **Cloud Functions**, and add **rules unit tests on the Firebase Emulator** (free and local).

### 2.3 Payments are not safe for real money
| # | Problem | Fix |
|---|---|---|
| P1 | The client decides that a payment succeeded (`onPaymentSuccess`, then it writes `SUCCESS` to Firestore). It can be spoofed, and there's no `order_id` or signature verification | Create a Razorpay **Order** server-side (Cloud Function), pass `order_id` to checkout, verify `razorpay_signature` server-side, and treat the **webhook** as the source of truth. |
| P2 | `activeContractId` lives only in ViewModel memory. On low-RAM phones, Android often kills the process while the Razorpay activity is open, so **the money is charged but the contract never updates** | Same fix: the webhook reconciles it. Persist pending checkout state too. |
| P3 | The amount charged is `agreedWage`, which is the **per-day** wage, ignoring `durationDays` | Amount should be wage × days actually worked (see attendance in §5). |
| P4 | A plain Razorpay checkout puts money in **Okalla Mitra's** account, not the labourer's. Paying it out to labourers needs Razorpay Route plus KYC, and has legal and compliance overhead (payment aggregator rules) | **For the prototype, drop the gateway.** Use a **UPI intent deep link** (`upi://pay?pa=<labourer VPA>&am=…`), which is free and goes directly from farmer to labourer. Also offer a "Paid in cash" option, and have the labourer confirm "Received". Revisit Route or escrow after funding. |

---

## 3. P1: Functional bugs (users will hit these on day one)

| # | Bug | Where | Fix |
|---|---|---|---|
| F1 | **The "Call" buttons dial an empty number.** `JobApplication.farmerPhone` and `labourerPhone` are never filled in when someone applies | `JobFeedViewModel.applyForJob` | Fill them in (or better, have the server reveal the phone only after acceptance). |
| F2 | **The unread badge is always 0.** Kotlin `val isRead: Boolean` gets serialized by Firestore as the field **`read`**, but the query filters on `isRead`. `LabourerProfile.isAvailable` has the same problem (stored as `available`) | `AppNotification`, `LabourerProfile` | Add `@get:PropertyName("isRead") @set:PropertyName("isRead")` and make it a `var`, or rename the field to `read`. |
| F3 | **Data-loss bug.** If the profile fetch fails (a network blip), `checkUserExists` treats the user as **new**. Role selection then calls `.set()`, which **overwrites the existing user doc** with `profileCompleted=false` | `AuthViewModel` | Treat failure as an error state with a retry. Create the user doc only if it doesn't exist (a transaction, or a rule that blocks overwrites). |
| F4 | Auto-verified OTP is ignored. `onVerificationCompleted` does nothing, so instant verification on many Android phones leaves the user stuck | `AuthViewModel` | Call `signInWithCredential(credential)` there. Also add Play Integrity / SMS Retriever autofill. |
| F5 | Accept has no guards. It can accept a WITHDRAWN or REJECTED application, accept twice, or accept past `workersNeeded` | `ApplicationRepositoryImpl.acceptApplication` | Check `status == PENDING` and `job.status == OPEN` inside the transaction. Better still, move it to a callable Cloud Function. |
| F6 | Duplicate applications are possible. The only check is in the client, and it's racy | applications | Use a deterministic doc ID `"${jobId}_${labourerId}"` and enforce `create` only (no overwrite) in the rules. |
| F7 | Jobs never expire. Past-dated jobs stay OPEN in the feed forever | jobs | A scheduled function (daily) marks jobs EXPIRED, and the feed queries `jobDate >= today`. |
| F8 | The feed loads **every open job in the country** and filters on the phone | `JobRepositoryImpl.getOpenJobs` | Use a **geohash** query (open-source `geofire-android-common`) or a district query, plus pagination with `limit()` and `startAfter`. Without this, cost and RAM grow linearly with users. |
| F9 | `workersApplied` actually counts *accepted* workers | `Job` | Rename it to `workersHired`, and keep a separate `applicantsCount`. |
| F10 | All 8 ViewModels are created for every user. A farmer's session still runs the labourer feed, location request and application listeners | `AppNavHost` (Dashboard) | Give each tab its own nav destination with a scoped `hiltViewModel()`. |
| F11 | Errors are swallowed. Most actions (accept, reject, approve, status update) only `Log.e` on failure, so users get no feedback | ViewModels | Add a one-shot `UiEvent` flow and show a Snackbar. Disable buttons while an action is in flight. |
| F12 | The labourer can never withdraw an application. The rules allow it, but there's no UI or repo method | applications | Add a "Withdraw" action. |
| F13 | The Profile tab shows the phone number as the name, and "Change language", "Verification" and "Share" are dead buttons | `DashboardScreen.ProfileTab` | Wire them up or hide them. Dead buttons hurt trust and Play review. |
| F14 | Only +91 numbers are handled, with no input formatting or resend countdown | Auth | Acceptable for India-only, but add a resend timer and a clear error copy for rate-limited OTPs. |

---

## 4. Upgrades (code quality, maintainability, performance)

### 4.1 Architecture
- **Split `DashboardScreen.kt` (2,437 lines).** Make one file per tab: `features/jobs/ui/JobFeedScreen.kt`, `.../FarmerJobsScreen.kt`, `contracts/ui/ContractsScreen.kt`, and so on.
- **Use Navigation for the tabs.** Bottom-nav destinations should be nested nav graphs with their own back stacks, which also enables **deep links from push notifications** (tap "Application accepted" and land on that contract).
- **Repositories:** Replace the hand-rolled `callbackFlow { addOnSuccessListener … close() }` pattern with `kotlinx-coroutines-play-services` `.await()` for one-shot calls. Keep `callbackFlow` only for snapshot listeners. That cuts roughly 40% of the data-layer code and fixes the leaked `launch {}` notification side-effects.
- **Add a thin domain layer:** use cases such as `ApplyForJob` and `AcceptApplicant`. Business rules live there or in Cloud Functions, not in Composables.
- **Models:** Use enums or sealed types for status (not raw strings), `@ServerTimestamp` instead of client `Date()`, `Long` paise instead of `Double` rupees for money, and `@DocumentId` instead of storing the id twice.
- **Firestore BoM 33 `-ktx` artifacts are deprecated** (the KTX modules were removed in BoM 34). Move to the main modules.

### 4.2 Build and tooling
- **Migrate kapt to KSP** for Hilt. This fixes the old `NonExistentClass` kapt error in `build_log.txt` and roughly halves build time on AGP 9.
- Bump the old AndroidX libraries: `core-ktx 1.10.1`, `lifecycle 2.6.1`, `activity-compose 1.8.0` (2023-era). Use `lifecycle-runtime-compose` and `collectAsStateWithLifecycle()`.
- Add **baseline profiles** (already partly generated) and **Compose stability** config for low-end phones.
- Delete repo junk: `quest.py` (unrelated), `build_log*.txt`, and `app/release/*.apk` from source.
- **Set up CI on GitHub Actions** (free for private repos within the monthly minutes). Run lint, unit tests, rules tests on the emulator, and a signed AAB build. Upload to Play internal testing with **Fastlane `supply`** (open source).

### 4.3 Localization and UX
- Every string is hardcoded as `"ಕನ್ನಡ / English"` in Kotlin, so screens are cluttered and the language setting does nothing. **Move all text into `strings.xml` with `values-kn/`** (Kannada default, English, and later Hindi/Telugu/Tamil) and use **per-app language** (`AppCompatDelegate.setApplicationLocales`).
- Design for low literacy: big icon-first buttons, **text-to-speech readouts of job cards** (Android TTS, free and offline), and voice search for jobs.
- Keep the layout usable at **large system font scales**, with accessible contrast and content descriptions.
- Add a proper splash screen (`core-splashscreen`) and onboarding carousel, and use relative dates ("Tomorrow, 7 AM").

### 4.4 Testing
The current tests only check data-class defaults. Add:
- ViewModel tests with fakes (Turbine plus coroutines-test).
- **Firestore rules tests** (`@firebase/rules-unit-testing` on the emulator). These are your security regression net.
- 3–4 Compose UI smoke tests for the golden path (login, post job, apply, accept, complete).

---

## 5. Features to add so it feels like a real product

Ordered by impact. All are possible on free tiers.

| Priority | Feature | Why | Free-tier implementation |
|---|---|---|---|
| ★★★ | **Server-side triggers** (Cloud Functions) | Real push notifications, counters, contract creation, job expiry, account deletion | Firebase Functions (Blaze plan, but free quota of 2M invocations a month; set a **₹0 / small budget alert**) |
| ★★★ | **Ratings and reviews** (both directions) | Trust is *the* problem in casual labour markets | Firestore `reviews` (rules already sketched), aggregated by a function |
| ★★★ | **Attendance / daily check-in** | Multi-day jobs need per-day tracking, and it's the basis for the correct pay amount | Farmer taps "Present" per worker per day, with optional GPS proximity check |
| ★★★ | **UPI / cash settlement plus a payment ledger** | Labourers get paid the way they already do, with a record for both sides | UPI intent (free); labourer confirms "Received" |
| ★★☆ | **Labourer availability and "Hire directly"** | Farmers can browse available workers nearby and send an invite, instead of only posting and waiting | `available` flag plus a geohash query on `labourers` |
| ★★☆ | **Group / Mestri (crew-lead) hiring** | In rural Karnataka, crews of 5–20 are often hired through one crew leader | `crews` collection; one application covers N workers |
| ★★☆ | **Verification badge** | Fights fake profiles | Phase 1: manual admin review of a selfie plus village; later Aadhaar e-KYC via a paid API |
| ★★☆ | **Report / block user, dispute flow** | Safety, and Play requires it for user-generated-content apps | `reports` collection, admin review |
| ★★☆ | **Admin console** | Verify users, resolve disputes, see metrics | Start with the Firebase console. Later, a small open-source web app (React-Admin or Refine) on Firebase Hosting (free) |
| ★★☆ | **Push deep links, plus WhatsApp share of a job** | Growth: farmers share jobs into village WhatsApp groups | Firebase Dynamic Links is gone, so use Android App Links on your GitHub Pages domain (free) |
| ★☆☆ | **Weather on the job card** | Farmers plan around rain | **Open-Meteo API** (free, no key) |
| ★☆☆ | **Wage guidance** | Shows the local going rate per task, which reduces haggling | Median of past jobs per district/category, computed by a function |
| ★☆☆ | **Seasonal job alerts** | "Paddy transplanting jobs near you" | FCM topics per district plus category (free) |
| ★☆☆ | **In-app updates, force update, feature flags** | Ship fixes safely to people who rarely update apps | Play In-App Updates API plus Firebase Remote Config (both free) |
| ★☆☆ | **Abuse protection** | Stops scripts from hammering your Firestore with your key | **Firebase App Check with Play Integrity** (free tier) |

---

## 6. Recommended free-tier / open-source stack

| Need | Now (₹0) | After funding |
|---|---|---|
| Auth | Firebase phone OTP. **Check SMS pricing and the plan requirement in the console**: phone auth SMS now needs the Blaze plan and is billed per SMS beyond a small free allowance. Turn on SMS region policy (India only) to block SMS-pumping fraud | Same, or a cheaper Indian SMS gateway (MSG91) behind a custom-token function |
| Database | Firestore (free daily quota of 50k reads / 20k writes; fine for the pilot if the feed is paginated and geo-scoped) | Same, with cost monitoring |
| Backend logic | Cloud Functions on Blaze, within the free quota and with a budget alert | Same |
| Push | FCM (free) | Same |
| Payments | UPI intent deep link plus cash ledger (₹0 fees) | Razorpay Orders, Route, webhooks |
| Maps / geocoding | Android `Geocoder` (free) plus your own district/taluk list from Karnataka's LGD codes (open data) | Google Maps or Ola Maps if needed |
| Geo-search | `geofire-android-common` geohash queries (open source) | Same, or Typesense/Algolia for text search |
| Weather | Open-Meteo (free, open source) | Same |
| Hosting (privacy policy, deletion page, App Links, admin) | GitHub Pages / Firebase Hosting free tier | Same |
| CI/CD | GitHub Actions plus Fastlane (open source) | Same |
| Crash and analytics | Crashlytics plus Firebase Analytics (free) | Add PostHog (open source) for product funnels |
| Logging | Timber (open source) | Same |

**Cost guard:** Blaze is pay-as-you-go but includes the free quotas. Set a **budget alert at ₹100**, and don't use Cloud Functions min-instances (those cost money).

---

## 7. Roadmap to the Play Store

**Phase 0: Hygiene (2–3 days)**
`git init`, push to a private repo, clean `.gitignore`, delete junk files, change the `applicationId`, set up the signing config, set the app name and icon, and add Timber.

**Phase 1: Make it correct and secure (1–1.5 weeks)**
- Rewrite `firestore.rules` and add emulator rules tests (R1–R7).
- Add a `functions/` folder (TypeScript): `onApplicationCreated` sends a notification and push; `acceptApplication` (callable) runs the transaction plus guards and creates the contract; `onContractUpdated` sends notifications; `expireJobs` runs on a schedule; `deleteAccount`.
- Fix F1–F6 and F11 (phone numbers, the `isRead` mapping, the overwrite bug, auto-verify, accept guards, duplicate applications, error Snackbars).
- Replace Razorpay with UPI intent plus a "Paid in cash" ledger and labourer confirmation.
- Enable App Check.

**Phase 2: Make it feel like a product (1.5–2 weeks)**
- Split the Dashboard into nav destinations, migrate to KSP, bump dependencies.
- Move strings to `strings.xml` (`values-kn`, `values-en`) with a working language switch.
- Request the runtime notification permission, add push deep links, a real Profile screen (edit profile, availability toggle, delete account), and withdraw application.
- Geohash and paginated feed, job expiry, workers hired vs. applicants.
- Ratings and reviews, attendance per day, correct payment amount.

**Phase 3: Store readiness (about 1 week, overlapping)**
- Privacy policy, Data Safety form, account deletion URL, content rating, store listing in Kannada and English, and screenshots.
- R8 on, release build smoke-tested on a low-end device (2–3 GB RAM, Android 8–10).
- **Closed test: 12+ real users for 14 days** (a pilot village), with feedback iterations.
- Then a production rollout at 10%, 50% and 100%.

**Phase 4: After funding**
Razorpay Route/escrow, e-KYC verification, a crew/mestri model, an admin console, more languages, and a paid SMS gateway.

---

## 8. Product and policy items for the founders to decide

1. **Phone number reveal policy:** Reveal only after acceptance (recommended), or show it publicly?
2. **Who pays, and how:** Direct UPI or cash with a ledger (recommended for the pilot), or platform-held escrow (needs a licensed PA partner)?
3. **Commission model:** Free in the pilot. Later, a farmer-side fee per hire, a subscription for large farms, or featured job posts.
4. **Launch geography:** Pick **one or two taluks** for the closed test so both sides have enough density. A marketplace dies without local liquidity.
5. **Minimum labourer age:** Collect a DOB, block under-18s from applying (child labour law), and state this in the privacy policy.
