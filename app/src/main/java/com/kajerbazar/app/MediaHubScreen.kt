package com.kajerbazar.app

import android.content.Intent
import android.net.Uri
import android.graphics.Bitmap
import android.widget.MediaController
import android.widget.VideoView
import androidx.core.content.FileProvider
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

private data class NewsFeedEntry(
    val createdAt: String,
    val kind: String,
    val job: MarketplaceRepository.Job? = null,
    val post: MediaRepository.Post? = null,
    val pagePost: CommunityPagesRepository.PagePost? = null
)

@Composable
fun MediaHubScreen(token: String?, userId: String?, onLogin: () -> Unit, onOpenProfile: (String) -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var caption by remember { mutableStateOf("") }
    var postVisibility by remember { mutableStateOf("") }
    var visibilityMenuExpanded by remember { mutableStateOf(false) }
    var cameraReviewPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var cameraReviewCaption by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("সর্বশেষ আপডেট দেখুন") }
    var busy by remember { mutableStateOf(false) }
    var posts by remember { mutableStateOf<List<MediaRepository.Post>>(emptyList()) }
    var hasMorePosts by remember { mutableStateOf(false) }
    var loadingMorePosts by remember { mutableStateOf(false) }
    var followingPosts by remember { mutableStateOf<List<MediaRepository.Post>>(emptyList()) }
    var jobs by remember { mutableStateOf<List<MarketplaceRepository.Job>>(emptyList()) }
    var pagePosts by remember { mutableStateOf<List<CommunityPagesRepository.PagePost>>(emptyList()) }
    var followingPagePosts by remember { mutableStateOf<List<CommunityPagesRepository.PagePost>>(emptyList()) }
    var liveRoomUrl by remember { mutableStateOf<String?>(null) }
    var selectedFilter by remember { mutableStateOf("সব") }
    var feedSearch by remember { mutableStateOf("") }
    var selectedImageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var selectedVideoUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var activePreviewUri by remember { mutableStateOf<Uri?>(null) }
    var videoUploadProgress by remember { mutableStateOf(0f) }

    fun refresh() {
        scope.launch {
            busy = true
            val result = MediaRepository.feed(token, userId, limit = 10)
            val jobResult = MarketplaceRepository.getPublishedJobsPublic()
            val pageResult = CommunityPagesRepository.pages(token, userId)
            val availablePages = pageResult.getOrNull().orEmpty()
            val pageFeedResult = CommunityPagesRepository.latestPageFeed(token, availablePages)
            val followingResult = if (!token.isNullOrBlank() && !userId.isNullOrBlank())
                MediaRepository.followingFeed(token, userId)
            else Result.success(emptyList())
            val followingPageResult = CommunityPagesRepository.latestPageFeed(
                token, availablePages.filter { it.followedByMe }
            )
            // Keep the last successful feed visible if a refresh request temporarily fails.
            if (result.isSuccess) {
                posts = result.getOrNull().orEmpty()
                hasMorePosts = posts.size == 10
            }
            if (jobResult.isSuccess) jobs = jobResult.getOrNull().orEmpty()
            if (pageFeedResult.isSuccess) pagePosts = pageFeedResult.getOrNull().orEmpty()
            if (followingResult.isSuccess) followingPosts = followingResult.getOrNull().orEmpty()
            if (followingPageResult.isSuccess) followingPagePosts = followingPageResult.getOrNull().orEmpty()
            status = when {
                result.isFailure && jobResult.isFailure && pageFeedResult.isFailure &&
                    followingResult.isFailure && followingPageResult.isFailure ->
                    "নিউজ ফিড আপডেট হয়নি। ইন্টারনেট সংযোগ দেখে আবার চেষ্টা করুন।"
                result.isFailure || jobResult.isFailure || pageFeedResult.isFailure ||
                    followingResult.isFailure || followingPageResult.isFailure ->
                    "কিছু তথ্য আপডেট হয়নি; আগের লোড হওয়া পোস্টগুলো দেখানো হচ্ছে।"
                else -> if (selectedFilter == "অনুসরণ")
                    "আপনি যাদের অনুসরণ করেন, তাদের সাম্প্রতিক পোস্ট দেখানো হচ্ছে।"
                else "সব বিভাগের সাম্প্রতিক পোস্ট সময় অনুযায়ী সাজানো হয়েছে।"
            }
            busy = false
        }
    }

    fun loadMorePosts() {
        val auth = token ?: return onLogin()
        scope.launch {
            loadingMorePosts = true
            val result = MediaRepository.feed(auth, userId, limit = 10, offset = posts.size)
            if (result.isSuccess) {
                val next = result.getOrNull().orEmpty()
                val existingIds = posts.map { it.id }.toSet()
                posts = posts + next.filterNot { it.id in existingIds }
                hasMorePosts = next.size == 10
            } else {
                status = result.exceptionOrNull()?.message ?: "আরও পোস্ট লোড হয়নি। আবার চেষ্টা করুন।"
            }
            loadingMorePosts = false
        }
    }

    suspend fun publish(uri: Uri, isCameraImage: Boolean = false, bitmap: Bitmap? = null, mimeOverride: String? = null, captionOverride: String? = null) {
        val auth = token
        val uid = userId
        if (auth == null || uid == null) { onLogin(); return }
        busy = true
        status = "আপলোড হচ্ছে…"
        val result = runCatching {
            val mime = PostComposerRules.normalizeMimeType(
                if (isCameraImage) "image/jpeg" else (mimeOverride ?: context.contentResolver.getType(uri).orEmpty())
            )
            require(if (mime.startsWith("video/")) PostComposerRules.isSupportedVideoMime(mime)
                else PostComposerRules.isSupportedImageMime(mime)) { "এই ফাইলের ছবি/ভিডিও ফরম্যাট সমর্থিত নয়।" }
            val bytes = withContext(Dispatchers.IO) {
                if (bitmap != null) ByteArrayOutputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out); out.toByteArray() }
                else context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("ফাইলটি পড়া যায়নি।")
            }
            val limit = if (mime.startsWith("video/")) 50 * 1024 * 1024 else 8 * 1024 * 1024
            require(bytes.isNotEmpty() && bytes.size <= limit) {
                if (mime.startsWith("video/")) "ভিডিও সর্বোচ্চ ৫০ MB হতে হবে।" else "ছবি সর্বোচ্চ ৮ MB হতে হবে।"
            }
            MediaRepository.upload(auth, uid, bytes, mime, captionOverride ?: caption, postVisibility)
        }
        busy = false
        if (result.isSuccess) {
            caption = ""
            postVisibility = ""
            cameraReviewPhoto = null
            cameraReviewCaption = ""
            status = "আপনার পোস্ট প্রকাশ হয়েছে।"
            refresh()
        } else {
            // Keep the camera preview and its caption available so the user can retry.
            status = result.exceptionOrNull()?.message ?: "আপলোড ব্যর্থ হয়েছে।"
        }
    }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { image ->
        if (image != null) {
            cameraReviewPhoto = image
            cameraReviewCaption = caption
        }
    }
    var pendingVideoUri by remember { mutableStateOf<Uri?>(null) }
    val recordVideo = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { saved ->
        val uri = pendingVideoUri
        pendingVideoUri = null
        if (saved && uri != null) {
            activePreviewUri = null
            selectedVideoUris = listOf(uri)
            status = "ভিডিও প্রস্তুত। ক্যাপশন ও দর্শক নির্বাচন করে পোস্ট করুন।"
        }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            if (uris.size > 10) status = "এক পোস্টে সর্বোচ্চ ১০টি ভিডিও নির্বাচন করুন।"
            else {
                activePreviewUri = null
                selectedVideoUris = uris
                status = "${uris.size}টি ভিডিও যোগ করা হয়েছে। এখন ক্যাপশন লিখে পোস্ট করুন।"
            }
        }
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            if (uris.size > 10) status = "এক পোস্টে সর্বোচ্চ ১০টি ছবি নির্বাচন করুন।"
            else {
                selectedImageUris = uris
                status = "${uris.size}টি ছবি পোস্টের জন্য প্রস্তুত। ক্যাপশন লিখে পোস্ট করুন।"
            }
        }
    }

    LaunchedEffect(token, userId) { refresh() }
    val entries = buildList {
        if (selectedFilter == "অনুসরণ") {
            followingPosts.forEach { add(NewsFeedEntry(it.createdAt, it.mediaType, post = it)) }
            followingPagePosts.forEach { add(NewsFeedEntry(it.createdAt, "page", pagePost = it)) }
        } else {
            jobs.forEach { add(NewsFeedEntry(it.createdAt, "job", job = it)) }
            posts.forEach { add(NewsFeedEntry(it.createdAt, it.mediaType, post = it)) }
            pagePosts.forEach { add(NewsFeedEntry(it.createdAt, "page", pagePost = it)) }
        }
    }.filter { entry ->
        val matchesFilter = when (selectedFilter) {
            "ছবি" -> entry.kind == "image"
            "ভিডিও" -> entry.kind == "video"
            "লেখা" -> entry.kind == "text"
            "কাজ" -> entry.kind == "job"
            "পেজ" -> entry.kind == "page"
            "সংরক্ষিত" -> entry.post?.savedByMe == true
            else -> true
        }
        val query = feedSearch.trim()
        val matchesSearch = query.isBlank() || listOfNotNull(
            entry.post?.caption,
            entry.post?.authorName,
            entry.job?.title,
            entry.job?.description,
            entry.job?.category,
            entry.job?.district,
            entry.job?.upazila,
            entry.pagePost?.pageName,
            entry.pagePost?.body
        ).any { it.contains(query, ignoreCase = true) }
        matchesFilter && matchesSearch
    }.sortedByDescending { it.createdAt }


    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("নিউজ ফিড", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("কাজ, অভিজ্ঞতা ও কমিউনিটির নতুন খবর", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = { refresh() }, enabled = !busy) { Text("↻ রিফ্রেশ") }
        }

        StoriesSection(token = token, userId = userId, onLogin = onLogin)

        Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("নতুন পোস্ট", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(Modifier.size(44.dp), shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer) {
                        Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                            Text("👤", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                    OutlinedTextField(value = caption, onValueChange = { caption = it.take(500) },
                        modifier = Modifier.weight(1f), placeholder = { Text("কী ভাবছেন?") },
                        minLines = 2, maxLines = 5, label = { Text("ক্যাপশন লিখুন") },
                        supportingText = { Text("${caption.length}/500") })
                }
                if (selectedVideoUris.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("ভিডিও প্রিভিউ — পোস্টের আগে দেখে নিন", style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold)
                        selectedVideoUris.forEachIndexed { index, uri ->
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("ভিডিও ${index + 1}", style = MaterialTheme.typography.labelMedium)
                                    if (activePreviewUri == uri) {
                                        AndroidView(
                                            factory = { viewContext ->
                                                VideoView(viewContext).apply {
                                                    setVideoURI(uri)
                                                    val controls = MediaController(viewContext)
                                                    controls.setAnchorView(this)
                                                    setMediaController(controls)
                                                    setOnPreparedListener { mediaPlayer ->
                                                        mediaPlayer.isLooping = false
                                                        pause()
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().height(190.dp),
                                            onRelease = { view ->
                                                view.stopPlayback()
                                                view.setMediaController(null)
                                            }
                                        )
                                    } else {
                                        OutlinedButton(
                                            enabled = !busy,
                                            onClick = { activePreviewUri = uri },
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text("▶ এই ভিডিওর প্রিভিউ দেখুন") }
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        if (activePreviewUri == uri) {
                                            TextButton(enabled = !busy, onClick = { activePreviewUri = null }) {
                                                Text("প্রিভিউ বন্ধ করুন")
                                            }
                                        }
                                        TextButton(enabled = !busy, onClick = {
                                            if (activePreviewUri == uri) activePreviewUri = null
                                            selectedVideoUris = selectedVideoUris.filterIndexed { i, _ -> i != index }
                                        }) { Text("এই ভিডিওটি বাদ দিন") }
                                    }
                                }
                            }
                        }
                        Text("ভিডিও নিজে থেকে চলবে না। ▶ চাপ দিয়ে প্রিভিউ দেখুন; আপলোড ব্যর্থ হলে ভিডিওটি তালিকায় থাকবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (selectedImageUris.isNotEmpty()) {
                    Text("${selectedImageUris.size}টি ছবি যোগ করা হয়েছে", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        selectedImageUris.forEachIndexed { index, uri ->
                            Box {
                                AsyncImage(model = uri, contentDescription = "নির্বাচিত ছবি ${index + 1}", modifier = Modifier.size(112.dp).clip(MaterialTheme.shapes.medium), contentScale = ContentScale.Crop)
                                IconButton(onClick = { selectedImageUris = selectedImageUris.filterIndexed { i, _ -> i != index } }, modifier = Modifier.align(androidx.compose.ui.Alignment.TopEnd)) {
                                    Text("✕", color = Color.White)
                                }
                            }
                        }
                    }
                }
                Box {
                    TextButton(onClick = { visibilityMenuExpanded = true }) {
                        Text(if (postVisibility.isBlank()) "🔒 কারা পোস্টটি দেখবে? নির্বাচন করুন ▾" else "🔒 ${postVisibilityLabel(postVisibility)} ▾")
                    }
                    Text("পোস্ট করার আগেই দর্শক নির্বাচন করুন।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    DropdownMenu(expanded = visibilityMenuExpanded, onDismissRequest = { visibilityMenuExpanded = false }) {
                        listOf("public" to "🌏 Public — সবাই", "friends_followers" to "👫 Friends / Followers — বন্ধু ও ফলোয়ার", "only_me" to "🔒 Only me — শুধু আমি").forEach { (value, label) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = { postVisibility = value; visibilityMenuExpanded = false })
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { if (token == null) onLogin() else imagePicker.launch("image/*") },
                        enabled = !busy, modifier = Modifier.weight(1f)) { Text("📷 ছবি") }
                    OutlinedButton(onClick = { if (token == null) onLogin() else videoPicker.launch("video/*") },
                        enabled = !busy, modifier = Modifier.weight(1f)) { Text("🎥 ভিডিও") }
                    Button(onClick = {
                        val auth = token
                        val uid = userId
                        if (auth == null || uid == null) onLogin() else scope.launch {
                            busy = true
                            videoUploadProgress = 0f
                            var postSuccessMessage = ""
                            var partialVideoBatch = false
                            var uploadedVideoCount = 0
                            val result = if (selectedImageUris.isNotEmpty()) {
                                status = "ছবিগুলো আপলোড হচ্ছে…"
                                val selected = mutableListOf<Pair<ByteArray, String>>()
                                var errorText: String? = null
                                for (uri in selectedImageUris) {
                                    val mime = PostComposerRules.normalizeMimeType(
                                        context.contentResolver.getType(uri).orEmpty()
                                    )
                                    if (!PostComposerRules.isSupportedImageMime(mime)) {
                                        errorText = "ছবির ফরম্যাট সমর্থিত নয়। JPEG, PNG, WEBP, HEIC বা AVIF ব্যবহার করুন。"
                                        break
                                    }
                                    val bytes = withContext(Dispatchers.IO) {
                                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                    }
                                    if (bytes == null || !PostComposerRules.isImageSizeAllowed(bytes.size.toLong())) {
                                        errorText = if (bytes == null) "নির্বাচিত ছবি পড়া যায়নি। আবার নির্বাচন করুন。"
                                            else "প্রতিটি ছবি সর্বোচ্চ ৮ MB হতে হবে。"
                                        break
                                    }
                                    selected.add(bytes to mime)
                                }
                                if (errorText != null) Result.failure(IllegalArgumentException(errorText))
                                else MediaRepository.uploadImages(auth, uid, selected, caption, postVisibility)
                            } else if (selectedVideoUris.isNotEmpty()) {
                                val totalVideos = selectedVideoUris.size
                                status = "ভিডিও যাচাই ও আপলোড প্রস্তুত হচ্ছে…"
                                var failure: Throwable? = null
                                for ((videoIndex, uri) in selectedVideoUris.withIndex()) {
                                    status = "ভিডিও ${videoIndex + 1}/$totalVideos আপলোড হচ্ছে…"
                                    val mime = PostComposerRules.normalizeMimeType(context.contentResolver.getType(uri).orEmpty())
                                    if (!PostComposerRules.isSupportedVideoMime(mime)) {
                                        failure = IllegalArgumentException("ভিডিও ফরম্যাট সমর্থিত নয়। MP4, MOV, 3GP বা WEBM ব্যবহার করুন।")
                                        break
                                    }
                                    val knownSize = withContext(Dispatchers.IO) {
                                        runCatching {
                                            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
                                        }.getOrDefault(-1L)
                                    }
                                    if (!PostComposerRules.isVideoSizeAllowed(knownSize)) {
                                        failure = IllegalArgumentException("প্রতিটি ভিডিও সর্বোচ্চ ৫০ MB হতে হবে।")
                                        break
                                    }
                                    val bytes = withContext(Dispatchers.IO) {
                                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                    }
                                    if (bytes == null || bytes.isEmpty()) {
                                        failure = IllegalArgumentException("নির্বাচিত ভিডিও পড়া যায়নি। আবার নির্বাচন করুন।")
                                        break
                                    }
                                    if (!PostComposerRules.isVideoSizeAllowed(bytes.size.toLong())) {
                                        failure = IllegalArgumentException("প্রতিটি ভিডিও সর্বোচ্চ ৫০ MB হতে হবে।")
                                        break
                                    }
                                    val videoResult = MediaRepository.upload(auth, uid, bytes, mime, caption, postVisibility)
                                    if (videoResult.isSuccess) {
                                        uploadedVideoCount++
                                        videoUploadProgress = uploadedVideoCount.toFloat() / totalVideos
                                    } else {
                                        failure = videoResult.exceptionOrNull()
                                        break
                                    }
                                }
                                if (uploadedVideoCount > 0) {
                                    partialVideoBatch = failure != null
                                    postSuccessMessage = if (failure == null) "${uploadedVideoCount}টি ভিডিও ক্যাপশনসহ পোস্ট হয়েছে।" else "${uploadedVideoCount}টি ভিডিও পোস্ট হয়েছে; বাকি ভিডিওগুলো আবার পোস্ট করতে পারবেন।"
                                    Result.success(Unit)
                                } else Result.failure(failure ?: IllegalStateException("ভিডিও পোস্ট করা যায়নি।"))
                            } else MediaRepository.publishText(auth, uid, caption, postVisibility)
                            busy = false
                            if (result.isSuccess) {
                                val hadImages = selectedImageUris.isNotEmpty()
                                val hadVideos = selectedVideoUris.isNotEmpty()
                                if (partialVideoBatch) {
                                    selectedVideoUris = PostComposerRules.remainingAfterSuccessfulUploads(selectedVideoUris, uploadedVideoCount)
                                } else {
                                    caption = ""
                                    postVisibility = ""
                                    selectedImageUris = emptyList()
                                    selectedVideoUris = emptyList()
                                }
                                status = when {
                                    postSuccessMessage.isNotBlank() -> postSuccessMessage
                                    hadImages -> "ছবি ও ক্যাপশন পোস্ট হয়েছে।"
                                    hadVideos -> "ভিডিও ও ক্যাপশন পোস্ট হয়েছে।"
                                    else -> "আপনার পোস্ট প্রকাশ হয়েছে।"
                                }
                                refresh()
                            } else status = result.exceptionOrNull()?.message ?: "পোস্ট প্রকাশ হয়নি।"
                        }
                    }, enabled = !busy && PostComposerRules.canPublish(caption, selectedImageUris.isNotEmpty(), selectedVideoUris.isNotEmpty(), postVisibility), modifier = Modifier.weight(1f)) {
                        Text(if (busy) "অপেক্ষা" else "পোস্ট")
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { if (token == null) onLogin() else camera.launch(null) }, enabled = !busy) {
                        Text("ক্যামেরা দিয়ে তুলুন")
                    }
                    TextButton(onClick = {
                        if (token == null || userId == null) onLogin() else {
                            val room = "kajerbazar-" + UUID.randomUUID().toString().replace("-", "").take(18)
                            liveRoomUrl = "https://meet.jit.si/$room"
                        }
                    }, enabled = !busy) { Text("ভিডিও কল") }
                }
            }
        }

        OutlinedTextField(
            value = feedSearch,
            onValueChange = { feedSearch = it.take(100) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("পোস্ট বা কাজ খুঁজুন") },
            placeholder = { Text("নাম, লেখা, কাজের ধরন বা জেলা") },
            trailingIcon = {
                if (feedSearch.isNotBlank()) TextButton(onClick = { feedSearch = "" }) { Text("মুছুন") }
            }
        )
        Row(Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("সব", "অনুসরণ", "কাজ", "লেখা", "ছবি", "ভিডিও", "পেজ", "সংরক্ষিত").forEach { filter ->
                FilterChip(selected = selectedFilter == filter, onClick = { selectedFilter = filter },
                    label = { Text(filter) })
            }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (busy && selectedVideoUris.isNotEmpty()) {
            Text("ভিডিও আপলোডের অগ্রগতি: ${(videoUploadProgress * 100).toInt()}% সম্পন্ন",
                style = MaterialTheme.typography.labelSmall)
            LinearProgressIndicator(progress = videoUploadProgress, modifier = Modifier.fillMaxWidth())
        }
        Text(status, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (entries.isNotEmpty()) {
            entries.forEach { entry ->
                when (entry.kind) {
                    "job" -> entry.job?.let { JobNewsFeedCard(job = it, token = token, onLogin = onLogin) }
                    "page" -> entry.pagePost?.let { CommunityPageFeedCard(it) }
                    else -> entry.post?.let { MediaPostCard(it, token, userId, onLogin, onOpenProfile) { refresh() } }
                }
            }
        } else if (!busy) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (feedSearch.isNotBlank()) "🔎" else "📰",
                        style = MaterialTheme.typography.headlineMedium)
                    Text(
                        when {
                            feedSearch.isNotBlank() -> "“$feedSearch” দিয়ে কিছু পাওয়া যায়নি"
                            selectedFilter == "অনুসরণ" -> "আপনি এখনো কাউকে অনুসরণ করেননি, অথবা তাঁদের কোনো পোস্ট নেই"
                            selectedFilter == "সব" -> "এখনো কোনো পোস্ট নেই"
                            else -> "এই বিভাগে এখনো কোনো পোস্ট নেই"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        if (feedSearch.isNotBlank()) "বানান ঠিক আছে কি না দেখুন, অথবা অন্য শব্দ দিয়ে খুঁজুন।"
                        else "আপনার কাজের খবর, অভিজ্ঞতা বা ছবি দিয়ে প্রথম পোস্টটি করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (feedSearch.isNotBlank() || selectedFilter != "সব") {
                        OutlinedButton(onClick = {
                            feedSearch = ""
                            selectedFilter = "সব"
                        }) { Text("সব পোস্ট দেখুন") }
                    }
                }
            }
        }
        if (selectedFilter != "অনুসরণ" && hasMorePosts) {
            OutlinedButton(
                onClick = { loadMorePosts() },
                enabled = !loadingMorePosts && !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (loadingMorePosts) "আরও পোস্ট লোড হচ্ছে…" else "আরও পোস্ট দেখুন")
            }
        }
        // Keep entertainment separate from the Facebook-style social feed stream.
        RadioTvSection()
    }

    cameraReviewPhoto?.let { photo ->
        AlertDialog(
            onDismissRequest = { if (!busy) cameraReviewPhoto = null },
            title = { Text("ছবি পোস্ট করার আগে দেখুন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AsyncImage(model = photo, contentDescription = "তোলা ছবির preview",
                        modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp), contentScale = ContentScale.Fit)
                    OutlinedTextField(value = cameraReviewCaption, onValueChange = { cameraReviewCaption = it.take(500) },
                        modifier = Modifier.fillMaxWidth(), label = { Text("ছবির ক্যাপশন লিখুন") },
                        supportingText = { Text("${cameraReviewCaption.length}/500") },
                        minLines = 2, maxLines = 5)
                    Text("কারা ছবিটি দেখবে?", fontWeight = FontWeight.SemiBold)
                    listOf("public" to "🌏 Public — সবাই", "friends_followers" to "👫 Friends / Followers — বন্ধু ও ফলোয়ার", "only_me" to "🔒 Only me — শুধু আমি").forEach { (value, label) ->
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            RadioButton(selected = postVisibility == value, onClick = { postVisibility = value })
                            Text(label, modifier = Modifier.weight(1f))
                        }
                    }
                }
            },
            confirmButton = {
                Button(enabled = !busy && postVisibility.isNotBlank(), onClick = {
                    scope.launch { publish(Uri.EMPTY, true, photo, captionOverride = cameraReviewCaption) }
                }) { Text(if (busy) "আপলোড হচ্ছে…" else "ছবি পোস্ট করুন") }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = { cameraReviewPhoto = null }) { Text("বাতিল") }
            }
        )
    }

    liveRoomUrl?.let { roomUrl ->
        AlertDialog(
            onDismissRequest = { liveRoomUrl = null },
            title = { Text("ভিডিও কল রুম তৈরি হয়েছে") },
            text = { Text("এটি Jitsi Meet-এর বাহ্যিক ভিডিও কল রুম, পাবলিক লাইভ সম্প্রচার নয়। যাঁর সঙ্গে কথা বলবেন তাঁকে লিংক পাঠান। লিংকটি যাঁদের কাছে থাকবে তাঁরা রুমে প্রবেশ করতে পারবেন।\\n\\n$roomUrl") },
            confirmButton = {
                TextButton(onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(roomUrl)))
                    liveRoomUrl = null
                }) { Text("কল খুলুন") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "কাজের বাজার ভিডিও কল: $roomUrl")
                        }
                        context.startActivity(Intent.createChooser(share, "কলের লিংক শেয়ার করুন"))
                    }) { Text("লিংক শেয়ার") }
                    TextButton(onClick = { liveRoomUrl = null }) { Text("বন্ধ") }
                }
            }
        )
    }
}


