# কাজের বাজার — Android App

বাংলাদেশজুড়ে কর্মী ও কাজদাতাদের সংযুক্ত করার বাংলা কাজের মার্কেটপ্লেস।

## ব্যবসায়িক নিয়ম
- বাজার: বাংলাদেশ, জেলা/উপজেলা ভিত্তিক
- ব্যবহারকারী: কর্মী ও কাজদাতা
- কমিশন: কর্মীর agreed wage-এর অতিরিক্ত ১০% কাজদাতা দেবেন
- উদাহরণ: কর্মীর মজুরি ৳১,০০০ হলে কাজদাতা মোট ৳১,১০০ দেবেন; কর্মী পুরো ৳১,০০০ পাবেন
- ভাষা: বাংলা

## বর্তমান বাস্তবায়ন
- Supabase schema, RLS এবং secure job lifecycle RPCs প্রয়োগ করা হয়েছে।
- Android-এ email/password signup-login এবং optional Bangladesh phone OTP request/verify flow যোগ করা হয়েছে।
- Public job feed, authenticated profile, worker application, employer verification request, moderated job posting এবং admin review UI যুক্ত আছে।
- Database API grants ও profile-role escalation protection migration প্রয়োগ করা হয়েছে।
- Payment foundation এবং sandbox order function আছে; live payment নেই।
- GitHub Actions-এ unit test, APK signature/package check এবং Android emulator install/launch check সফল হয়েছে (combined-auth build).
- OTP/SMS provider, admin dashboard UI, scheduler, notification, document verification, session persistence এবং production release এখনও অসম্পূর্ণ।

## নতুন ফিচার
- Facebook-এর মতো আলাদা কমিউনিটি পেজ: পেজ তৈরি, নাম/বিভাগ/পরিচিতি, পেজ ফলো, অনুসারী সংখ্যা, পেজ থেকে টেক্সট পোস্ট এবং পেজের পোস্ট দেখা।
- পেজ সিস্টেমের Supabase schema, RLS policies ও Android screen যুক্ত হয়েছে; live database migration প্রয়োগ ও যাচাই করা হয়েছে।
- কর্মীরা প্রকাশিত কাজ নিজের তালিকায় সংরক্ষণ করতে পারবেন; সংরক্ষিত কাজ শুধু নিজের অ্যাকাউন্টেই দেখা যাবে।
- কাজ খোঁজার সময় নাম/বর্ণনা, জেলা, উপজেলা ও কাজের বিভাগ দিয়ে ফিল্টার করা যায়।
- সংরক্ষিত কাজের তালিকা অ্যাকাউন্টের সঙ্গে সার্ভারে থাকবে, তাই অন্য ডিভাইসে একই অ্যাকাউন্টে লগইন করলেও পাওয়া যাবে।
- ক্যামেরা/গ্যালারি থেকে ছবি ও ভিডিও পোস্ট এবং ভিডিও ফিডের প্রাথমিক ব্যবস্থা যুক্ত হয়েছে।
- Admin content report queue, support ticket queue এবং suspended account-এর database write restriction কোড/মাইগ্রেশনে যুক্ত হয়েছে; পূর্ণ end-to-end পরীক্ষা বাকি।

## Build
GitHub Actions-এর **Build Kajer Bazar APK** workflow debug APK তৈরি ও emulator test করে। সফল run-এর artifact-ই ব্যবহার করুন। Debug APK production release নয়।

## এখনো অসম্পূর্ণ
- Supabase SMS provider configuration ও বাস্তব OTP end-to-end test।
- Android Keystore-এ refresh token encryption, app start-এ session refresh এবং logout-এ server sign-out/local clear code যোগ হয়েছে; emulator instrumentation verification pending।
- Encrypted session persistence/refresh-এর real-device edge-case test, full admin dashboard এবং overdue-completion scheduler।
- Release signing, real-device test, privacy/terms ও production readiness review।
- FCM push notification-এর বাস্তব ডিভাইসে delivery পরীক্ষা; migration বা code থাকা মানেই delivery সফল নয়।

## অফিসিয়াল যোগাযোগ
- **সহায়তা ও গোপনীয়তা:** kajerbazar163@gmail.com
- **গোপনীয়তা নীতির খসড়া:** [PRIVACY_POLICY_BN.md](PRIVACY_POLICY_BN.md)

