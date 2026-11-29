package com.kajerbazar.app

import androidx.compose.material3.Text as Material3Text
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit

/**
 * App-wide language state. The selected language is provided by MainActivity.
 * User-created names, descriptions, job details and post content are intentionally
 * left unchanged unless they exactly match a fixed interface label.
 */
val LocalAppLanguage = compositionLocalOf { "bn" }

private val appUiTranslations = mapOf(
        "পোস্ট" to listOf("Post","पोस्ट","پوسٹ","منشور"),
        "নাম যোগ করা হয়নি" to listOf("Name not added","नाम नहीं जोड़ा गया","نام شامل نہیں کیا گیا","لم تتم إضافة الاسم"),
        "কর্মীর কভার ফটো" to listOf("Worker cover photo","कर्मचारी कवर फ़ोटो","ورکر کور تصویر","صورة غلاف العامل"),
        "কাজের বাজার" to listOf("Kajer Bazar","काजेर बाज़ार","کاجیر بازار","كاجير بازار"),
        "কর্মী পরিচিতি" to listOf("Worker profile","कर्मचारी प्रोफ़ाइल","ورکر پروفائل","ملف العامل"),
        "কভার ফটো পরিবর্তন" to listOf("Change cover photo","कवर फ़ोटो बदलें","کور تصویر تبدیل کریں","تغيير صورة الغلاف"),
        "কর্মীর প্রোফাইল ছবি" to listOf("Worker profile photo","कर्मचारी प्रोफ़ाइल फ़ोटो","ورکر پروفائل تصویر","صورة الملف الشخصي للعامل"),
        "কর্মী · কাজপ্রার্থী" to listOf("Worker · Job seeker","कर्मचारी · नौकरी खोजने वाला","ورکر · کام تلاش کرنے والا","عامل · باحث عن عمل"),
        "আপনার কাজের দক্ষতা ও পরিচিতি" to listOf("Your skills and introduction","आपकी कुशलताएँ और परिचय","آپ کی مہارتیں اور تعارف","مهاراتك ونبذتك التعريفية"),
        "প্রোফাইল সম্পাদনা করুন" to listOf("Edit profile","प्रोफ़ाइल संपादित करें","پروفائل میں ترمیم کریں","تعديل الملف الشخصي"),
        "সম্পর্কে" to listOf("About","परिचय","تعارف","حول"),
        "কাজের নমুনা" to listOf("Work samples","काम के नमूने","کام کے نمونے","نماذج الأعمال"),
        "ব্যক্তিগত ও কাজের তথ্য" to listOf("Personal and work information","व्यक्तिगत और काम की जानकारी","ذاتی اور کام کی معلومات","المعلومات الشخصية ومعلومات العمل"),
        "কাজের ধরন" to listOf("Work type","काम का प्रकार","کام کی قسم","نوع العمل"),
        "দক্ষতা" to listOf("Skills","कौशल","مہارتیں","المهارات"),
        "অভিজ্ঞতা" to listOf("Experience","अनुभव","تجربہ","الخبرة"),
        "কাজের সময়" to listOf("Working hours","काम के घंटे","کام کے اوقات","ساعات العمل"),
        "প্রত্যাশিত মজুরি" to listOf("Expected wage","अपेक्षित मज़दूरी","متوقع اجرت","الأجر المتوقع"),
        "আলোচনা সাপেক্ষ" to listOf("Negotiable","बातचीत योग्य","بات چیت کے ذریعے طے ہوگا","قابل للتفاوض"),
        "জেলা" to listOf("District","ज़िला","ضلع","المنطقة"),
        "উপজেলা" to listOf("Subdistrict","उपज़िला","تحصیل","المنطقة الفرعية"),
        "বর্তমান ঠিকানা" to listOf("Current address","वर्तमान पता","موجودہ پتہ","العنوان الحالي"),
        "স্থায়ী ঠিকানা" to listOf("Permanent address","स्थायी पता","مستقل پتہ","العنوان الدائم"),
        "যোগাযোগ" to listOf("Contact","संपर्क","رابطہ","اتصال"),
        "কাজের নমুনা ও পোর্টফোলিও" to listOf("Work samples and portfolio","काम के नमूने और पोर्टफ़ोलियो","کام کے نمونے اور پورٹ فولیو","نماذج الأعمال ومعرض الأعمال"),
        "এখনো কোনো কাজের নমুনা যোগ করা হয়নি।" to listOf("No work samples have been added yet.","अभी तक काम के नमूने नहीं जोड़े गए हैं।","ابھی تک کام کے نمونے شامل نہیں کیے گئے۔","لم تتم إضافة نماذج أعمال بعد."),
        "আগের কাজের অভিজ্ঞতা" to listOf("Previous work experience","पिछले काम का अनुभव","پچھلے کام کا تجربہ","خبرات العمل السابقة"),
        "আপনার পোস্ট" to listOf("Your posts","आपकी पोस्ट","آپ کی پوسٹس","منشوراتك"),
        "তথ্য যোগ করা হয়নি" to listOf("Information not added","जानकारी नहीं जोड़ी गई","معلومات شامل نہیں کی گئیں","لم تتم إضافة معلومات"),
        "প্রোফাইল দেখতে লগইন করুন।" to listOf("Log in to view the profile.","प्रोफ़ाइल देखने के लिए लॉग इन करें।","پروفائل دیکھنے کے لیے لاگ اِن کریں۔","سجّل الدخول لعرض الملف الشخصي."),
        "প্রোফাইল লোড হয়নি" to listOf("Could not load profile","प्रोफ़ाइल लोड नहीं हुई","پروفائل لوڈ نہیں ہو سکا","تعذر تحميل الملف الشخصي"),
        "এই প্রোফাইলটি পাওয়া যায়নি।" to listOf("This profile was not found.","यह प्रोफ़ाइल नहीं मिली।","یہ پروفائل نہیں ملا۔","لم يتم العثور على هذا الملف الشخصي."),
        "লগইন করুন" to listOf("Log in","लॉग इन करें","لاگ اِن کریں","تسجيل الدخول"),
        "কর্মী খুঁজুন" to listOf("Find workers","कर्मचारी खोजें","ورکرز تلاش کریں","ابحث عن العمال"),
        "জেলা ও উপজেলা অনুযায়ী সক্রিয় কর্মী দেখুন এবং পছন্দের কর্মী সংরক্ষণ করুন।" to listOf("Browse active workers by district and subdistrict, and save your favorites.","ज़िले और उपज़िले के अनुसार सक्रिय कर्मचारी देखें और पसंदीदा को सहेजें।","ضلع اور تحصیل کے لحاظ سے فعال ورکرز دیکھیں اور پسندیدہ محفوظ کریں۔","تصفح العمال النشطين حسب المنطقة والمنطقة الفرعية واحفظ المفضلين."),
        "কর্মী খুঁজতে ও সংরক্ষণ করতে লগইন করুন।" to listOf("Log in to find and save workers.","कर्मचारी खोजने और सहेजने के लिए लॉग इन करें।","ورکرز تلاش اور محفوظ کرنے کے لیے لاگ اِن کریں۔","سجّل الدخول للبحث عن العمال وحفظهم."),
        "কর্মী সংরক্ষণ করতে কাজদাতা অ্যাকাউন্ট প্রয়োজন।" to listOf("An employer account is required to save workers.","कर्मचारियों को सहेजने के लिए नियोक्ता खाता आवश्यक है।","ورکرز محفوظ کرنے کے لیے آجر کا اکاؤنٹ ضروری ہے۔","يلزم حساب صاحب عمل لحفظ العمال."),
        "নাম, জেলা বা উপজেলা দিয়ে খুঁজুন" to listOf("Search by name, district or subdistrict","नाम, ज़िला या उपज़िला से खोजें","نام، ضلع یا تحصیل سے تلاش کریں","ابحث بالاسم أو المنطقة أو المنطقة الفرعية"),
        "সব কর্মী" to listOf("All workers","सभी कर्मचारी","تمام ورکرز","كل العمال"),
        "সংরক্ষণ" to listOf("Save","सहेजें","محفوظ کریں","حفظ"),
        "সংরক্ষিত কর্মী" to listOf("Saved workers","सहेजे गए कर्मचारी","محفوظ ورکرز","العمال المحفوظون"),
        "এখনো কোনো কর্মী সংরক্ষণ করা হয়নি।" to listOf("No workers saved yet.","अभी तक कोई कर्मचारी सहेजा नहीं गया।","ابھی تک کوئی ورکر محفوظ نہیں کیا گیا۔","لم يتم حفظ أي عامل بعد."),
        "এখনো কোনো সক্রিয় কর্মী পাওয়া যায়নি।" to listOf("No active workers found yet.","अभी तक कोई सक्रिय कर्मचारी नहीं मिला।","ابھی تک کوئی فعال ورکر نہیں ملا۔","لم يتم العثور على عمال نشطين بعد."),
        "নাম দেওয়া হয়নি" to listOf("Name not provided","नाम नहीं दिया गया","نام فراہم نہیں کیا گیا","لم يتم تقديم الاسم"),
        "এলাকা দেওয়া হয়নি" to listOf("Area not provided","क्षेत्र नहीं दिया गया","علاقہ فراہم نہیں کیا گیا","لم يتم تقديم المنطقة"),
        "পরিবর্তন করা যায়নি।" to listOf("Could not update.","अपडेट नहीं हो सका।","اپ ڈیٹ نہیں ہو سکا۔","تعذر التحديث."),
        "সংরক্ষিত ✓" to listOf("Saved ✓","सहेजा गया ✓","محفوظ ✓","تم الحفظ ✓"),
        "ব্যবহারকারী খুঁজুন" to listOf("Find people","लोग खोजें","لوگ تلاش کریں","ابحث عن أشخاص"),
        "ব্যবহারকারী খুঁজুন এবং পছন্দের মানুষকে ফলো করুন।" to listOf("Find people and follow those you like.","लोगों को खोजें और पसंदीदा लोगों को फ़ॉलो करें।","لوگ تلاش کریں اور پسندیدہ افراد کو فالو کریں۔","ابحث عن الأشخاص وتابع من تفضّل."),
        "ব্যবহারকারীদের দেখতে লগইন করুন।" to listOf("Log in to view users.","उपयोगकर्ताओं को देखने के लिए लॉग इन करें।","صارفین دیکھنے کے لیے لاگ اِن کریں۔","سجّل الدخول لعرض المستخدمين."),
        "ব্যবহারকারী তালিকা লোড হয়নি।" to listOf("Could not load user list.","उपयोगकर्ता सूची लोड नहीं हुई।","صارفین کی فہرست لوڈ نہیں ہو سکی۔","تعذر تحميل قائمة المستخدمين."),
        "ফলো তালিকা লোড হয়নি।" to listOf("Could not load following list.","फ़ॉलो सूची लोड नहीं हुई।","فالو فہرست لوڈ نہیں ہو سکی۔","تعذر تحميل قائمة المتابَعين."),
        "মানুষ খুঁজুন" to listOf("Find people","लोग खोजें","لوگ تلاش کریں","ابحث عن أشخاص"),
        "রিফ্রেশ" to listOf("Refresh","रीफ़्रेश","ریفریش","تحديث"),
        "নাম, ভূমিকা, জেলা বা উপজেলা দিয়ে খুঁজুন" to listOf("Search by name, role, district or subdistrict","नाम, भूमिका, ज़िला या उपज़िला से खोजें","نام، کردار، ضلع یا تحصیل سے تلاش کریں","ابحث بالاسم أو الدور أو المنطقة"),
        "এখনো কোনো ব্যবহারকারী পাওয়া যায়নি।" to listOf("No users found yet.","अभी तक कोई उपयोगकर्ता नहीं मिला।","ابھی تک کوئی صارف نہیں ملا۔","لم يتم العثور على مستخدمين بعد."),
        "আপনার অনুসন্ধানের সঙ্গে মেলে এমন কাউকে পাওয়া যায়নি।" to listOf("No one matches your search.","आपकी खोज से मेल खाने वाला कोई नहीं मिला।","آپ کی تلاش سے مطابقت رکھنے والا کوئی شخص نہیں ملا۔","لا يوجد من يطابق بحثك."),
        "ব্যবহারকারী" to listOf("User","उपयोगकर्ता","صارف","مستخدم"),
        "কর্মী" to listOf("Worker","कर्मचारी","ورکر","عامل"),
        "কাজদাতা" to listOf("Employer","नियोक्ता","آجر","صاحب عمل"),
        "অ্যাডমিন" to listOf("Admin","एडमिन","ایڈمن","المسؤول"),
        "প্রোফাইল ও পোস্ট দেখুন" to listOf("View profile and posts","प्रोफ़ाइल और पोस्ट देखें","پروفائل اور پوسٹس دیکھیں","عرض الملف الشخصي والمنشورات"),
        "অপেক্ষা" to listOf("Please wait","कृपया प्रतीक्षा करें","انتظار کریں","يرجى الانتظار"),
        "ফলো করছেন" to listOf("Following","फ़ॉलो कर रहे हैं","فالو کر رہے ہیں","تتابعه"),
        "ফলো" to listOf("Follow","फ़ॉलो करें","فالو کریں","متابعة"),
        "ব্যক্তিগত মেসেজ" to listOf("Private messages","निजी संदेश","نجی پیغامات","الرسائل الخاصة"),
        "বার্তা পাঠাতে ও পেতে লগইন করুন।" to listOf("Log in to send and receive messages.","संदेश भेजने और पाने के लिए लॉग इन करें।","پیغامات بھیجنے اور وصول کرنے کے لیے لاگ اِن کریں۔","سجّل الدخول لإرسال الرسائل واستلامها."),
        "মেসেজ" to listOf("Messages","संदेश","پیغامات","الرسائل"),
        "সাম্প্রতিক কথোপকথন" to listOf("Recent conversations","हाल की बातचीत","حالیہ گفتگو","المحادثات الأخيرة"),
        "নতুন মেসেজ শুরু করুন" to listOf("Start a new message","नया संदेश शुरू करें","نیا پیغام شروع کریں","ابدأ رسالة جديدة"),
        "কোনো ব্যবহারকারী পাওয়া যায়নি।" to listOf("No users found.","कोई उपयोगकर्ता नहीं मिला।","کوئی صارف نہیں ملا۔","لم يتم العثور على مستخدمين."),
        "← ইনবক্স" to listOf("← Inbox","← इनबॉक्स","← ان باکس","← صندوق الوارد"),
        "ব্যক্তিগত কথোপকথন" to listOf("Private conversation","निजी बातचीत","نجی گفتگو","محادثة خاصة"),
        "এখনো কোনো বার্তা নেই। প্রথম বার্তাটি পাঠান।" to listOf("No messages yet. Send the first message.","अभी कोई संदेश नहीं है। पहला संदेश भेजें।","ابھی کوئی پیغام نہیں۔ پہلا پیغام بھیجیں۔","لا توجد رسائل بعد. أرسل الرسالة الأولى."),
        "বার্তা লিখুন…" to listOf("Write a message…","संदेश लिखें…","پیغام لکھیں…","اكتب رسالة…"),
        "পাঠান" to listOf("Send","भेजें","بھیجیں","إرسال"),
        "পেজ" to listOf("Pages","पेज","صفحات","الصفحات"),
        "পেজ তৈরি করুন, অনুসরণ করুন এবং পেজের পোস্ট দেখুন।" to listOf("Create pages, follow them and view their posts.","पेज बनाएँ, फ़ॉलो करें और पोस्ट देखें।","صفحات بنائیں، فالو کریں اور ان کی پوسٹس دیکھیں۔","أنشئ صفحات وتابعها وشاهد منشوراتها."),
        "＋ নতুন পেজ তৈরি" to listOf("＋ Create page","＋ नया पेज बनाएँ","＋ نیا صفحہ بنائیں","＋ إنشاء صفحة"),
        "নতুন পেজ" to listOf("New page","नया पेज","نیا صفحہ","صفحة جديدة"),
        "পেজের নাম" to listOf("Page name","पेज का नाम","صفحے کا نام","اسم الصفحة"),
        "বিভাগ (যেমন ব্যবসা, কমিউনিটি)" to listOf("Category (e.g. business, community)","श्रेणी (जैसे व्यवसाय, समुदाय)","زمرہ (مثلاً کاروبار، کمیونٹی)","الفئة (مثل الأعمال أو المجتمع)"),
        "পেজ পরিচিতি" to listOf("Page description","पेज का परिचय","صفحے کا تعارف","وصف الصفحة"),
        "তৈরি করুন" to listOf("Create","बनाएँ","بنائیں","إنشاء"),
        "বাতিল" to listOf("Cancel","रद्द करें","منسوخ","إلغاء"),
        "পেজ নিউজ ফিড" to listOf("Page news feed","पेज न्यूज़ फ़ीड","صفحے کی نیوز فیڈ","آخر أخبار الصفحة"),
        "পেজের পোস্ট প্রকাশ হলে এখানে দেখা যাবে।" to listOf("Page posts will appear here.","पेज की पोस्ट यहाँ दिखाई देंगी।","صفحے کی پوسٹس یہاں نظر آئیں گی۔","ستظهر منشورات الصفحة هنا."),
        "পেজ দেখুন" to listOf("View page","पेज देखें","صفحہ دیکھیں","عرض الصفحة"),
        "ফলো করা আছে" to listOf("Following","फ़ॉलो किया जा रहा है","فالو کیا جا رہا ہے","تتم المتابعة"),
        "পেজ থেকে পোস্ট লিখুন" to listOf("Write a post from this page","इस पेज से पोस्ट लिखें","اس صفحے سے پوسٹ لکھیں","اكتب منشورًا من هذه الصفحة"),
        "পেজের পোস্ট" to listOf("Page posts","पेज की पोस्ट","صفحے کی پوسٹس","منشورات الصفحة"),
        "নিউজ ফিড" to listOf("News feed","न्यूज़ फ़ीड","نیوز فیڈ","آخر الأخبار"),
        "কাজ, অভিজ্ঞতা ও কমিউনিটির নতুন খবর" to listOf("Latest jobs, experiences and community updates","नौकरियों, अनुभवों और समुदाय की ताज़ा खबरें","کام، تجربات اور کمیونٹی کی تازہ خبریں","أحدث الوظائف والخبرات وأخبار المجتمع"),
        "সব" to listOf("All","सभी","سب","الكل"),
        "ছবি" to listOf("Photo","फ़ोटो","تصویر","صورة"),
        "ভিডিও" to listOf("Video","वीडियो","ویڈیو","فيديو"),
        "লেখা" to listOf("Text","टेक्स्ट","متن","نص"),
        "কাজ" to listOf("Jobs","काम","کام","وظائف"),
        "কী ভাবছেন?" to listOf("What’s on your mind?","आप क्या सोच रहे हैं?","آپ کیا سوچ رہے ہیں؟","بماذا تفكر؟"),
        "ক্যামেরা দিয়ে তুলুন" to listOf("Take a photo","कैमरे से फ़ोटो लें","کیمرے سے تصویر لیں","التقط صورة بالكاميرا"),
        "ভিডিও কল" to listOf("Video call","वीडियो कॉल","ویڈیو کال","مكالمة فيديو"),
        "এখনো কোনো পোস্ট নেই" to listOf("No posts yet","अभी कोई पोस्ट नहीं","ابھی کوئی پوسٹ نہیں","لا توجد منشورات بعد"),
        "এই বিভাগে এখনো কোনো পোস্ট নেই" to listOf("No posts in this section yet","इस अनुभाग में अभी कोई पोस्ट नहीं","اس حصے میں ابھی کوئی پوسٹ نہیں","لا توجد منشورات في هذا القسم بعد"),
        "কল খুলুন" to listOf("Open call","कॉल खोलें","کال کھولیں","فتح المكالمة"),
        "কলের লিংক শেয়ার করুন" to listOf("Share call link","कॉल लिंक साझा करें","کال کا لنک شیئر کریں","مشاركة رابط المكالمة"),
        "লিংক শেয়ার" to listOf("Share link","लिंक साझा करें","لنک شیئر کریں","مشاركة الرابط"),
        "বন্ধ" to listOf("Close","बंद करें","بند کریں","إغلاق"),
        "💼 চাকরির বিজ্ঞপ্তি" to listOf("💼 Job listing","💼 नौकरी की सूचना","💼 ملازمت کا اشتہار","💼 إعلان وظيفة"),
        "আবেদন করুন" to listOf("Apply","आवेदन करें","درخواست دیں","تقدّم"),
        "কমিউনিটি পেজ" to listOf("Community pages","समुदाय पेज","کمیونٹی صفحات","صفحات المجتمع"),
        "পেজ পোস্ট শেয়ার করুন" to listOf("Share page post","पेज पोस्ट साझा करें","صفحے کی پوسٹ شیئر کریں","مشاركة منشور الصفحة"),
        "↗ শেয়ার" to listOf("↗ Share","↗ साझा करें","↗ شیئر کریں","↗ مشاركة"),
        "আমার পোস্ট" to listOf("My posts","मेरी पोस्ट","میری پوسٹس","منشوراتي"),
        "লেখা পোস্ট" to listOf("Text post","टेक्स्ट पोस्ट","متنی پوسٹ","منشور نصي"),
        "$likeCount লাইক" to listOf("$likeCount likes","$likeCount लाइक","$likeCount لائکس","$likeCount إعجاب"),
        "মন্তব্য লিখুন" to listOf("Write a comment","टिप्पणी लिखें","تبصرہ لکھیں","اكتب تعليقًا"),
        "কমেন্ট" to listOf("Comment","टिप्पणी","تبصرہ","تعليق"),
        "পোস্ট শেয়ার করুন" to listOf("Share post","पोस्ट साझा करें","پوسٹ شیئر کریں","مشاركة المنشور"),
        "⚑ পোস্ট রিপোর্ট করুন" to listOf("⚑ Report post","⚑ पोस्ट रिपोर्ट करें","⚑ پوسٹ رپورٹ کریں","⚑ الإبلاغ عن المنشور"),
        "মন্তব্য করতে লগইন করুন" to listOf("Log in to comment","टिप्पणी करने के लिए लॉग इन करें","تبصرہ کرنے کے لیے لاگ اِن کریں","سجّل الدخول للتعليق"),
        "পোস্ট রিপোর্ট করুন" to listOf("Report post","पोस्ट रिपोर्ट करें","پوسٹ رپورٹ کریں","الإبلاغ عن المنشور"),
        "রিপোর্টের কারণ" to listOf("Reason for report","रिपोर्ट का कारण","رپورٹ کی وجہ","سبب الإبلاغ"),
        "রিপোর্ট পাঠান" to listOf("Submit report","रिपोर्ट भेजें","رپورٹ بھیجیں","إرسال البلاغ"),
        "অভিযোগ ও সহায়তা" to listOf("Help and support","शिकायत और सहायता","شکایت اور مدد","الشكاوى والدعم"),
        "সমস্যার বিস্তারিত লিখুন" to listOf("Describe the issue","समस्या का विवरण लिखें","مسئلے کی تفصیل لکھیں","اكتب تفاصيل المشكلة"),
        "সংক্ষিপ্ত বিষয়" to listOf("Short subject","संक्षिप्त विषय","مختصر موضوع","موضوع مختصر"),
        "জমা দিন" to listOf("Submit","जमा करें","جمع کرائیں","إرسال"),
        "জমা হয়েছে" to listOf("Submitted","जमा किया गया","جمع ہو گیا","تم الإرسال"),
        "আপনার অনুরোধের অবস্থা" to listOf("Your request status","आपके अनुरोध की स्थिति","آپ کی درخواست کی حالت","حالة طلبك"),
        "এখনো কোনো অভিযোগ বা সহায়তার অনুরোধ নেই।" to listOf("No support requests yet.","अभी तक कोई सहायता अनुरोध नहीं है।","ابھی تک کوئی معاونتی درخواست نہیں۔","لا توجد طلبات دعم بعد."),
        "নতুন" to listOf("New","नया","نیا","جديد"),
        "পর্যালোচনায়" to listOf("Under review","समीक्षाधीन","زیرِ جائزہ","قيد المراجعة"),
        "সমাধান হয়েছে" to listOf("Resolved","हल हो गया","حل ہو گیا","تم الحل"),
        "কেনাবেচার বাজার" to listOf("Marketplace","खरीद-बिक्री बाज़ार","خرید و فروخت کا بازار","سوق البيع والشراء"),
        "বাংলাদেশের প্রকাশিত পণ্য" to listOf("Products listed in Bangladesh","बांग्लादेश में सूचीबद्ध उत्पाद","بنگلہ دیش میں درج مصنوعات","المنتجات المعروضة في بنغلاديش"),
        "পণ্য দেখুন, নিজের পণ্য বিক্রির জন্য প্রকাশ করুন" to listOf("Browse products and list your own for sale","उत्पाद देखें और अपना उत्पाद बिक्री के लिए सूचीबद्ध करें","مصنوعات دیکھیں اور اپنی چیز فروخت کے لیے درج کریں","تصفح المنتجات واعرض منتجاتك للبيع"),
        "＋ পণ্য বিক্রির বিজ্ঞাপন দিন" to listOf("＋ List a product for sale","＋ बिक्री के लिए उत्पाद सूचीबद्ध करें","＋ فروخت کے لیے پروڈکٹ درج کریں","＋ اعرض منتجًا للبيع"),
        "নতুন পণ্য প্রকাশ" to listOf("List a new product","नया उत्पाद सूचीबद्ध करें","نئی پروڈکٹ درج کریں","إضافة منتج جديد"),
        "ছবি পরিবর্তন করুন" to listOf("Change photo","फ़ोटो बदलें","تصویر تبدیل کریں","تغيير الصورة"),
        "＋ পণ্যের ছবি যোগ করুন (ঐচ্ছিক)" to listOf("＋ Add product photo (optional)","＋ उत्पाद फ़ोटो जोड़ें (वैकल्पिक)","＋ پروڈکٹ کی تصویر شامل کریں (اختیاری)","＋ إضافة صورة المنتج (اختياري)"),
        "নির্বাচিত পণ্যের ছবি" to listOf("Selected product photo","चयनित उत्पाद फ़ोटो","منتخب پروڈکٹ تصویر","صورة المنتج المحددة"),
        "পণ্যের নাম" to listOf("Product name","उत्पाद का नाम","پروڈکٹ کا نام","اسم المنتج"),
        "বিস্তারিত বিবরণ" to listOf("Detailed description","विस्तृत विवरण","تفصیلی وضاحت","وصف تفصيلي"),
        "বিভাগ" to listOf("Category","श्रेणी","زمرہ","الفئة"),
        "দাম (টাকা)" to listOf("Price (BDT)","कीमत (टका)","قیمت (ٹکا)","السعر (تاكا)"),
        "বিজ্ঞাপন প্রকাশ করুন" to listOf("Publish listing","विज्ञापन प्रकाशित करें","اشتہار شائع کریں","نشر الإعلان"),
        "প্রোফাইল দেখুন" to listOf("View profile","प्रोफ़ाइल देखें","پروفائل دیکھیں","عرض الملف الشخصي"),
        "কমিউনিটি ও নিরাপত্তা" to listOf("Community and safety","समुदाय और सुरक्षा","کمیونٹی اور حفاظت","المجتمع والسلامة"),
        "নোটিফিকেশন" to listOf("Notifications","सूचनाएँ","اطلاعات","الإشعارات"),
        "এখনো কোনো নোটিফিকেশন নেই।" to listOf("No notifications yet.","अभी कोई सूचना नहीं है।","ابھی کوئی اطلاع نہیں۔","لا توجد إشعارات بعد."),
        "সব পঠিত করুন" to listOf("Mark all as read","सभी को पढ़ा हुआ चिह्नित करें","سب کو پڑھا ہوا نشان زد کریں","تحديد الكل كمقروء"),
        "কাউকে ফলো করুন" to listOf("Follow someone","किसी को फ़ॉलो करें","کسی کو فالو کریں","تابع شخصًا"),
        "ব্যবহারকারীর প্রোফাইল ID" to listOf("User profile ID","उपयोगकर्ता प्रोफ़ाइल ID","صارف پروفائل ID","معرّف ملف المستخدم"),
        "চাকরির অ্যালার্ট তৈরি করুন" to listOf("Create job alert","जॉब अलर्ट बनाएँ","ملازمت کا الرٹ بنائیں","إنشاء تنبيه وظيفة"),
        "কাজের বিভাগ" to listOf("Job category","काम की श्रेणी","کام کا زمرہ","فئة الوظيفة"),
        "কীওয়ার্ড" to listOf("Keyword","कीवर्ड","کلیدی لفظ","كلمة مفتاحية"),
        "অ্যালার্ট সংরক্ষণ" to listOf("Save alert","अलर्ट सहेजें","الرٹ محفوظ کریں","حفظ التنبيه"),
        "কর্মী ভেরিফিকেশন" to listOf("Worker verification","कर्मचारी सत्यापन","ورکر کی تصدیق","التحقق من العامل"),
        "আবেদনের বিবরণ" to listOf("Application details","आवेदन का विवरण","درخواست کی تفصیل","تفاصيل الطلب"),
        "ভেরিফিকেশনের আবেদন" to listOf("Verification request","सत्यापन अनुरोध","تصدیق کی درخواست","طلب التحقق"),
        "কনটেন্ট রিপোর্ট করুন" to listOf("Report content","कंटेंट रिपोर्ट करें","مواد کی رپورٹ کریں","الإبلاغ عن المحتوى"),
        "কনটেন্টের ধরন" to listOf("Content type","कंटेंट का प्रकार","مواد کی قسم","نوع المحتوى"),
        "কনটেন্ট ID" to listOf("Content ID","कंटेंट ID","مواد کی ID","معرّف المحتوى"),
        "বিস্তারিত (ঐচ্ছিক)" to listOf("Details (optional)","विवरण (वैकल्पिक)","تفصیلات (اختیاری)","التفاصيل (اختياري)"),
        "রিপোর্ট জমা দিন" to listOf("Submit report","रिपोर्ट जमा करें","رپورٹ جمع کرائیں","إرسال البلاغ")
)