private fun postVisibilityLabel(value: String): String = when (value) {
    "followers" -> "শুধু ফলোয়ার"
    "friends_followers" -> "বন্ধু ও ফলোয়ার"
    "only_me" -> "শুধু আমি"
    else -> "সবার জন্য"
}

@Composable
private fun JobNewsFeedCard(job: MarketplaceRepository.Job, token: String?, onLogin: () -> Unit) {
    val scope = rememberCoroutineScope()
    var applying by remember(job.id) { mutableStateOf(false) }
    var message by remember(job.id) { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("💼 চাকরির বিজ্ঞপ্তি", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(job.category, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(job.title, translate = false, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(job.description, translate = false, style = MaterialTheme.typography.bodyMedium)
            Text("📍 ${job.district}${if (job.upazila.isNotBlank()) ", ${job.upazila}" else ""}",
                style = MaterialTheme.typography.bodySmall)
            Text("মজুরি: ৳${job.wagePaisa / 100}", color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            if (message.isNotBlank()) Text(message, style = MaterialTheme.typography.bodySmall,
                color = if (message.contains("সফল")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = !applying,
                onClick = {
                    val auth = token
                    if (auth.isNullOrBlank()) onLogin() else scope.launch {
                        applying = true
                        message = ""
                        val result = MarketplaceRepository.applyToJob(auth, job.id)
                        applying = false
                        message = if (result.isSuccess) "আবেদন সফলভাবে জমা হয়েছে।"
                            else result.exceptionOrNull()?.message ?: "আবেদন জমা হয়নি।"
                    }
                }
            ) { Text(if (applying) "আবেদন পাঠানো হচ্ছে…" else "আবেদন করুন") }
        }
    }
}

@Composable
private fun CommunityPageFeedCard(post: CommunityPagesRepository.PagePost) {
    val context = LocalContext.current
    Card(Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(Modifier.size(42.dp), shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer) {
                    Box(contentAlignment = androidx.compose.ui.Alignment.Center) { Text("▣") }
                }
                Column(Modifier.weight(1f)) {
                    if (post.pageName.isBlank()) Text("কমিউনিটি পেজ", fontWeight = FontWeight.Bold)
                    else Text(post.pageName, translate = false, fontWeight = FontWeight.Bold)
                    Text(post.createdAt.take(16).replace("T", " "),
                        style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                }
                Text("পেজ পোস্ট", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary)
            }
            Text(post.body, translate = false, style = MaterialTheme.typography.bodyLarge)
            HorizontalDivider()
            TextButton(onClick = {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, post.pageName + ": " + post.body)
                }
                context.startActivity(Intent.createChooser(share, "পেজ পোস্ট শেয়ার করুন"))
            }, modifier = Modifier.fillMaxWidth()) { Text("↗ শেয়ার") }
        }
    }
}

@Composable
fun MediaPostsSection(token: String?, userId: String?, onLogin: () -> Unit, profileUserId: String? = userId, onOpenProfile: (String) -> Unit = {}) {
    var posts by remember(profileUserId) { mutableStateOf<List<MediaRepository.Post>>(emptyList()) }
    var loading by remember(profileUserId) { mutableStateOf(false) }
    var loadError by remember(profileUserId) { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    fun refresh() {
        scope.launch {
            loading = true
            loadError = ""
            val result = MediaRepository.feed(token, userId, profileUserId)
            if (result.isSuccess) {
                posts = result.getOrNull().orEmpty()
            } else {
                // Do not replace a previously loaded profile wall with an empty list
                // when a temporary network or signed-media request fails.
                loadError = result.exceptionOrNull()?.message ?: "প্রোফাইলের পোস্ট লোড হয়নি।"
            }
            loading = false
        }
    }
    // Reload this section whenever the viewed worker profile or viewer changes.
    LaunchedEffect(token, userId, profileUserId) { refresh() }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalDivider()
        Text(if (profileUserId == userId) "আমার পোস্ট" else "এই প্রোফাইলের পোস্ট", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (loadError.isNotBlank()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("পোস্ট লোড করা যায়নি", fontWeight = FontWeight.SemiBold)
                    Text(loadError, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = { refresh() }, enabled = !loading) {
                        Text("আবার চেষ্টা করুন")
                    }
                }
            }
        }
        if (!loading && loadError.isBlank() && posts.isEmpty()) {
            Text(if (profileUserId == userId) "আপনার প্রকাশিত লেখা, ছবি ও ভিডিও এখানে দেখা যাবে।"
                else "এই ব্যবহারকারীর কোনো প্রকাশিত পোস্ট নেই।")
        }
        posts.forEach { post -> MediaPostCard(post, token, userId, onLogin, onOpenProfile) { refresh() } }
    }
}

