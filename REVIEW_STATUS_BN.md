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

# Kajer Bazar — Review Status (2026-12-16)

এই addendum ১৬ ডিসেম্বর ২০২৬-এ সংযুক্ত GitHub ও Supabase tools দিয়ে করা যাচাইকৃত পর্যালোচনার ফল। এটি production-readiness certification নয়।

## বর্তমান প্রকল্প অবস্থা

- GitHub repository: `razib67s-star/kajer-bazar`; default branch `main`; repository public এবং সংযুক্ত integration-এর push permission আছে।
- Supabase project `Kajer Bazar` (`pdofivhvnofjhozjudji)): `ACTIVE_HEALTHY`; PostgreSQL 17.12.0; region `ap-south-1`.
- Migration inventory-তে ৭১টি entry পাওয়া গেছে; সর্বশেষ version `20261203205450` (`add_friends_followers_post_audience`)।
- Edge Functions চারটি `ACTIVE`: `delete-account` v19 (JWT on), `register-device-token` v18 (JWT on), `create-payment-order` v19 (JWT on), `send-push-notification` v32 (JWT off)। কোনো function deploy বা configuration পরিবর্তন করা হয়নি।
- Public table inventory-তে RLS-enabled টেবিল দেখা গেছে; এই run-এ policy predicate-এর সম্পূর্ণ correctness বা সব ৩০টি table-এর access matrix পুনরায় পরীক্ষা করা হয়নি।

## GitHub CI — ১৫ ডিসেম্বরের সর্বশেষ যাচাইকৃত run

- PR #37-এর head commit: `cd8d3e90dfc53aeb7d2793aa28946171550182da`।
- GitHub Actions run #637 (run ID `49533283885`), event `pull_request`, conclusion **success**; created ১৫ ডিসেম্বর ২০২৬ 11:50 UTC।
- Artifact `Kajer-Bazar-Android-APK`: 23,158,898 bytes; digest `sha256:13c81c719070b96d0f1c519aadbf41a1c428b91f1d0c2c2c0f747f2c705ef185`; created ১৫ ডিসেম্বর 11:59 UTC; expiry ১৪ জানুয়ারি ২০২৭ 11:59 UTC; এখনও expired নয়।
- এটি Debug APK artifact; Production-signed release নয়। CI run-এর সফলতা emulator/build pipeline-এর নির্দিষ্ট ধাপ প্রমাণ করে, বাস্তব Samsung device, OTP delivery, live FCM delivery বা সব business flow নয়।

[Build #637](https://github.com/razib67s-star/kajer-bazar/actions/runs/49533283885)

## বর্তমান Security findings

Supabase Security Issues check complete এবং এই run-এ পাওয়া warning:

1. Leaked Password Protection disabled — ১টি warning.
2. Authenticated role থেকে callable SECURITY DEFINER functions — ২৯টি warning.
3. `pg_net` public schema-তে — ১টি warning.

২৯টি function-এর সবগুলো এই run-এ পুনরায় source-audit করা হয়নি। তাই blanket REVOKE বা SECURITY INVOKER পরিবর্তন করা হয়নি। Auth setting, extension, grants, RLS policy বা live data পরিবর্তন করা হয়নি।

[Leaked password protection guidance](https://supabase.com/docs/guides/auth/password-security#password-strength-and-leaked-password-protection) · [SECURITY DEFINER linter](https://supabase.com/docs/guides/database/database-linter?lint=0029_authenticated_security_definer_function_executable) · [Extension-in-public linter](https://supabase.com/docs/guides/database/database-linter?lint=0014_extension_in_public)

## Account deletion — source ও FK পুনর্মূল্যায়ন

`delete-account` v19-এর source এবং public schema-র FK inventory পুনরায় দেখা হয়েছে। Functionটি bearer token validate করে, admin account মুছতে দেয় না, payment_orders-এ employer/worker record থাকলে HTTP 409 দেয়। এরপর employer_requests, owned-job completion_requests/applications, user-এর completion_requests/applications এবং `avatars` storage folder পরিষ্কার করে Auth user delete করে।

দুটি FK-র ক্ষেত্রে source-এ সংশ্লিষ্ট reviewer reference আগে NULL করার cleanup দেখা যায়নি:
- `worker_verification_requests.reviewed_by` → `profiles.id`
- `content_reports.reviewed_by` → `profiles.id`

এগুলো সম্ভাব্য RESTRICT/NO ACTION failure path; এই run-এ deletion invoke করে পরীক্ষা করা হয়নি। Reviewer attribution audit history সংরক্ষণ না করে মুছে ফেলা যাবে না। আরও বহু user-linked table এবং media/chat/social storage cleanup-এর পূর্ণ retention policy audit বাকি।

**সিদ্ধান্ত:** production account deletion চালানো বা function deploy করা হয়নি। Disposable test account/staging-এ FK fixture, audit-history policy এবং সব dependent table/storage mapping যাচাই না হওয়া পর্যন্ত এই blocker খোলা থাকবে।

## PR অবস্থা ও চলমান কাজ

- PR #37 এখনও Open, unmerged; head `cd8d3e90dfc53aeb7d2793aa28946171550182da`।
- PR #36-ও Open এবং unmerged।
- PR #35, #34, #33 এবং #32 media egress/cache ও follower-list পরিবর্তনের review প্রয়োজন; এগুলো merge হয়েছে বলে ধরে নেওয়া হয়নি। PR #34/#33-এর mergeability false দেখানো হয়েছে, তাই conflict/status সমাধান ছাড়া merge নয়।
- এই addendum-এ GitHub-এ ডকুমেন্টেশন update ছাড়া কোনো app code বা database change করা হয়নি।

## Blockers / পরবর্তী কাজ

1. Account deletion-এর সব FK, trigger, user-owned records ও Storage bucket mapping audit; disposable test account-এ controlled test ও audit-history retention decision।
2. ২৯টি SECURITY DEFINER function-এর body, grants, role guard এবং Android caller function-by-function audit; targeted regression test ছাড়া permission change নয়।
3. OTP provider credentials/deliverability, session refresh/logout এবং rate-limit verification — provider configuration/approval প্রয়োজন।
4. FCM notification, scheduler execution, two-account messaging ও job/employer/worker/admin flow — runtime logs এবং বাস্তব test accounts প্রয়োজন।
5. Camera/gallery/video/story privacy এবং autoplay behavior — Samsung A56 physical test প্রয়োজন।
6. Leaked Password Protection enable করতে project owner-এর Auth configuration approval প্রয়োজন; payment settings অপরিবর্তিত রাখতে হবে।

**এই review-তে কোনো live database, payment setting, Auth setting, Edge Function বা user data পরিবর্তন করা হয়নি।**

---

# Kajer Bazar — Review Status (2026-12-18)

এই addendum ১৮ ডিসেম্বর ২০২৬-এ GitHub ও সংযুক্ত Supabase project থেকে পুনরায় যাচাই করা তথ্য নথিভুক্ত করে। এটি production-readiness certification নয়।

## যাচাইকৃত বর্তমান অবস্থা

- Supabase project `Kajer Bazar` (`pdofivhvnofjhozjudji`) `ACTIVE_HEALTHY`; PostgreSQL 17.12.0; region `ap-south-1`।
- Migration inventory-তে ৭১টি migration entry; সর্বশেষ `20261203205450 add_friends_followers_post_audience`।
- `public` schema-র তালিকাভুক্ত সব টেবিলে RLS enabled দেখা গেছে; এটি policy-by-policy authorization correctness প্রমাণ করে না।
- Edge Function inventory: `create-payment-order` v19, `delete-account` v19, `register-device-token` v18 এবং `send-push-notification` v32 — সবগুলো ACTIVE। Push dispatcher-এর `verify_jwt=false`; source-এ আলাদা webhook-secret validation দেখা গেছে। Secret value এই নথিতে রাখা হয়নি।
- Scheduler-এ একটি active cron job আছে: প্রতি ১৫ মিনিটে overdue employer completion request-কে admin review-তে পাঠানোর job। এটি schedule metadata যাচাই; বাস্তব execution ও ফলাফল আলাদা করে runtime logs দিয়ে পরীক্ষা করা বাকি।

## Android CI ও artifact

- PR #37 head: `866f829992c5871f5c5120c52a11087797193217`।
- GitHub Actions run #638 (ID `49792110362`), ১৬ ডিসেম্বর ২০২৬ 12:03 UTC-তে completed, conclusion **success**।
- Unit-test/build task, APK signature/package/notification component checks, emulator install/launch, artifact preparation ও upload — সব job step success।
- Artifact `Kajer-Bazar-Android-APK`: 23,158,902 bytes; digest `sha256:f03dce3c0c7929f1a2d9970d481429d40e86873549e002a9f58c0180dc6735bb`; expiry ১৫ জানুয়ারি ২০২৭ 12:12:50 UTC। এটি Debug APK, production-signed release নয়।
- [Build #638 ও Artifact](https://github.com/razib67s-star/kajer-bazar/actions/runs/49792110362)

## Security advisory — ১৮ ডিসেম্বরের live advisor snapshot

- `pg_net` extension public schema-তে: ১টি warning।
- Authenticated role-এর জন্য executable SECURITY DEFINER function: ২৯টি warning।
- Leaked Password Protection disabled: ১টি warning।
- কোনো blanket REVOKE, SECURITY INVOKER conversion, extension move বা Auth setting change করা হয়নি।

Function source-এর সীমিত spot-check-এ `admin_list_profiles`-এ authenticated user এবং admin guard; `admin_review_job`-এ admin guard ও NULL decision rejection; `apply_to_job`-এ worker-role guard; `get_employer_applications`-এ job-owner guard পাওয়া গেছে। এই চারটি পর্যালোচনা ২৯টি function-এর পূর্ণ audit নয়; grants, overloads ও সব caller-এর access matrix এখনও পরীক্ষা করতে হবে।

## Account deletion, notification ও blockers

- `delete-account` function ACTIVE/JWT-protected; এই review-তে deletion invoke করা হয়নি। Reviewer attribution FK, user-owned dependent rows, chat/media/storage retention এবং audit history-এর পূর্ণ test ছাড়া production deletion flow নিরাপদ বলা যাবে না।
- Device-token registration function bearer session থেকে `auth.getUser()` যাচাই করে এবং token-কে authenticated user ID-তে bind করে। এটি source inspection, বাস্তব FCM delivery test নয়।
- Push dispatcher webhook secret এবং Firebase service-account configuration চায়; credentials/provider runtime ছাড়া end-to-end push test করা হয়নি।
- OTP/SMS provider configuration ও delivery, session refresh/logout real-device behavior, দুই অ্যাকাউন্টে messaging, job/employer/worker/admin end-to-end flow, camera/gallery/video/story privacy ও autoplay — বাস্তব provider/test accounts এবং Samsung A56 পরীক্ষা প্রয়োজন।
- Leaked Password Protection চালু করা project-owner Auth configuration action; এই review-তে তা পরিবর্তন করা হয়নি।
- Payment settings অপরিবর্তিত রাখা হয়েছে; কোনো payment order তৈরি বা live payment flow পরীক্ষা করা হয়নি।

## PR ও পরিবর্তনের সীমা

- PR #37 এখনও Open এবং unmerged; এটি review-status documentation পরিবর্তন বহন করে। [PR #37](https://github.com/razib67s-star/kajer-bazar/pull/37)
- এই addendum শুধু ওই PR branch-এর `REVIEW_STATUS_BN.md`-এ যোগ করা হয়েছে; `main` branch-এ merge করা হয়নি।
- কোনো Android app source, migration, RLS policy, live data, Auth/payment setting বা Edge Function পরিবর্তন করা হয়নি।


# Kajer Bazar — Review Status (2026-12-19)

এই addendum ১৯ ডিসেম্বর ২০২৬-এ GitHub ও Supabase connected project থেকে পুনরায় যাচাই করা হয়েছে। এটি production-readiness certification নয়।

## GitHub ও Android CI

- PR #37 এখনও Open ও unmerged; branch `review/status-2026-12-11`; এই PR-এ শুধু review documentation update রয়েছে।
- মূল `main` branch commit: `fa56767790519659047d35c3cd56c913ac2d8acf`; branch protection সক্রিয় নয়।
- PR head commit `879129595dd8089a664e6f8db7120ae2c8615ac8`-এর Actions run #639 (ID `50283526751`) ১৮ ডিসেম্বর ২০২৬-এ completed, conclusion **success**। Build/unit-test tasks, APK signature/package/notification checks, emulator install/launch, artifact preparation/upload এবং emulator-result enforcement — সব step success।
- এই run-এর APK Artifact আগের #638-এর চেয়ে নতুন; #639 run artifact metadata আলাদাভাবে খোলা হয়নি, তাই #638-এর APK digest/expiry-কে #639-এর artifact বলে দাবি করা হচ্ছে না।
- [Actions run #639](https://github.com/razib67s-star/kajer-bazar/actions/runs/50283526751)

## Supabase live snapshot

- Project `Kajer Bazar` (`pdofivhvnofjhozjudji`) এখনও `ACTIVE_HEALTHY`; PostgreSQL 17.12.0; region `ap-south-1`।
- Migration inventory-তে ৭১টি migration entry দেখা গেছে; সর্বশেষ `20261203205450 add_friends_followers_post_audience`।
- তালিকাভুক্ত public tables-এ RLS enabled দেখা গেছে; policy-level access correctness আলাদা করে audit করতে হবে।
- Edge Functions: `register-device-token` v18 (JWT verify true), `delete-account` v19 (JWT verify true), `send-push-notification` v32 (JWT verify false; source-এ পৃথক webhook-secret check), `create-payment-order` v19 (JWT verify true); সবগুলো ACTIVE। কোনো function deploy/পরিবর্তন করা হয়নি।

## Security findings ও source review

- বর্তমান Supabase Security Issues snapshot: ২৯টি authenticated-executable SECURITY DEFINER function warning, ১টি public schema-তে `pg_net` extension warning, ১টি Leaked Password Protection disabled warning। এগুলো live findings; কোনো permission বা Auth setting পরিবর্তন করা হয়নি।
- `delete-account` v19 source review-এ দেখা যায়: Bearer token দিয়ে `auth.getUser()` validation, admin account deletion block, payment_orders থাকলে HTTP 409, তারপর user-linked requests/jobs/applications/completion records ও avatar files cleanup এবং শেষে Auth user deletion। এই কাজগুলো একাধিক ধাপে হয়; database/storage/auth জুড়ে একক transaction নয়। মাঝপথে ব্যর্থ হলে partial cleanup হতে পারে।
- Source-এ `employer_requests.reviewed_by` এবং `app_settings.updated_by` NULL করা আছে; কিন্তু schema inventory-তে `worker_verification_requests.reviewed_by` এবং `content_reports.reviewed_by`-এর profile FK-ও পাওয়া গেছে। এই দুই reviewer FK delete path-এ source-এ NULL/retention handling দেখা যায়নি। এটি সম্ভাব্য deletion blocker; production deletion চালিয়ে পরীক্ষা করা হয়নি।
- একই schema inventory-তে profiles-এর সঙ্গে jobs, applications, completion_requests, saved_jobs, direct_messages, saved_workers, support_tickets, follows, notifications, content_reports, worker_verification_requests, job_alerts, job_reviews এবং marketplace_products-এর FK সম্পর্ক দেখা গেছে। সবগুলো delete flow-তে কীভাবে retain/anonymize/cascade হয়, পূর্ণ audit বাকি।
- `send-push-notification` source-এ webhook secret validation এবং Firebase service-account token flow দেখা গেছে; secret value নথিভুক্ত করা হয়নি। বাস্তব FCM delivery পরীক্ষা করা হয়নি।

## Blockers / পরবর্তী কাজ

1. Account deletion-এর সব FK, triggers, user-linked tables এবং Storage buckets-এর retention/anonymization policy audit; disposable test account-এ controlled test ছাড়া production deletion নয়। Function-এর multi-step cleanup partial-failure recovery-ও design করতে হবে।
2. ২৯টি SECURITY DEFINER function-এর complete source, overloads, EXECUTE grants, auth/admin/ownership guards এবং Android callers audit; regression coverage ছাড়া blanket REVOKE বা INVOKER conversion নয়।
3. Leaked Password Protection চালু করতে project owner-এর Auth configuration action প্রয়োজন।
4. OTP/SMS provider credentials ও approval, FCM secrets, runtime logs এবং বাস্তব test accounts ছাড়া end-to-end OTP/push/session/messaging পরীক্ষা সম্ভব নয়।
5. Camera/gallery/video/story privacy, autoplay ও notification behavior-এর জন্য Samsung A56 physical-device test প্রয়োজন।
6. Payment settings অপরিবর্তিত থাকবে; কোনো live payment action বা database record mutation এই review-তে করা হয়নি।

## এই review-তে পরিবর্তন

- শুধু এই PR branch-এর `REVIEW_STATUS_BN.md`-এ এই ১৯ ডিসেম্বরের addendum যোগ করা হয়েছে।
- Supabase-এ কেবল read-only inspection হয়েছে; কোনো SQL write, migration, data deletion, RLS/grant change, Auth/payment setting change বা Edge Function deployment হয়নি।
- Android code পরিবর্তন করা হয়নি; CI ফলাফল #639-এর existing run থেকে যাচাই করা হয়েছে।
