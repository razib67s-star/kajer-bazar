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
