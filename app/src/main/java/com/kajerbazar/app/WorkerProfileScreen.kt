package com.kajerbazar.app

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

@Composable
fun WorkerProfileScreen(
    profile: MarketplaceRepository.Profile,
    profileId: String?,
    viewerId: String?,
    token: String?,
    isOwnProfile: Boolean,
    onEdit: () -> Unit,
    onLogin: () -> Unit,
    onOpenProfile: (String) -> Unit = {},
    onChangeCoverPhoto: () -> Unit = {},
    coverUrl: String = profile.coverUrl
) {
    var selectedTab by remember(profileId) { mutableStateOf("পোস্ট") }
    val area = listOf(profile.upazila, profile.district).filter { it.isNotBlank() }.joinToString(", ")
    val displayName = profile.fullName.ifBlank { "নাম যোগ করা হয়নি" }
    val workSummary = listOf(profile.workType, profile.skills).filter { it.isNotBlank() }.joinToString(" · ")

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column {
                // Facebook-inspired cover area with a clear profile identity.
                Box(
                    Modifier.fillMaxWidth().height(205.dp).background(
                        Brush.linearGradient(listOf(Color(0xFF0B5B50), Color(0xFF168B78), Color(0xFFB8E5D8)))
                    )
                ) {
                    if (coverUrl.isNotBlank()) {
                        AsyncImage(
                            model = coverUrl,
                            contentDescription = "কর্মীর কভার ফটো",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(Modifier.fillMaxSize().background(Color(0x33000000)))
                    }
                    if (isOwnProfile) {
                        FilledTonalButton(
                            onClick = onChangeCoverPhoto,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color(0xEFFFFFFF),
                                contentColor = Color(0xFF173F37)
                            )
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("কভার ছবি বদলান")
                        }
                    }
                }

                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            Modifier.padding(top = 0.dp).size(112.dp).offset(y = (-30).dp)
                                .clip(CircleShape).background(MaterialTheme.colorScheme.surface).padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (profile.avatarUrl.isNotBlank()) {
                                AsyncImage(
                                    model = profile.avatarUrl,
                                    contentDescription = "কর্মীর প্রোফাইল ছবি",
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Surface(
                                    Modifier.fillMaxSize(),
                                    shape = CircleShape,
                                    color = Color(0xFFE7F2EF)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.Person,
                                            contentDescription = null,
                                            modifier = Modifier.size(58.dp),
                                            tint = Color(0xFF126B5A)
                                        )
                                    }
                                }
                            }
                        }
                        Column(
                            Modifier.weight(1f).padding(bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                displayName,
                                translate = false,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = Color(0xFFE5F3EF),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    "কর্মী · কাজপ্রার্থী",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    color = Color(0xFF126B5A),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (profile.isVerified) {
                                Surface(
                                    color = Color(0xFFE8F5E9),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        "✓ যাচাইকৃত কর্মী",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        color = Color(0xFF1B7A35),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (area.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                area,
                                translate = false,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Card(
                        Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("কাজের পরিচিতি", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            if (workSummary.isBlank()) {
                                Text("কাজের ধরন ও দক্ষতা এখনো যোগ করা হয়নি।", style = MaterialTheme.typography.bodyMedium)
                            } else {
                                Text(workSummary, translate = false, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    ProfileFollowCard(token = token, viewerId = viewerId, profileId = profileId, onLogin = onLogin, onOpenProfile = onOpenProfile)

                    if (isOwnProfile) {
                        val profileChecks = listOf(
                            "নাম" to profile.fullName.isNotBlank(),
                            "প্রোফাইল ছবি" to profile.avatarUrl.isNotBlank(),
                            "কাজের ধরন" to profile.workType.isNotBlank(),
                            "দক্ষতা" to profile.skills.isNotBlank(),
                            "জেলা" to profile.district.isNotBlank(),
                            "অভিজ্ঞতা" to profile.experience.isNotBlank(),
                            "কাজের নমুনা" to profile.portfolio.isNotBlank()
                        )
                        val completedProfileItems = profileChecks.count { it.second }
                        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("প্রোফাইল সম্পূর্ণ করুন", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                LinearProgressIndicator(progress = { completedProfileItems / profileChecks.size.toFloat() }, modifier = Modifier.fillMaxWidth())
                                Text("${completedProfileItems}/${profileChecks.size} তথ্য পূরণ হয়েছে", style = MaterialTheme.typography.bodySmall)
                                profileChecks.filterNot { it.second }.forEach { (label, _) ->
                                    Text("• $label যোগ করুন", style = MaterialTheme.typography.bodySmall)
                                }
                                if (completedProfileItems == profileChecks.size) Text("✓ আপনার প্রোফাইল সম্পূর্ণ!", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    if (isOwnProfile) {
                        Button(
                            onClick = onEdit,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("প্রোফাইল সম্পাদনা করুন")
                        }
                    }

                    HorizontalDivider()
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        (listOf("পোস্ট", "সম্পর্কে", "কাজের নমুনা", "রেটিং") +
                            if (isOwnProfile && profile.role == "worker") listOf("যাচাইকরণ") else emptyList()
                        ).forEach { tab ->
                            val active = selectedTab == tab
                            Surface(
                                color = if (active) Color(0xFFE5F3EF) else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(50)
                            ) {
                                TextButton(
                                    onClick = { selectedTab = tab },
                                    modifier = Modifier.defaultMinSize(minWidth = 76.dp),
                                    colors = ButtonDefaults.textButtonColors(
                                        contentColor = if (active) Color(0xFF126B5A) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    Text(tab, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                                }
                            }
                        }
                    }
                    HorizontalDivider()
                    Spacer(Modifier.height(2.dp))
                }
            }
        }

        when (selectedTab) {
            "সম্পর্কে" -> Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("ব্যক্তিগত ও কাজের তথ্য", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    WorkerInfo("কাজের ধরন", profile.workType)
                    WorkerInfo("দক্ষতা", profile.skills)
                    WorkerInfo("অভিজ্ঞতা", profile.experience)
                    WorkerInfo("কাজের সময়", profile.availability)
                    WorkerInfo("প্রত্যাশিত মজুরি", profile.expectedWage.ifBlank { "আলোচনা সাপেক্ষ" })
                    WorkerInfo("জেলা", profile.district)
                    WorkerInfo("উপজেলা", profile.upazila)
                    WorkerInfo("বর্তমান ঠিকানা", profile.currentAddress)
                    if (isOwnProfile) {
                        WorkerInfo("স্থায়ী ঠিকানা", profile.permanentAddress)
                        WorkerInfo("যোগাযোগ", profile.contactPhone)
                    } else {
                        Text(
                            "গোপনীয়তার জন্য ঠিকানা ও ব্যক্তিগত ফোন নম্বর শুধু প্রোফাইল মালিক দেখতে পারবেন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            "রেটিং" -> WorkerReviewsSection(
                token = token,
                viewerId = viewerId,
                profileId = profileId,
                onLogin = onLogin
            )
            "যাচাইকরণ" -> WorkerVerificationSection(
                token = token,
                workerId = if (isOwnProfile) profileId else null,
                onLogin = onLogin
            )
            "কাজের নমুনা" -> Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("কাজের নমুনা ও পোর্টফোলিও", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (profile.portfolio.isBlank()) Text("এখনো কোনো কাজের নমুনা যোগ করা হয়নি।")
                    else Text(profile.portfolio, translate = false)
                    WorkerInfo("আগের কাজের অভিজ্ঞতা", profile.experience)
                }
            }
            else -> {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (isOwnProfile) "আপনার পোস্ট" else "${displayName}-এর পোস্ট",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "এই প্রোফাইলের প্রকাশিত লেখা, ছবি ও ভিডিও।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                MediaPostsSection(
                    token = token,
                    userId = viewerId,
                    onLogin = onLogin,
                    profileUserId = profileId,
                    onOpenProfile = onOpenProfile
                )
            }
        }
    }
}
@Composable
private fun WorkerReviewsSection(
    token: String?,
    viewerId: String?,
    profileId: String?,
    onLogin: () -> Unit
) {
    var reviews by remember(profileId) { mutableStateOf<List<MarketplaceRepository.JobReview>>(emptyList()) }
    var candidates by remember(profileId, viewerId) { mutableStateOf<List<MarketplaceRepository.ReviewCandidate>>(emptyList()) }
    var loading by remember(profileId, viewerId) { mutableStateOf(true) }
    var error by remember(profileId, viewerId) { mutableStateOf("") }
    var refresh by remember(profileId) { mutableStateOf(0) }

    LaunchedEffect(token, viewerId, profileId, refresh) {
        if (profileId.isNullOrBlank()) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        MarketplaceRepository.getReviewsForProfile(token, profileId).onSuccess { reviews = it }
            .onFailure { error = it.message ?: "রিভিউ লোড হয়নি।" }
        if (!token.isNullOrBlank() && !viewerId.isNullOrBlank() && viewerId != profileId) {
            MarketplaceRepository.getReviewCandidates(token, viewerId, profileId).onSuccess { candidates = it }
                .onFailure { error = it.message ?: "রিভিউ দেওয়ার যোগ্য কাজ যাচাই হয়নি।" }
        } else {
            candidates = emptyList()
        }
        loading = false
    }

    val average = if (reviews.isEmpty()) 0.0 else reviews.map { it.rating }.average()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("রেটিং ও রিভিউ", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (reviews.isEmpty()) "—" else String.format(java.util.Locale.US, "%.1f", average), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Column {
                        Text(if (reviews.isEmpty()) "এখনো রেটিং নেই" else "★".repeat(kotlin.math.round(average).toInt().coerceIn(1, 5)), color = Color(0xFFE6A700))
                        val reviewCountLabel = when (LocalAppLanguage.current) {
                            "en" -> "${reviews.size} reviews"
                            "hi" -> "${reviews.size} समीक्षाएँ"
                            "ur" -> "${reviews.size} جائزے"
                            "ar" -> "${reviews.size} مراجعات"
                            else -> "${reviews.size}টি রিভিউ"
                        }
                        Text(reviewCountLabel, translate = false, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)

        if (token.isNullOrBlank()) {
            OutlinedButton(onClick = onLogin, modifier = Modifier.fillMaxWidth()) { Text("রিভিউ দিতে লগইন করুন") }
        } else {
            candidates.forEach { candidate ->
                JobReviewComposer(
                    jobId = candidate.jobId,
                    token = token,
                    viewerId = viewerId.orEmpty(),
                    revieweeId = profileId.orEmpty(),
                    onSubmitted = { refresh++ }
                )
            }
        }

        if (reviews.isEmpty() && !loading) {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Text("এই প্রোফাইলে এখনো কোনো রিভিউ নেই।", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            reviews.forEach { review ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("★".repeat(review.rating) + "☆".repeat(5 - review.rating), color = Color(0xFFE6A700), style = MaterialTheme.typography.titleMedium)
                        if (review.reviewText.isNotBlank()) Text(review.reviewText, translate = false)
                        Text("সম্পন্ন কাজের অংশগ্রহণকারীর রিভিউ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun JobReviewComposer(
    jobId: String,
    token: String,
    viewerId: String,
    revieweeId: String,
    onSubmitted: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var rating by remember(jobId) { mutableIntStateOf(5) }
    var reviewText by remember(jobId) { mutableStateOf("") }
    var busy by remember(jobId) { mutableStateOf(false) }
    var message by remember(jobId) { mutableStateOf("") }

    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("সম্পন্ন কাজের জন্য রিভিউ দিন", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("কাজের রেফারেন্স:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(jobId.take(8), translate = false, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..5).forEach { value ->
                    FilterChip(
                        selected = rating == value,
                        onClick = { rating = value },
                        label = { Text("$value ★") }
                    )
                }
            }
            OutlinedTextField(
                value = reviewText,
                onValueChange = { if (it.length <= 2000) reviewText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("আপনার অভিজ্ঞতা লিখুন") },
                minLines = 2,
                maxLines = 4
            )
            if (message.isNotBlank()) Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        MarketplaceRepository.submitJobReview(token, viewerId, revieweeId, jobId, rating, reviewText)
                            .onSuccess { message = "রিভিউ জমা হয়েছে।"; onSubmitted() }
                            .onFailure { message = it.message ?: "রিভিউ জমা হয়নি।" }
                        busy = false
                    }
                },
                enabled = !busy && reviewText.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("রিভিউ জমা দিন")
            }
        }
    }
}

@Composable
private fun WorkerInfo(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (value.isBlank()) Text("তথ্য যোগ করা হয়নি", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        else Text(value, translate = false, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
    }
}


@Composable
fun PublicWorkerProfileLoader(
    token: String?,
    viewerId: String?,
    profileId: String?,
    onLogin: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onEditOwnProfile: () -> Unit = {},
    onChangeOwnCoverPhoto: () -> Unit = {}
) {
    var profile by remember(profileId) { mutableStateOf<MarketplaceRepository.Profile?>(null) }
    var loading by remember(profileId) { mutableStateOf(true) }
    var error by remember(profileId) { mutableStateOf("") }
    LaunchedEffect(token, profileId) {
        if (token.isNullOrBlank() || profileId.isNullOrBlank()) {
            loading = false
            error = "প্রোফাইল দেখতে লগইন করুন।"
        } else {
            loading = true
            val result = MarketplaceRepository.getProfile(token, profileId)
            profile = result.getOrNull()
            error = result.exceptionOrNull()?.message.orEmpty()
            loading = false
        }
    }
    when {
        loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
        profile == null -> Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("প্রোফাইল লোড হয়নি", fontWeight = FontWeight.Bold)
                Text(error.ifBlank { "এই প্রোফাইলটি পাওয়া যায়নি।" })
                Button(onClick = onLogin) { Text("লগইন করুন") }
            }
        }
        profile?.role == "worker" -> WorkerProfileScreen(
            profile = profile!!,
            profileId = profileId,
            viewerId = viewerId,
            token = token,
            isOwnProfile = profileId == viewerId,
            onEdit = onEditOwnProfile,
            onLogin = onLogin,
            onOpenProfile = onOpenProfile,
            onChangeCoverPhoto = onChangeOwnCoverPhoto
        )
        else -> Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(profile?.fullName.orEmpty(), translate = false, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("এই প্রোফাইলটি কর্মী প্রোফাইল নয়।")
            }
        }
    }
}
