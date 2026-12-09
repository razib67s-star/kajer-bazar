# Kajer Bazar — Review Status (2026-12-07)

এই নথি ২০২৬-১২-০৭ তারিখে GitHub ও সংযুক্ত Supabase project-এর read-only পর্যালোচনার ফল। এটি production-readiness certification নয়।

## যাচাইকৃত বর্তমান অবস্থা

- Repository: `razib67s-star/kajer-bazar`, default branch `main`; সর্বশেষ main commit `fa56767790519659047d35c3cd56c913ac2d8acf` (2026-12-06)।
- সর্বশেষ main CI run #629 / run ID `47646016364`: **success**। `clean testDebugUnitTest assembleDebug`, APK signature/package/notification manifest checks এবং Android emulator install + launch—সব ধাপ সফল।
- ওই build-এর artifact: `Kajer-Bazar-Android-APK`, archive size 23,158,904 bytes; artifact expiry 2027-01-04 19:03 UTC। এটি আগের main commit-এর build; নতুন commit হলে নতুন artifact লাগবে।
- Supabase project `Kajer Bazar` (`pdofivhvnofjhozjudji`) এখন API-তে `ACTIVE_HEALTHY`; PostgreSQL 17.12, region `ap-south-1`। এই status মানে project database tools-এর জন্য সক্রিয়; সব app flow বা আগের cached-egress quota সমস্যা স্থায়ীভাবে সমাধান হয়েছে—এমন প্রমাণ নয়।
- Public schema-তে 29টি table দেখা গেছে এবং প্রতিটি তালিকাভুক্ত table-এ RLS enabled। profiles-এ 4 rows, media_posts-এ 7, media_post_likes-এ 13, media_post_comments-এ 2, direct_messages-এ 1, notifications-এ 22, device_push_tokens-এ 12, media_stories-এ 3 rows ছিল। এগুলো শুধু row count; content বা user identity এখানে প্রকাশ করা হয়নি।
- Migration history-তে 59টি migration আছে; jobs/employer lifecycle, worker management, media/social feed, private messaging, notification/FCM, marketplace, profile privacy, story expiry ও friends/followers audience-সংক্রান্ত schema changes অন্তর্ভুক্ত।
- Active Edge Functions: `create-payment-order` (JWT verification on), `delete-account` (on), `register-device-token` (on), `send-push-notification` (off)। Push function source পরীক্ষা করে দেখা হয়েছে: এটি webhook secret যাচাই করে, তারপর server-side credentials ব্যবহার করে FCM পাঠায়। তাই JWT verification off থাকা একা unauthenticated access প্রমাণ করে না; webhook secret validation-ই এর access gate। Secret বা key প্রকাশ করা হয়নি।
- Android package `com.kajerbazar.app`; min SDK 23, target SDK 35। Repository-তে Firebase Android client configuration tracked; service-account/private credentials কখনো source control-এ রাখা যাবে না।

## GitHub-এ খোলা পরিবর্তনসমূহ

বর্তমানে 18টি open PR/issue-like PR entry দেখা গেছে; এর মধ্যে কিছু পুরোনো/স্থগিত। অগ্রাধিকার পাওয়া সাম্প্রতিকগুলো:

- PR #35 — signed media URL cache-কে access-token fingerprint অনুযায়ী আলাদা করা এবং story fetch 100 থেকে 20 করা। GitHub check **success**; PR API-তে mergeable=false দেখিয়েছে, তাই conflict/branch state পরিষ্কার না করে merge করা হয়নি।
- PR #34 ও #33 — feed media egress কমাতে page size/cache পরিবর্তন; PR #35-এর সঙ্গে overlap আছে, একত্রে diff review দরকার।
- PR #32 — follower/following list search।
- PR #26 — media composer-এ image/video selection conflict ঠেকানো এবং feed video autoplay বন্ধ রাখা। Samsung device-এ upload/playback পরীক্ষা এখনো দরকার।
- আরও পুরোনো PR-এ welcome/auth gate, অন্য worker-এর public profile, notification wiring ও community page discovery আছে; merge status ও বর্তমান main-এর সঙ্গে conflict পুনরায় যাচাই করা উচিত।

