# আদ্রিতা এন্টারপ্রাইজ Android app

This is a standalone Android project in its own directory. It does not reuse the Kajer Bazar Android application ID, Supabase configuration, Firebase project, or production data.

- Application ID: `com.adritaenterprise.ledger` (proposed default)
- Firebase: a new, dedicated Firebase project is required.
- Customer authentication: Firebase Anonymous Authentication; customer access remains pending until approved by an administrator.
- Admin authentication: email/password account plus a protected Firestore `adminUsers/{uid}` allowlist record. Only the project owner can create that record in Firebase Console; the app cannot grant admin access.
- Shop contact shown in the app: আদ্রিতা এন্টারপ্রাইজ / রাজিব হাসান / +8801712386967.

## Firebase setup required before live use

1. Create a new Firebase project named **Adrita Enterprise**.
2. Register Android app ID `com.adritaenterprise.ledger`.
3. Enable Anonymous Authentication and Email/Password Authentication.
4. Create a Cloud Firestore database and publish this folder's `firestore.rules`.
5. In Firebase Authentication, create the shop administrator's email/password user. Sign into the app once with that account, then copy its UID from Authentication > Users.
6. In Firestore, create document `adminUsers/{that UID}` (an empty document is sufficient). Firestore rules prevent app users from creating or changing admin membership.
7. Set Gradle project properties `firebaseApiKey`, `firebaseAppId`, and `firebaseProjectId` for a release build. These are Firebase client configuration values, not service-account secrets.

The APK can compile without Firebase values, but it will show a setup message and will not connect to a backend until the dedicated project is configured. Anonymous customer sessions are device-bound; app-data loss/device replacement requires administrator-assisted recovery.
