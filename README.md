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