## Supabase security findings

- Critical severity security findings: **0** (বর্তমান critical-only check-এ)।
- Warning: leaked-password protection disabled।
- Warning: 29টি public-schema `SECURITY DEFINER` function authenticated role থেকে execute করা যায়। Database query-তে এই function-গুলোর `search_path` empty করা দেখা গেছে; anon execute privilege পাওয়া যায়নি। নমুনা function source-এ auth/role/ownership checks আছে—যেমন `admin_list_profiles` ও `admin_update_profile` admin check করে, `apply_to_job` worker role check করে, `get_employer_applications` job ownership check করে।
- Warning: `pg_net` public schema-তে এবং কিছু table/action-এ multiple permissive RLS policies।
- 29টি callable function-এর সম্পূর্ণ authorization/source/grant/caller audit ছাড়া blanket REVOKE বা SECURITY INVOKER migration নিরাপদ নয়। এই review-তে কোনো grant, function, RLS policy, extension, Auth setting, payment setting বা database row পরিবর্তন করা হয়নি।
- Leaked-password protection চালু করা Auth behavior পরিবর্তন করে; owner approval ও test plan ছাড়া এটি পরিবর্তন করা হয়নি।

## বাস্তব ডিভাইস/প্রোভাইডার পরীক্ষার অপেক্ষায়

1. Samsung physical device-এ OTP delivery, rate limit, session refresh/persistence, logout এবং account deletion।
2. Camera/gallery permission, photo/video upload ও playback, single-player behavior, story expiry এবং privacy audience।
3. দুই account দিয়ে messaging, unread/read state এবং বাস্তব FCM push delivery।
4. Admin dashboard/worker management/suspension/account deletion-এর role-based test।
5. Employer approval, job posting/application, completion confirmation/dispute-এর দুই বা ততোধিক account test।
6. Push scheduler/cron trigger, webhook secret configuration এবং FCM runtime logs।
7. Supabase cached-egress quota পুনরায় পরীক্ষা—project ACTIVE_HEALTHY হলেও quota/egress metrics না দেখে restriction সম্পূর্ণ সেরে গেছে বলা যাবে না।

## পরবর্তী নিরাপদ কাজ

1. PR #35-এর mergeability/conflict অবস্থা ঠিক করে PR #33/#34-এর duplicate optimization একত্রে review; token-scoped cache যেন account switch-এ signed URL leak না করে তা unit test করা।
2. Admin SECURITY DEFINER function-গুলো একে একে source, grants, RLS assumptions ও caller দিয়ে audit; targeted tests ও rollback SQL ছাড়া live পরিবর্তন নয়।
3. OTP/session, profile visibility, story expiry, media selection/playback, messaging ও admin-only actions-এর Android test coverage বাড়ানো।
4. Samsung device-এ বাস্তব পরীক্ষা এবং Supabase egress metrics দেখে ফল নথিভুক্ত করা।

**এই review-তে code বা live database-এ কোনো পরিবর্তন করা হয়নি; কেবল বর্তমান অবস্থা যাচাই করা হয়েছে।** সর্বশেষ main CI সফল হলেও এটি production readiness বা সব user journey সফল হওয়ার প্রমাণ নয়।


## অতিরিক্ত যাচাই — ৮ ডিসেম্বর ২০২৬

এই অংশটি ২০২৬-১২-০৮ তারিখে GitHub ও সংযুক্ত Supabase project থেকে পুনরায় যাচাই করা হয়েছে। আগের ৭ ডিসেম্বরের snapshot-এর পরিবর্তে নিচের তথ্যগুলো বর্তমান snapshot হিসেবে ধরতে হবে।

