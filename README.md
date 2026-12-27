# Okalla Mitra (ಒಕ್ಕಲ ಮಿತ್ರ)

A Kannada-first Android app that connects **farmers** who need daily-wage farm labour with **labourers** looking for work nearby.

- **App:** Kotlin, Jetpack Compose, Hilt, Firebase (phone auth, Firestore, FCM, Crashlytics)
- **Backend:** Firestore security rules (`firestore.rules`) and indexes (`firestore.indexes.json`)
- **Planning docs:** [`docs/CTO_REVIEW.md`](docs/CTO_REVIEW.md) (technical roadmap), [`docs/CFO_REVIEW.md`](docs/CFO_REVIEW.md) (costs and viability)

## Build

1. Install Android Studio (JDK 17+).
2. Put `app/google-services.json` from the Firebase console in place. It's committed for the current Firebase app.
3. Debug build: `./gradlew assembleDebug`
4. Release build: copy `keystore.properties.example` to `keystore.properties`, fill it in, then run `./gradlew bundleRelease`.

## Server functions (test payments and voice posting)
`functions/` holds the only code that sees the Razorpay and Sarvam keys. It needs the Firebase Blaze plan.
```
cd functions && npm install && npm test
firebase functions:secrets:set RAZORPAY_KEY_ID       # rzp_test_... only; live keys are refused
firebase functions:secrets:set RAZORPAY_KEY_SECRET
firebase functions:secrets:set SARVAM_API_KEY
firebase deploy --only functions
```
The "Pay online (test)" button appears only in builds made with `-PtestPayments=true`. Never use that for the Play Store.

## Deploy Firestore rules

```
firebase deploy --only firestore:rules,firestore:indexes
```

Never commit `.env`, `keystore.properties`, or `*.jks`.