## ক্যামেরা ও ভিডিও ফিচার
- অ্যাপের নিচের **ভিডিও** ট্যাবে সরাসরি ক্যামেরা দিয়ে ছবি তোলা, গ্যালারি থেকে ছবি/ভিডিও নির্বাচন এবং কমিউনিটি ফিডে পোস্ট করা যায়।
- ছবি/ভিডিও Supabase Storage-এর `community-media` bucket-এ যায়; পোস্ট টেবিল ও Storage-এ RLS দিয়ে ব্যবহারকারীভিত্তিক আপলোড নিয়ন্ত্রণ আছে।
- ভিডিও ফিডে প্রকাশিত ছবি ও ভিডিও দেখা যায়। সর্বোচ্চ ফাইল আকার ৫০ MB; ভিডিও ফরম্যাট MP4, MOV ও 3GP।
- লাইভ ভিডিও কল আপাতত Jitsi Meet-এর আলাদা রুম ব্রাউজারে খোলে; এটি অ্যাপের ভিতরে বিল্ট-ইন WebRTC নয় এবং অপর পক্ষকে একই রুম লিংক পাঠাতে হয়।
- নতুন media screen-এর Android build ও বাস্তব ডিভাইস পরীক্ষা CI-তে যাচাই করতে হবে।

## Security
- Play Protect বা Android security feature বন্ধ করে install করবেন না।
- Publishable key ছাড়া কোনো secret Android app-এ রাখবেন না।
- SMS/payment secrets শুধু provider/Supabase secret manager-এ থাকবে।
- Production চালুর আগে security, legal, privacy, moderation ও payment review আবশ্যক।

বিস্তারিত: [BACKEND_SETUP_BN.md](BACKEND_SETUP_BN.md), [PAYMENTS_SETUP_BN.md](PAYMENTS_SETUP_BN.md), [ROADMAP_BN.md](ROADMAP_BN.md)।


## সাম্প্রতিক পর্যালোচনা — ১ ডিসেম্বর ২০২৬
- অ্যাকাউন্ট সেটিংসে সাইন-ইন অবস্থায় পাসওয়ার্ড পরিবর্তনের UI/ফ্লো যুক্ত হয়েছে; বাস্তব ব্যবহারকারী দিয়ে end-to-end পরীক্ষা এখনো করতে হবে।
- ফোন OTP স্ক্রিনে SMS পুনরায় পাঠানোর অ্যাকশন যুক্ত হয়েছে; SMS provider configuration ও বাস্তব ডেলিভারি এখনো বাহ্যিকভাবে যাচাই করা হয়নি।
- নিউজ ফিডে সার্চ, খালি/ফলাফল-না-পাওয়া অবস্থা, refresh ব্যর্থ হলে আগের পোস্ট ধরে রাখা এবং কোনো একটি মিডিয়া URL ব্যর্থ হলেও পোস্ট দৃশ্যমান রাখার উন্নয়ন যুক্ত হয়েছে।
- পোস্ট প্রকাশের আগে Facebook-ধাঁচের মিডিয়া প্রিভিউ যুক্ত হয়েছে; বাস্তব ক্যামেরা/গ্যালারি ও বিভিন্ন ডিভাইসে পরীক্ষা বাকি।
- Messenger inbox-এ All/Unread filter, empty state এবং private image URL refresh/polling-এর নির্ভরযোগ্যতা উন্নত করার কোড যুক্ত হয়েছে; দুই অ্যাকাউন্টে বাস্তব মেসেজ আদান-প্রদান পরীক্ষা বাকি।
- Supabase `media_stories.user_id` foreign key-এর জন্য `media_stories_user_id_idx` index যোগ করা হয়েছে। Database migration সফলভাবে প্রয়োগ ও index উপস্থিতি SQL দিয়ে যাচাই করা হয়েছে। একই SQL `supabase/migrations/20261201175000_index_media_stories_user_id.sql`-এ সংরক্ষিত।
- এই পর্যালোচনায় নতুন Android CI run-এর ফল পাওয়া যায়নি; তাই নতুন APK build/emulator test সফল বলা হচ্ছে না।


