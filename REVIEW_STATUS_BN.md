# Kajer Bazar — Review Status (2026-12-06)

এই নথি ২০২৬-১২-০৬ তারিখে GitHub ও সংযুক্ত Supabase project-এর read-only পর্যালোচনার ফল। এটি production-readiness certification নয়।

## যাচাইকৃত অবস্থা

- Repository: `razib67s-star/kajer-bazar`, default branch `main`; repository accessible and writable by the connected GitHub integration.
- Latest inspected GitHub Actions run: run #626, commit `0b1dda6e68f74c5a60b0903c2b6113f9da2dc00b`, workflow conclusion **success** (2026-12-05 19:03 UTC).
- ওই run-এ Gradle `clean testDebugUnitTest assembleDebug`, APK signature/package/notification manifest checks, এবং Android emulator install + launch ধাপ সফল।
- Artifact `Kajer-Bazar-Android-APK` তৈরি হয়েছে; size 23,158,904 bytes; expiry 2027-01-04 19:03 UTC. Artifact hash (archive digest): `sha256:f2e90e9eb6394eb30053ee48e87c91d374d303650019fb2395b2183920523632`.
- Supabase project `Kajer Bazar` (`pdofivhvnofjhozjudji`) বর্তমানে `ACTIVE_HEALTHY`; database PostgreSQL 17.12, region `ap-south-1`.
- Supabase migration history-তে 59টি migration দেখা গেছে, যার মধ্যে job/employer lifecycle, admin worker management, community media, social feed, private messaging, push notification, marketplace, account suspension, profile privacy, 24-hour stories এবং friends/followers audience-সংক্রান্ত migration আছে।
- Edge Functions তালিকায় active: `send-push-notification` (JWT verification off), `create-payment-order` (on), `register-device-token` (on), `delete-account` (on)। Payment configuration পরিবর্তন করা হয়নি।
- Android Gradle configuration-এ package `com.kajerbazar.app`, min SDK 23, target SDK 35, Firebase Messaging/Crashlytics এবং Media3 dependencies আছে। `app/google-services.json` repository-তে tracked—এটি public Firebase client configuration হতে পারে, কিন্তু ভবিষ্যতে project-specific Firebase configuration বদলালে নিশ্চিত করতে হবে যে ফাইলটি সঠিক project-এর; service-account/private credentials কখনো commit করা যাবে না।

## নিরাপত্তা পর্যালোচনা — পরিবর্তন করা হয়নি

Supabase advisor বর্তমানে অন্তত এই warning দেখায়:

1. Leaked Password Protection disabled.
2. 29টি public-schema SECURITY DEFINER function authenticated role থেকে execute করা যায় (মোট 35টি SECURITY DEFINER function; anon-এর জন্য execute privilege পাওয়া যায়নি)।
3. `pg_net` extension public schema-তে।
4. একই table/action-এ একাধিক permissive RLS policy-র performance warning।

নমুনা SECURITY DEFINER function definition পরীক্ষা করে দেখা হয়েছে যে কয়েকটিতে `SET search_path TO ''` এবং function-body-তে admin/authentication checks আছে। কিন্তু 29টি callable function-এর প্রতিটির business authorization, grants, trigger/RPC caller এবং app compatibility সম্পূর্ণভাবে audit না করে blanket REVOKE/SECURITY INVOKER পরিবর্তন নিরাপদ নয়। এই review-তে কোনো database function, grant, RLS policy, extension, auth setting বা data পরিবর্তন করা হয়নি।

## এখনও অসম্পূর্ণ / বাস্তব পরীক্ষার অপেক্ষায়

- Samsung physical device-এ email OTP, session persistence/refresh, logout এবং account deletion-এর end-to-end verification।
- Camera/gallery permission, image/video upload/playback, single-player/autoplay behavior, story expiry এবং privacy audience-এর বাস্তব device test।
- Two-account messaging, unread/read behavior এবং push notification delivery/device-token lifecycle।
- Admin dashboard/worker management/account deletion-এর role-based end-to-end test; UI-তে সব backend RPC সম্পূর্ণ wired কি না আলাদা করে যাচাই দরকার।
- Job posting/application/employer approval/completion/dispute flows-এর দুই বা ততোধিক test account দিয়ে end-to-end test।
- OTP provider-এর production email deliverability, rate limits এবং session policy।
- Notification scheduler/cron job ও FCM delivery-এর runtime/log verification।
- Supabase leaked-password protection enable করতে Auth configuration owner approval প্রয়োজন; এটি এই read-only review-তে পরিবর্তন করা হয়নি।

## পরবর্তী নিরাপদ কাজ

1. SECURITY DEFINER function-গুলোকে feature অনুযায়ী একে একে source, grants, RLS assumptions ও caller দেখে review; প্রতিটি পরিবর্তনের আগে targeted SQL test এবং rollback plan।
2. Auth leaked-password protection ও public-schema extension warning-এর জন্য আলাদা, অনুমোদিত remediation plan।
3. Android unit/UI test coverage বাড়ানো—OTP/session, feed privacy, media playback exclusivity, story expiry, messaging এবং admin-only actions।
4. Samsung device-এ বাস্তব পরীক্ষা শেষে ফল ও build artifact hash নথিভুক্ত করা।

**এই review-তে code বা live database-এ কোনো পরিবর্তন করা হয়নি।** বর্তমান CI run সফল হলেও তা সব production user-flow বা live provider integration সফল প্রমাণ করে না।