- Supabase project `pdofivhvnofjhozjudji` এখনো `ACTIVE_HEALTHY`; PostgreSQL 17.12, region `ap-south-1`। এটি database connectivity/status নির্দেশ করে, Samsung-এ app flow বা cached-egress quota পুরোপুরি ঠিক হয়েছে—এমন প্রমাণ নয়।
- Public schema-তে বর্তমানে ৩০টি table তালিকাভুক্ত; তালিকাভুক্ত সব ৩০টিতে RLS enabled। বর্তমান row-count snapshot: profiles 4, jobs 0, applications 0, employer_requests 1, media_posts 7, likes 13, comments 2, direct_messages 1, notifications 22, device_push_tokens 12, profile_follows 6, media_stories 3। Row count feature correctness বা ব্যবহারকারীর পরিচয় প্রমাণ করে না।
- GitHub-এর সর্বশেষ workflow run #630 (PR #36, run ID `47814978083`) ৭ ডিসেম্বর সম্পূর্ণ **success**: unit tests, Debug APK build, signature/package/notification manifest check এবং Android emulator install/launch—সব ধাপ সফল। এটি PR branch-এর build; PR এখনো open, তাই এটিকে main-এর নতুন build বলা যাবে না। সর্বশেষ main build এখনো run #629 (৬ ডিসেম্বর)।
- PR #36-এর documentation update branch বর্তমানে mergeable/clean এবং CI successful; এই update-সহ নতুন run শেষ না হওয়া পর্যন্ত merge করা হবে না। PR #35, #34, #33-এ media egress/cache optimization overlap আছে; PR #35 এখন clean/mergeable, PR #34 dirty/conflicting, তাই একাধিক PR একসঙ্গে merge করা নিরাপদ নয়।
- Security Advisor-এর বর্তমান warning snapshot: ২৯টি authenticated-executable `SECURITY DEFINER` function এবং `pg_net` extension public schema-তে। এই বর্তমান snapshot-এ leaked-password protection warning আর ফেরত আসেনি; তবে Auth dashboard setting আলাদাভাবে পরিবর্তন বা end-to-end যাচাই করা হয়নি। কোনো function-এর EXECUTE grant blanketভাবে প্রত্যাহার করা হয়নি।
- Active Edge Functions চারটি: `delete-account`, `send-push-notification`, `register-device-token`, `create-payment-order`। Delete-account source পর্যালোচনায় দেখা যায়: admin account deletion block করে এবং payment-linked account deletion 409 দিয়ে block করে; অন্যদিকে সংশ্লিষ্ট employer jobs/applications/completion requests ও avatar files মুছে ফেলার ধাপ আছে। এই destructive user-initiated path-টি বাস্তব test account ছাড়া চালানো হয়নি; financial/history retention policy নিশ্চিত না করে production use-কে নিরাপদ বলা যাবে না।
- Push function-এর JWT verification off, কিন্তু আগের source review অনুযায়ী আলাদা webhook-secret gate আছে। Secret/key প্রকাশ করা হয়নি; FCM delivery বাস্তব device-এ যাচাই করা হয়নি। Payment function বা live payment settings পরিবর্তন করা হয়নি।
- এই review-তে কোনো database row, migration, RLS policy, function grant, Auth setting, storage object, payment setting বা live Edge Function পরিবর্তন করা হয়নি।

### ৮ ডিসেম্বরের পরবর্তী কাজ

1. PR #36-এর নতুন documentation CI শেষ হলে merge; তারপর PR #35-এর diff/test যাচাই করে #33/#34-এর duplicate media-cache changes একত্রে সিদ্ধান্ত নেওয়া।
2. ২৯টি SECURITY DEFINER function-এর source, grants, search_path, admin/ownership checks এবং Android caller একে একে audit; প্রতিটির negative test ও rollback SQL ছাড়া privilege পরিবর্তন নয়।
3. Delete-account-এর destructive cleanup ও financial retention policy review; বাস্তব account delete না করে emulator/test project-এ dependent-record behavior পরীক্ষা।
4. Samsung A56-এ OTP/SMS provider, session persistence, camera/gallery upload, video playback, two-account messaging ও FCM delivery পরীক্ষা। SMS provider credentials/approval এবং physical device access ছাড়া এসবকে verified বলা যাবে না।
5. Supabase cached-egress metrics/logs আলাদাভাবে পরীক্ষা; `ACTIVE_HEALTHY` একা quota restriction শেষ হওয়ার প্রমাণ নয়।


## অতিরিক্ত যাচাই — ৯ ডিসেম্বর ২০২৬

