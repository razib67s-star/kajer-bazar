# Google Play Store প্রস্তুতি — কাজের বাজার

এই নথি Play Store প্রকাশের প্রস্তুতির বর্তমান অবস্থা ও করণীয় ধরে রাখে। এটি Google Play-তে প্রকাশের নিশ্চয়তা নয়; Play Console-এর নীতিমালা ও পর্যালোচনা চূড়ান্ত।

## এই শাখায় করা প্রযুক্তিগত প্রস্তুতি
- Android compileSdk ও targetSdk 36 করা হয়েছে।
- API 36 সমর্থনের জন্য Android Gradle Plugin 8.9.1 এবং Gradle 8.11.1 ব্যবহার করা হয়েছে।
- GitHub Actions-এ unit test, debug APK, release AAB build এবং emulator install/launch check যোগ করা হয়েছে।
- Release signing শুধুমাত্র GitHub Actions Secrets থেকে সরবরাহ করা হবে; কোনো keystore বা password repository-তে রাখা যাবে না।
- Release signing secret না থাকলে AAB unsigned হবে এবং সেটি Play Console-এ আপলোডযোগ্য নয়—এটি শুধু build যাচাইয়ের জন্য।

## Release signing-এর জন্য পরে GitHub Secrets
নিজের তৈরি release keystore নিরাপদে ব্যাকআপ রেখে GitHub repository Settings → Secrets and variables → Actions-এ নিচের secrets যোগ করতে হবে:
- RELEASE_KEYSTORE_BASE64: keystore ফাইলের Base64 লেখা
- RELEASE_KEYSTORE_PASSWORD
- RELEASE_KEY_ALIAS
- RELEASE_KEY_PASSWORD

Keystore হারালে ভবিষ্যৎ update প্রকাশে সমস্যা হতে পারে। Keystore/password কখনো চ্যাটে পাঠাবেন না বা Git commit করবেন না।

## Play Console-এ প্রকাশের আগে বাধ্যতামূলক/প্রয়োজনীয় কাজ
- Developer account তৈরি, পরিচয় ও যোগাযোগের তথ্য যাচাই, registration fee প্রদান।
- Privacy Policy-র জন্য প্রকৃত support/privacy contact email নিশ্চিত করে সক্রিয়, সর্বসাধারণের জন্য উন্মুক্ত HTTPS URL-এ প্রকাশ।
- Account deletion-এর জন্য অ্যাপের ভেতরের সহজ পথ এবং ওয়েব থেকে অনুরোধ করার কার্যকর URL তৈরি ও পরীক্ষা।
- Data Safety, Ads declaration, App access instructions, content rating, target audience, store listing, screenshots, icon, feature graphic ও app category সম্পন্ন।
- Data Safety-তে Supabase, Firebase/Crashlytics/Messaging, user profile, contact/auth, uploaded media ও অন্যান্য বাস্তব data flow সঠিকভাবে ঘোষণা।
- বাস্তব Android ফোনে login/OTP, account deletion, media permission, notifications, network/security, crash এবং accessibility পরীক্ষা।
- Personal developer account হলে Play Console-এর closed testing/device verification requirement পূরণ।
- Release AAB Play Console Internal/Closed testing-এ আপলোড করে pre-launch report ও policy review-এর সমস্যা সমাধান।

## গুরুত্বপূর্ণ নীতি
- নতুন app submission-এর জন্য 31 August 2026 থেকে Android 16 / API 36 বা তার বেশি target করতে হবে।
- Account তৈরি করা যায় এমন অ্যাপে in-app account deletion এবং বাইরে থেকে deletion request করার web resource থাকতে হবে।
- Privacy Policy অ্যাপের ভিতরে ও Play Console-এ লিংক করতে হবে; Data Safety declaration বাস্তব SDK ও backend data flow-এর সঙ্গে মিলতে হবে।

## এখনো ব্যবহারকারীর কাছ থেকে প্রয়োজন
1. Privacy/support-এর জন্য একটি স্থায়ী যোগাযোগের email address (পাবলিকভাবে দেখানো হবে)।
2. Play Store developer display name এবং ব্যক্তিগত না প্রতিষ্ঠান account—সিদ্ধান্ত।
3. Google Play Console account ও signing keystore তৈরি করার সময় ব্যবহারকারীর নিজের যাচাই/নিরাপদ পদক্ষেপ।
