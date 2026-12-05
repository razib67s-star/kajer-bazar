# আদ্রিতা এন্টারপ্রাইজ Android app

This is a standalone Android project in its own directory. It does not reuse the Kajer Bazar Android application ID, Supabase configuration, Firebase project, or production data.

- Application ID: `com.adritaenterprise.ledger` (proposed default)
- Firebase: a new, dedicated Firebase project is required.
- Authentication: Firebase Anonymous Authentication; customer access remains pending until approved by an administrator.
- Admin access: Firebase custom claim `admin=true`; never granted by an app-side switch.
- Shop contact shown in the app: আদ্রিতা এন্টারপ্রাইজ / রাজিব হাসান / +8801712386967.

## Firebase setup required before live use

1. Create a new Firebase project named **Adrita Enterprise**.
2. Register Android app ID `com.adritaenterprise.ledger`.
3. Enable Anonymous Authentication and create a Cloud Firestore database.
4. Publish the sibling `firestore.rules` rules to this new project's Firestore.
5. Set Gradle project properties `firebaseApiKey`, `firebaseAppId`, and `firebaseProjectId` for a release build. These are Firebase client configuration values, not service-account secrets.
6. Assign the `admin=true` custom claim to the shop administrator through a trusted Firebase Admin SDK environment. Never embed service-account credentials in this app or repository.

The APK can compile without Firebase values, but it will show a setup message and will not connect to a backend until the dedicated project is configured. Anonymous sessions are device-bound; app-data loss/device replacement requires administrator-assisted recovery.