এই অংশটি ২০২৬-১২-০৯ তারিখে সংযুক্ত GitHub ও Supabase টুল থেকে read-only ভাবে যাচাই করা হয়েছে। এটি production-readiness certification নয়।

- GitHub repository public এবং default branch `main`; repository-তে connected integration-এর read/write permission আছে।
- PR #36-এর documentation branch-এ সর্বশেষ workflow run #631 (run ID `48051735938`, commit `fcafdfcee6ac9b38765530384688acb7bc3ff377`) ৮ ডিসেম্বর ২০২৬-এ **success**। Gradle `clean testDebugUnitTest assembleDebug`, APK signature/package/notification manifest checks, emulator install/launch, artifact preparation এবং upload—সব workflow step সফল। এটি PR branch-এর CI, main branch-এর নতুন build নয়।
- PR #36 এখনও open; documentation-only update merge করা হয়নি। বর্তমান run-এর artifact নতুনভাবে যাচাই করে ডাউনলোড করা হয়নি।
- Supabase project `pdofivhvnofjhozjudji` এখন `ACTIVE_HEALTHY`; PostgreSQL 17.12, region `ap-south-1`।
- Public schema-তে ৩০টি table; তালিকাভুক্ত সবগুলোতে RLS enabled। Migration history-তে ৬৩টি migration দেখা গেছে। Row-count snapshot-এ profiles 4, media_posts 7, likes 13, comments 2, direct_messages 1, notifications 22, device_push_tokens 12, profile_follows 6, media_stories 3; jobs/applications 0। এগুলো শুধু aggregate counts, feature correctness বা user-flow success নয়।
- Current critical-only security issue check: **কোনো critical finding নেই**; health warning-level check-এ কোনো issue ফেরত আসেনি। Security advisor-এ warning আছে: ২৯টি public-schema SECURITY DEFINER function authenticated role থেকে execute করা যায় এবং `pg_net` extension public schema-তে।
- Performance check-এ ৪টি multiple-permissive-policy warning: `applications`, `completion_requests`, `employer_requests`, `jobs`-এর SELECT policy। এগুলো policy consolidation-এর আগে behavior/test review চায়।
- Active Edge Functions: `create-payment-order`, `register-device-token`, `delete-account`, `send-push-notification`; শেষেরটির platform JWT verification off। Source/webhook-secret gate ও runtime delivery আলাদা করে যাচাই না করে এটিকে public-safe বলা যাবে না। এই review-তে কোনো Edge Function বা secret পরিবর্তন করা হয়নি।
- কোনো migration, SQL write, RLS policy, function grant, Auth setting, payment setting, storage object বা user data পরিবর্তন করা হয়নি।

### ৯ ডিসেম্বরের পরবর্তী নিরাপদ কাজ

1. PR #36-এর documentation branch CI success-এর পর diff পুনরায় review করে তারপরই merge বিবেচনা করা।
2. ২৯টি callable SECURITY DEFINER function-কে feature অনুযায়ী source/grant/caller/RLS assumptions ও negative tests দিয়ে একে একে audit; blanket REVOKE/SECURITY INVOKER নয়।
3. চারটি multiple-permissive SELECT policy-র overlap যাচাই করে শুধু প্রমাণিত redundant policy-তে reversible migration ও rollback plan তৈরি করা।
4. Android বাস্তব Samsung device-এ OTP/session, camera/gallery, media playback, story expiry/privacy, two-account messaging/push, admin actions এবং job lifecycle পরীক্ষা করা।
5. Supabase Auth leaked-password protection, OTP deliverability/rate limits, FCM webhook/scheduler এবং cached-egress usage owner-controlled dashboard ও test account দিয়ে যাচাই করা।

**এই অতিরিক্ত review-তে কোনো code/runtime/database/payment configuration পরিবর্তন করা হয়নি; শুধু PR #36-এর documentation branch-এ এই verified snapshot যোগ করা হয়েছে।** CI success emulator-এর basic install/launch যাচাই করে; বাস্তব Samsung device বা সব production user journey সফল প্রমাণ করে না।
