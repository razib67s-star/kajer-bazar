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


---

# Kajer Bazar — Review Status (2026-12-11)

এই অংশটি ২০২৬-১২-১১ তারিখে connected GitHub ও Supabase tools দিয়ে পুনরায় যাচাই করা হয়েছে। এটি production-readiness certification নয়।

## বর্তমান যাচাইকৃত অবস্থা

- Supabase project `Kajer Bazar` (`pdofivhvnofjhozjudji`) status: `ACTIVE_HEALTHY`; PostgreSQL 17.12.0; region `ap-south-1`.
- Migration history-তে ৬৭টি migration entry পাওয়া গেছে (সর্বশেষ version `20261203205450`, `add_friends_followers_post_audience`)।
- চারটি Edge Function `ACTIVE`: `send-push-notification` (verify_jwt=false), `create-payment-order` (true), `delete-account` (true), `register-device-token` (true)। কোনো function setting পরিবর্তন করা হয়নি।
- Scheduler/cron catalog-এ একটি active job পাওয়া গেছে: প্রতি ১৫ মিনিটে overdue employer completion response-গুলো admin review-তে পাঠায়। এটি cron configuration-এ দেখা গেছে; বাস্তব end-to-end execution/delivery আলাদাভাবে যাচাই হয়নি।
- Supabase issue checks security/performance/health — তিনটিই complete।

## বর্তমান Security findings

- Leaked Password Protection disabled: ১টি warning.
- Authenticated role থেকে execute করা যায় এমন SECURITY DEFINER function: ২৯টি warning.
- `pg_net` public schema-তে: ১টি warning.
- চারটি table-এ authenticated SELECT-এর multiple permissive policy warning: `applications`, `completion_requests`, `employer_requests`, `jobs`.

Read-only source inspection-এ SECURITY DEFINER function-গুলোর মধ্যে `SET search_path TO ''` এবং কয়েকটি admin RPC-তে `auth.uid()`/admin guard পাওয়া গেছে। উদাহরণস্বরূপ admin listing ও approval functions-এ admin check আছে; `apply_to_job` worker-role check করে; `get_employer_applications` job ownership যাচাই করে। তবে সব ২৯টি function-এর সম্পূর্ণ authorization, grant, trigger এবং client-call compatibility audit শেষ হয়নি। তাই কোনো EXECUTE grant revoke বা function mode পরিবর্তন করা হয়নি।

## Android / GitHub

- Android Gradle config: package `com.kajerbazar.app`, minSdk 23, targetSdk 35, versionName `1.4`, versionCode `5`; Firebase Messaging/Crashlytics এবং Media3 dependencies configured.
- Latest commit search result: `fa56767790519659047d35c3cd56c913ac2d8acf` (৬ ডিসেম্বর ২০২৬)।
- ওই commit-এর push workflow run #629: conclusion `success`। এই run-এর বাইরে ১১ ডিসেম্বরের নতুন build result এই review-তে নিশ্চিত করা হয়নি।
- Repository-র current review document main branch-এ ৬ ডিসেম্বর তারিখের ছিল; এই ১১ ডিসেম্বরের addendum আলাদা review branch/PR-এ প্রস্তাব করা হচ্ছে।

## এই review-তে পরিবর্তন ও পরীক্ষা

- Database, migration, RLS policy, Auth setting, Edge Function, payment setting বা user data পরিবর্তন করা হয়নি।
- Read-only SQL দিয়ে SECURITY DEFINER function definition/settings এবং active cron job দেখা হয়েছে।
- GitHub commit history, Android Gradle configuration এবং Supabase project/migration/function/security status দেখা হয়েছে।
- নতুন Android test বা physical-device test চালানো হয়নি।

## Blockers / পরবর্তী পদক্ষেপ

1. বাকি SECURITY DEFINER functions-এর source, execute grants, triggers এবং Android call sites role-by-role audit; প্রতিটি সম্ভাব্য change-এর আগে targeted tests এবং rollback SQL.
2. Leaked Password Protection চালু করার আগে Auth owner approval/configuration window.
3. `pg_net` schema move এবং RLS policy consolidation-এর আগে dependency/call-site analysis ও staging verification.
4. Admin dashboard/worker management/account deletion, job/employer/worker flows, messaging, OTP/session, media/camera/video/social feed এবং FCM delivery Samsung physical device-এ যাচাই।
5. Active cron job-এর execution logs ও FCM provider delivery বাস্তবে পরীক্ষা।

