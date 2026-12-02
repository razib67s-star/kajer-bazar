package com.kajerbazar.app

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object StoriesRepository {
    data class Story(
        val id: String, val userId: String, val mediaType: String, val url: String,
        val caption: String, val createdAt: String, val authorName: String, val avatarUrl: String
    )

    private fun conn(path: String, token: String): HttpURLConnection =
        (URL(BuildConfig.SUPABASE_URL.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20000
            readTimeout = 30000
            setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept", "application/json")
        }

    private fun request(path: String, token: String, method: String = "GET", body: JSONObject? = null): Pair<Int, String> {
        val c = conn(path, token)
        try {
            c.requestMethod = method
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = c.responseCode
            return code to ((if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty())
        } finally { c.disconnect() }
    }

    private fun signedUrl(token: String, path: String): String {
        val encoded = path.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
        val (code, body) = request("/storage/v1/object/sign/community-media/$encoded", token, "POST",
            JSONObject().put("expiresIn", 3600))
        if (code !in 200..299) error("স্টোরির মিডিয়া লোড হয়নি ($code): $body")
        val signed = JSONObject(body).optString("signedURL").ifBlank { JSONObject(body).optString("signedUrl") }
        if (signed.isBlank()) error("স্টোরির নিরাপদ লিংক পাওয়া যায়নি।")
        val storageBase = BuildConfig.SUPABASE_URL.trimEnd('/') + "/storage/v1"
        return when {
            signed.startsWith("http://") || signed.startsWith("https://") -> signed
            signed.startsWith("/storage/v1/") -> BuildConfig.SUPABASE_URL.trimEnd('/') + signed
            signed.startsWith("/") -> storageBase + signed
            else -> "$storageBase/$signed"
        }
    }

    suspend fun feed(token: String): Result<List<Story>> = withContext(Dispatchers.IO) {
        runCatching {
            val now = URLEncoder.encode(SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }.format(Date()), "UTF-8")
            val (code, body) = request("/rest/v1/media_stories?select=id,user_id,storage_path,media_type,caption,created_at,author_name,author_avatar_url&expires_at=gt.$now&order=created_at.desc&limit=100", token)
            if (code !in 200..299) error("স্টোরি লোড হয়নি ($code): $body")
            val rows = JSONArray(body)
            (0 until rows.length()).map { i ->
                val row = rows.getJSONObject(i)
                val path = row.getString("storage_path")
                Story(row.getString("id"), row.getString("user_id"), row.getString("media_type"),
                    signedUrl(token, path), row.optString("caption"), row.optString("created_at"),
                    row.optString("author_name", "ব্যবহারকারী"), row.optString("author_avatar_url"))
            }
        }
    }

    suspend fun publish(token: String, userId: String, bytes: ByteArray, mime: String, caption: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val video = mime.startsWith("video/")
                require(mime.startsWith("image/") || video) { "শুধু ছবি বা ভিডিও স্টোরি দেওয়া যাবে।" }
                require(bytes.isNotEmpty() && bytes.size <= if (video) 50 * 1024 * 1024 else 8 * 1024 * 1024) {
                    if (video) "ভিডিও সর্বোচ্চ ৫০ MB হতে হবে।" else "ছবি সর্বোচ্চ ৮ MB হতে হবে।"
                }
                val profileId = URLEncoder.encode(userId, "UTF-8")
                val (profileCode, profileBody) = request("/rest/v1/profiles?select=full_name,avatar_url&id=eq.$profileId&limit=1", token)
                if (profileCode !in 200..299) error("প্রোফাইল তথ্য পাওয়া যায়নি ($profileCode): $profileBody")
                val profile = if (JSONArray(profileBody).length() > 0) JSONArray(profileBody).getJSONObject(0) else JSONObject()
                val name = profile.optString("full_name").ifBlank { "ব্যবহারকারী" }
                val avatar = profile.optString("avatar_url")
                val ext = when (mime.lowercase(Locale.US)) {
                    "image/jpeg" -> "jpg"; "image/png" -> "png"; "image/webp" -> "webp"; "image/gif" -> "gif"
                    "video/mp4" -> "mp4"; "video/quicktime" -> "mov"; "video/3gpp" -> "3gp"; "video/webm" -> "webm"
                    else -> error("এই মিডিয়া ফরম্যাট সমর্থিত নয়।")
                }
                val path = "$userId/stories/${UUID.randomUUID()}.$ext"
                val encoded = path.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
                val upload = conn("/storage/v1/object/community-media/$encoded", token)
                try {
                    upload.requestMethod = "POST"; upload.doOutput = true
                    upload.setRequestProperty("Content-Type", mime)
                    upload.setRequestProperty("x-upsert", "false")
                    upload.outputStream.use { it.write(bytes) }
                    val uploadCode = upload.responseCode
                    val uploadBody = (if (uploadCode in 200..299) upload.inputStream else upload.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
                    if (uploadCode !in 200..299) error("স্টোরি আপলোড হয়নি ($uploadCode): $uploadBody")
                } finally { upload.disconnect() }
                val row = JSONObject().put("user_id", userId).put("storage_path", path)
                    .put("media_type", if (video) "video" else "image")
                    .put("caption", caption.trim().take(180)).put("author_name", name).put("author_avatar_url", avatar)
                val (insertCode, insertBody) = request("/rest/v1/media_stories", token, "POST", row)
                if (insertCode !in 200..299) error("স্টোরি প্রকাশ হয়নি ($insertCode): $insertBody")
            }
        }
}

@Composable
fun StoriesSection(token: String?, userId: String?, onLogin: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var stories by remember { mutableStateOf<List<StoriesRepository.Story>>(emptyList()) }
    var selected by remember { mutableStateOf<StoriesRepository.Story?>(null) }
    var caption by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    fun refresh() {
        val auth = token ?: return
        scope.launch {
            busy = true
            val result = StoriesRepository.feed(auth)
            stories = result.getOrNull().orEmpty()
            if (result.isFailure) message = result.exceptionOrNull()?.message ?: "স্টোরি লোড হয়নি।"
            busy = false
        }
    }

    suspend fun upload(uri: Uri, isVideo: Boolean) {
        val auth = token
        val uid = userId
        if (auth == null || uid == null) { onLogin(); return }
        busy = true
        message = "স্টোরি আপলোড হচ্ছে…"
        val result: Result<Unit> = try {
            val mime = context.contentResolver.getType(uri).orEmpty()
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("ফাইলটি পড়া যায়নি।")
            }
            StoriesRepository.publish(auth, uid, bytes, mime, caption).getOrThrow()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
        busy = false
        if (result.isSuccess) {
            caption = ""
            message = "স্টোরি প্রকাশ হয়েছে। এটি ২৪ ঘণ্টা দেখা যাবে।"
            refresh()
        } else message = result.exceptionOrNull()?.message ?: "স্টোরি প্রকাশ হয়নি।"
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch { upload(uri, false) }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch { upload(uri, true) }
    }

    LaunchedEffect(token, userId) { refresh() }

    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("স্টোরি", style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    Text("২৪ ঘণ্টা পর নিজে থেকেই অদৃশ্য হবে", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { refresh() }, enabled = !busy) { Text("↻") }
            }
            OutlinedTextField(value = caption, onValueChange = { caption = it.take(180) },
                modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("স্টোরির ছোট ক্যাপশন (ঐচ্ছিক)") })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { if (token == null) onLogin() else imagePicker.launch("image/*") },
                    enabled = !busy, modifier = Modifier.weight(1f)) { Text("＋ ছবি স্টোরি") }
                OutlinedButton(onClick = { if (token == null) onLogin() else videoPicker.launch("video/*") },
                    enabled = !busy, modifier = Modifier.weight(1f)) { Text("＋ ভিডিও স্টোরি") }
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (message.isNotBlank()) Text(message, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Facebook-style story tiles: show the actual image preview, not only the author's avatar.
                stories.forEach { story ->
                    Card(
                        modifier = Modifier.width(104.dp).height(158.dp),
                        onClick = { selected = story },
                        shape = MaterialTheme.shapes.large,
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            if (story.mediaType == "image") {
                                AsyncImage(model = story.url, contentDescription = "স্টোরি প্রিভিউ",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                            } else {
                                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.primaryContainer) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (story.avatarUrl.isNotBlank()) {
                                            AsyncImage(model = story.avatarUrl, contentDescription = null,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                        }
                                        Text("▶", style = MaterialTheme.typography.headlineLarge,
                                            color = Color.White)
                                    }
                                }
                            }
                            Surface(
                                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(),
                                color = Color(0x99000000), shape = MaterialTheme.shapes.small
                            ) {
                                Text(story.authorName, modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                                    maxLines = 2, color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                            }
                            Surface(
                                modifier = Modifier.align(Alignment.TopStart).padding(7.dp).size(32.dp),
                                shape = CircleShape, color = Color.White,
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                            ) {
                                AsyncImage(model = story.avatarUrl.ifBlank { story.url }, contentDescription = null,
                                    modifier = Modifier.padding(2.dp).clip(CircleShape),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                            }
                        }
                    }
                }
                if (stories.isEmpty() && !busy) {
                    Card(modifier = Modifier.width(104.dp).height(158.dp), shape = MaterialTheme.shapes.large) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("এখনো কোনো স্টোরি নেই", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }

    selected?.let { story ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(story.authorName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (story.mediaType == "video") {
                        AndroidView(factory = { ctx ->
                            VideoView(ctx).apply {
                                setMediaController(MediaController(ctx))
                                setVideoURI(Uri.parse(story.url))
                            }
                        }, modifier = Modifier.fillMaxWidth().height(420.dp))
                    } else {
                        AsyncImage(model = story.url, contentDescription = "স্টোরি",
                            modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp),
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit)
                    }
                    if (story.caption.isNotBlank()) Text(story.caption)
                    Text("২৪ ঘণ্টার স্টোরি", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = { TextButton(onClick = { selected = null }) { Text("বন্ধ করুন") } }
        )
    }
}