## সাম্প্রতিক পর্যালোচনা — ২ ডিসেম্বর ২০২৬
- সর্বশেষ GitHub commit-এ নিউজ ফিড/প্রোফাইল ভিডিওর একাধিক player একসাথে চলা ঠেকাতে single-active-player নিয়ন্ত্রণ এবং feed autoplay আচরণ সংশোধনের পরিবর্তন আছে: `b0550fe63bc8615d3f67590f490f4ce264a87e17`। কোড পরিবর্তন GitHub-এ আছে; এই পর্যালোচনায় নতুন CI run বা Samsung ডিভাইসে ফলাফল যাচাই করা হয়নি।
- একই দিনের media playback ও caption-সহ video publishing উন্নয়ন Media3 playback এবং staged upload ব্যবহার করেছে; signed Supabase media URL resolution-ও সংশোধিত হয়েছে। এগুলো বাস্তব ডিভাইসে ছবি/ভিডিও আপলোড, visibility এবং playback দিয়ে পুনরায় পরীক্ষা করতে হবে।
- Admin review RPC-গুলোতে null decision প্রত্যাখ্যান এবং content report update validation-এর সাম্প্রতিক পরিবর্তন আছে। এগুলো নিরাপত্তা/ইনপুট যাচাইয়ের উন্নয়ন; admin account দিয়ে end-to-end পরীক্ষা এখনো প্রয়োজন।
- Supabase project সক্রিয়। Public schema-র ৩০টি টেবিলের সবগুলোর RLS enabled হিসেবে দেখা গেছে। তালিকাভুক্ত টেবিলের row count-এ jobs ০, applications ০, media_posts ১১, notifications ২০, device_push_tokens ৯ এবং media_stories ২। Row count একা feature correctness প্রমাণ করে না।
- Security Advisor: ২৯টি authenticated SECURITY DEFINER function warning এবং public schema-তে pg_net extension warning। Leaked Password Protection warning এই snapshot-এ নেই। Function-গুলোর authorization যাচাই ছাড়া execute privilege পরিবর্তন করা হয়নি।
- Performance Advisor: ৪টি multiple permissive RLS policy warning এবং ১৩টি unused-index INFO। Unused index-গুলো ব্যবহার পরিসংখ্যান/বাস্তব query pattern যাচাই ছাড়া সরানো হয়নি। Health Advisor-এ কোনো lint পাওয়া যায়নি।
- Firebase Messaging Service code-এ token refresh-এর পর push token re-registration এবং notification preference/permission handling আছে। বাস্তব FCM delivery, notification tap deep-link এবং token rotation এখনো ডিভাইসে যাচাই করতে হবে।
- Blocker: SMS OTP provider credentials/configuration, Firebase delivery verification, physical Samsung A56 test এবং production release signing/নীতিমালা review। Live payment অপরিবর্তিত ও বন্ধ অবস্থায় রাখা হয়েছে।


