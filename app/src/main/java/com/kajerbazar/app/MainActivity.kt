package com.kajerbazar.app

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Logout
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.google.firebase.messaging.FirebaseMessaging

private val Blue = Color(0xFF145DA0)

private fun appText(language: String, bn: String, en: String, hi: String, ur: String, ar: String): String = when (language) {
    "en" -> en
    "hi" -> hi
    "ur" -> ur
    "ar" -> ar
    else -> bn
}

private fun jobStatusLabel(status: String): String = when (status) {
    "draft" -> "খসড়া"
    "pending_review" -> "অনুমোদনের অপেক্ষায়"
    "published" -> "প্রকাশিত"
    "paused" -> "বিরত"
    "closed" -> "বন্ধ"
    "in_progress" -> "চলমান"
    "completed" -> "সম্পন্ন"
    "disputed" -> "বিরোধে"
    "admin_review" -> "অ্যাডমিন পর্যালোচনায়"
    else -> status
}

private fun applicationStatusLabel(status: String): String = when (status) {
    "submitted" -> "জমা হয়েছে"
    "withdrawn" -> "প্রত্যাহার করা হয়েছে"
    "selected" -> "নির্বাচিত"
    "rejected" -> "প্রত্যাখ্যাত"
    else -> status
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = androidx.compose.ui.Alignment.Top
    ) {
        Text(label, modifier = Modifier.width(116.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium)
        if (value.isBlank()) {
            Text("তথ্য যোগ করা হয়নি", modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        } else {
            Text(value, translate = false, modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun WelcomeGateScreen(
    onSignIn: () -> Unit,
    onCreateAccount: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF3F6FA)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 32.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_kajer_bazar),
                contentDescription = "কাজের বাজার লোগো",
                modifier = Modifier.size(156.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.height(24.dp))
            Text("কাজের বাজারে আপনাকে স্বাগতম",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold, color = Blue)
            Spacer(Modifier.height(8.dp))
            Text("কাজ খুঁজুন, কাজ দিন, দক্ষতার সঙ্গে এগিয়ে যান।",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(34.dp))
            Button(onClick = onSignIn, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                Text("Sign In", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onCreateAccount, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                Text("Create Account", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

class MainActivity : ComponentActivity() {
    private var recoveryLink by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val notificationsEnabled = getSharedPreferences("kajer_bazar_preferences", MODE_PRIVATE).getBoolean("notifications_enabled", true)
        if (notificationsEnabled && Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 9001)
        }
        recoveryLink = intent?.dataString
        setContent { KajerBazarApp(recoveryLink = recoveryLink, onRecoveryLinkHandled = { recoveryLink = null }) }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recoveryLink = intent.dataString
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KajerBazarApp(recoveryLink: String? = null, onRecoveryLinkHandled: () -> Unit = {}) {
    val appContext = LocalContext.current.applicationContext
    var connectionStatus by remember { mutableStateOf("Supabase সংযোগ পরীক্ষা হচ্ছে…") }
    var showLogin by remember { mutableStateOf(false) }
    var showAppSettings by remember { mutableStateOf(false) }
    var appLanguage by remember { mutableStateOf(appContext.getSharedPreferences("kajer_bazar_preferences", android.content.Context.MODE_PRIVATE).getString("app_language", "bn") ?: "bn") }
    var languageMenuExpanded by remember { mutableStateOf(false) }
    var appTheme by remember { mutableStateOf(appContext.getSharedPreferences("kajer_bazar_preferences", android.content.Context.MODE_PRIVATE).getString("app_theme", "system") ?: "system") }
    var themeMenuExpanded by remember { mutableStateOf(false) }
    var appFontScale by remember { mutableStateOf(appContext.getSharedPreferences("kajer_bazar_preferences", android.content.Context.MODE_PRIVATE).getFloat("app_font_scale", 1.0f)) }
    var fontMenuExpanded by remember { mutableStateOf(false) }
    var appNotificationsEnabled by remember { mutableStateOf(appContext.getSharedPreferences("kajer_bazar_preferences", android.content.Context.MODE_PRIVATE).getBoolean("notifications_enabled", true)) }
    LaunchedEffect(appNotificationsEnabled) {
        appContext.getSharedPreferences("kajer_bazar_preferences", android.content.Context.MODE_PRIVATE)
            .edit().putBoolean("notifications_enabled", appNotificationsEnabled).apply()
    }
    LaunchedEffect(appFontScale) { appContext.getSharedPreferences("kajer_bazar_preferences", android.content.Context.MODE_PRIVATE).edit().putFloat("app_font_scale", appFontScale).apply() }
    val systemDarkTheme = isSystemInDarkTheme()
    val useDarkTheme = when (appTheme) { "dark" -> true; "light" -> false; else -> systemDarkTheme }
    LaunchedEffect(appTheme) { appContext.getSharedPreferences("kajer_bazar_preferences", android.content.Context.MODE_PRIVATE).edit().putString("app_theme", appTheme).apply() }
    LaunchedEffect(appLanguage) { appContext.getSharedPreferences("kajer_bazar_preferences", android.content.Context.MODE_PRIVATE).edit().putString("app_language", appLanguage).apply() }
    var appAnnouncement by remember { mutableStateOf("") }
    var supportPhone by remember { mutableStateOf("") }
    var maintenanceMode by remember { mutableStateOf(false) }
    var settingsSaving by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }
    var showChangePassword by remember { mutableStateOf(false) }
    var changePasswordValue by remember { mutableStateOf("") }
    var confirmChangePasswordValue by remember { mutableStateOf("") }
    var changePasswordMessage by remember { mutableStateOf("") }
    var usePhoneOtp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }
    var emailOtpSent by remember { mutableStateOf(false) }
    var emailOtp by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var authMessage by remember { mutableStateOf("") }
    var showForgotPassword by remember { mutableStateOf(false) }
    var resetAccessToken by remember { mutableStateOf<String?>(null) }
    var resetPassword by remember { mutableStateOf("") }
    var confirmResetPassword by remember { mutableStateOf("") }
    var resetMessage by remember { mutableStateOf("") }
    var signedInAccount by remember { mutableStateOf<String?>(null) }
    var accessToken by remember { mutableStateOf<String?>(null) }
    var userId by remember { mutableStateOf<String?>(null) }
    var profile by remember { mutableStateOf<MarketplaceRepository.Profile?>(null) }
    var jobs by remember { mutableStateOf<List<MarketplaceRepository.Job>>(emptyList()) }
    var adminJobs by remember { mutableStateOf<List<MarketplaceRepository.Job>>(emptyList()) }
    var adminEmployerRequests by remember { mutableStateOf<List<MarketplaceRepository.EmployerRequest>>(emptyList()) }
    var adminProfiles by remember { mutableStateOf<List<MarketplaceRepository.AdminProfile>>(emptyList()) }
    var adminContentReports by remember { mutableStateOf<List<MarketplaceRepository.AdminContentReport>>(emptyList()) }
    var adminSupportTickets by remember { mutableStateOf<List<MarketplaceRepository.AdminSupportTicket>>(emptyList()) }
    var adminWorkerVerificationRequests by remember { mutableStateOf<List<MarketplaceRepository.AdminWorkerVerificationRequest>>(emptyList()) }
    var adminVerificationNotes by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var adminTicketReplies by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var showAdminUsersDialog by remember { mutableStateOf(false) }
    var showAdminEditDialog by remember { mutableStateOf(false) }
    var editingAdminProfile by remember { mutableStateOf<MarketplaceRepository.AdminProfile?>(null) }
    var adminEditName by remember { mutableStateOf("") }
    var adminEditPhone by remember { mutableStateOf("") }
    var adminEditDistrict by remember { mutableStateOf("") }
    var adminEditUpazila by remember { mutableStateOf("") }
    var adminEditStatus by remember { mutableStateOf("active") }
    var jobMessage by remember { mutableStateOf("প্রকাশিত কাজ লোড হচ্ছে…") }
    var jobSearch by remember { mutableStateOf("") }
    var districtFilter by remember { mutableStateOf("") }
    var upazilaFilter by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("") }
    var savedJobIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showSavedOnly by remember { mutableStateOf(false) }
    val filteredJobs = jobs.filter { job ->
        (jobSearch.isBlank() || listOf(job.title, job.description, job.category, job.district, job.upazila).any { it.contains(jobSearch.trim(), ignoreCase = true) }) &&
        (districtFilter.isBlank() || job.district.contains(districtFilter.trim(), ignoreCase = true)) &&
        (upazilaFilter.isBlank() || job.upazila.contains(upazilaFilter.trim(), ignoreCase = true)) &&
        (categoryFilter.isBlank() || job.category.contains(categoryFilter.trim(), ignoreCase = true)) &&
        (!showSavedOnly || job.id in savedJobIds)
    }
    LaunchedEffect(recoveryLink) {
        val link = recoveryLink
        if (!link.isNullOrBlank()) {
            val fragment = Uri.parse(link).fragment.orEmpty()
            val params = Uri.parse("https://local.invalid/?$fragment")
            val token = params.getQueryParameter("access_token")
            val recoveryType = params.getQueryParameter("type")
            if (!token.isNullOrBlank() && recoveryType == "recovery") {
                resetAccessToken = token
                showLogin = false
                showForgotPassword = false
                resetMessage = "নতুন পাসওয়ার্ড দিন।"
            } else {
                authMessage = "রিসেট লিংকটি সঠিক নয় বা মেয়াদ শেষ হয়েছে। আবার রিসেট ইমেইল নিন।"
                showLogin = true
            }
            onRecoveryLinkHandled()
        }
    }
    LaunchedEffect(Unit) {
        connectionStatus = withContext(Dispatchers.IO) { SupabaseConnection.checkApi() }
        val publicSettings = MarketplaceRepository.getAppSettings()
        publicSettings.getOrNull()?.let { settings ->
            appAnnouncement = settings.announcement
            supportPhone = settings.supportPhone
            maintenanceMode = settings.maintenanceMode
        }
        val publicJobs = MarketplaceRepository.getPublishedJobsPublic()
        jobs = publicJobs.getOrNull().orEmpty()
        jobMessage = if (publicJobs.isSuccess && jobs.isEmpty()) "এখনো কোনো কাজ প্রকাশিত হয়নি।" else publicJobs.exceptionOrNull()?.message ?: "প্রকাশিত কাজ দেখুন।"

        val savedSession = withContext(Dispatchers.IO) { SessionStore.load(appContext) }
        if (savedSession != null) {
            val renewed = AuthRepository.refreshSession(savedSession.refreshToken)
            val renewedToken = renewed.accessToken
            val renewedUserId = renewed.userId
            if (renewed.success && !renewedToken.isNullOrBlank() && !renewedUserId.isNullOrBlank()) {
                val renewedRefresh = renewed.refreshToken ?: savedSession.refreshToken
                val accountLabel = renewed.phone ?: renewed.email ?: savedSession.account
                signedInAccount = accountLabel
                accessToken = renewedToken
                userId = renewedUserId
                withContext(Dispatchers.IO) {
                    SessionStore.save(appContext, SessionStore.SavedSession(renewedRefresh, renewedUserId, accountLabel))
                }
                val profileResult = MarketplaceRepository.getProfile(renewedToken, renewedUserId)
                profile = profileResult.getOrNull()
                showLogin = false
                val jobResult = MarketplaceRepository.getPublishedJobs(renewedToken)
                jobs = jobResult.getOrNull().orEmpty()
                if (profile?.role == "admin") {
                    val queues = MarketplaceRepository.getAdminQueues(renewedToken)
                    adminJobs = queues.getOrNull()?.first.orEmpty()
                    adminEmployerRequests = queues.getOrNull()?.second.orEmpty()
                }
                jobMessage = if (jobResult.isSuccess && jobs.isEmpty()) "এখনো কোনো কাজ প্রকাশিত হয়নি।" else jobResult.exceptionOrNull()?.message ?: "আগের অ্যাকাউন্টে আবার প্রবেশ করা হয়েছে।"
            } else if (renewed.sessionExpired) {
                withContext(Dispatchers.IO) { SessionStore.clear(appContext) }
                jobMessage = "আগের লগইন সেশনের মেয়াদ শেষ। প্রয়োজন হলে আবার লগইন করুন।"
            } else {
                jobMessage = "আগের সেশন যাচাই করা যায়নি। ইন্টারনেট পেলে আবার চেষ্টা করুন।"
            }
        }
    }
    LaunchedEffect(accessToken, userId, profile?.role) {
        val token = accessToken
        val id = userId
        if (token != null && id != null && profile?.role == "worker") {
            savedJobIds = MarketplaceRepository.getSavedJobIds(token, id).getOrNull().orEmpty()
        } else if (token == null) {
            savedJobIds = emptySet()
            showSavedOnly = false
        }
    }
    var showProfileForm by remember { mutableStateOf(false) }
    var profileFullName by remember { mutableStateOf("") }
    var profileDistrict by remember { mutableStateOf("") }
    var profileUpazila by remember { mutableStateOf("") }
    var profileContactPhone by remember { mutableStateOf("") }
    var profileCurrentAddress by remember { mutableStateOf("") }
    var profilePermanentAddress by remember { mutableStateOf("") }
    var profileWorkType by remember { mutableStateOf("") }
    var profileSkills by remember { mutableStateOf("") }
    var profileAvatarUrl by remember { mutableStateOf("") }
    var profileOrganizationName by remember { mutableStateOf("") }
    var profileOrganizationType by remember { mutableStateOf("") }
    var profileOrganizationDetails by remember { mutableStateOf("") }
    var profileContactPerson by remember { mutableStateOf("") }
    var profileExperience by remember { mutableStateOf("") }
    var profileAvailability by remember { mutableStateOf("") }
    var profileExpectedWage by remember { mutableStateOf("") }
    var profilePortfolio by remember { mutableStateOf("") }
    var showMyApplicationsDialog by remember { mutableStateOf(false) }
    var myApplications by remember { mutableStateOf<List<MarketplaceRepository.WorkerApplication>>(emptyList()) }
    var showApplicationsDialog by remember { mutableStateOf(false) }
    var employerJobs by remember { mutableStateOf<List<MarketplaceRepository.EmployerJob>>(emptyList()) }
    var employerApplications by remember { mutableStateOf<List<MarketplaceRepository.EmployerApplication>>(emptyList()) }
    var selectedEmployerJob by remember { mutableStateOf<MarketplaceRepository.EmployerJob?>(null) }
    var showEmployerForm by remember { mutableStateOf(false) }
    var showJobForm by remember { mutableStateOf(false) }
    var businessName by remember { mutableStateOf("") }
    var contactName by remember { mutableStateOf("") }
    var employerDistrict by remember { mutableStateOf("") }
    var employerUpazila by remember { mutableStateOf("") }
    var employerDetails by remember { mutableStateOf("") }
    var jobTitle by remember { mutableStateOf("") }
    var jobDescription by remember { mutableStateOf("") }
    var jobCategory by remember { mutableStateOf("") }
    var jobDistrict by remember { mutableStateOf("") }
    var jobUpazila by remember { mutableStateOf("") }
    var jobWage by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    LaunchedEffect(accessToken, userId) {
        val authToken = accessToken
        val currentUserId = userId
        if (!authToken.isNullOrBlank() && !currentUserId.isNullOrBlank()) {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val fcmToken = task.result
                    scope.launch {
                        val registration = MarketplaceRepository.registerPushToken(authToken, currentUserId, fcmToken)
                        if (registration.isFailure) {
                            android.util.Log.w(
                                "KajerBazarPush",
                                registration.exceptionOrNull()?.message ?: "Push token registration failed"
                            )
                        }
                    }
                } else {
                    android.util.Log.w("KajerBazarPush", "Firebase token retrieval failed", task.exception)
                }
            }
        }
    }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var selectedPage by remember { mutableStateOf("home") }
    var viewedProfileId by remember { mutableStateOf<String?>(null) }
    var pendingMessageUserId by remember { mutableStateOf<String?>(null) }
    val mainListState = androidx.compose.foundation.lazy.rememberLazyListState()
    BackHandler(enabled = drawerState.isOpen || showAppSettings || selectedPage != "home") {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            showAppSettings -> showAppSettings = false
            selectedPage != "home" -> {
                selectedPage = "home"
                viewedProfileId = null
                scope.launch { mainListState.animateScrollToItem(0) }
            }
        }
    }
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val token = accessToken
            val id = userId
            if (token == null || id == null) {
                jobMessage = "ছবি আপলোড করতে আবার লগইন করুন।"
            } else {
                busy = true
                scope.launch {
                    val mime = appContext.contentResolver.getType(uri).orEmpty()
                    val extension = when (mime.lowercase()) {
                        "image/png" -> "png"
                        "image/webp" -> "webp"
                        "image/gif" -> "gif"
                        "image/bmp" -> "bmp"
                        "image/heic" -> "heic"
                        "image/heif" -> "heif"
                        "image/avif" -> "avif"
                        "image/jpeg", "image/jpg" -> "jpg"
                        else -> ""
                    }
                    val result = runCatching {
                        require(extension.isNotBlank()) { "সমর্থিত ছবি: JPG, PNG, WebP, GIF, BMP, HEIC, HEIF ও AVIF।" }
                        val bytes = withContext(Dispatchers.IO) {
                            appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                ?: error("ছবিটি পড়া যায়নি।")
                        }
                        require(bytes.isNotEmpty() && bytes.size <= 10 * 1024 * 1024) { "ছবির আকার ১০ MB-এর মধ্যে হতে হবে।" }
                        MarketplaceRepository.uploadAvatar(token, id, bytes, mime, extension)
                    }
                    busy = false
                    if (result.isSuccess) {
                        profileAvatarUrl = result.getOrThrow()
                        jobMessage = "প্রোফাইল ছবি আপলোড হয়েছে। সংরক্ষণ করুন।"
                    } else {
                        jobMessage = result.exceptionOrNull()?.message ?: "ছবি আপলোড হয়নি।"
                    }
                }
            }
        }
    }

    val coverPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val token = accessToken
            val id = userId
            if (token == null || id == null) {
                jobMessage = "কভার ফটো পরিবর্তন করতে আবার লগইন করুন।"
            } else {
                busy = true
                scope.launch {
                    val mime = appContext.contentResolver.getType(uri).orEmpty()
                    val extension = when (mime.lowercase()) {
                        "image/png" -> "png"
                        "image/webp" -> "webp"
                        "image/gif" -> "gif"
                        "image/bmp" -> "bmp"
                        "image/heic" -> "heic"
                        "image/heif" -> "heif"
                        "image/avif" -> "avif"
                        "image/jpeg", "image/jpg" -> "jpg"
                        else -> ""
                    }
                    val result = runCatching {
                        require(extension.isNotBlank()) { "সমর্থিত ছবি: JPG, PNG, WebP, GIF, BMP, HEIC, HEIF ও AVIF।" }
                        val bytes = withContext(Dispatchers.IO) {
                            appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                ?: error("ছবিটি পড়া যায়নি।")
                        }
                        require(bytes.isNotEmpty() && bytes.size <= 10 * 1024 * 1024) { "কভার ছবির আকার ১০ MB-এর মধ্যে হতে হবে।" }
                        val url = MarketplaceRepository.uploadCoverPhoto(token, id, bytes, mime, extension)
                        val saved = MarketplaceRepository.updateCoverPhoto(token, url)
                        if (!saved.isSuccess) throw (saved.exceptionOrNull() ?: IllegalStateException("কভার ছবি সংরক্ষণ হয়নি।"))
                        url
                    }
                    busy = false
                    if (result.isSuccess) {
                        profile = profile?.copy(coverUrl = result.getOrThrow())
                        jobMessage = "কভার ফটো পরিবর্তন ও সংরক্ষণ হয়েছে।"
                    } else {
                        jobMessage = result.exceptionOrNull()?.message ?: "কভার ফটো পরিবর্তন হয়নি।"
                    }
                }
            }
        }
    }

    if (accessToken != null) {
    MaterialTheme(colorScheme = if (useDarkTheme) darkColorScheme(primary = Color(0xFF90CAF9), secondary = Color(0xFF80CBC4)) else lightColorScheme(primary = Blue, secondary = Blue)) {
        CompositionLocalProvider(
            LocalAppLanguage provides appLanguage,
            LocalLayoutDirection provides if (appLanguage == "ar" || appLanguage == "ur") LayoutDirection.Rtl else LayoutDirection.Ltr,
            LocalDensity provides Density(LocalDensity.current.density, appFontScale)
        ) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = true,
            drawerContent = {
                ModalDrawerSheet {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("কাজের বাজার", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Blue)
                        when {
                            !profile?.fullName.isNullOrBlank() -> Text(profile!!.fullName, translate = false)
                            !signedInAccount.isNullOrBlank() -> Text(signedInAccount!!, translate = false)
                            else -> Text("অতিথি ব্যবহারকারী")
                        }
                        Text(when (profile?.role) { "admin" -> "অ্যাডমিন"; "employer" -> "কাজদাতা"; "worker" -> "কর্মী"; else -> "অতিথি" }, color = Blue)
                    }
                    HorizontalDivider()
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text(appText(appLanguage, "হোম", "Home", "होम", "ہوم", "الرئيسية")) }, selected = true,
                        onClick = { scope.launch { drawerState.close(); mainListState.animateScrollToItem(0) } },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.Search, contentDescription = null) },
                        label = { Text(appText(appLanguage, "কাজ খুঁজুন", "Find jobs", "काम खोजें", "کام تلاش کریں", "ابحث عن وظائف")) }, selected = false,
                        onClick = { scope.launch { drawerState.close(); mainListState.animateScrollToItem(0) } },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.Person, contentDescription = null) },
                        label = { Text(if (profile == null) appText(appLanguage, "লগইন / অ্যাকাউন্ট", "Login / Account", "लॉगिन / खाता", "لاگ اِن / اکاؤنٹ", "تسجيل الدخول / الحساب") else if (profile?.role == "admin") appText(appLanguage, "অ্যাডমিন প্রোফাইল", "Admin profile", "Admin profile", "Admin profile", "Admin profile") else appText(appLanguage, "আমার প্রোফাইল", "My profile", "मेरी प्रोफ़ाइल", "میری پروفائل", "ملفي الشخصي")) }, selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            if (profile == null) showLogin = true
                            else if (profile?.role == "admin") {
                                selectedPage = "admin"
                                scope.launch { mainListState.animateScrollToItem(0) }
                            } else {
                                profileFullName = profile?.fullName.orEmpty()
                                profileDistrict = profile?.district.orEmpty()
                                profileUpazila = profile?.upazila.orEmpty()
                                profileContactPhone = profile?.contactPhone?.ifBlank { profile?.authPhone.orEmpty() }.orEmpty()
                                profileCurrentAddress = profile?.currentAddress.orEmpty()
                                profilePermanentAddress = profile?.permanentAddress.orEmpty()
                                profileWorkType = profile?.workType.orEmpty()
                                profileSkills = profile?.skills.orEmpty()
                                profileAvatarUrl = profile?.avatarUrl.orEmpty()
                                profileOrganizationName = profile?.organizationName.orEmpty()
                                profileOrganizationType = profile?.organizationType.orEmpty()
                                profileOrganizationDetails = profile?.organizationDetails.orEmpty()
                                profileContactPerson = profile?.contactPerson.orEmpty()
                                profileExperience = profile?.experience.orEmpty()
                                profileAvailability = profile?.availability.orEmpty()
                                profileExpectedWage = profile?.expectedWage.orEmpty()
                                profilePortfolio = profile?.portfolio.orEmpty()
                                showProfileForm = true
                            }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                    if (profile?.role == "worker") {
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.ListAlt, contentDescription = null) },
                            label = { Text(appText(appLanguage, "আমার আবেদন", "My applications", "मेरे आवेदन", "میری درخواستیں", "طلباتي")) }, selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                val token = accessToken
                                if (token != null) {
                                    showMyApplicationsDialog = true; busy = true
                                    scope.launch {
                                        val result = MarketplaceRepository.getWorkerApplications(token)
                                        busy = false; myApplications = result.getOrNull().orEmpty()
                                        if (result.isFailure) jobMessage = result.exceptionOrNull()?.message ?: "আবেদন পাওয়া যায়নি।"
                                    }
                                }
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                    }
                    if (profile?.role == "employer") {
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.Work, contentDescription = null) },
                            label = { Text(appText(appLanguage, "নতুন কাজ পোস্ট", "Post a job", "नौकरी पोस्ट करें", "کام پوسٹ کریں", "انشر وظيفة")) }, selected = false,
                            onClick = { scope.launch { drawerState.close() }; showJobForm = true },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.ListAlt, contentDescription = null) },
                            label = { Text(appText(appLanguage, "কাজের আবেদন দেখুন", "View job applications", "नौकरी आवेदन देखें", "کام کی درخواستیں دیکھیں", "عرض طلبات الوظائف")) }, selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                val token = accessToken; val id = userId
                                if (token != null && id != null) {
                                    selectedEmployerJob = null; employerApplications = emptyList()
                                    showApplicationsDialog = true; busy = true
                                    scope.launch {
                                        val result = MarketplaceRepository.getEmployerJobs(token, id)
                                        busy = false; employerJobs = result.getOrNull().orEmpty()
                                        if (result.isFailure) jobMessage = result.exceptionOrNull()?.message ?: "কাজের তালিকা পাওয়া যায়নি।"
                                    }
                                }
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                    }
                    if (profile?.role == "admin") {
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null) },
                            label = { Text(appText(appLanguage, "অ্যাডমিন ড্যাশবোর্ড", "Admin dashboard", "एडमिन डैशबोर्ड", "ایڈمن ڈیش بورڈ", "لوحة تحكم المسؤول")) }, selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                selectedPage = "admin"
                                scope.launch { mainListState.animateScrollToItem(0) }
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                    }
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.ChatBubbleOutline, contentDescription = null) },
                        label = { Text(appText(appLanguage, "অভিযোগ ও সহায়তা", "Help & support", "शिकायत और सहायता", "شکایت اور مدد", "الشكاوى والدعم")) }, selected = false,
                        onClick = { scope.launch { drawerState.close() }; selectedPage = "support"; scope.launch { mainListState.animateScrollToItem(0) } },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.Person, contentDescription = null) },
                        label = { Text(appText(appLanguage, "মানুষ খুঁজুন", "Find people", "लोग खोजें", "لوگ تلاش کریں", "ابحث عن أشخاص")) }, selected = selectedPage == "people",
                        onClick = { scope.launch { drawerState.close() }; selectedPage = "people"; scope.launch { mainListState.animateScrollToItem(0) } },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.ListAlt, contentDescription = null) },
                        label = { Text(appText(appLanguage, "কমিউনিটি ফিচার", "Community", "समुदाय", "کمیونٹی", "المجتمع")) }, selected = selectedPage == "community",
                        onClick = { scope.launch { drawerState.close() }; selectedPage = "community"; scope.launch { mainListState.animateScrollToItem(0) } },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.ListAlt, contentDescription = null) },
                        label = { Text(appText(appLanguage, "পেজ", "Pages", "पेज", "صفحات", "الصفحات")) }, selected = selectedPage == "pages",
                        onClick = { scope.launch { drawerState.close() }; selectedPage = "pages"; scope.launch { mainListState.animateScrollToItem(0) } },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        label = { Text(appText(appLanguage, "অ্যাপ সেটিংস", "App settings", "ऐप सेटिंग्स", "ایپ کی ترتیبات", "إعدادات التطبيق")) }, selected = false,
                        onClick = { scope.launch { drawerState.close() }; showAppSettings = true },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.Logout, contentDescription = null) },
                        label = { Text(if (profile == null) appText(appLanguage, "লগইন করুন", "Log in", "लॉगिन करें", "لاگ اِن کریں", "تسجيل الدخول") else appText(appLanguage, "অ্যাকাউন্ট তথ্য", "Account information", "खाता जानकारी", "اکاؤنٹ کی معلومات", "معلومات الحساب")) }, selected = false,
                        onClick = { scope.launch { drawerState.close() }; showLogin = true },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(appText(appLanguage, "নিরাপদে কাজ খুঁজুন • নিরাপদে কাজ দিন", "Find work safely • Hire safely", "सुरक्षित रूप से काम खोजें • सुरक्षित रूप से काम दें", "محفوظ طریقے سے کام تلاش کریں • محفوظ طریقے سے کام دیں", "اعثر على عمل بأمان • وظّف بأمان"), modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
        ) {
        Scaffold(
            containerColor = Color(0xFFF3F6FA),
            topBar = {
                TopAppBar(
                    title = {
                        Text("কাজের বাজার", fontWeight = FontWeight.ExtraBold, color = Blue,
                            style = MaterialTheme.typography.headlineSmall)
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "মেনু খুলুন", tint = Blue)
                        }
                    },
                    actions = {
                        IconButton(onClick = { if (accessToken == null) showLogin = true else selectedPage = "media" }) {
                            Icon(Icons.Default.Add, contentDescription = "নতুন পোস্ট", tint = Color.Black)
                        }
                        IconButton(onClick = { selectedPage = "people"; scope.launch { mainListState.animateScrollToItem(0) } }) {
                            Icon(Icons.Default.Search, contentDescription = "খুঁজুন", tint = Color.Black)
                        }
                        IconButton(onClick = { selectedPage = "community"; scope.launch { mainListState.animateScrollToItem(0) } }) {
                            Icon(Icons.Default.Notifications, contentDescription = "নোটিফিকেশন", tint = Color.Black)
                        }
                        IconButton(onClick = { selectedPage = "messages"; scope.launch { mainListState.animateScrollToItem(0) } }) {
                            Icon(Icons.Default.Email, contentDescription = "মেসেজ", tint = Color.Black)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White, titleContentColor = Blue)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color.White, tonalElevation = 6.dp) {
                    NavigationBarItem(selected = selectedPage == "home", onClick = { selectedPage = "home"; scope.launch { mainListState.animateScrollToItem(0) } }, icon = { Icon(Icons.Default.Home, contentDescription = null) }, label = { Text("হোম") })
                    NavigationBarItem(selected = selectedPage == "people", onClick = { selectedPage = "people"; scope.launch { mainListState.animateScrollToItem(0) } }, icon = { Icon(Icons.Default.Person, contentDescription = null) }, label = { Text("বন্ধু") })
                    NavigationBarItem(selected = selectedPage == "jobs" || selectedPage == "workers", onClick = { selectedPage = "jobs"; scope.launch { mainListState.animateScrollToItem(0) } }, icon = { Icon(Icons.Default.Work, contentDescription = null) }, label = { Text("বাজার") })
                    NavigationBarItem(selected = selectedPage == "products", onClick = { selectedPage = "products"; scope.launch { mainListState.animateScrollToItem(0) } }, icon = { Icon(Icons.Default.ShoppingBag, contentDescription = null) }, label = { Text("পণ্য") })
                    NavigationBarItem(selected = selectedPage == "media", onClick = { selectedPage = "media"; scope.launch { mainListState.animateScrollToItem(0) } }, icon = { Icon(Icons.Default.ChatBubbleOutline, contentDescription = null) }, label = { Text("ভিডিও") })
                    NavigationBarItem(selected = selectedPage == "profile", onClick = { selectedPage = "profile"; scope.launch { mainListState.animateScrollToItem(0) } }, icon = { Icon(Icons.Default.Person, contentDescription = null) }, label = { Text("প্রোফাইল") })
                }
            }
        ) { padding ->
            LazyColumn(
                state = mainListState,
                modifier = Modifier.fillMaxSize().background(Color(0xFFF3F6FA)).padding(padding).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (selectedPage == "admin" && profile?.role == "admin") {
                    item {
                        AdminDashboardScreen(
                            profile = profile!!,
                            pendingJobs = adminJobs.size,
                            pendingEmployers = adminEmployerRequests.size,
                            onEditProfile = {
                                profileFullName = profile?.fullName.orEmpty()
                                profileDistrict = profile?.district.orEmpty()
                                profileUpazila = profile?.upazila.orEmpty()
                                profileContactPhone = profile?.contactPhone?.ifBlank { profile?.authPhone.orEmpty() }.orEmpty()
                                profileCurrentAddress = profile?.currentAddress.orEmpty()
                                profilePermanentAddress = profile?.permanentAddress.orEmpty()
                                profileWorkType = profile?.workType.orEmpty()
                                profileSkills = profile?.skills.orEmpty()
                                profileAvatarUrl = profile?.avatarUrl.orEmpty()
                                profileOrganizationName = profile?.organizationName.orEmpty()
                                profileOrganizationType = profile?.organizationType.orEmpty()
                                profileOrganizationDetails = profile?.organizationDetails.orEmpty()
                                profileContactPerson = profile?.contactPerson.orEmpty()
                                profileExperience = profile?.experience.orEmpty()
                                profileAvailability = profile?.availability.orEmpty()
                                profileExpectedWage = profile?.expectedWage.orEmpty()
                                profilePortfolio = profile?.portfolio.orEmpty()
                                showProfileForm = true
                            },
                            onManageUsers = {
                                val token = accessToken
                                if (token != null) scope.launch {
                                    busy = true
                                    val result = MarketplaceRepository.adminListProfiles(token)
                                    adminProfiles = result.getOrNull().orEmpty()
                                    busy = false
                                    if (result.isSuccess) showAdminUsersDialog = true
                                    else jobMessage = result.exceptionOrNull()?.message ?: "ব্যবহারকারীর তালিকা পাওয়া যায়নি।"
                                }
                            },
                            onOpenSettings = { showAppSettings = true },
                            onRefresh = {
                                val token = accessToken
                                if (token != null) scope.launch {
                                    busy = true
                                    val queues = MarketplaceRepository.getAdminQueues(token)
                                    adminJobs = queues.getOrNull()?.first.orEmpty()
                                    adminEmployerRequests = queues.getOrNull()?.second.orEmpty()
                                    busy = false
                                    jobMessage = if (queues.isSuccess) "অ্যাডমিন পর্যালোচনা তালিকা হালনাগাদ হয়েছে।" else queues.exceptionOrNull()?.message ?: "তালিকা পাওয়া যায়নি।"
                                }
                            }
                        )
                    }
                }
                if (selectedPage == "products") item {
                    ProductMarketplaceScreen(
                        token = accessToken,
                        userId = userId,
                        onLogin = { showLogin = true },
                        onOpenSeller = { viewedProfileId = it; selectedPage = "publicProfile"; scope.launch { mainListState.animateScrollToItem(0) } },
                        onMessageSeller = {
                            pendingMessageUserId = it
                            selectedPage = "messages"
                            scope.launch { mainListState.animateScrollToItem(0) }
                        }
                    )
                }
                if (selectedPage == "workers") item {
                    WorkerDirectoryScreen(
                        token = accessToken,
                        userId = userId,
                        isEmployer = profile?.role == "employer",
                        onLogin = { showLogin = true },
                        onOpenProfile = { viewedProfileId = it; selectedPage = "publicProfile"; scope.launch { mainListState.animateScrollToItem(0) } }
                    )
                }
                if (selectedPage == "support") item {
                    SupportCenterScreen(token = accessToken, userId = userId, onLogin = { showLogin = true })
                }
                if (selectedPage == "community") item {
                    CommunityFeaturesScreen(token = accessToken, userId = userId, onLogin = { showLogin = true })
                }
                if (selectedPage == "pages") item {
                    CommunityPagesScreen(token = accessToken, userId = userId, onLogin = { showLogin = true })
                }
                if (selectedPage == "people") item {
                    PeopleDirectoryScreen(
                        token = accessToken,
                        userId = userId,
                        onLogin = { showLogin = true },
                        onOpenProfile = { viewedProfileId = it; selectedPage = "publicProfile"; scope.launch { mainListState.animateScrollToItem(0) } }
                    )
                }
                if (selectedPage == "messages") item {
                    MessagesScreen(
                        token = accessToken,
                        userId = userId,
                        onLogin = { showLogin = true },
                        initialRecipientId = pendingMessageUserId
                    )
                }
                if (selectedPage == "media") item {
                    MediaHubScreen(token = accessToken, userId = userId, onLogin = { showLogin = true },
                        onOpenProfile = { viewedProfileId = it; selectedPage = "publicProfile"; scope.launch { mainListState.animateScrollToItem(0) } })
                }
                if (selectedPage == "publicProfile" && viewedProfileId != null) item {
                    PublicWorkerProfileLoader(
                        token = accessToken,
                        viewerId = userId,
                        profileId = viewedProfileId,
                        onLogin = { showLogin = true },
                        onOpenProfile = { viewedProfileId = it },
                        onEditOwnProfile = {
                            profile?.let { own ->
                                profileFullName = own.fullName
                                profileDistrict = own.district
                                profileUpazila = own.upazila
                                profileContactPhone = own.contactPhone.ifBlank { own.authPhone }
                                profileCurrentAddress = own.currentAddress
                                profilePermanentAddress = own.permanentAddress
                                profileWorkType = own.workType
                                profileSkills = own.skills
                                profileAvatarUrl = own.avatarUrl
                                profileOrganizationName = own.organizationName
                                profileOrganizationType = own.organizationType
                                profileOrganizationDetails = own.organizationDetails
                                profileContactPerson = own.contactPerson
                                profileExperience = own.experience
                                profileAvailability = own.availability
                                profileExpectedWage = own.expectedWage
                                profilePortfolio = own.portfolio
                                showProfileForm = true
                            }
                        },
                        onChangeOwnCoverPhoto = { if (!busy) coverPhotoPicker.launch("image/*") }
                    )
                    OutlinedButton(onClick = { selectedPage = "home"; scope.launch { mainListState.animateScrollToItem(0) } }) {
                        Text("← নিউজ ফিডে ফিরে যান")
                    }
                }
                if (selectedPage == "activity") item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("আপনার কার্যক্রম", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            when (profile?.role) {
                                "worker" -> {
                                    Text("আপনার পাঠানো কাজের আবেদন ও সেগুলোর অবস্থা এখানে দেখুন।")
                                    Button(enabled = !busy, onClick = {
                                        val token = accessToken
                                        if (token == null) showLogin = true else {
                                            busy = true
                                            scope.launch {
                                                val result = MarketplaceRepository.getWorkerApplications(token)
                                                myApplications = result.getOrNull().orEmpty()
                                                busy = false
                                                if (result.isFailure) jobMessage = result.exceptionOrNull()?.message ?: "আবেদন পাওয়া যায়নি।"
                                                showMyApplicationsDialog = true
                                            }
                                        }
                                    }, modifier = Modifier.fillMaxWidth()) {
                                        Text(if (busy) "লোড হচ্ছে…" else "আমার আবেদন দেখুন")
                                    }
                                }
                                "employer" -> {
                                    Text("আপনার পোস্ট করা কাজ, আবেদনকারী এবং কর্মী নির্বাচনের কাজ এখান থেকে পরিচালনা করুন।")
                                    Button(enabled = !busy, onClick = {
                                        val token = accessToken
                                        val id = userId
                                        if (token == null || id == null) showLogin = true else {
                                            busy = true
                                            scope.launch {
                                                val result = MarketplaceRepository.getEmployerJobs(token, id)
                                                employerJobs = result.getOrNull().orEmpty()
                                                selectedEmployerJob = null
                                                employerApplications = emptyList()
                                                busy = false
                                                if (result.isFailure) jobMessage = result.exceptionOrNull()?.message ?: "কাজের তালিকা পাওয়া যায়নি।"
                                                showApplicationsDialog = true
                                            }
                                        }
                                    }, modifier = Modifier.fillMaxWidth()) {
                                        Text(if (busy) "লোড হচ্ছে…" else "আমার পোস্ট ও আবেদন দেখুন")
                                    }
                                    OutlinedButton(onClick = { showJobForm = true }, modifier = Modifier.fillMaxWidth()) {
                                        Text("নতুন কাজ পোস্ট করুন")
                                    }
                                }
                                "admin" -> {
                                    Text("কাজ ও কাজদাতা আবেদনের পর্যালোচনা এখানে পরিচালনা করুন।")
                                    Button(enabled = !busy, onClick = {
                                        val token = accessToken
                                        if (token != null) scope.launch {
                                            busy = true
                                            val queues = MarketplaceRepository.getAdminQueues(token)
                                            adminJobs = queues.getOrNull()?.first.orEmpty()
                                            adminEmployerRequests = queues.getOrNull()?.second.orEmpty()
                                            busy = false
                                            jobMessage = if (queues.isSuccess) "অ্যাডমিন তালিকা হালনাগাদ হয়েছে।" else queues.exceptionOrNull()?.message ?: "তালিকা পাওয়া যায়নি।"
                                            selectedPage = "home"
                                        }
                                    }, modifier = Modifier.fillMaxWidth()) {
                                        Text(if (busy) "লোড হচ্ছে…" else "অ্যাডমিন পর্যালোচনা খুলুন")
                                    }
                                }
                                else -> {
                                    Text("লগইন করে আপনার আবেদন বা কাজদাতার পোস্টের অগ্রগতি দেখতে পারবেন।")
                                    Button(onClick = { showLogin = true }, modifier = Modifier.fillMaxWidth()) {
                                        Text("লগইন / অ্যাকাউন্ট খুলুন")
                                    }
                                }
                            }
                        }
                    }
                }
                if (selectedPage == "home") {
                item { Card { Text(connectionStatus, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall) } }
                if (appAnnouncement.isNotBlank()) item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF2FF))) {
                        Text("ঘোষণা: $appAnnouncement", modifier = Modifier.padding(12.dp), color = Blue)
                    }
                }
                if (maintenanceMode) item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))) {
                        Text("অ্যাপ রক্ষণাবেক্ষণ চলছে। কিছু সুবিধা সাময়িকভাবে সীমিত থাকতে পারে।", modifier = Modifier.padding(12.dp))
                    }
                }
                item { StoriesSection(token = accessToken, userId = userId, onLogin = { showLogin = true }) }
                item {
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.size(42.dp).clip(CircleShape).background(Color(0xFFE6EEF9)), contentAlignment = androidx.compose.ui.Alignment.Center) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = Blue)
                            }
                            Text("কী ভাবছেন? কাজের খবর, অভিজ্ঞতা বা ছবি শেয়ার করুন", modifier = Modifier.weight(1f), color = Color.DarkGray)
                            IconButton(onClick = { if (accessToken == null) showLogin = true else selectedPage = "media" }) {
                                Icon(Icons.Default.Add, contentDescription = "পোস্ট তৈরি", tint = Blue)
                            }
                        }
                        HorizontalDivider()
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                            TextButton(onClick = { if (accessToken == null) showLogin = true else selectedPage = "media" }) { Text("📷 ছবি") }
                            TextButton(onClick = { if (accessToken == null) showLogin = true else selectedPage = "media" }) { Text("🎥 ভিডিও") }
                            TextButton(onClick = { selectedPage = "jobs" }) { Text("💼 কাজ") }
                        }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val tiles = listOf(
                            Triple("কাজের খবর", Color(0xFFDBEAFE), "jobs"),
                            Triple("পণ্য বাজার", Color(0xFFFFEDD5), "products"),
                            Triple("কর্মী খুঁজুন", Color(0xFFD1FAE5), "people"),
                            Triple("কমিউনিটি", Color(0xFFFCE7F3), "community"),
                            Triple("ভিডিও", Color(0xFFEDE9FE), "media")
                        )
                        tiles.forEach { tile ->
                            Card(
                                onClick = { selectedPage = tile.third; scope.launch { mainListState.animateScrollToItem(0) } },
                                modifier = Modifier.width(126.dp).height(104.dp),
                                colors = CardDefaults.cardColors(containerColor = tile.second)
                            ) {
                                Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                    Text(when(tile.third) { "jobs" -> "💼"; "people" -> "👥"; "community" -> "🌐"; "products" -> "🛍️"; else -> "🎬" }, style = MaterialTheme.typography.headlineSmall)
                                    Text(tile.first, translate = false, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                item {
                    MediaHubScreen(token = accessToken, userId = userId, onLogin = { showLogin = true },
                        onOpenProfile = { viewedProfileId = it; selectedPage = "publicProfile"; scope.launch { mainListState.animateScrollToItem(0) } })
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))) {
                        Column(Modifier.padding(14.dp)) {
                            Text("নিরাপদ পরীক্ষামূলক সংস্করণ", fontWeight = FontWeight.Bold, color = Color(0xFF8A4B08))
                            Text("প্রকাশিত কাজ দেখতে লগইন লাগবে না। আবেদন করতে বিনামূল্যে অ্যাকাউন্ট খুলুন।")
                            Text("বাস্তব কাজের বিজ্ঞাপন প্রকাশের আগে নিয়োগদাতার অনুমোদন প্রয়োজন।")
                        }
                    }
                }
                item {
                    Text("বাংলাদেশের কাজের বাজার", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("জেলা ও উপজেলা অনুযায়ী প্রকাশিত কাজ দেখুন। কাজ ব্রাউজ করতে অ্যাকাউন্ট প্রয়োজন নেই।")
                    Button(onClick = { showLogin = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (signedInAccount == null) "ইমেইল বা মোবাইল দিয়ে শুরু করুন" else "অ্যাকাউন্ট দেখুন")
                    }
                }
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF7F0)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("📣 কাজের বাজারে প্রচার করুন", fontWeight = FontWeight.Bold, color = Color(0xFF126B45))
                            Text(
                                "আপনার প্রতিষ্ঠানের কাজ বা সেবার খবর সবার কাছে পৌঁছে দিন। আপাতত কাজের পোস্ট প্রকাশ বিনামূল্যে।",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            OutlinedButton(
                                onClick = {
                                    if (profile?.role == "employer") showJobForm = true
                                    else if (profile == null) showLogin = true
                                    else showEmployerForm = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("কাজ বা সেবার পোস্ট দিন") }
                            Text("এটি কাজের বাজারের নিজস্ব প্রচার ব্যানার; বাইরের পেইড বিজ্ঞাপন এখনো চালু নয়।",
                                style = MaterialTheme.typography.labelSmall, color = Color(0xFF4E6659))
                        }
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("আপনার প্রয়োজনীয় বিভাগ", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("এক চাপেই প্রয়োজনীয় পেজে যান।")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { selectedPage = "jobs" }, modifier = Modifier.weight(1f)) { Text("🔎 কাজ খুঁজুন") }
                            OutlinedButton(onClick = {
                                if (profile?.role == "employer") showJobForm = true
                                else if (profile == null) showLogin = true
                                else showEmployerForm = true
                            }, modifier = Modifier.weight(1f)) { Text("➕ কাজ পোস্ট") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { selectedPage = "workers" }, modifier = Modifier.weight(1f)) { Text("👷 কর্মী খুঁজুন") }
                            OutlinedButton(onClick = { selectedPage = "messages" }, modifier = Modifier.weight(1f)) { Text("💬 মেসেজ") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { selectedPage = "media" }, modifier = Modifier.weight(1f)) { Text("🎬 ভিডিও ও পোস্ট") }
                            OutlinedButton(onClick = { selectedPage = "activity" }, modifier = Modifier.weight(1f)) { Text("📋 আমার কার্যক্রম") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { selectedPage = "pages" }, modifier = Modifier.weight(1f)) { Text("📄 পেজ ও নিউজ ফিড") }
                            Spacer(Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { selectedPage = "profile"; if (profile == null) showLogin = true }, modifier = Modifier.weight(1f)) { Text("👤 প্রোফাইল") }
                            OutlinedButton(onClick = { selectedPage = "support" }, modifier = Modifier.weight(1f)) { Text("🛟 সহায়তা") }
                        }
                    }
                }
                }
                if (selectedPage == "profile" && profile != null && profile?.role != "worker") {
                    item {
                        val currentProfile = profile!!
                        val isEmployerProfile = currentProfile.role == "employer"
                        val displayName = currentProfile.fullName.ifBlank { "নাম যোগ করা হয়নি" }
                        val roleLabel = when (currentProfile.role) {
                            "employer" -> "কাজদাতা / প্রতিষ্ঠান"
                            "admin" -> "অ্যাডমিন"
                            else -> "কর্মী / কাজপ্রার্থী"
                        }
                        val areaLabel = listOfNotNull(currentProfile.district.takeIf { it.isNotBlank() }, currentProfile.upazila.takeIf { it.isNotBlank() }).joinToString(", ").ifBlank { "এলাকা যোগ করা হয়নি" }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.extraLarge,
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(156.dp)
                                        .background(
                                            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                                colors = if (isEmployerProfile) listOf(Color(0xFF123B70), Color(0xFF3B82B8), Color(0xFFB8D9F2))
                                                else listOf(Color(0xFF075B48), Color(0xFF239B78), Color(0xFFBCE8D8))
                                            )
                                        )
                                ) {
                                    Text(
                                        if (isEmployerProfile) "কাজদাতা পরিচিতি" else "আমার কর্মী প্রোফাইল",
                                        modifier = Modifier.align(androidx.compose.ui.Alignment.BottomStart).padding(16.dp),
                                        color = Color.White, fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                }
                                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = androidx.compose.ui.Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Box(
                                            modifier = Modifier.padding(top = 0.dp).size(94.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFE7EEF7)),
                                            contentAlignment = androidx.compose.ui.Alignment.Center
                                        ) {
                                            if (currentProfile.avatarUrl.isNotBlank()) {
                                                AsyncImage(model = currentProfile.avatarUrl, contentDescription = "প্রোফাইল ছবি",
                                                    modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                                            } else {
                                                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(52.dp), tint = Blue)
                                            }
                                        }
                                        Column(Modifier.weight(1f).padding(bottom = 5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(displayName, translate = false, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                            Text(roleLabel, color = Blue, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    Text("📍 $areaLabel", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AssistChip(onClick = {}, label = { Text("কাজের বাজার সদস্য") }, leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) })
                                        AssistChip(onClick = {}, label = { Text(if (isEmployerProfile) "নিয়োগদাতা" else "কর্মী") })
                                    }
                                    if (currentProfile.role == "worker" && userId != null) {
                                        ProfileFollowCard(
                                            token = accessToken,
                                            viewerId = userId,
                                            profileId = userId,
                                            onLogin = { showLogin = true }
                                        )
                                    }
                                    Button(onClick = {
                                        profileFullName = currentProfile.fullName
                                        profileDistrict = currentProfile.district
                                        profileUpazila = currentProfile.upazila
                                        profileContactPhone = currentProfile.contactPhone.ifBlank { currentProfile.authPhone }
                                        profileCurrentAddress = currentProfile.currentAddress
                                        profilePermanentAddress = currentProfile.permanentAddress
                                        profileWorkType = currentProfile.workType
                                        profileSkills = currentProfile.skills
                                        profileAvatarUrl = currentProfile.avatarUrl
                                        profileOrganizationName = currentProfile.organizationName
                                        profileOrganizationType = currentProfile.organizationType
                                        profileOrganizationDetails = currentProfile.organizationDetails
                                        profileContactPerson = currentProfile.contactPerson
                                        profileExperience = currentProfile.experience
                                        profileAvailability = currentProfile.availability
                                        profileExpectedWage = currentProfile.expectedWage
                                        profilePortfolio = currentProfile.portfolio
                                        showProfileForm = true
                                    }, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Default.Person, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("প্রোফাইল সম্পাদনা করুন")
                                    }
                                    HorizontalDivider()
                                    Text(if (isEmployerProfile) "প্রতিষ্ঠান সম্পর্কে" else "আমার পরিচিতি", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    if (isEmployerProfile) {
                                        ProfileInfoRow("প্রতিষ্ঠান", currentProfile.organizationName)
                                        ProfileInfoRow("প্রতিষ্ঠানের ধরন", currentProfile.organizationType)
                                        ProfileInfoRow("যোগাযোগকারী", currentProfile.contactPerson)
                                        ProfileInfoRow("প্রতিষ্ঠান পরিচিতি", currentProfile.organizationDetails)
                                    } else if (currentProfile.role == "worker") {
                                        ProfileInfoRow("কাজের ধরন", currentProfile.workType)
                                        ProfileInfoRow("দক্ষতা", currentProfile.skills)
                                        ProfileInfoRow("অভিজ্ঞতা", currentProfile.experience)
                                        ProfileInfoRow("কাজের সময়", currentProfile.availability)
                                        ProfileInfoRow("প্রত্যাশিত মজুরি", currentProfile.expectedWage.ifBlank { "আলোচনা সাপেক্ষ" })
                                        ProfileInfoRow("কাজের নমুনা", currentProfile.portfolio)
                                    }
                                    ProfileInfoRow("মোবাইল", currentProfile.contactPhone.ifBlank { currentProfile.authPhone })
                                    ProfileInfoRow("বর্তমান ঠিকানা", currentProfile.currentAddress)
                                    ProfileInfoRow("স্থায়ী ঠিকানা", currentProfile.permanentAddress)
                                    if (currentProfile.role == "worker") {
                                        MediaPostsSection(
                                            token = accessToken,
                                            userId = userId,
                                            onLogin = { showLogin = true },
                                            profileUserId = userId,
                                            onOpenProfile = { viewedProfileId = it; selectedPage = "publicProfile" }
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    if (currentProfile.role == "worker") {
                                        OutlinedButton(onClick = { showEmployerForm = true }, modifier = Modifier.fillMaxWidth()) {
                                            Text("কাজদাতা হতে আবেদন করুন")
                                        }
                                        OutlinedButton(onClick = {
                                            val token = accessToken
                                            if (token != null) {
                                                showMyApplicationsDialog = true
                                                busy = true
                                                scope.launch {
                                                    val result = MarketplaceRepository.getWorkerApplications(token)
                                                    busy = false
                                                    myApplications = result.getOrNull().orEmpty()
                                                    if (result.isFailure) jobMessage = result.exceptionOrNull()?.message ?: "আবেদন পাওয়া যায়নি।"
                                                }
                                            }
                                        }, modifier = Modifier.fillMaxWidth()) { Text("আমার আবেদনগুলো দেখুন") }
                                    }
                                    if (isEmployerProfile) {
                                        Button(onClick = { showJobForm = true }, modifier = Modifier.fillMaxWidth()) { Text("নতুন কাজ পোস্ট করুন") }
                                        OutlinedButton(onClick = {
                                            val token = accessToken
                                            val id = userId
                                            if (token != null && id != null) {
                                                selectedEmployerJob = null
                                                employerApplications = emptyList()
                                                showApplicationsDialog = true
                                                busy = true
                                                scope.launch {
                                                    val result = MarketplaceRepository.getEmployerJobs(token, id)
                                                    busy = false
                                                    employerJobs = result.getOrNull().orEmpty()
                                                    if (result.isFailure) jobMessage = result.exceptionOrNull()?.message ?: "কাজের তালিকা পাওয়া যায়নি।"
                                                }
                                            }
                                        }, modifier = Modifier.fillMaxWidth()) { Text("কাজের আবেদনগুলো দেখুন") }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }
                            }
                        }
                    }
                }
                if (selectedPage == "profile" && profile?.role == "worker") item {
                    val currentProfile = profile!!
                    WorkerProfileScreen(
                        profile = currentProfile,
                        profileId = userId,
                        viewerId = userId,
                        token = accessToken,
                        isOwnProfile = true,
                        onEdit = {
                            profileFullName = currentProfile.fullName
                            profileDistrict = currentProfile.district
                            profileUpazila = currentProfile.upazila
                            profileContactPhone = currentProfile.contactPhone.ifBlank { currentProfile.authPhone }
                            profileCurrentAddress = currentProfile.currentAddress
                            profilePermanentAddress = currentProfile.permanentAddress
                            profileWorkType = currentProfile.workType
                            profileSkills = currentProfile.skills
                            profileAvatarUrl = currentProfile.avatarUrl
                            profileOrganizationName = currentProfile.organizationName
                            profileOrganizationType = currentProfile.organizationType
                            profileOrganizationDetails = currentProfile.organizationDetails
                            profileContactPerson = currentProfile.contactPerson
                            profileExperience = currentProfile.experience
                            profileAvailability = currentProfile.availability
                            profileExpectedWage = currentProfile.expectedWage
                            profilePortfolio = currentProfile.portfolio
                            showProfileForm = true
                        },
                        onLogin = { showLogin = true },
                        onOpenProfile = { viewedProfileId = it; selectedPage = "publicProfile" },
                        onChangeCoverPhoto = { if (!busy) coverPhotoPicker.launch("image/*") }
                    )
                }
                if (selectedPage == "profile" && profile == null) item {
                    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("আপনার প্রোফাইল", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("প্রোফাইল দেখতে ও সম্পাদনা করতে লগইন করুন।")
                        Button(onClick = { showLogin = true }, modifier = Modifier.fillMaxWidth()) { Text("লগইন / অ্যাকাউন্ট খুলুন") }
                    } }
                }
                if (selectedPage == "home" || selectedPage == "jobs") {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (selectedPage == "home") "সাম্প্রতিক কাজ" else "প্রকাশিত কাজ", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = jobSearch, onValueChange = { jobSearch = it.take(100) },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            label = { Text("কাজের নাম বা শব্দ দিয়ে খুঁজুন") }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = districtFilter, onValueChange = { districtFilter = it.take(60) },
                                modifier = Modifier.weight(1f), singleLine = true,
                                label = { Text("জেলা") }
                            )
                            OutlinedTextField(
                                value = upazilaFilter, onValueChange = { upazilaFilter = it.take(60) },
                                modifier = Modifier.weight(1f), singleLine = true,
                                label = { Text("উপজেলা") }
                            )
                        }
                        OutlinedTextField(
                            value = categoryFilter, onValueChange = { categoryFilter = it.take(60) },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            label = { Text("কাজের বিভাগ") }
                        )
                        if (profile?.role == "worker") {
                            OutlinedButton(onClick = { showSavedOnly = !showSavedOnly }, modifier = Modifier.fillMaxWidth()) {
                                Text(if (showSavedOnly) "সব কাজ দেখুন" else "সংরক্ষিত কাজ দেখুন (${savedJobIds.size})")
                            }
                        }
                        Text("দেখানো হচ্ছে: ${filteredJobs.size}টি কাজ", style = MaterialTheme.typography.bodySmall)
                    }
                }
                val visibleJobs = if (selectedPage == "home") filteredJobs.take(3) else filteredJobs
                if (jobs.isEmpty()) {
                    item { Text(jobMessage, style = MaterialTheme.typography.bodyMedium) }
                } else if (visibleJobs.isEmpty()) {
                    item { Text("এই অনুসন্ধান বা এলাকার সঙ্গে মেলে এমন কোনো কাজ পাওয়া যায়নি। ফিল্টার পরিবর্তন করে দেখুন।", style = MaterialTheme.typography.bodyMedium) }
                } else {
                    items(visibleJobs, key = { it.id }) { job ->
                        Card {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(job.title, translate = false, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                Text("${job.category} • ${job.district}${if (job.upazila.isNotBlank()) ", ${job.upazila}" else ""}")
                                Text(job.description, translate = false, maxLines = 4)
                                Text("কর্মীর মজুরি: ৳${job.wagePaisa / 100}", color = Blue, fontWeight = FontWeight.Bold)
                                if (profile?.role == "worker") {
                                    OutlinedButton(enabled = !busy, onClick = {
                                        val token = accessToken
                                        val id = userId
                                        if (token != null && id != null) scope.launch {
                                            val shouldSave = job.id !in savedJobIds
                                            val result = MarketplaceRepository.setJobSaved(token, id, job.id, shouldSave)
                                            if (result.isSuccess) {
                                                savedJobIds = if (shouldSave) savedJobIds + job.id else savedJobIds - job.id
                                                jobMessage = if (shouldSave) "কাজটি সংরক্ষিত হয়েছে।" else "সংরক্ষিত তালিকা থেকে সরানো হয়েছে।"
                                            } else {
                                                jobMessage = result.exceptionOrNull()?.message ?: "কাজ সংরক্ষণ করা যায়নি।"
                                            }
                                        }
                                    }, modifier = Modifier.fillMaxWidth()) {
                                        Text(if (job.id in savedJobIds) "★ সংরক্ষিত — সরাতে চাপ দিন" else "☆ কাজটি সংরক্ষণ করুন")
                                    }
                                }
                                if (profile?.role == "worker") {
                                    Button(onClick = {
                                        val token = accessToken
                                        if (token != null) scope.launch {
                                            val result = MarketplaceRepository.applyToJob(token, job.id)
                                            jobMessage = if (result.isSuccess) "আবেদন জমা হয়েছে।" else result.exceptionOrNull()?.message ?: "আবেদন করা যায়নি।"
                                        }
                                    }, modifier = Modifier.fillMaxWidth()) { Text("এই কাজে আবেদন করুন") }
                                }
                            }
                        }
                    }
                }
                if (profile?.role == "admin") {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF2FF))) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("অ্যাডমিন ড্যাশবোর্ড", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Blue)
                                Text("অপেক্ষমাণ কাজ: ${adminJobs.size}টি")
                                Text("কাজদাতা আবেদন: ${adminEmployerRequests.size}টি")
                                OutlinedButton(onClick = { showAppSettings = true }, modifier = Modifier.fillMaxWidth()) { Text("অ্যাপ সেটিংস পরিচালনা") }
                                OutlinedButton(enabled = !busy, onClick = {
                                    val token = accessToken
                                    if (token != null) scope.launch {
                                        busy = true
                                        val result = MarketplaceRepository.adminListProfiles(token)
                                        adminProfiles = result.getOrNull().orEmpty()
                                        busy = false
                                        if (result.isSuccess) showAdminUsersDialog = true
                                        else jobMessage = result.exceptionOrNull()?.message ?: "ব্যবহারকারী তালিকা পাওয়া যায়নি।"
                                    }
                                }, modifier = Modifier.fillMaxWidth()) { Text("ব্যবহারকারী পরিচালনা") }
                                OutlinedButton(enabled = !busy, onClick = {
                                    val token = accessToken
                                    if (token != null) scope.launch {
                                        busy = true
                                        val result = MarketplaceRepository.adminListContentReports(token)
                                        adminContentReports = result.getOrNull().orEmpty()
                                        busy = false
                                        jobMessage = if (result.isSuccess) "অভিযোগের তালিকা হালনাগাদ হয়েছে।" else result.exceptionOrNull()?.message ?: "অভিযোগ লোড হয়নি।"
                                    }
                                }, modifier = Modifier.fillMaxWidth()) { Text("অভিযোগ / রিপোর্ট পরিচালনা") }
                                OutlinedButton(enabled = !busy, onClick = {
                                    val token = accessToken
                                    if (token != null) scope.launch {
                                        busy = true
                                        val result = MarketplaceRepository.adminListSupportTickets(token)
                                        adminSupportTickets = result.getOrNull().orEmpty()
                                        busy = false
                                        jobMessage = if (result.isSuccess) "সহায়তার আবেদন লোড হয়েছে।" else result.exceptionOrNull()?.message ?: "সহায়তার আবেদন লোড হয়নি।"
                                    }
                                }, modifier = Modifier.fillMaxWidth()) { Text("সহায়তা আবেদন পরিচালনা") }
                                OutlinedButton(enabled = !busy, onClick = {
                                    val token = accessToken
                                    if (token != null) scope.launch {
                                        busy = true
                                        val result = MarketplaceRepository.adminListWorkerVerificationRequests(token)
                                        adminWorkerVerificationRequests = result.getOrNull().orEmpty()
                                        busy = false
                                        jobMessage = if (result.isSuccess) "কর্মী যাচাইকরণের আবেদন লোড হয়েছে।" else result.exceptionOrNull()?.message ?: "কর্মী যাচাইকরণের আবেদন লোড হয়নি।"
                                    }
                                }, modifier = Modifier.fillMaxWidth()) { Text("কর্মী যাচাইকরণ আবেদন পরিচালনা") }
                            }
                        }
                        Text("অ্যাডমিন পর্যালোচনা", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Button(onClick = {
                            val token = accessToken
                            if (token != null) scope.launch {
                                val queues = MarketplaceRepository.getAdminQueues(token)
                                adminJobs = queues.getOrNull()?.first.orEmpty()
                                adminEmployerRequests = queues.getOrNull()?.second.orEmpty()
                                jobMessage = if (queues.isSuccess) "পর্যালোচনা তালিকা হালনাগাদ হয়েছে।" else queues.exceptionOrNull()?.message ?: "তালিকা পাওয়া যায়নি।"
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("পর্যালোচনা তালিকা হালনাগাদ") }
                    }
                    item { Text("অভিযোগ / রিপোর্ট", fontWeight = FontWeight.Bold) }
                    if (adminContentReports.isEmpty()) item { Text("এখন কোনো রিপোর্ট লোড করা হয়নি। রিপোর্ট পরিচালনা বোতামে চাপ দিয়ে তালিকা আনুন।") }
                    items(adminContentReports, key = { "content-report-${it.id}" }) { report ->
                        Card {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("বিষয়: ${report.targetType} • ${report.reason}", fontWeight = FontWeight.Bold)
                                Text("রিপোর্টকারী: ${report.reporterName.ifBlank { "নাম পাওয়া যায়নি" }}")
                                Text("আইডি: ${report.targetId}", style = MaterialTheme.typography.bodySmall)
                                if (report.details.isNotBlank()) Text(report.details)
                                Text("অবস্থা: " + when(report.status) { "open" -> "নতুন"; "in_review" -> "পর্যালোচনায়"; "resolved" -> "সমাধান"; "dismissed" -> "বাতিল"; else -> report.status })
                                if (report.status == "open" || report.status == "in_review") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(onClick = {
                                            val token = accessToken
                                            if (token != null) scope.launch {
                                                val res = MarketplaceRepository.adminUpdateContentReport(token, report.id, "in_review")
                                                if (res.isSuccess) adminContentReports = adminContentReports.map { if (it.id == report.id) it.copy(status = "in_review") else it }
                                                jobMessage = if (res.isSuccess) "রিপোর্ট পর্যালোচনায় নেওয়া হয়েছে।" else res.exceptionOrNull()?.message ?: "আপডেট ব্যর্থ"
                                            }
                                        }) { Text("পর্যালোচনা") }
                                        Button(onClick = {
                                            val token = accessToken
                                            if (token != null) scope.launch {
                                                val res = MarketplaceRepository.adminUpdateContentReport(token, report.id, "resolved")
                                                if (res.isSuccess) adminContentReports = adminContentReports.map { if (it.id == report.id) it.copy(status = "resolved") else it }
                                                jobMessage = if (res.isSuccess) "রিপোর্ট সমাধান হয়েছে।" else res.exceptionOrNull()?.message ?: "আপডেট ব্যর্থ"
                                            }
                                        }) { Text("সমাধান") }
                                        OutlinedButton(onClick = {
                                            val token = accessToken
                                            if (token != null) scope.launch {
                                                val res = MarketplaceRepository.adminUpdateContentReport(token, report.id, "dismissed")
                                                if (res.isSuccess) adminContentReports = adminContentReports.map { if (it.id == report.id) it.copy(status = "dismissed") else it }
                                                jobMessage = if (res.isSuccess) "রিপোর্ট বাতিল হয়েছে।" else res.exceptionOrNull()?.message ?: "আপডেট ব্যর্থ"
                                            }
                                        }) { Text("বাতিল") }
                                    }
                                }
                            }
                        }
                    }
                    item { Text("সহায়তা ও অভিযোগের আবেদন", fontWeight = FontWeight.Bold) }
                    if (adminSupportTickets.isEmpty()) item { Text("সহায়তা আবেদন লোড করতে অ্যাডমিন বোতাম চাপুন; নতুন আবেদন থাকলে এখানে দেখাবে।") }
                    items(adminSupportTickets, key = { "support-ticket-" + it.id }) { ticket ->
                        Card {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(ticket.subject, fontWeight = FontWeight.Bold)
                                Text("ব্যবহারকারী: " + ticket.userName.ifBlank { "নাম পাওয়া যায়নি" } + " • বিভাগ: " + ticket.category)
                                Text(ticket.body)
                                Text("অবস্থা: " + when(ticket.status) {
                                    "open", "pending" -> "নতুন"
                                    "in_progress" -> "চলমান"
                                    "resolved" -> "সমাধান"
                                    "closed" -> "বন্ধ"
                                    else -> ticket.status
                                })
                                if (ticket.adminReply.isNotBlank()) Text("আগের অ্যাডমিন উত্তর: " + ticket.adminReply)
                                OutlinedTextField(
                                    value = adminTicketReplies[ticket.id] ?: ticket.adminReply,
                                    onValueChange = { adminTicketReplies = adminTicketReplies + (ticket.id to it.take(3000)) },
                                    label = { Text("অ্যাডমিন উত্তর") }, minLines = 2, maxLines = 5,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = {
                                        val token = accessToken
                                        if (token != null) scope.launch {
                                            val reply = adminTicketReplies[ticket.id] ?: ticket.adminReply
                                            val result = MarketplaceRepository.adminUpdateSupportTicket(token, ticket.id, "in_progress", reply)
                                            if (result.isSuccess) adminSupportTickets = adminSupportTickets.map { if (it.id == ticket.id) it.copy(status = "in_progress", adminReply = reply) else it }
                                            jobMessage = if (result.isSuccess) "আবেদনটি চলমান হিসেবে সংরক্ষণ হয়েছে।" else result.exceptionOrNull()?.message ?: "আপডেট ব্যর্থ"
                                        }
                                    }) { Text("চলমান") }
                                    Button(onClick = {
                                        val token = accessToken
                                        if (token != null) scope.launch {
                                            val reply = adminTicketReplies[ticket.id] ?: ticket.adminReply
                                            val result = MarketplaceRepository.adminUpdateSupportTicket(token, ticket.id, "resolved", reply)
                                            if (result.isSuccess) adminSupportTickets = adminSupportTickets.map { if (it.id == ticket.id) it.copy(status = "resolved", adminReply = reply) else it }
                                            jobMessage = if (result.isSuccess) "আবেদন সমাধান করে উত্তর সংরক্ষণ হয়েছে।" else result.exceptionOrNull()?.message ?: "আপডেট ব্যর্থ"
                                        }
                                    }) { Text("সমাধান ও উত্তর") }
                                }
                            }
                        }
                    }
                    item { Text("কর্মী যাচাইকরণ আবেদন", fontWeight = FontWeight.Bold) }
                    if (adminWorkerVerificationRequests.isEmpty()) {
                        item { Text("আবেদন লোড করতে অ্যাডমিন ড্যাশবোর্ডের ‘কর্মী যাচাইকরণ আবেদন পরিচালনা’ বোতাম চাপুন।") }
                    }
                    items(adminWorkerVerificationRequests, key = { "worker-verification-${it.id}" }) { verification ->
                        Card {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(verification.workerName.ifBlank { "নাম পাওয়া যায়নি" }, fontWeight = FontWeight.Bold)
                                Text(listOf(verification.district, verification.upazila).filter { it.isNotBlank() }.joinToString(" • "))
                                if (verification.workType.isNotBlank()) Text("কাজের ধরন: " + verification.workType)
                                if (verification.skills.isNotBlank()) Text("দক্ষতা: " + verification.skills)
                                if (verification.experience.isNotBlank()) Text("অভিজ্ঞতা: " + verification.experience)
                                Text("আবেদনের বিবরণ", fontWeight = FontWeight.SemiBold)
                                Text(verification.details)
                                OutlinedTextField(
                                    value = adminVerificationNotes[verification.id] ?: "",
                                    onValueChange = { adminVerificationNotes = adminVerificationNotes + (verification.id to it.take(1000)) },
                                    label = { Text("অ্যাডমিন নোট / সিদ্ধান্তের কারণ") },
                                    supportingText = { Text("প্রত্যাখ্যান করলে কারণ লিখুন। সর্বোচ্চ ১০০০ অক্ষর।") },
                                    minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(enabled = !busy, onClick = {
                                        val token = accessToken
                                        if (token != null) {
                                            busy = true
                                            scope.launch {
                                                val result = MarketplaceRepository.adminReviewWorkerVerification(
                                                    token, verification.id, true, adminVerificationNotes[verification.id].orEmpty()
                                                )
                                                busy = false
                                                if (result.isSuccess) {
                                                    adminWorkerVerificationRequests = adminWorkerVerificationRequests.filterNot { it.id == verification.id }
                                                    adminVerificationNotes = adminVerificationNotes - verification.id
                                                }
                                                jobMessage = if (result.isSuccess) "কর্মী যাচাইকরণ অনুমোদিত হয়েছে।" else result.exceptionOrNull()?.message ?: "অনুমোদন করা যায়নি।"
                                            }
                                        }
                                    }) { Text("অনুমোদন") }
                                    OutlinedButton(enabled = !busy && !adminVerificationNotes[verification.id].isNullOrBlank(), onClick = {
                                        val token = accessToken
                                        if (token != null) {
                                            busy = true
                                            scope.launch {
                                                val result = MarketplaceRepository.adminReviewWorkerVerification(
                                                    token, verification.id, false, adminVerificationNotes[verification.id].orEmpty()
                                                )
                                                busy = false
                                                if (result.isSuccess) {
                                                    adminWorkerVerificationRequests = adminWorkerVerificationRequests.filterNot { it.id == verification.id }
                                                    adminVerificationNotes = adminVerificationNotes - verification.id
                                                }
                                                jobMessage = if (result.isSuccess) "কর্মী যাচাইকরণ আবেদন প্রত্যাখ্যান হয়েছে।" else result.exceptionOrNull()?.message ?: "প্রত্যাখ্যান করা যায়নি।"
                                            }
                                        }
                                    }) { Text("প্রত্যাখ্যান") }
                                }
                            }
                        }
                    }
                    item { Text("কাজ অনুমোদন", fontWeight = FontWeight.Bold) }
                    if (adminJobs.isEmpty()) item { Text("অনুমোদনের অপেক্ষায় কোনো কাজ নেই।") }
                    items(adminJobs, key = { "admin-job-${it.id}" }) { job ->
                        Card {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(job.title, translate = false, fontWeight = FontWeight.Bold)
                                Text("${job.district} • ৳${job.wagePaisa / 100}")
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = {
                                        val token = accessToken
                                        if (token != null) scope.launch {
                                            val result = MarketplaceRepository.adminReviewJob(token, job.id, true)
                                            jobMessage = if (result.isSuccess) "কাজ অনুমোদিত হয়েছে।" else result.exceptionOrNull()?.message ?: "ব্যর্থ হয়েছে।"
                                            adminJobs = adminJobs.filterNot { it.id == job.id }
                                        }
                                    }) { Text("অনুমোদন") }
                                    OutlinedButton(onClick = {
                                        val token = accessToken
                                        if (token != null) scope.launch {
                                            val result = MarketplaceRepository.adminReviewJob(token, job.id, false)
                                            jobMessage = if (result.isSuccess) "কাজ প্রত্যাখ্যান হয়েছে।" else result.exceptionOrNull()?.message ?: "ব্যর্থ হয়েছে।"
                                            adminJobs = adminJobs.filterNot { it.id == job.id }
                                        }
                                    }) { Text("প্রত্যাখ্যান") }
                                }
                            }
                        }
                    }
                    item { Text("কাজদাতা হওয়ার আবেদন", fontWeight = FontWeight.Bold) }
                    if (adminEmployerRequests.isEmpty()) item { Text("অনুমোদনের অপেক্ষায় কোনো কাজদাতা আবেদন নেই।") }
                    items(adminEmployerRequests, key = { "employer-${it.id}" }) { request ->
                        Card {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(request.businessName, translate = false, fontWeight = FontWeight.Bold)
                                Text("${request.contactName} • ${request.district}, ${request.upazila}")
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = {
                                        val token = accessToken
                                        if (token != null) scope.launch {
                                            val result = MarketplaceRepository.adminReviewEmployerRequest(token, request.id, true)
                                            jobMessage = if (result.isSuccess) "কাজদাতা অনুমোদিত হয়েছে।" else result.exceptionOrNull()?.message ?: "ব্যর্থ হয়েছে।"
                                            adminEmployerRequests = adminEmployerRequests.filterNot { it.id == request.id }
                                        }
                                    }) { Text("অনুমোদন") }
                                    OutlinedButton(onClick = {
                                        val token = accessToken
                                        if (token != null) scope.launch {
                                            val result = MarketplaceRepository.adminReviewEmployerRequest(token, request.id, false)
                                            jobMessage = if (result.isSuccess) "কাজদাতা আবেদন প্রত্যাখ্যান হয়েছে।" else result.exceptionOrNull()?.message ?: "ব্যর্থ হয়েছে।"
                                            adminEmployerRequests = adminEmployerRequests.filterNot { it.id == request.id }
                                        }
                                    }) { Text("প্রত্যাখ্যান") }
                                }
                            }
                        }
                    }
                }
                item { Text(jobMessage, style = MaterialTheme.typography.bodySmall) }
                // পেমেন্ট সুবিধা আপাতত বন্ধ রাখা হয়েছে।
                item {
                    Text("নিরাপত্তা: কাউকে OTP, পাসওয়ার্ড, ব্যাংক তথ্য বা অগ্রিম টাকা দেবেন না। কাজের শর্ত যাচাই করুন।",
                        style = MaterialTheme.typography.bodySmall)
                }
                }
            }
        }
        }
    }
    }
    } else {
        MaterialTheme(colorScheme = lightColorScheme(primary = Blue)) {
            WelcomeGateScreen(
                onSignIn = {
                    isSignUp = false
                    authMessage = ""
                    showLogin = true
                },
                onCreateAccount = {
                    isSignUp = true
                    authMessage = ""
                    otpSent = false
                    emailOtpSent = false
                    otp = ""
                    emailOtp = ""
                    showLogin = true
                }
            )
        }
    }

        if (showLogin) {
            AlertDialog(
                onDismissRequest = { if (!busy && signedInAccount != null) showLogin = false },
                title = { Text(if (signedInAccount != null) "লগইন হয়েছে" else if (isSignUp) "নতুন অ্যাকাউন্ট খুলুন" else "লগইন করুন") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (signedInAccount != null) {
                            Text("লগইন করা অ্যাকাউন্ট: $signedInAccount")
                            Text("নিরাপত্তার জন্য অ্যাপ বন্ধ করলে আবার লগইন করতে হতে পারে।")
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { if (!busy) { usePhoneOtp = true; authMessage = ""; otpSent = false; emailOtpSent = false; emailOtp = "" } }) {
                                    Text(if (usePhoneOtp) "✓ মোবাইল OTP" else "মোবাইল OTP")
                                }
                                TextButton(onClick = { if (!busy) { usePhoneOtp = false; otpSent = false; otp = ""; authMessage = "" } }) {
                                    Text(if (!usePhoneOtp) "✓ ইমেইল" else "ইমেইল")
                                }
                            }
                            if (isSignUp && ((!usePhoneOtp && !emailOtpSent) || (usePhoneOtp && !otpSent))) {
                                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, enabled = !busy, label = { Text("আপনার পূর্ণ নাম") }, singleLine = true)
                            }
                            if (usePhoneOtp) {
                                OutlinedTextField(value = phone, onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(16) }, enabled = !busy && !otpSent, label = { Text("মোবাইল নম্বর") }, placeholder = { Text("01XXXXXXXXX") }, singleLine = true)
                                if (otpSent) {
                                    OutlinedTextField(value = otp, onValueChange = { otp = it.filter(Char::isDigit).take(8) }, enabled = !busy, label = { Text("SMS-এ পাওয়া OTP কোড") }, singleLine = true)
                                    TextButton(enabled = !busy, onClick = {
                                        busy = true
                                        scope.launch {
                                            val resend = AuthRepository.requestOtp(phone, fullName, isSignUp)
                                            busy = false
                                            authMessage = resend.message
                                        }
                                    }) { Text("SMS OTP আবার পাঠান") }
                                }
                            } else {
                                OutlinedTextField(value = email, onValueChange = { email = it }, enabled = !busy && !emailOtpSent, label = { Text("ইমেইল ঠিকানা") }, placeholder = { Text("name@example.com") }, singleLine = true)
                                if (emailOtpSent) {
                                    OutlinedTextField(value = emailOtp, onValueChange = { emailOtp = it.filter(Char::isDigit).take(8) }, enabled = !busy, label = { Text("ইমেইলে পাওয়া OTP কোড (সর্বোচ্চ ৮ সংখ্যা)") }, singleLine = true)
                                    TextButton(enabled = !busy, onClick = {
                                        busy = true
                                        scope.launch {
                                            val resend = AuthRepository.resendEmailOtp(email, isSignUp)
                                            busy = false
                                            authMessage = resend.message
                                        }
                                    }) { Text("OTP আবার পাঠান") }
                                    Text("ইনবক্সে না পেলে Spam/Junk ফোল্ডার দেখুন।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else if (isSignUp) {
                                    OutlinedTextField(value = password, onValueChange = { password = it }, enabled = !busy, label = { Text("পাসওয়ার্ড (কমপক্ষে ৮ অক্ষর)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                                } else {
                                    Text("আপনার ইমেইলে OTP পাঠিয়ে নিরাপদে লগইন করুন।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        if (authMessage.isNotBlank()) Text(authMessage,
                            color = if (authMessage.contains("সফল") || authMessage.contains("তৈরি হয়েছে") || authMessage.contains("পাঠানোর অনুরোধ সফল")) Color(0xFF18733B) else MaterialTheme.colorScheme.error)
                    }
                },
                confirmButton = {
                    if (signedInAccount != null) {
                        TextButton(onClick = {
                            val currentToken = accessToken
                            signedInAccount = null; accessToken = null; userId = null; profile = null
                            scope.launch {
                                if (!currentToken.isNullOrBlank()) AuthRepository.signOut(currentToken)
                                withContext(Dispatchers.IO) { SessionStore.clear(appContext) }
                            }
                            jobMessage = "লগইন ছাড়া অ্যাপে প্রবেশ করা যাবে না।"; showLogin = false
                        }) { Text("লগআউট") }
                    } else {
                        TextButton(enabled = !busy, onClick = {
                            busy = true; authMessage = ""
                            scope.launch {
                                val result = when {
                                    !usePhoneOtp && isSignUp && !emailOtpSent -> AuthRepository.signUpEmail(email, password, fullName)
                                    !usePhoneOtp && isSignUp && emailOtpSent -> AuthRepository.verifyEmailOtp(email, emailOtp, true)
                                    !usePhoneOtp && !emailOtpSent -> AuthRepository.requestEmailOtp(email)
                                    !usePhoneOtp -> AuthRepository.verifyEmailOtp(email, emailOtp, false)
                                    !otpSent -> AuthRepository.requestOtp(phone, fullName, isSignUp)
                                    else -> AuthRepository.verifyOtp(phone, otp)
                                }
                                busy = false
                                authMessage = result.message
                                if (result.success && !usePhoneOtp && !emailOtpSent && result.accessToken == null) {
                                    emailOtpSent = true
                                    authMessage = result.message
                                } else if (result.success && usePhoneOtp && !otpSent) {
                                    phone = result.phone ?: phone
                                    otpSent = true
                                } else if (result.success && (result.accessToken != null)) {
                                    signedInAccount = result.phone ?: result.email
                                    accessToken = result.accessToken
                                    userId = result.userId
                                    val newRefreshToken = result.refreshToken
                                    val accountLabel = result.phone ?: result.email ?: ""
                                    if (!newRefreshToken.isNullOrBlank() && !result.userId.isNullOrBlank()) {
                                        withContext(Dispatchers.IO) {
                                            SessionStore.save(appContext, SessionStore.SavedSession(newRefreshToken, result.userId, accountLabel))
                                        }
                                    }
                                    otp = ""; otpSent = false; emailOtp = ""; emailOtpSent = false
                                    showLogin = false
                                    val token = result.accessToken
                                    val id = result.userId.orEmpty()
                                    val profileResult = MarketplaceRepository.getProfile(token, id)
                                    profile = profileResult.getOrNull()
                                    val jobResult = MarketplaceRepository.getPublishedJobs(token)
                                    jobs = jobResult.getOrNull().orEmpty()
                                    if (profile?.role == "admin") {
                                        val queues = MarketplaceRepository.getAdminQueues(token)
                                        adminJobs = queues.getOrNull()?.first.orEmpty()
                                        adminEmployerRequests = queues.getOrNull()?.second.orEmpty()
                                    }
                                    jobMessage = if (jobResult.isSuccess && jobs.isEmpty()) "এখনো কোনো কাজ প্রকাশিত হয়নি।" else jobResult.exceptionOrNull()?.message ?: "কাজের তালিকা হালনাগাদ হয়েছে।"
                                }
                            }
                        }) {
                            Text(if (busy) "অপেক্ষা করুন…" else when {
                                !usePhoneOtp && emailOtpSent -> "ইমেইল OTP যাচাই করুন"
                                !usePhoneOtp && isSignUp -> "অ্যাকাউন্ট তৈরি ও OTP পাঠান"
                                !usePhoneOtp -> "ইমেইল OTP পাঠান"
                                otpSent -> "OTP যাচাই করুন"
                                else -> "OTP পাঠান"
                            })
                        }
                    }
                },
                dismissButton = {
                    if (signedInAccount == null) {
                        TextButton(enabled = !busy, onClick = {
                            if (usePhoneOtp && otpSent) {
                                otpSent = false; otp = ""; authMessage = "মোবাইল নম্বর পরিবর্তন করতে পারেন。"
                            } else if (!usePhoneOtp && emailOtpSent) {
                                emailOtpSent = false; emailOtp = ""; authMessage = "ইমেইল ও তথ্য পরিবর্তন করতে পারেন।"
                            } else {
                                isSignUp = !isSignUp; authMessage = ""
                            }
                        }) {
                            Text(if (usePhoneOtp && otpSent) "নম্বর পরিবর্তন" else if (!usePhoneOtp && emailOtpSent) "তথ্য পরিবর্তন" else if (isSignUp) "আগে অ্যাকাউন্ট আছে? লগইন" else "নতুন অ্যাকাউন্ট খুলুন")
                        }
                    } else TextButton(onClick = { showLogin = false }) { Text("বন্ধ") }
                }
            )
        }

        if (showForgotPassword) {
            AlertDialog(
                onDismissRequest = { if (!busy) showForgotPassword = false },
                title = { Text("পাসওয়ার্ড রিসেট") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("আপনার অ্যাকাউন্টের ইমেইল লিখুন। রিসেট লিংক ইমেইলে পাঠানো হবে।")
                        OutlinedTextField(value = email, onValueChange = { email = it }, enabled = !busy, label = { Text("ইমেইল ঠিকানা") }, singleLine = true)
                        if (resetMessage.isNotBlank()) Text(resetMessage, color = MaterialTheme.colorScheme.error)
                    }
                },
                confirmButton = {
                    TextButton(enabled = !busy, onClick = {
                        busy = true
                        resetMessage = ""
                        scope.launch {
                            val result = AuthRepository.requestPasswordReset(email)
                            busy = false
                            resetMessage = result.message
                            if (result.success) authMessage = result.message
                        }
                    }) { Text(if (busy) "পাঠানো হচ্ছে…" else "রিসেট লিংক পাঠান") }
                },
                dismissButton = {
                    TextButton(enabled = !busy, onClick = { showForgotPassword = false; resetMessage = "" }) { Text("ফিরে যান") }
                }
            )
        }

        if (resetAccessToken != null) {
            AlertDialog(
                onDismissRequest = { },
                title = { Text("নতুন পাসওয়ার্ড সেট করুন") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = resetPassword, onValueChange = { resetPassword = it }, label = { Text("নতুন পাসওয়ার্ড (কমপক্ষে ৮ অক্ষর)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                        OutlinedTextField(value = confirmResetPassword, onValueChange = { confirmResetPassword = it }, label = { Text("নতুন পাসওয়ার্ড আবার লিখুন") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                        if (resetMessage.isNotBlank()) Text(resetMessage, color = if (resetMessage.contains("সফল")) Color(0xFF18733B) else MaterialTheme.colorScheme.error)
                    }
                },
                confirmButton = {
                    TextButton(enabled = !busy, onClick = {
                        if (resetPassword != confirmResetPassword) {
                            resetMessage = "দুইটি পাসওয়ার্ড এক নয়।"
                        } else {
                            busy = true
                            scope.launch {
                                val result = AuthRepository.updatePassword(resetAccessToken.orEmpty(), resetPassword)
                                busy = false
                                resetMessage = result.message
                                if (result.success) {
                                    resetAccessToken = null
                                    resetPassword = ""
                                    confirmResetPassword = ""
                                    password = ""
                                    isSignUp = false
                                    usePhoneOtp = false
                                    showLogin = true
                                    authMessage = result.message
                                }
                            }
                        }
                    }) { Text(if (busy) "সংরক্ষণ হচ্ছে…" else "পাসওয়ার্ড পরিবর্তন করুন") }
                },
                dismissButton = {
                    TextButton(enabled = !busy, onClick = {
                        resetAccessToken = null
                        resetPassword = ""
                        confirmResetPassword = ""
                        resetMessage = ""
                        showLogin = true
                    }) { Text("বাতিল") }
                }
            )
        }

        if (showProfileForm) {
            AlertDialog(
                onDismissRequest = { if (!busy) showProfileForm = false },
                title = { Text("প্রোফাইল সম্পাদনা") },
                text = {
                    Column(
                        Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (profileAvatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = profileAvatarUrl,
                                contentDescription = "প্রোফাইল ছবি",
                                modifier = Modifier.size(88.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        }
                        OutlinedButton(onClick = { avatarPicker.launch("image/*") }, enabled = !busy,
                            modifier = Modifier.fillMaxWidth()) { Text("প্রোফাইল ছবি যোগ / পরিবর্তন করুন") }
                        OutlinedTextField(profileFullName, { profileFullName = it.take(100) }, enabled = !busy,
                            label = { Text("পূর্ণ নাম") }, singleLine = true)
                        OutlinedTextField(profileContactPhone, { profileContactPhone = it.take(20) }, enabled = !busy,
                            label = { Text("যোগাযোগের মোবাইল নম্বর") }, singleLine = true)
                        OutlinedTextField(profileCurrentAddress, { profileCurrentAddress = it.take(300) }, enabled = !busy,
                            label = { Text("বর্তমান ঠিকানা") }, minLines = 2)
                        OutlinedTextField(profilePermanentAddress, { profilePermanentAddress = it.take(300) }, enabled = !busy,
                            label = { Text("স্থায়ী ঠিকানা") }, minLines = 2)
                        OutlinedTextField(profileDistrict, { profileDistrict = it.take(100) }, enabled = !busy,
                            label = { Text("জেলা") }, singleLine = true)
                        OutlinedTextField(profileUpazila, { profileUpazila = it.take(100) }, enabled = !busy,
                            label = { Text("উপজেলা") }, singleLine = true)
                        if (profile?.role == "employer") {
                            Text("কাজদাতা / প্রতিষ্ঠানের পরিচিতি", fontWeight = FontWeight.Bold, color = Blue)
                            OutlinedTextField(profileOrganizationName, { profileOrganizationName = it.take(160) }, enabled = !busy,
                                label = { Text("প্রতিষ্ঠান বা ব্যবসার নাম") }, singleLine = true)
                            OutlinedTextField(profileOrganizationType, { profileOrganizationType = it.take(100) }, enabled = !busy,
                                label = { Text("প্রতিষ্ঠানের ধরন (দোকান, কোম্পানি, ব্যক্তিগত)") }, singleLine = true)
                            OutlinedTextField(profileContactPerson, { profileContactPerson = it.take(100) }, enabled = !busy,
                                label = { Text("যোগাযোগের দায়িত্বে") }, singleLine = true)
                            OutlinedTextField(profileOrganizationDetails, { profileOrganizationDetails = it.take(1500) }, enabled = !busy,
                                label = { Text("প্রতিষ্ঠান ও কী ধরনের কাজ দেন") }, minLines = 3)
                        } else {
                            Text("কর্মীর কাজের প্রোফাইল", fontWeight = FontWeight.Bold, color = Blue)
                            OutlinedTextField(profileWorkType, { profileWorkType = it.take(100) }, enabled = !busy,
                                label = { Text("কোন ধরনের কাজ খুঁজছেন") }, singleLine = true)
                            OutlinedTextField(profileSkills, { profileSkills = it.take(1000) }, enabled = !busy,
                                label = { Text("দক্ষতা ও কাজের অভিজ্ঞতা") }, minLines = 3)
                            OutlinedTextField(profileExperience, { profileExperience = it.take(1000) }, enabled = !busy,
                                label = { Text("আগের কাজের অভিজ্ঞতা") }, minLines = 2)
                            OutlinedTextField(profileAvailability, { profileAvailability = it.take(100) }, enabled = !busy,
                                label = { Text("কখন কাজ করতে পারবেন") }, singleLine = true)
                            OutlinedTextField(profileExpectedWage, { profileExpectedWage = it.take(100) }, enabled = !busy,
                                label = { Text("প্রত্যাশিত মজুরি (ঐচ্ছিক)") }, singleLine = true)
                            OutlinedTextField(profilePortfolio, { profilePortfolio = it.take(1500) }, enabled = !busy,
                                label = { Text("কাজের নমুনা / পোর্টফোলিও (ঐচ্ছিক)") }, minLines = 2)
                        }
                        Text("পূর্ণ নাম আবশ্যক। ছবি JPG, PNG বা WebP; সর্বোচ্চ ৩ MB।")
                    }
                },
                confirmButton = {
                    TextButton(enabled = !busy, onClick = {
                        val token = accessToken
                        if (token == null) {
                            jobMessage = "আবার লগইন করুন।"
                        } else if (profileFullName.trim().length !in 2..100) {
                            jobMessage = "পূর্ণ নাম ২ থেকে ১০০ অক্ষরের মধ্যে লিখুন।"
                        } else {
                            busy = true
                            scope.launch {
                                val result = MarketplaceRepository.updateMyProfile(
                                    token,
                                    profileFullName.trim(),
                                    profileContactPhone.trim(),
                                    profileDistrict.trim(),
                                    profileUpazila.trim(),
                                    profileCurrentAddress.trim(),
                                    profilePermanentAddress.trim(),
                                    profileWorkType.trim(),
                                    profileSkills.trim(),
                                    profileAvatarUrl.trim()
                                )
                                val roleResult = if (!result.isSuccess) {
                                    Result.failure<Unit>(result.exceptionOrNull() ?: IllegalStateException("প্রোফাইল আপডেট হয়নি।"))
                                } else if (profile?.role == "admin") {
                                    Result.success(Unit)
                                } else {
                                    MarketplaceRepository.updateRoleProfile(
                                        token,
                                        profileOrganizationName.trim(),
                                        profileOrganizationType.trim(),
                                        profileOrganizationDetails.trim(),
                                        profileContactPerson.trim(),
                                        profileExperience.trim(),
                                        profileAvailability.trim(),
                                        profileExpectedWage.trim(),
                                        profilePortfolio.trim()
                                    )
                                }
                                busy = false
                                if (result.isSuccess && roleResult.isSuccess) {
                                    profile = profile?.copy(
                                        fullName = profileFullName.trim(),
                                        district = profileDistrict.trim(),
                                        upazila = profileUpazila.trim(),
                                        contactPhone = profileContactPhone.trim(),
                                        currentAddress = profileCurrentAddress.trim(),
                                        permanentAddress = profilePermanentAddress.trim(),
                                        workType = profileWorkType.trim(),
                                        skills = profileSkills.trim(),
                                        avatarUrl = profileAvatarUrl.trim(),
                                        organizationName = profileOrganizationName.trim(),
                                        organizationType = profileOrganizationType.trim(),
                                        organizationDetails = profileOrganizationDetails.trim(),
                                        contactPerson = profileContactPerson.trim(),
                                        experience = profileExperience.trim(),
                                        availability = profileAvailability.trim(),
                                        expectedWage = profileExpectedWage.trim(),
                                        portfolio = profilePortfolio.trim()
                                    )
                                    jobMessage = "প্রোফাইল আপডেট হয়েছে।"
                                    showProfileForm = false
                                } else {
                                    jobMessage = if (result.isFailure) result.exceptionOrNull()?.message ?: "প্রোফাইল আপডেট হয়নি।"
                                        else roleResult.exceptionOrNull()?.message ?: "ভূমিকা অনুযায়ী প্রোফাইল আপডেট হয়নি।"
                                }
                            }
                        }
                    }) { Text(if (busy) "সংরক্ষণ হচ্ছে…" else "সংরক্ষণ করুন") }
                },
                dismissButton = { TextButton(enabled = !busy, onClick = { showProfileForm = false }) { Text("বাতিল") } }
            )
        }

        if (showAppSettings) {
            AlertDialog(
                onDismissRequest = { if (!settingsSaving) showAppSettings = false },
                title = { Text(if (profile?.role == "admin") appText(appLanguage, "অ্যাপ সেটিংস / অ্যাডমিন", "App settings / Admin", "ऐप सेटिंग्स / एडमिन", "ایپ سیٹنگز / ایڈمن", "إعدادات التطبيق / المسؤول") else appText(appLanguage, "অ্যাপ সেটিংস", "App settings", "ऐप सेटिंग्स", "ایپ کی ترتیبات", "إعدادات التطبيق")) },
                text = {
                    Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(appText(appLanguage, "কাজের বাজার • সংস্করণ 1.4", "Kajer Bazar • Version 1.4", "काजेर बाजार • संस्करण 1.4", "کاجیر بازار • ورژن 1.4", "كاجير بازار • الإصدار 1.4"), fontWeight = FontWeight.Bold, color = Blue)
                        Text(appText(appLanguage, "ভাষা পরিবর্তন", "Language", "भाषा बदलें", "زبان تبدیل کریں", "تغيير اللغة"), fontWeight = FontWeight.SemiBold)
                        Box {
                            OutlinedButton(onClick = { languageMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(when (appLanguage) { "en" -> "English"; "hi" -> "हिन्दी"; "ur" -> "اردو"; "ar" -> "العربية"; else -> "বাংলা" })
                            }
                            DropdownMenu(expanded = languageMenuExpanded, onDismissRequest = { languageMenuExpanded = false }) {
                                listOf("bn" to "বাংলা", "en" to "English", "hi" to "हिन्दी", "ur" to "اردو", "ar" to "العربية").forEach { (code, label) ->
                                    DropdownMenuItem(text = { Text(label) }, onClick = { appLanguage = code; languageMenuExpanded = false })
                                }
                            }
                        }
                        Divider()
                        Text(appText(appLanguage, "চেহারা ও চোখের আরাম", "Appearance & eye comfort", "दिखावट और आंखों की सुविधा", "ظاہری شکل اور آنکھوں کا آرام", "المظهر وراحة العين"), fontWeight = FontWeight.SemiBold)
                        Text(appText(appLanguage, "থিম", "Theme", "थीम", "تھیم", "المظهر"))
                        Box {
                            OutlinedButton(onClick = { themeMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(when (appTheme) {
                                    "dark" -> appText(appLanguage, "ডার্ক মোড", "Dark mode", "डार्क मोड", "ڈارک موڈ", "الوضع الداكن")
                                    "light" -> appText(appLanguage, "লাইট মোড", "Light mode", "लाइट मोड", "لائٹ موڈ", "الوضع الفاتح")
                                    else -> appText(appLanguage, "ফোনের সেটিং অনুসরণ", "Follow device setting", "डिवाइस सेटिंग का पालन", "فون کی ترتیب کے مطابق", "اتباع إعداد الجهاز")
                                })
                            }
                            DropdownMenu(expanded = themeMenuExpanded, onDismissRequest = { themeMenuExpanded = false }) {
                                DropdownMenuItem(text = { Text(appText(appLanguage, "ফোনের সেটিং অনুসরণ", "Follow device setting", "डिवाइस सेटिंग का पालन", "فون کی ترتیب کے مطابق", "اتباع إعداد الجهاز")) }, onClick = { appTheme = "system"; themeMenuExpanded = false })
                                DropdownMenuItem(text = { Text(appText(appLanguage, "লাইট মোড", "Light mode", "लाइट मोड", "لائٹ موڈ", "الوضع الفاتح")) }, onClick = { appTheme = "light"; themeMenuExpanded = false })
                                DropdownMenuItem(text = { Text(appText(appLanguage, "ডার্ক মোড", "Dark mode", "डार्क मोड", "ڈارک موڈ", "الوضع الداكن")) }, onClick = { appTheme = "dark"; themeMenuExpanded = false })
                            }
                        }
                        Text(appText(appLanguage, "ডার্ক মোড কম আলোতে স্ক্রিনের উজ্জ্বল অনুভূতি কমাতে সাহায্য করতে পারে। চোখের সুরক্ষার জন্য ফোনের Eye comfort shield / Night Light-ও চালু করতে পারেন।", "Dark mode may feel more comfortable in low light. For additional eye comfort, enable your phone’s Eye comfort shield / Night Light.", "कम रोशनी में डार्क मोड आरामदायक हो सकता है। आंखों के आराम के लिए फोन का Eye comfort shield / Night Light भी चालू करें।", "کم روشنی میں ڈارک موڈ آرام دہ ہو سکتا ہے۔ آنکھوں کے آرام کے لیے فون کا Eye comfort shield / Night Light بھی آن کریں۔", "قد يكون الوضع الداكن أكثر راحة في الإضاءة المنخفضة. لمزيد من راحة العين، فعّل ميزة Eye comfort shield / Night Light في هاتفك."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(appText(appLanguage, "লেখার আকার", "Text size", "पाठ का आकार", "متن کا سائز", "حجم النص"), fontWeight = FontWeight.SemiBold)
                        Box {
                            OutlinedButton(onClick = { fontMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(when {
                                    appFontScale < 0.95f -> appText(appLanguage, "ছোট", "Small", "छोटा", "چھوٹا", "صغير")
                                    appFontScale < 1.05f -> appText(appLanguage, "স্বাভাবিক", "Normal", "सामान्य", "معمول", "عادي")
                                    appFontScale < 1.15f -> appText(appLanguage, "বড়", "Large", "बड़ा", "بڑا", "كبير")
                                    else -> appText(appLanguage, "আরও বড়", "Extra large", "बहुत बड़ा", "زیادہ بڑا", "كبير جدًا")
                                })
                            }
                            DropdownMenu(expanded = fontMenuExpanded, onDismissRequest = { fontMenuExpanded = false }) {
                                listOf(0.9f to appText(appLanguage, "ছোট", "Small", "छोटा", "چھوٹا", "صغير"), 1.0f to appText(appLanguage, "স্বাভাবিক", "Normal", "सामान्य", "معمول", "عادي"), 1.1f to appText(appLanguage, "বড়", "Large", "बड़ा", "بڑا", "كبير"), 1.2f to appText(appLanguage, "আরও বড়", "Extra large", "बहुत बड़ा", "زیادہ بڑا", "كبير جدًا")).forEach { (scale, label) ->
                                    DropdownMenuItem(text = { Text(label) }, onClick = { appFontScale = scale; fontMenuExpanded = false })
                                }
                            }
                        }
                                                if (profile != null) {
                            Divider()
                            Text(appText(appLanguage, "প্রোফাইলের গোপনীয়তা", "Profile privacy", "प्रोफ़ाइल गोपनीयता", "پروفائل کی رازداری", "خصوصية الملف الشخصي"), fontWeight = FontWeight.SemiBold)
                            Text(
                                appText(appLanguage,
                                    "আপনার প্রোফাইল কে দেখতে পারবে তা বেছে নিন। পরিবর্তন সঙ্গে সঙ্গে সংরক্ষিত হবে।",
                                    "Choose who can view your profile. Changes are saved immediately.",
                                    "चुनें कि आपकी प्रोफ़ाइल कौन देख सकता है।",
                                    "منتخب کریں کہ آپ کا پروفائل کون دیکھ سکتا ہے۔",
                                    "اختر من يمكنه مشاهدة ملفك الشخصي."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (profile?.profileVisibility == "public") {
                                    Button(
                                        modifier = Modifier.weight(1f),
                                        enabled = !settingsSaving,
                                        onClick = {}
                                    ) { Text(appText(appLanguage, "🌐 সবাই", "🌐 Public", "सार्वजनिक", "عوامی", "عام")) }
                                } else {
                                    OutlinedButton(
                                        modifier = Modifier.weight(1f),
                                        enabled = !settingsSaving,
                                        onClick = {
                                            val token = accessToken
                                            val id = userId
                                            if (token != null && id != null) scope.launch {
                                                settingsSaving = true
                                                val result = MarketplaceRepository.setMyProfileVisibility(token, "public")
                                                if (result.isSuccess) {
                                                    profile = MarketplaceRepository.getProfile(token, id).getOrNull() ?: profile
                                                    jobMessage = appText(appLanguage, "আপনার প্রোফাইল এখন সবাই দেখতে পারবে।", "Your profile is now public.", "आपकी प्रोफ़ाइल सार्वजनिक है।", "آپ کا پروفائل عوامی ہے۔", "ملفك الشخصي متاح للجميع.")
                                                } else jobMessage = result.exceptionOrNull()?.message ?: "গোপনীয়তা পরিবর্তন হয়নি।"
                                                settingsSaving = false
                                            }
                                        }
                                    ) { Text(appText(appLanguage, "🌐 সবাই", "🌐 Public", "सार्वजनिक", "عوامی", "عام")) }
                                }
                                if (profile?.profileVisibility == "private") {
                                    Button(
                                        modifier = Modifier.weight(1f),
                                        enabled = !settingsSaving,
                                        onClick = {}
                                    ) { Text(appText(appLanguage, "🔒 অনলি মি", "🔒 Only me", "केवल मैं", "صرف میں", "أنا فقط")) }
                                } else {
                                    OutlinedButton(
                                        modifier = Modifier.weight(1f),
                                        enabled = !settingsSaving,
                                        onClick = {
                                            val token = accessToken
                                            val id = userId
                                            if (token != null && id != null) scope.launch {
                                                settingsSaving = true
                                                val result = MarketplaceRepository.setMyProfileVisibility(token, "private")
                                                if (result.isSuccess) {
                                                    profile = MarketplaceRepository.getProfile(token, id).getOrNull() ?: profile
                                                    jobMessage = appText(appLanguage, "আপনার প্রোফাইল এখন শুধু আপনি দেখতে পারবেন।", "Your profile is now visible only to you.", "अब आपकी प्रोफ़ाइल केवल आप देख सकते हैं।", "اب آپ کا پروفائل صرف آپ دیکھ سکتے ہیں۔", "ملفك الشخصي مرئي لك فقط.")
                                                } else jobMessage = result.exceptionOrNull()?.message ?: "গোপনীয়তা পরিবর্তন হয়নি।"
                                                settingsSaving = false
                                            }
                                        }
                                    ) { Text(appText(appLanguage, "🔒 অনলি মি", "🔒 Only me", "केवल मैं", "صرف میں", "أنا فقط")) }
                                }
                            }
                            Text(
                                if (profile?.profileVisibility == "private")
                                    appText(appLanguage, "বর্তমানে: অনলি মি — অন্য কেউ আপনার প্রোফাইল খুলতে পারবে না।", "Current: Only me — other users cannot open your profile.", "केवल आप अपनी प्रोफ़ाइल देख सकते हैं।", "صرف آپ اپنا پروفائل دیکھ سکتے ہیں۔", "يمكنك وحدك رؤية ملفك.")
                                else
                                    appText(appLanguage, "বর্তমানে: সবাই — লগইন করা ব্যবহারকারীরা আপনার প্রোফাইল দেখতে পারবে।", "Current: Public — signed-in users can view your profile.", "लॉग इन उपयोगकर्ता आपकी प्रोफ़ाइल देख सकते हैं।", "لاگ اِن صارفین آپ کا پروفائل دیکھ سکتے ہیں۔", "يمكن للمستخدمين المسجلين مشاهدة ملفك."),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Divider()
                        Text(appText(appLanguage, "নোটিফিকেশন", "Notifications", "सूचनाएं", "اطلاعات", "الإشعارات"), fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(appText(appLanguage, "অ্যাপের নোটিফিকেশন", "App notifications", "ऐप सूचनाएं", "ایپ اطلاعات", "إشعارات التطبيق"))
                                Text(
                                    appText(appLanguage, "কাজ, মেসেজ ও গুরুত্বপূর্ণ আপডেটের নোটিফিকেশন চালু বা বন্ধ করুন।", "Turn notifications for jobs, messages and important updates on or off.", "काम, संदेश और जरूरी अपडेट की सूचनाएं चालू या बंद करें।", "کام، پیغامات اور اہم اپ ڈیٹس کی اطلاعات آن یا آف کریں۔", "تشغيل أو إيقاف إشعارات الوظائف والرسائل والتحديثات المهمة."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = appNotificationsEnabled, onCheckedChange = { appNotificationsEnabled = it })
                        }
                        if (appAnnouncement.isNotBlank()) Text(appText(appLanguage, "সর্বশেষ ঘোষণা: $appAnnouncement", "Latest announcement: $appAnnouncement", "नवीनतम घोषणा: $appAnnouncement", "تازہ اعلان: $appAnnouncement", "آخر إعلان: $appAnnouncement"))
                        if (supportPhone.isNotBlank()) Text(appText(appLanguage, "সহায়তা নম্বর: $supportPhone", "Support number: $supportPhone", "सहायता नंबर: $supportPhone", "مدد کا نمبر: $supportPhone", "رقم الدعم: $supportPhone"))
                        Text(
                            appText(appLanguage, "অফিসিয়াল সহায়তা ইমেইল: kajerbazar163@gmail.com", "Official support email: kajerbazar163@gmail.com", "आधिकारिक सहायता ईमेल: kajerbazar163@gmail.com", "سرکاری مدد ای میل: kajerbazar163@gmail.com", "البريد الرسمي للدعم: kajerbazar163@gmail.com"),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    appContext.startActivity(
                                        android.content.Intent(
                                            android.content.Intent.ACTION_SENDTO,
                                            Uri.parse("mailto:kajerbazar163@gmail.com")
                                        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Email, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(appText(appLanguage, "ইমেইলে যোগাযোগ করুন", "Contact by email", "ईमेल से संपर्क करें", "ای میل کے ذریعے رابطہ کریں", "تواصل عبر البريد"))
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    appContext.startActivity(
                                        android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            Uri.parse("https://github.com/razib67s-star/kajer-bazar/blob/main/PRIVACY_POLICY_BN.md")
                                        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(appText(appLanguage, "গোপনীয়তা নীতি দেখুন", "View Privacy Policy", "गोपनीयता नीति देखें", "رازداری کی پالیسی دیکھیں", "عرض سياسة الخصوصية"))
                        }
                        if (maintenanceMode) Text(appText(appLanguage, "রক্ষণাবেক্ষণ অবস্থা চালু আছে।", "Maintenance mode is on.", "रखरखाव मोड चालू है।", "مرمت کا موڈ فعال ہے۔", "وضع الصيانة مفعّل."), color = Color(0xFF8A4B08))
                        if (profile?.role == "admin") {
                            Divider()
                            Text(appText(appLanguage, "অ্যাডমিন নিয়ন্ত্রণ", "Admin controls", "एडमिन नियंत्रण", "ایڈمن کنٹرولز", "عناصر تحكم المسؤول"), fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = appAnnouncement, onValueChange = { appAnnouncement = it.take(500) },
                                enabled = !settingsSaving, label = { Text(appText(appLanguage, "সবার জন্য অ্যাপ ঘোষণা", "Announcement for everyone", "सभी के लिए घोषणा", "سب کے لیے اعلان", "إعلان للجميع")) },
                                minLines = 2, modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = supportPhone, onValueChange = { supportPhone = it.take(20) },
                                enabled = !settingsSaving, label = { Text(appText(appLanguage, "সহায়তার মোবাইল নম্বর", "Support phone number", "सहायता फोन नंबर", "مدد کا فون نمبر", "رقم هاتف الدعم")) },
                                singleLine = true, modifier = Modifier.fillMaxWidth()
                            )
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(appText(appLanguage, "রক্ষণাবেক্ষণ মোড", "Maintenance mode", "रखरखाव मोड", "مرمت کا موڈ", "وضع الصيانة"), modifier = Modifier.weight(1f))
                                Switch(checked = maintenanceMode, onCheckedChange = { maintenanceMode = it }, enabled = !settingsSaving)
                            }
                            Text(appText(appLanguage, "এই পরিবর্তন সব ব্যবহারকারীর অ্যাপে দেখা যাবে।", "These changes will appear in every user’s app.", "ये बदलाव सभी उपयोगकर्ताओं के ऐप में दिखेंगे।", "یہ تبدیلیاں تمام صارفین کی ایپ میں نظر آئیں گی۔", "ستظهر هذه التغييرات في تطبيق جميع المستخدمين."), style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text(appText(appLanguage, "সহায়তা বা অ্যাপ-সংক্রান্ত তথ্যের জন্য উপরের নম্বর ব্যবহার করুন।", "Use the number above for help or app information.", "सहायता या ऐप की जानकारी के लिए ऊपर दिए नंबर का उपयोग करें।", "مدد یا ایپ کی معلومات کے لیے اوپر دیا گیا نمبر استعمال کریں۔", "استخدم الرقم أعلاه للمساعدة أو معلومات التطبيق."), style = MaterialTheme.typography.bodySmall)
                        }
                        if (profile != null) {
                            Divider()
                            Text(appText(appLanguage, "আপনার অ্যাকাউন্ট", "Your account", "आपका खाता", "آپ کا اکاؤنٹ", "حسابك"), fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                enabled = !busy && !settingsSaving,
                                onClick = {
                                    profileFullName = profile?.fullName.orEmpty()
                                    profileDistrict = profile?.district.orEmpty()
                                    profileUpazila = profile?.upazila.orEmpty()
                                    profileContactPhone = profile?.contactPhone?.ifBlank { profile?.authPhone.orEmpty() }.orEmpty()
                                    profileCurrentAddress = profile?.currentAddress.orEmpty()
                                    profilePermanentAddress = profile?.permanentAddress.orEmpty()
                                    profileWorkType = profile?.workType.orEmpty()
                                    profileSkills = profile?.skills.orEmpty()
                                    profileAvatarUrl = profile?.avatarUrl.orEmpty()
                                    profileOrganizationName = profile?.organizationName.orEmpty()
                                    profileOrganizationType = profile?.organizationType.orEmpty()
                                    profileOrganizationDetails = profile?.organizationDetails.orEmpty()
                                    profileContactPerson = profile?.contactPerson.orEmpty()
                                    profileExperience = profile?.experience.orEmpty()
                                    profileAvailability = profile?.availability.orEmpty()
                                    profileExpectedWage = profile?.expectedWage.orEmpty()
                                    profilePortfolio = profile?.portfolio.orEmpty()
                                    showAppSettings = false
                                    showProfileForm = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(if (profile?.role == "worker") "কর্মী প্রোফাইল সম্পাদনা করুন" else "প্রোফাইল সম্পাদনা করুন") }
                            OutlinedButton(
                                enabled = !busy && !settingsSaving && !accessToken.isNullOrBlank(),
                                onClick = { changePasswordValue = ""; confirmChangePasswordValue = ""; changePasswordMessage = ""; showChangePassword = true },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("পাসওয়ার্ড পরিবর্তন করুন") }
                            if (profile?.role != "admin") {
                                OutlinedButton(
                                    enabled = !busy && !settingsSaving,
                                    onClick = { showDeleteAccountConfirm = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                ) { Text("স্থায়ীভাবে অ্যাকাউন্ট ডিলিট করুন") }
                            }
                            Text("অ্যাকাউন্ট ডিলিট করলে প্রোফাইল, কাজ ও আবেদন-সংক্রান্ত ব্যক্তিগত তথ্য মুছে যাবে। পেমেন্ট রেকর্ড থাকলে আগে সহায়তা নিতে হবে।",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        } else {
                            TextButton(onClick = { showAppSettings = false; showLogin = true }) { Text("লগইন / নতুন অ্যাকাউন্ট") }
                        }
                    }
                },
                confirmButton = {
                    if (profile?.role == "admin") TextButton(enabled = !settingsSaving, onClick = {
                        val token = accessToken
                        if (token.isNullOrBlank()) {
                            jobMessage = "সেটিংস পরিবর্তনের জন্য অ্যাডমিন হিসেবে লগইন করুন।"
                        } else {
                            settingsSaving = true
                            scope.launch {
                                val result = MarketplaceRepository.updateAppSettings(token, appAnnouncement.trim(), supportPhone.trim(), maintenanceMode)
                                settingsSaving = false
                                jobMessage = if (result.isSuccess) "অ্যাপ সেটিংস সংরক্ষণ হয়েছে।" else result.exceptionOrNull()?.message ?: "সেটিংস সংরক্ষণ হয়নি।"
                                if (result.isSuccess) showAppSettings = false
                            }
                        }
                    }) { Text(if (settingsSaving) "সংরক্ষণ হচ্ছে…" else "সেটিংস সংরক্ষণ") }
                },
                dismissButton = { TextButton(enabled = !settingsSaving, onClick = { showAppSettings = false }) { Text("বন্ধ") } }
            )
        }

        if (showChangePassword) {
            AlertDialog(
                onDismissRequest = { if (!busy) showChangePassword = false },
                title = { Text("পাসওয়ার্ড পরিবর্তন") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("নতুন পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের দিন।")
                        OutlinedTextField(changePasswordValue, { changePasswordValue = it.take(128) }, label = { Text("নতুন পাসওয়ার্ড") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                        OutlinedTextField(confirmChangePasswordValue, { confirmChangePasswordValue = it.take(128) }, label = { Text("নতুন পাসওয়ার্ড আবার লিখুন") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                        if (changePasswordMessage.isNotBlank()) Text(changePasswordMessage, color = if (changePasswordMessage.contains("সফল")) Color(0xFF18733B) else MaterialTheme.colorScheme.error)
                    }
                },
                confirmButton = {
                    TextButton(enabled = !busy, onClick = {
                        when {
                            changePasswordValue.length < 8 -> changePasswordMessage = "পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের হতে হবে।"
                            changePasswordValue != confirmChangePasswordValue -> changePasswordMessage = "দুইটি পাসওয়ার্ড এক নয়।"
                            accessToken.isNullOrBlank() -> changePasswordMessage = "সেশন শেষ হয়েছে। আবার লগইন করুন।"
                            else -> {
                                busy = true
                                scope.launch {
                                    val result = AuthRepository.updatePassword(accessToken.orEmpty(), changePasswordValue)
                                    busy = false
                                    changePasswordMessage = result.message
                                    if (result.success) {
                                        changePasswordValue = ""
                                        confirmChangePasswordValue = ""
                                    }
                                }
                            }
                        }
                    }) { Text(if (busy) "সংরক্ষণ হচ্ছে…" else "পাসওয়ার্ড সংরক্ষণ করুন") }
                },
                dismissButton = {
                    TextButton(enabled = !busy, onClick = {
                        showChangePassword = false
                        changePasswordValue = ""
                        confirmChangePasswordValue = ""
                        changePasswordMessage = ""
                    }) { Text("বন্ধ") }
                }
            )
        }

        if (showDeleteAccountConfirm) {
            AlertDialog(
                onDismissRequest = { if (!busy) showDeleteAccountConfirm = false },
                title = { Text("অ্যাকাউন্ট স্থায়ীভাবে ডিলিট করবেন?") },
                text = {
                    Text("এটি ফিরিয়ে আনা যাবে না। আপনার প্রোফাইল, পোস্ট করা কাজ, আবেদন ও সংশ্লিষ্ট ব্যক্তিগত তথ্য মুছে যাবে। কোনো পেমেন্ট রেকর্ড থাকলে সুরক্ষার কারণে ডিলিট বন্ধ হবে এবং সহায়তায় যোগাযোগ করতে হবে।")
                },
                confirmButton = {
                    TextButton(
                        enabled = !busy,
                        onClick = {
                            val token = accessToken
                            if (token.isNullOrBlank()) {
                                jobMessage = "অ্যাকাউন্ট ডিলিট করতে আবার লগইন করুন।"
                                showDeleteAccountConfirm = false
                            } else {
                                busy = true
                                scope.launch {
                                    val result = AuthRepository.deleteAccount(token)
                                    busy = false
                                    if (result.isSuccess) {
                                        AuthRepository.signOut(token)
                                        withContext(Dispatchers.IO) { SessionStore.clear(appContext) }
                                        signedInAccount = null
                                        accessToken = null
                                        userId = null
                                        profile = null
                                        showDeleteAccountConfirm = false
                                        showAppSettings = false
                                        jobMessage = "আপনার অ্যাকাউন্ট স্থায়ীভাবে ডিলিট হয়েছে।"
                                    } else {
                                        jobMessage = result.exceptionOrNull()?.message ?: "অ্যাকাউন্ট ডিলিট করা যায়নি।"
                                        showDeleteAccountConfirm = false
                                    }
                                }
                            }
                        }
                    ) { Text(if (busy) "ডিলিট হচ্ছে…" else "হ্যাঁ, ডিলিট করুন", color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = {
                    TextButton(enabled = !busy, onClick = { showDeleteAccountConfirm = false }) { Text("বাতিল") }
                }
            )
        }

        if (showMyApplicationsDialog) {
            AlertDialog(
                onDismissRequest = { if (!busy) showMyApplicationsDialog = false },
                title = { Text("আমার কাজের আবেদন") },
                text = {
                    Column(
                        Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (busy) Text("আবেদন লোড হচ্ছে…")
                        else if (myApplications.isEmpty()) Text("আপনি এখনো কোনো কাজে আবেদন করেননি।")
                        myApplications.forEach { application ->
                            Card {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(application.jobTitle, fontWeight = FontWeight.Bold)
                                    Text("${application.district}${if (application.upazila.isNotBlank()) ", ${application.upazila}" else ""}")
                                    Text("মজুরি: ৳${application.wagePaisa / 100}")
                                    Text("আবেদন: ${applicationStatusLabel(application.applicationStatus)} • কাজ: ${jobStatusLabel(application.jobStatus)}")
                                    if (application.applicationStatus == "submitted") {
                                        OutlinedButton(enabled = !busy, onClick = {
                                            val token = accessToken
                                            if (token != null) {
                                                busy = true
                                                scope.launch {
                                                    val result = MarketplaceRepository.withdrawWorkerApplication(token, application.id)
                                                    val refreshed = MarketplaceRepository.getWorkerApplications(token)
                                                    myApplications = refreshed.getOrNull().orEmpty()
                                                    busy = false
                                                    jobMessage = if (result.isSuccess) "আবেদন প্রত্যাহার করা হয়েছে।" else result.exceptionOrNull()?.message ?: "আবেদন প্রত্যাহার করা যায়নি।"
                                                }
                                            }
                                        }, modifier = Modifier.fillMaxWidth()) { Text("আবেদন প্রত্যাহার করুন") }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(enabled = !busy, onClick = { showMyApplicationsDialog = false }) { Text("বন্ধ") }
                }
            )
        }

        if (showApplicationsDialog) {
            AlertDialog(
                onDismissRequest = { if (!busy) showApplicationsDialog = false },
                title = { Text(if (selectedEmployerJob == null) "আপনার পোস্ট করা কাজ" else "কাজের আবেদন") },
                text = {
                    Column(
                        Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (selectedEmployerJob == null) {
                            if (busy) Text("কাজের তালিকা লোড হচ্ছে…")
                            else if (employerJobs.isEmpty()) Text("আপনার কোনো কাজ পাওয়া যায়নি।")
                            employerJobs.forEach { employerJob ->
                                Card {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(employerJob.title, fontWeight = FontWeight.Bold)
                                        Text("অবস্থা: ${jobStatusLabel(employerJob.status)}")
                                        OutlinedButton(enabled = !busy, onClick = {
                                            val token = accessToken
                                            if (token != null) {
                                                selectedEmployerJob = employerJob
                                                busy = true
                                                scope.launch {
                                                    val result = MarketplaceRepository.getEmployerApplications(token, employerJob.id)
                                                    busy = false
                                                    employerApplications = result.getOrNull().orEmpty()
                                                    if (result.isFailure) jobMessage = result.exceptionOrNull()?.message ?: "আবেদন পাওয়া যায়নি।"
                                                }
                                            }
                                        }, modifier = Modifier.fillMaxWidth()) { Text("আবেদন দেখুন") }
                                    }
                                }
                            }
                        } else {
                            Text(selectedEmployerJob?.title.orEmpty(), fontWeight = FontWeight.Bold)
                            TextButton(enabled = !busy, onClick = { selectedEmployerJob = null; employerApplications = emptyList() }) { Text("কাজের তালিকায় ফিরুন") }
                            if (busy) Text("আবেদন লোড হচ্ছে…")
                            else if (employerApplications.isEmpty()) Text("এই কাজে এখনো কোনো আবেদন আসেনি।")
                            employerApplications.forEach { application ->
                                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F7FF))) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text("আবেদনকারীর কর্মী প্রোফাইল", fontWeight = FontWeight.Bold, color = Blue)
                                        Text(application.workerName.ifBlank { "নাম দেওয়া হয়নি" }, fontWeight = FontWeight.Bold)
                                        Text(listOf(application.district, application.upazila).filter { it.isNotBlank() }.joinToString(", "))
                                        if (application.avatarUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = application.avatarUrl,
                                                contentDescription = "কর্মীর প্রোফাইল ছবি",
                                                modifier = Modifier.size(64.dp).clip(CircleShape),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                        Text("কাজের ধরন: ${application.workType.ifBlank { "উল্লেখ নেই" }}")
                                        Text("দক্ষতা: ${application.skills.ifBlank { "উল্লেখ নেই" }}")
                                        Text("অভিজ্ঞতা: ${application.experience.ifBlank { "উল্লেখ নেই" }}")
                                        Text("কাজের সময়: ${application.availability.ifBlank { "আলোচনা সাপেক্ষ" }}")
                                        Text("প্রত্যাশিত মজুরি: ${application.expectedWage.ifBlank { "আলোচনা সাপেক্ষ" }}")
                                        if (application.message.isNotBlank()) Text("আবেদন বার্তা: ${application.message}")
                                        Text("আবেদনের অবস্থা: ${applicationStatusLabel(application.status)}")
                                        if (application.status == "submitted") {
                                            Text("এই কর্মীকে নির্বাচন করলে অন্য জমা দেওয়া আবেদনগুলো প্রত্যাখ্যাত হবে।")
                                            Button(enabled = !busy, onClick = {
                                                val token = accessToken
                                                if (token != null) {
                                                    busy = true
                                                    scope.launch {
                                                        val result = MarketplaceRepository.selectEmployerApplication(token, application.id)
                                                        busy = false
                                                        jobMessage = if (result.isSuccess) "কর্মী নির্বাচন হয়েছে। অন্য আবেদনগুলো প্রত্যাখ্যাত হয়েছে।" else result.exceptionOrNull()?.message ?: "কর্মী নির্বাচন করা যায়নি।"
                                                        val refreshed = MarketplaceRepository.getEmployerApplications(token, selectedEmployerJob?.id.orEmpty())
                                                        employerApplications = refreshed.getOrNull().orEmpty()
                                                    }
                                                }
                                            }, modifier = Modifier.fillMaxWidth()) { Text("এই কর্মীকে নির্বাচন করুন") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(enabled = !busy, onClick = { showApplicationsDialog = false }) { Text("বন্ধ") } }
            )
        }


        if (showAdminUsersDialog) {
            AlertDialog(
                onDismissRequest = { if (!busy) showAdminUsersDialog = false },
                title = { Text("ব্যবহারকারী পরিচালনা (${adminProfiles.size})") },
                text = {
                    Column(Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (busy) Text("তালিকা লোড হচ্ছে…")
                        if (adminProfiles.isEmpty() && !busy) Text("কোনো ব্যবহারকারী পাওয়া যায়নি।")
                        adminProfiles.forEach { person ->
                            Card {
                                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(person.fullName.ifBlank { "নাম দেওয়া হয়নি" }, fontWeight = FontWeight.Bold)
                                    Text("ভূমিকা: ${person.role} • অবস্থা: ${if (person.accountStatus == "active") "সক্রিয়" else "স্থগিত"}")
                                    Text("মোবাইল: ${person.contactPhone.ifBlank { person.phone }}")
                                    Text(listOf(person.district, person.upazila).filter { it.isNotBlank() }.joinToString(", "))
                                    OutlinedButton(enabled = !busy && person.role != "admin", onClick = {
                                        editingAdminProfile = person
                                        adminEditName = person.fullName
                                        adminEditPhone = person.contactPhone
                                        adminEditDistrict = person.district
                                        adminEditUpazila = person.upazila
                                        adminEditStatus = person.accountStatus
                                        showAdminUsersDialog = false
                                        showAdminEditDialog = true
                                    }, modifier = Modifier.fillMaxWidth()) { Text("সম্পাদনা / অ্যাকাউন্ট নিয়ন্ত্রণ") }
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(enabled = !busy, onClick = { showAdminUsersDialog = false }) { Text("বন্ধ") } }
            )
        }

        if (showAdminEditDialog) {
            AlertDialog(
                onDismissRequest = { if (!busy) showAdminEditDialog = false },
                title = { Text("ব্যবহারকারী সম্পাদনা") },
                text = {
                    Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(editingAdminProfile?.fullName.orEmpty(), fontWeight = FontWeight.Bold)
                        OutlinedTextField(adminEditName, { adminEditName = it.take(120) }, label = { Text("পূর্ণ নাম") }, singleLine = true)
                        OutlinedTextField(adminEditPhone, { adminEditPhone = it.take(20) }, label = { Text("যোগাযোগ নম্বর") }, singleLine = true)
                        OutlinedTextField(adminEditDistrict, { adminEditDistrict = it.take(60) }, label = { Text("জেলা") }, singleLine = true)
                        OutlinedTextField(adminEditUpazila, { adminEditUpazila = it.take(60) }, label = { Text("উপজেলা") }, singleLine = true)
                        Text("অ্যাকাউন্টের অবস্থা", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = adminEditStatus == "active", onClick = { adminEditStatus = "active" }, label = { Text("সক্রিয়") })
                            FilterChip(selected = adminEditStatus == "suspended", onClick = { adminEditStatus = "suspended" }, label = { Text("স্থগিত") })
                        }
                        Text("অ্যাডমিন অ্যাকাউন্ট এই তালিকা থেকে পরিবর্তন করা যায় না।", style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = {
                    TextButton(enabled = !busy && adminEditName.isNotBlank(), onClick = {
                        val token = accessToken
                        val person = editingAdminProfile
                        if (token != null && person != null) {
                            busy = true
                            scope.launch {
                                val result = MarketplaceRepository.adminUpdateProfile(
                                    token, person.id, adminEditName.trim(), adminEditPhone.trim(),
                                    adminEditDistrict.trim(), adminEditUpazila.trim(), adminEditStatus
                                )
                                busy = false
                                if (result.isSuccess) {
                                    adminProfiles = MarketplaceRepository.adminListProfiles(token).getOrNull().orEmpty()
                                    showAdminEditDialog = false
                                    jobMessage = "ব্যবহারকারীর তথ্য সংরক্ষণ হয়েছে।"
                                } else {
                                    jobMessage = result.exceptionOrNull()?.message ?: "ব্যবহারকারীর তথ্য সংরক্ষণ হয়নি।"
                                }
                            }
                        }
                    }) { Text(if (busy) "সংরক্ষণ হচ্ছে…" else "সংরক্ষণ করুন") }
                },
                dismissButton = {
                    TextButton(enabled = !busy, onClick = {
                        showAdminEditDialog = false
                        showAdminUsersDialog = true
                    }) { Text("ফিরে যান") }
                }
            )
        }

        if (showEmployerForm) {
            AlertDialog(
                onDismissRequest = { if (!busy) showEmployerForm = false },
                title = { Text("কাজদাতা হওয়ার আবেদন") },
                text = {
                    Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("নিরাপত্তার জন্য অ্যাডমিন যাচাইয়ের পর কাজদাতা সুবিধা চালু হবে।")
                        OutlinedTextField(businessName, { businessName = it }, label = { Text("প্রতিষ্ঠান/কাজদাতার নাম") }, singleLine = true)
                        OutlinedTextField(contactName, { contactName = it }, label = { Text("যোগাযোগকারীর নাম") }, singleLine = true)
                        OutlinedTextField(employerDistrict, { employerDistrict = it }, label = { Text("জেলা") }, singleLine = true)
                        OutlinedTextField(employerUpazila, { employerUpazila = it }, label = { Text("উপজেলা") }, singleLine = true)
                        OutlinedTextField(employerDetails, { employerDetails = it }, label = { Text("অতিরিক্ত তথ্য (ঐচ্ছিক)") })
                        if (authMessage.isNotBlank()) Text(authMessage)
                    }
                },
                confirmButton = {
                    TextButton(enabled = !busy, onClick = {
                        val token = accessToken
                        if (token == null) { authMessage = "আবার লগইন করুন।" } else {
                            busy = true
                            scope.launch {
                                val result = MarketplaceRepository.submitEmployerRequest(token, businessName, contactName, employerDistrict, employerUpazila, employerDetails)
                                busy = false
                                authMessage = if (result.isSuccess) "আবেদন জমা হয়েছে। অ্যাডমিন যাচাইয়ের পর সিদ্ধান্ত জানানো হবে।" else result.exceptionOrNull()?.message ?: "আবেদন করা যায়নি।"
                                if (result.isSuccess) showEmployerForm = false
                            }
                        }
                    }) { Text(if (busy) "জমা হচ্ছে…" else "আবেদন জমা দিন") }
                },
                dismissButton = { TextButton(enabled = !busy, onClick = { showEmployerForm = false }) { Text("বন্ধ") } }
            )
        }

        if (showJobForm) {
            AlertDialog(
                onDismissRequest = { if (!busy) showJobForm = false },
                title = { Text("নতুন কাজ পোস্ট করুন") },
                text = {
                    Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("জমা দিলে কাজটি সরাসরি প্রকাশ হবে না; অ্যাডমিন পর্যালোচনায় যাবে।")
                        OutlinedTextField(jobTitle, { jobTitle = it }, label = { Text("কাজের শিরোনাম") }, singleLine = true)
                        OutlinedTextField(jobDescription, { jobDescription = it }, label = { Text("কাজের বিস্তারিত (কমপক্ষে ২০ অক্ষর)") })
                        OutlinedTextField(jobCategory, { jobCategory = it }, label = { Text("কাজের বিভাগ") }, singleLine = true)
                        OutlinedTextField(jobDistrict, { jobDistrict = it }, label = { Text("জেলা") }, singleLine = true)
                        OutlinedTextField(jobUpazila, { jobUpazila = it }, label = { Text("উপজেলা") }, singleLine = true)
                        OutlinedTextField(jobWage, { jobWage = it.filter(Char::isDigit) }, label = { Text("কর্মীর মজুরি (টাকা)") }, singleLine = true)
                        Text("কর্মী পুরো মজুরি পাবেন। নিয়োগদাতা পরে এর অতিরিক্ত ১০% কমিশন দেবেন।")
                    }
                },
                confirmButton = {
                    TextButton(enabled = !busy, onClick = {
                        val token = accessToken
                        val employerId = userId
                        val wage = jobWage.toLongOrNull()
                        if (jobTitle.length !in 5..120 || jobDescription.length !in 20..5000 || jobCategory.isBlank() || jobDistrict.isBlank() || jobUpazila.isBlank() || wage == null || wage <= 0) {
                            jobMessage = "সব তথ্য সঠিকভাবে পূরণ করুন। শিরোনাম ৫-১২০ এবং বিস্তারিত ২০-৫০০০ অক্ষর হতে হবে।"
                        } else if (token == null || employerId == null) {
                            jobMessage = "আবার লগইন করুন।"
                        } else {
                            busy = true
                            scope.launch {
                                val result = MarketplaceRepository.createJobForReview(token, employerId, jobTitle, jobDescription, jobCategory, jobDistrict, jobUpazila, wage)
                                busy = false
                                jobMessage = if (result.isSuccess) "কাজটি অ্যাডমিন পর্যালোচনার জন্য জমা হয়েছে।" else result.exceptionOrNull()?.message ?: "কাজ পোস্ট করা যায়নি।"
                                if (result.isSuccess) {
                                    showJobForm = false
                                    jobTitle = ""; jobDescription = ""; jobCategory = ""; jobDistrict = ""; jobUpazila = ""; jobWage = ""
                                }
                            }
                        }
                    }) { Text(if (busy) "জমা হচ্ছে…" else "পর্যালোচনায় পাঠান") }
                },
                dismissButton = { TextButton(enabled = !busy, onClick = { showJobForm = false }) { Text("বন্ধ") } }
            )
        }
        }