**এই addendum-এ কোনো live production configuration বা data পরিবর্তন করা হয়নি।**


---

# Kajer Bazar — Review Status (2026-12-12)

এই অংশটি ২০২৬-১২-১২ তারিখে connected GitHub ও Supabase tools দিয়ে যাচাই করা হয়েছে। এটি production-readiness certification নয়।

## যাচাইকৃত অবস্থা

- Supabase project: ACTIVE_HEALTHY; PostgreSQL 17.12; ap-south-1.
- Migration history: 71 entries; সর্বশেষ 20261203205450 (add_friends_followers_post_audience).
- Public schema-র ৩০টি table-এর RLS অবস্থা আগের review-তে enabled ছিল; আজকের সংক্ষিপ্ত table inventory পুনরায় column/policy audit করেনি।
- চারটি Edge Function ACTIVE: delete-account (JWT on), register-device-token (on), create-payment-order (on), send-push-notification (off; function body-তে webhook secret যাচাই আছে)। কোনো function setting পরিবর্তন করা হয়নি।
- Security/performance/health checks complete। Security warning: leaked password protection disabled (১), authenticated-executable SECURITY DEFINER functions (২৯), public schema-তে pg_net (১)। Performance warning: চারটি table-এ overlapping permissive SELECT policies।

## GitHub CI

- ১১ ডিসেম্বরের review commit: 54976cb1e31889de29f5cb3ce596b013cc4cd760.
- ওই commit-এর pull_request workflow run #633 (run ID 48771492065) সফল। Gradle unit-test/build task, APK signature/package/notification component checks, emulator install/launch এবং artifact upload ধাপগুলো success।
- Artifact: Kajer-Bazar-Android-APK, 23,158,898 bytes; archive SHA-256 c9489872dfd0772468b36b7fcf5a7f49cf1e2a5aedff38ffe5e35906a9f4ef43; expiry 2027-01-10 11:25 UTC. এটি debug APK artifact, production-signed release নয়।

## Code inspection ও সীমাবদ্ধতা

- Android Gradle config: com.kajerbazar.app, minSdk 23, targetSdk 35, version 1.4 (5); Firebase Messaging/Crashlytics ও Media3 dependencies configured.
- delete-account Edge Function source read-only পর্যালোচনা করা হয়েছে। এটি JWT থেকে user যাচাই করে, admin account deletion আটকায় এবং payment_orders যুক্ত থাকলে 409 দিয়ে থামে। তবে function-টি employer requests, employer-owned jobs, associated completion requests/applications এবং avatar files delete করে; তাই বাস্তব ব্যবহার, retention/legal policy ও referential completeness পরীক্ষা ছাড়া এটি production-এ চালিয়ে account deletion পরীক্ষা করা উচিত নয়। আজ function invoke বা deploy করা হয়নি।
- send-push-notification-এ JWT verification off, কিন্তু request-এ x-push-webhook-secret এবং database RPC থেকে প্রত্যাশিত secret মিলিয়ে দেখে। Secret বা key value প্রকাশ করা হয়নি; function setting/body পরিবর্তন করা হয়নি।
- আজ কোনো database, user data, RLS policy, Auth setting, Edge Function, payment setting বা source feature পরিবর্তন করা হয়নি। 

## Blockers / পরবর্তী পদক্ষেপ

1. SECURITY DEFINER function-গুলোর বাকি source, EXECUTE grants, triggers এবং Android call sites role-by-role audit; এখনো কোনো blanket revoke নিরাপদ নয়।
2. delete-account flow-এর retention, cascade/foreign-key, storage coverage ও client confirmation যাচাই করে staging/test account-এ end-to-end test; payment-linked account handling অপরিবর্তিত রাখতে হবে।
3. OTP provider configuration, বাস্তব SMS/email delivery, session refresh/logout, FCM delivery এবং notification tap-এর জন্য provider configuration ও Samsung A56 প্রয়োজন।
4. দুই অ্যাকাউন্টে admin/worker/job/employer/messaging/media/social privacy flow পরীক্ষা বাকি।
5. Leaked Password Protection, pg_net schema warning এবং RLS policy consolidation-এর জন্য আলাদা staging validation/owner approval প্রয়োজন।

**এই review-তে কোনো live database বা production setting পরিবর্তন করা হয়নি।**

---

# Kajer Bazar — Review Status (2026-12-13)

