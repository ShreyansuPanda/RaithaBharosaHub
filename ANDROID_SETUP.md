# Raitha-Bharosa Hub Android Setup

This project now includes a native Android app under `app/` using Kotlin, Jetpack Compose, Firebase Auth, and Cloud Firestore.

## What The Android App Implements

- Email/password account creation and login through Firebase Auth.
- Farmer profile storage in Firestore at `/users/{uid}`.
- Soil N-P-K, pH, and moisture logging at `/users/{uid}/soil_records/{recordId}`.
- Farming history at `/users/{uid}/farming_logs/{logId}`.
- Sowing Index dashboard with green `Go` and red `Wait` indicators.
- 7-day Krishi Calendar with storm/fertilization guidance.
- Kannada/English profile language preference field.

## Open In Android Studio

1. Open this folder in Android Studio: `D:\mindmatrix\raitha-bharosa-hub`.
2. Let Android Studio sync Gradle.
3. Enable Firebase Authentication `Email/Password` provider in the Firebase console.
4. Deploy `firestore.rules` to the Firestore database.
5. Run the `app` configuration on an emulator or Android device.

## Firebase Notes

The app initializes Firebase in code from `app/src/main/java/com/mindmatrix/raitha/FirebaseConfig.kt`, using the existing project values from `firebase-applet-config.json`.

For a production Android app, register package `com.mindmatrix.raitha` as an Android app in Firebase, then replace `APPLICATION_ID` with the Android Firebase app id or switch to the `google-services.json` Gradle plugin flow.

## Build From Terminal

If Gradle is available:

```powershell
gradle :app:assembleDebug
```

This machine did not have `gradle` on `PATH` during conversion, so final verification should be done through Android Studio sync/build.