fun translateAppUiText(value: String, language: String): String {
    if (language == "bn" || language !in setOf("en", "hi", "ur", "ar")) return value
    val translation = appUiTranslations[value]
    if (translation != null) return translation[when(language) { "en" -> 0; "hi" -> 1; "ur" -> 2; else -> 3 }]
    // Translate common dynamic labels while preserving user-generated values and counts.
    val dynamicPrefixes = listOf(
        "অপঠিত মেসেজ: " to listOf("Unread messages: ", "अपठित संदेश: ", "غیر پڑھے پیغامات: ", "رسائل غير مقروءة: "),
        "মোট " to listOf("Total ", "कुल ", "کل ", "الإجمالي "),
        "বিষয়: " to listOf("Subject: ", "विषय: ", "موضوع: ", "الموضوع: "),
        "অবস্থা: " to listOf("Status: ", "स्थिति: ", "حالت: ", "الحالة: "),
        "বিক্রেতা: " to listOf("Seller: ", "विक्रेता: ", "فروخت کنندہ: ", "البائع: "),
        "মজুরি: " to listOf("Wage: ", "मज़दूरी: ", "اجرت: ", "الأجر: ")
    )
    dynamicPrefixes.firstOrNull { value.startsWith(it.first) }?.let {
        return it.second[when(language) { "en" -> 0; "hi" -> 1; "ur" -> 2; else -> 3 }] + value.removePrefix(it.first)
    }
    return value
}

@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current
) {
    val language = LocalAppLanguage.current
    Material3Text(
        text = translateAppUiText(text, language),
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style
    )
}