এই অংশটি ২০২৬-১২-১৩ তারিখে সংযুক্ত Supabase ও GitHub tools দিয়ে পুনরায় যাচাই করা হয়েছে। এটি production-readiness certification নয়।

## বর্তমান backend অবস্থা

- Supabase project `Kajer Bazar` (`pdofivhvnofjhozjudji`) status: `ACTIVE_HEALTHY`; PostgreSQL 17.12.0; region `ap-south-1`.
- Migration history: ৭১টি entry; সর্বশেষ version `20261203205450` (`add_friends_followers_post_audience`).
- Public schema-তে ৩০টি table পাওয়া গেছে; সংক্ষিপ্ত inventory-তে সব ৩০টির `rls_enabled=true`. এটি policy-গুলোর সম্পূর্ণ correctness audit নয়।
- Edge Function inventory আগের যাচাইয়ে চারটি active function ছিল; আজ function source/config পুনরায় পরিবর্তন বা deploy করা হয়নি।
- Health advisor: কোনো finding ফেরত দেয়নি।

## বর্তমান security/performance findings

- Leaked Password Protection disabled: ১টি security warning.
- Authenticated role থেকে execute করা যায় এমন SECURITY DEFINER function: ২৯টি warning.
- `pg_net` public schema-তে: ১টি warning.
- Multiple permissive SELECT policy: ৪টি table-এ warning — `applications`, `completion_requests`, `employer_requests`, `jobs`.
- Performance advisor আরও ১২টি unused-index INFO finding দিয়েছে। শুধু unused দেখেই index drop করা হয়নি; workload/constraint/deployment history যাচাই প্রয়োজন।

কোনো grant, function, RLS policy, extension, Auth setting বা live data পরিবর্তন করা হয়নি। কারণ এই পরিবর্তনগুলো Android caller ও role-based feature ভেঙে দিতে পারে; আগে সম্পূর্ণ function-by-function audit ও regression test দরকার।

## GitHub Actions — নতুন যাচাইকৃত Build

- Review commit: `78d6b558de8cd415cae0065f6c79f22f1fa30588`.
- Pull-request workflow run #634 (run ID `48971092671`) — conclusion: **success**.
- ১১টি প্রধান workflow step সফল: Gradle unit-test/build tasks ও APK build, signature/package/notification component checks, Android emulator install/launch, artifact preparation/upload এবং emulator-result enforcement.
- Artifact: `Kajer-Bazar-Android-APK`, ২৩,১৫৮,৮৯৮ bytes; archive digest `sha256:510af247dfd0772468b36b7fcf5a7f49cf1e2a5aedff38ffe5e35906a9f4ef43`; expiry ২০২৭-০১-১১ ১২:০৪ UTC.
- এটি debug APK artifact; production-signed release নয়। CI emulator launch বাস্তব Samsung A56, OTP provider বা FCM delivery প্রমাণ করে না।

## এই review-তে পরিবর্তন

- এই addendum review branch-এ যোগ করা হচ্ছে; `main` branch বা live Supabase পরিবর্তন করা হয়নি।
- নতুন migration, SQL write, Edge Function deploy, Auth/payment setting change বা user-data mutation হয়নি।
- Build #634-এর job steps ও artifact metadata সরাসরি GitHub থেকে যাচাই করা হয়েছে।

## Blockers / পরবর্তী কাজ

1. ২৯টি SECURITY DEFINER function-এর source, grants, auth/role guard, trigger ও Android call-site একে একে audit; targeted tests ছাড়া permission change নয়।
2. Leaked Password Protection enable করতে project owner-এর Auth configuration approval/window প্রয়োজন।
3. `pg_net` schema relocation-এর আগে extension dependency ও Supabase-managed usage যাচাই।
4. চারটি overlapping RLS SELECT policy-এর semantics বজায় রেখে consolidation কেবল staging/regression test-এর পর।
5. ১২টি unused-index INFO finding workload-aware review; কোনো index drop নয়।
6. Samsung A56-এ OTP/session refresh/logout, two-account job/employer/worker, admin management, account deletion retention, messaging, camera/gallery/video/story privacy এবং FCM delivery পরীক্ষা বাকি।
7. Scheduler-এর catalog/config থাকলেই delivery প্রমাণ হয় না; execution logs ও notification recipient device-এ end-to-end verification প্রয়োজন।

**এই review-তে কোনো live database, payment configuration বা user data পরিবর্তন করা হয়নি।**