@Composable
private fun MediaPostCard(
    post: MediaRepository.Post, token: String?, userId: String?, onLogin: () -> Unit,
    onOpenProfile: (String) -> Unit = {}, onChanged: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var liked by remember(post.id, post.likedByMe) { mutableStateOf(post.likedByMe) }
    var saved by remember(post.id, post.savedByMe) { mutableStateOf(post.savedByMe) }
    var likeCount by remember(post.id, post.likeCount) { mutableStateOf(post.likeCount) }
    var likeBusy by remember(post.id) { mutableStateOf(false) }
    var likeMessage by remember(post.id) { mutableStateOf("") }
    var commentCount by remember(post.id, post.commentCount) { mutableStateOf(post.commentCount) }
    var showComments by remember(post.id) { mutableStateOf(false) }
    var comments by remember(post.id) { mutableStateOf<List<MediaRepository.Comment>>(emptyList()) }
    var commentText by remember(post.id) { mutableStateOf("") }
    var commentLoading by remember(post.id) { mutableStateOf(false) }
    var commentMessage by remember(post.id) { mutableStateOf("") }
    var showReport by remember(post.id) { mutableStateOf(false) }
    var reportReason by remember(post.id) { mutableStateOf("") }
    var reportSending by remember(post.id) { mutableStateOf(false) }
    var reportMessage by remember(post.id) { mutableStateOf("") }
    var showPostMenu by remember(post.id) { mutableStateOf(false) }
    var showEditDialog by remember(post.id) { mutableStateOf(false) }
    var showDeleteDialog by remember(post.id) { mutableStateOf(false) }
    var editCaption by remember(post.id) { mutableStateOf(post.caption) }
    var editVisibility by remember(post.id) { mutableStateOf(post.visibility) }
    var editVisibilityMenuExpanded by remember(post.id) { mutableStateOf(false) }
    var postActionBusy by remember(post.id) { mutableStateOf(false) }
    var postActionMessage by remember(post.id) { mutableStateOf("") }
    var imageLoadFailed by remember(post.id, post.url) { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (post.authorAvatarUrl.isNotBlank()) {
                    AsyncImage(post.authorAvatarUrl, contentDescription = "প্রোফাইল ছবি",
                        modifier = Modifier.size(42.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                } else {
                    Surface(Modifier.size(42.dp), shape = CircleShape, color = Color(0xFFEAF2FF)) {
                        Box(contentAlignment = androidx.compose.ui.Alignment.Center) { Text("👤") }
                    }
                }
                Column(Modifier.weight(1f)) {
                    TextButton(onClick = { onOpenProfile(post.userId) }, contentPadding = PaddingValues(0.dp)) {
                        if (post.authorName.isBlank()) Text("ব্যবহারকারী", fontWeight = FontWeight.Bold)
                        else Text(post.authorName, translate = false, fontWeight = FontWeight.Bold)
                    }
                    Text(post.createdAt.take(16).replace("T", " "), style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                }
                Text(when (post.mediaType) { "video" -> "ভিডিও"; "image" -> "ছবি"; else -> "লেখা পোস্ট" },
                style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                if (userId != null && userId == post.userId) {
                    Box {
                        TextButton(onClick = { showPostMenu = true }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                            Text("⋮", style = MaterialTheme.typography.titleLarge)
                        }
                        DropdownMenu(expanded = showPostMenu, onDismissRequest = { showPostMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("পোস্ট এডিট করুন") },
                                onClick = {
                                    editCaption = post.caption
                                    editVisibility = post.visibility
                                    postActionMessage = ""
                                    showPostMenu = false
                                    showEditDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("পোস্ট রিমুভ করুন", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showPostMenu = false
                                    postActionMessage = ""
                                    showDeleteDialog = true
                                }
                            )
                        }
                    }
                }
            }
            if (userId == post.userId) Text("🔒 ${postVisibilityLabel(post.visibility)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            if (post.caption.isNotBlank()) Text(post.caption, translate = false, style = MaterialTheme.typography.bodyLarge)
            if (post.mediaType == "video") {
                if (post.url.isBlank()) {
                    Text("ভিডিওর লিংক পাওয়া যায়নি। ফিড রিফ্রেশ করে আবার চেষ্টা করুন।",
                        color = MaterialTheme.colorScheme.error)
                } else MediaVideoPlayer(post.url)
            } else if (post.mediaType == "image") {
                if (post.mediaUrls.isEmpty()) {
                    Text("ছবির লিংক লোড হয়নি। ফিড রিফ্রেশ করে আবার চেষ্টা করুন।",
                        color = MaterialTheme.colorScheme.error)
                } else if (post.mediaUrls.size <= 1) {
                    AsyncImage(model = post.url, contentDescription = "কমিউনিটি পোস্টের ছবি",
                        modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 560.dp),
                        contentScale = ContentScale.Fit,
                        onError = { imageLoadFailed = true })
                    if (imageLoadFailed) Text("ছবিটি দেখানো যাচ্ছে না। ইন্টারনেট সংযোগ দেখে আবার চেষ্টা করুন।",
                        color = MaterialTheme.colorScheme.error)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        post.mediaUrls.chunked(2).forEach { imageRow ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                imageRow.forEach { imageUrl ->
                                    AsyncImage(model = imageUrl, contentDescription = "অ্যালবামের ছবি",
                                        modifier = Modifier.weight(1f).height(180.dp).clip(MaterialTheme.shapes.medium),
                                        contentScale = ContentScale.Crop,
                                        onError = { imageLoadFailed = true })
                                }
                                if (imageRow.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                    Text("${post.mediaUrls.size}টি ছবি", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("$likeCount লাইক", style = MaterialTheme.typography.labelMedium)
                Text("$commentCount মন্তব্য", style = MaterialTheme.typography.labelMedium)
            }
            HorizontalDivider()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(enabled = !likeBusy, onClick = {
                    val auth = token
                    val uid = userId
                    if (auth == null || uid == null) onLogin() else scope.launch {
                        val next = !liked
                        likeBusy = true
                        likeMessage = ""
                        val result = MediaRepository.setLiked(auth, post.id, uid, next)
                        if (result.isSuccess) {
                            liked = next
                            likeCount = (likeCount + if (next) 1 else -1).coerceAtLeast(0)
                            onChanged()
                        } else {
                            likeMessage = result.exceptionOrNull()?.message ?: "লাইক আপডেট হয়নি। আবার চেষ্টা করুন।"
                        }
                        likeBusy = false
                    }
                }) { Text(if (likeBusy) "অপেক্ষা…" else if (liked) "♥ লাইক দিয়েছেন" else "♡ লাইক") }
                TextButton(onClick = {
                    val auth = token
                    val uid = userId
                    if (auth.isNullOrBlank() || uid.isNullOrBlank()) {
                        onLogin()
                    } else {
                        val opening = !showComments
                        showComments = opening
                        if (opening) scope.launch {
                            commentLoading = true
                            commentMessage = ""
                            val result = MediaRepository.getComments(auth, post.id)
                            if (result.isSuccess) {
                                comments = result.getOrThrow()
                                commentMessage = ""
                                commentCount = comments.size.toLong()
                            } else {
                                commentMessage = result.exceptionOrNull()?.message ?: "মন্তব্য লোড হয়নি।"
                            }
                            commentLoading = false
                        }
                    }
                }) { Text("💬 কমেন্ট") }
                TextButton(onClick = {
                    val auth = token
                    val uid = userId
                    if (auth == null || uid == null) onLogin() else scope.launch {
                        val next = !saved
                        val result = MediaRepository.setSaved(auth, post.id, uid, next)
                        if (result.isSuccess) {
                            saved = next
                            onChanged()
                        } else postActionMessage = result.exceptionOrNull()?.message ?: "পোস্ট সংরক্ষণ হয়নি।"
                    }
                }) { Text(if (saved) "🔖 সংরক্ষিত" else "🔖 সংরক্ষণ") }
                TextButton(onClick = {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, post.caption.ifBlank { "কাজের বাজারের একটি পোস্ট" } + "\n" + post.mediaUrls.joinToString("\n"))
                    }
                    context.startActivity(Intent.createChooser(share, "পোস্ট শেয়ার করুন"))
                }) { Text("↗ শেয়ার") }
            }
            if (likeMessage.isNotBlank()) {
                Text(likeMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = {
                if (token == null || userId == null) onLogin() else {
                    reportReason = ""
                    reportMessage = ""
                    showReport = true
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("⚑ পোস্ট রিপোর্ট করুন") }
            if (showComments) {
                HorizontalDivider()
                if (commentLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (commentMessage.isNotBlank()) {
                    Text(commentMessage, color = MaterialTheme.colorScheme.error)
                    TextButton(enabled = !commentLoading, onClick = {
                        val auth = token
                        if (auth != null) scope.launch {
                            commentLoading = true
                            val retry = MediaRepository.getComments(auth, post.id)
                            if (retry.isSuccess) {
                                comments = retry.getOrThrow()
                                commentCount = comments.size.toLong()
                                commentMessage = ""
                            } else commentMessage = retry.exceptionOrNull()?.message ?: "মন্তব্য লোড হয়নি।"
                            commentLoading = false
                        }
                    }) { Text("আবার চেষ্টা করুন") }
                }
                comments.forEach { comment ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (comment.authorAvatarUrl.isNotBlank()) AsyncImage(comment.authorAvatarUrl, null,
                            modifier = Modifier.size(30.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                        Column(Modifier.weight(1f)) {
                            Text(comment.authorName, translate = false, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                            Text(comment.body, translate = false, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (token == null || userId == null) {
                    TextButton(onClick = onLogin) { Text("মন্তব্য করতে লগইন করুন") }
                } else {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(commentText, { commentText = it.take(2000) },
                            modifier = Modifier.weight(1f), singleLine = true, label = { Text("মন্তব্য লিখুন") })
                        Button(enabled = commentText.isNotBlank() && !commentLoading, onClick = {
                            val auth = token
                            val uid = userId
                            if (auth != null && uid != null) scope.launch {
                                commentLoading = true
                                val submittedComment = commentText.trim()
                                val result = MediaRepository.addComment(auth, post.id, uid, submittedComment)
                                if (result.isSuccess) {
                                    commentText = ""
                                    commentMessage = ""
                                    val refreshedComments = MediaRepository.getComments(auth, post.id)
                                    if (refreshedComments.isSuccess) {
                                        comments = refreshedComments.getOrThrow()
                                        commentCount = comments.size.toLong()
                                    } else {
                                        comments = comments + MediaRepository.Comment(
                                            id = "pending-${System.currentTimeMillis()}",
                                            postId = post.id,
                                            userId = uid,
                                            body = submittedComment,
                                            createdAt = "",
                                            authorName = "আপনি",
                                            authorAvatarUrl = ""
                                        )
                                        commentCount += 1
                                        commentMessage = "মন্তব্য পাঠানো হয়েছে, তবে তালিকা রিফ্রেশ হয়নি।"
                                    }
                                    onChanged()
                                } else {
                                    commentMessage = result.exceptionOrNull()?.message ?: "মন্তব্য পাঠানো যায়নি। আবার চেষ্টা করুন।"
                                }
                                commentLoading = false
                            }
                        }) { Text("পাঠান") }
                    }
                }
            }
        }
    }

    if (postActionMessage.isNotBlank()) {
        Text(postActionMessage, color = if (postActionMessage.contains("হয়েছে")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { if (!postActionBusy) showEditDialog = false },
            title = { Text("পোস্ট এডিট করুন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editCaption,
                        onValueChange = { editCaption = it.take(500) },
                        label = { Text("পোস্টের লেখা") },
                        supportingText = { Text("${editCaption.length}/500") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box {
                        TextButton(onClick = { editVisibilityMenuExpanded = true }) { Text("দর্শক: ${postVisibilityLabel(editVisibility)} ▾") }
                        DropdownMenu(expanded = editVisibilityMenuExpanded, onDismissRequest = { editVisibilityMenuExpanded = false }) {
                            listOf("public" to "🌏 Public — সবাই", "friends_followers" to "👫 Friends / Followers — বন্ধু ও ফলোয়ার", "only_me" to "🔒 Only me — শুধু আমি").forEach { (value, label) ->
                                DropdownMenuItem(text = { Text(label) }, onClick = { editVisibility = value; editVisibilityMenuExpanded = false })
                            }
                        }
                    }
                    Text("পোস্টের ছবি বা ভিডিও অপরিবর্তিত থাকবে।")
                    if (postActionMessage.isNotBlank()) Text(postActionMessage, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(enabled = !postActionBusy, onClick = {
                    val auth = token
                    if (auth == null || userId != post.userId) {
                        showEditDialog = false
                        onLogin()
                    } else scope.launch {
                        postActionBusy = true
                        postActionMessage = ""
                        val result = MediaRepository.updatePost(auth, post.id, editCaption, editVisibility)
                        postActionBusy = false
                        if (result.isSuccess) {
                            showEditDialog = false
                            postActionMessage = "পোস্ট আপডেট হয়েছে।"
                            onChanged()
                        } else postActionMessage = result.exceptionOrNull()?.message ?: "পোস্ট এডিট হয়নি।"
                    }
                }) { Text(if (postActionBusy) "সংরক্ষণ হচ্ছে…" else "সংরক্ষণ") }
            },
            dismissButton = {
                TextButton(enabled = !postActionBusy, onClick = { showEditDialog = false }) { Text("বাতিল") }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { if (!postActionBusy) showDeleteDialog = false },
            title = { Text("পোস্ট রিমুভ করবেন?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("এই পোস্টটি ফিড ও আপনার প্রোফাইল থেকে মুছে যাবে। পোস্টের ছবি/ভিডিওও সরানো হবে।")
                    if (postActionMessage.isNotBlank()) Text(postActionMessage, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(enabled = !postActionBusy, onClick = {
                    val auth = token
                    if (auth == null || userId != post.userId) {
                        showDeleteDialog = false
                        onLogin()
                    } else scope.launch {
                        postActionBusy = true
                        postActionMessage = ""
                        val result = MediaRepository.deletePost(auth, post)
                        postActionBusy = false
                        if (result.isSuccess) {
                            showDeleteDialog = false
                            postActionMessage = "পোস্ট রিমুভ হয়েছে।"
                            onChanged()
                        } else postActionMessage = result.exceptionOrNull()?.message ?: "পোস্ট রিমুভ হয়নি।"
                    }
                }) { Text(if (postActionBusy) "রিমুভ হচ্ছে…" else "হ্যাঁ, রিমুভ করুন") }
            },
            dismissButton = {
                TextButton(enabled = !postActionBusy, onClick = { showDeleteDialog = false }) { Text("বাতিল") }
            }
        )
    }

    if (showReport) {
        AlertDialog(
            onDismissRequest = { if (!reportSending) showReport = false },
            title = { Text("পোস্ট রিপোর্ট করুন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("নিরাপত্তা বা অনুপযুক্ত পোস্টের রিপোর্ট সাপোর্ট টিমের কাছে জমা হবে।")
                    OutlinedTextField(
                        value = reportReason,
                        onValueChange = { reportReason = it.take(2000) },
                        label = { Text("রিপোর্টের কারণ") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (reportMessage.isNotBlank()) Text(reportMessage, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(enabled = !reportSending && reportReason.trim().length >= 10, onClick = {
                    val auth = token
                    val uid = userId
                    if (auth != null && uid != null) scope.launch {
                        reportSending = true
                        val reportBody = "পোস্ট ID: ${post.id}\nলেখক ID: ${post.userId}\nপোস্টের লেখা: ${post.caption.take(500)}\nরিপোর্টের কারণ: ${reportReason.trim()}"
                        val result = MarketplaceRepository.createSupportTicket(
                            auth, uid, "safety", "কমিউনিটি পোস্ট রিপোর্ট", reportBody
                        )
                        reportSending = false
                        if (result.isSuccess) {
                            showReport = false
                            reportReason = ""
                        } else reportMessage = result.exceptionOrNull()?.message ?: "রিপোর্ট জমা হয়নি।"
                    }
                }) { Text(if (reportSending) "পাঠানো হচ্ছে…" else "রিপোর্ট পাঠান") }
            },
            dismissButton = {
                TextButton(enabled = !reportSending, onClick = { showReport = false }) { Text("বাতিল") }
            }
        )
    }
}