## সাম্প্রতিক পর্যালোচনা — ৩ ডিসেম্বর ২০২৬
- সর্বশেষ যাচাই করা main commit: `65cd9dcaf9e8ba86555fa68f49ae5a102c0eaa64`। Worker profile wall refresh ব্যর্থ হলে আগের পোস্ট খালি তালিকা দিয়ে প্রতিস্থাপন না করে error ও retry UI দেখানোর পরিবর্তন আছে।
- একই দিনের media composer পরিবর্তনে সমর্থিত image/video MIME type যাচাই, upload-এর আগে ভিডিওর আকার যাচাই, একবারে একটি selected video preview, view release হলে preview playback বন্ধ, partial upload failure-এর পর অবশিষ্ট ভিডিও রাখা এবং publish ব্যর্থ হলে আপলোড করা media cleanup-এর কোড আছে। এগুলো source change; ফোনে পূর্ণ end-to-end media test-এর বিকল্প নয়।
- এই commit-এর GitHub Actions run `47088933953` সফলভাবে সম্পন্ন হয়েছে। Job-এর সব দেখানো ধাপ সফল: unit-test/build task, APK signature/package/notification component verification, Android emulator-এ APK install/launch, এবং artifact upload; final emulator-result enforcement-ও সফল।
- Build artifact: `Kajer-Bazar-Android-APK`, প্রায় 23.1 MB; artifact expiry ২ জানুয়ারি ২০২৭। এটি debug APK, production release নয়। Run ও artifact: https://github.com/razib67s-star/kajer-bazar/actions/runs/47088933953
- Supabase project `ACTIVE_HEALTHY`; public schema-র ৩০টি টেবিলের সবগুলোর RLS enabled। এই snapshot-এ profiles ৪, jobs ০, applications ০, media_posts ৭, media_post_likes ১২, comments ১, direct_messages ০, notifications ২০, device_push_tokens ১২ এবং media_stories ২। Row count feature correctness প্রমাণ করে না।
- Security Advisor: ২৯টি authenticated SECURITY DEFINER function warning, public schema-তে `pg_net` extension warning এবং Leaked Password Protection disabled warning। Function authorization code-by-code review ছাড়া privilege পরিবর্তন করা হয়নি।
- Performance Advisor: ৪টি multiple permissive RLS policy warning এবং ১২টি unused-index INFO। Unused index সরানো হয়নি। Health Advisor-এ কোনো lint পাওয়া যায়নি।
- Blocker: বাস্তব বাংলাদেশি নম্বরে SMS OTP delivery, FCM delivery ও notification tap, দুই ব্যবহারকারীর live messaging/job-flow, এবং Samsung A56-এ camera/gallery/video/profile privacy test এখনো প্রয়োজন। Release signing, privacy/terms ও production security review-ও বাকি। Live payment অপরিবর্তিত রাখা হয়েছে।


## স্বয়ংক্রিয় পর্যালোচনা — ৪ ডিসেম্বর ২০২৬
- সর্বশেষ main commit: `22ff91f136824aa3de7e77f8cf10932981499fbe` (নিউজ ফিড ছোট পৃষ্ঠায় লোড)। একই দিনে media feed paging, ExoPlayer cache source setup, video playback cache/egress reduction এবং signed media URL caching-এর পরিবর্তনও যুক্ত হয়েছে।
- GitHub Actions Run #622 (`47306152022`) main branch-এ সম্পন্ন ও সফল। সব ১১টি build/test ধাপ সফল: Gradle unit-test/build task, APK signature/package/notification verification, emulator install/launch, artifact preparation/upload এবং emulator-result enforcement। এটি CI ফল; Samsung A56-এ বাস্তব পরীক্ষা নয়।
- APK Artifact `Kajer-Bazar-Android-APK`, আকার 23,158,898 bytes (~22.1 MiB), ৪ ডিসেম্বর ২০২৬ তৈরি; ৩ জানুয়ারি ২০২৭ মেয়াদ শেষ। SHA-256: `989990923fd5cfbc5e8008381ce60e5de37d7632d1ffec36a29b284cd3707e48`. Run: https://github.com/razib67s-star/kajer-bazar/actions/runs/47306152022
- সাম্প্রতিক কোডে follower/following তালিকায় profile photo ও profile navigation, Friends/Followers audience selector, social interaction visibility alignment এবং seller product listing status controls যুক্ত হয়েছে। এগুলোর বাস্তব বহু-অ্যাকাউন্ট পরীক্ষা আলাদা বাকি।
- Supabase project `ACTIVE_HEALTHY`; মোট migration ৬৩টি। Security Advisor-এ 31টি lint finding: extension_in_public=1, authenticated_security_definer_function_executable=29, auth_leaked_password_protection=1। Performance Advisor-এ 16টি finding: unused_index=12, multiple_permissive_policies=4। Health Advisor finding: 0।
- Security warning-এর মধ্যে authenticated SECURITY DEFINER function-গুলো প্রতিটির authorization body যাচাই ছাড়া privilege পরিবর্তন করা হয়নি। `pg_net` public schema warning-ও সরানো হয়নি, কারণ extension move করলে বিদ্যমান trigger/dispatch নির্ভরতা যাচাই দরকার।
- বর্তমান CI APK debug artifact; production signing/release নয়। SMS OTP provider, FCM delivery/deep-link, দুই অ্যাকাউন্টে job ও messaging end-to-end, Samsung A56 camera/gallery/video/privacy এবং account deletion lifecycle পরীক্ষা বাকি। Live payment অপরিবর্তিত।
