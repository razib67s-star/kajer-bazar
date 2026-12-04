package com.kajerbazar.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

object MediaRepository {
    data class Post(val id: String, val userId: String, val mediaType: String, val url: String,
        val mediaUrls: List<String>, val caption: String, val createdAt: String, val authorName: String, val authorAvatarUrl: String,
        val likeCount: Long, val commentCount: Long, val likedByMe: Boolean, val visibility: String, val savedByMe: Boolean = false, val mediaLoadError: String? = null)
    data class Comment(val id: String, val postId: String, val userId: String, val body: String,
        val createdAt: String, val authorName: String, val authorAvatarUrl: String)

    // Reuse signed Storage links for 50 minutes (they expire after 60 minutes).
    private data class CachedSignedUrl(val url: String, val expiresAt: Long)
    private val signedUrlCache = object : LinkedHashMap<String, CachedSignedUrl>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedSignedUrl>?): Boolean =
            size > 300
    }

    private fun connection(path: String, token: String?): HttpURLConnection =
        (URL(BuildConfig.SUPABASE_URL.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20000
            readTimeout = 30000
            setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            if (!token.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept", "application/json")
        }

    private fun request(path: String, token: String?, method: String = "GET", body: JSONObject? = null, prefer: String? = null): Pair<Int, String> {
        val conn = connection(path, token)
        try {
            conn.requestMethod = method
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                if (path.startsWith("/rest/v1/")) conn.setRequestProperty("Prefer", prefer ?: "return=minimal")
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            return status to (stream?.bufferedReader()?.use { it.readText() }.orEmpty())
        } finally { conn.disconnect() }
    }

    private fun uploadObject(token: String, userId: String, bytes: ByteArray, mime: String): String {
        require(bytes.isNotEmpty()) { "ফাইলটি খালি।" }
        val normalizedMime = PostComposerRules.normalizeMimeType(mime)
        val isVideo = PostComposerRules.isSupportedVideoMime(normalizedMime)
        val isImage = PostComposerRules.isSupportedImageMime(normalizedMime)
        require(isVideo || isImage) { "এই ফাইলের ফরম্যাট সমর্থিত নয়।" }
        val maxBytes = if (isVideo) 50 * 1024 * 1024 else 8 * 1024 * 1024
        require(bytes.size <= maxBytes) {
            if (isVideo) "ভিডিও সর্বোচ্চ ৫০ MB হতে হবে।" else "প্রতিটি ছবি সর্বোচ্চ ৮ MB হতে হবে।"
        }
        val ext = when (normalizedMime) {
            "image/jpeg" -> "jpg"; "image/png" -> "png"; "image/webp" -> "webp"
            "image/heic" -> "heic"; "image/heif" -> "heif"; "image/avif" -> "avif"
            "video/mp4" -> "mp4"; "video/quicktime" -> "mov"; "video/3gpp" -> "3gp"; "video/webm" -> "webm"
            else -> error("এই ফাইলের ফরম্যাট সমর্থিত নয়।")
        }
        val path = "$userId/${UUID.randomUUID()}.$ext"
        val encoded = path.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
        val upload = connection("/storage/v1/object/community-media/$encoded", token)
        try {
            upload.requestMethod = "POST"; upload.doOutput = true
            upload.setRequestProperty("Content-Type", normalizedMime)
            upload.setRequestProperty("x-upsert", "false")
            upload.outputStream.use { it.write(bytes) }
            val status = upload.responseCode
            val response = (if (status in 200..299) upload.inputStream else upload.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) error("মিডিয়া আপলোড হয়নি ($status): $response")
        } finally { upload.disconnect() }
        return path
    }

    /**
     * Best-effort rollback for objects uploaded before their post row was created.
     * This prevents failed publishes from leaving unreachable files in Storage.
     */
    private fun cleanupUploadedObjects(token: String, paths: List<String>) {
        if (paths.isEmpty()) return
        val (status, response) = request(
            "/storage/v1/object/community-media", token, "DELETE",
            JSONObject().put("prefixes", JSONArray(paths))
        )
        if (status !in 200..299) {
            error("অস্থায়ী মিডিয়া ফাইল পরিষ্কার হয়নি ($status): $response")
        }
    }

    suspend fun upload(token: String, userId: String, bytes: ByteArray, mime: String, caption: String, visibility: String = "public"): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val uploadedPaths = mutableListOf<String>()
                try {
                    val path = uploadObject(token, userId, bytes, mime)
                    uploadedPaths += path
                    val post = JSONObject().put("user_id", userId)
                        .put("media_type", if (mime.startsWith("video/")) "video" else "image")
                        .put("storage_path", path).put("media_urls", JSONArray().put(path))
                        .put("caption", caption.take(500)).put("visibility", visibility)
                    val (status, response) = request("/rest/v1/media_posts", token, "POST", post)
                    if (status !in 200..299) error("পোস্ট প্রকাশ হয়নি ($status): $response")
                } catch (error: Throwable) {
                    runCatching { cleanupUploadedObjects(token, uploadedPaths) }
                    throw error
                }
            }
        }

    suspend fun uploadImages(token: String, userId: String, images: List<Pair<ByteArray, String>>, caption: String, visibility: String = "public"): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(images.isNotEmpty() && images.size <= 10) { "এক পোস্টে ১ থেকে ১০টি ছবি নির্বাচন করুন।" }
                require(images.all { PostComposerRules.isSupportedImageMime(it.second) }) {
                    "ছবির ফরম্যাট সমর্থিত নয়। JPEG, PNG, WEBP, HEIC বা AVIF ব্যবহার করুন।"
                }
                require(images.all { PostComposerRules.isImageSizeAllowed(it.first.size.toLong()) }) {
                    "প্রতিটি ছবি সর্বোচ্চ ৮ MB হতে হবে।"
                }
                val uploadedPaths = mutableListOf<String>()
                try {
                    images.forEach { (bytes, mime) ->
                        uploadedPaths += uploadObject(token, userId, bytes, mime)
                    }
                    val urls = JSONArray().apply { uploadedPaths.forEach { put(it) } }
                    val post = JSONObject().put("user_id", userId).put("media_type", "image")
                        .put("storage_path", uploadedPaths.first()).put("media_urls", urls)
                        .put("caption", caption.take(500)).put("visibility", visibility)
                    val (status, response) = request("/rest/v1/media_posts", token, "POST", post)
                    if (status !in 200..299) error("ছবির অ্যালবাম প্রকাশ হয়নি ($status): $response")
                } catch (error: Throwable) {
                    runCatching { cleanupUploadedObjects(token, uploadedPaths) }
                    throw error
                }
            }
        }

    suspend fun publishText(token: String, userId: String, text: String, visibility: String = "public"): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val clean = text.trim()
                require(clean.isNotEmpty() && clean.length <= 500) { "পোস্ট ১ থেকে ৫০০ অক্ষরের মধ্যে লিখুন।" }
                val post = JSONObject().put("user_id", userId).put("media_type", "text")
                    .put("caption", clean).put("visibility", visibility)
                val (status, response) = request("/rest/v1/media_posts", token, "POST", post)
                if (status !in 200..299) error("পোস্ট প্রকাশ হয়নি ($status): $response")
            }
        }

    private fun signedMediaUrls(token: String, paths: List<String>): Map<String, String> {
        val now = System.currentTimeMillis()
        val uniquePaths = paths.distinct()
        val resolved = linkedMapOf<String, String>()
        val missing = mutableListOf<String>()
        synchronized(signedUrlCache) {
            uniquePaths.forEach { path ->
                val key = "$token|$path"
                val cached = signedUrlCache[key]
                if (cached != null && cached.expiresAt > now) resolved[path] = cached.url
                else {
                    signedUrlCache.remove(key)
                    missing += path
                }
            }
        }
        if (missing.isEmpty()) return resolved

        // Supabase Storage supports signing multiple private objects in one request.
        val (status, body) = request(
            "/storage/v1/object/sign/community-media", token, "POST",
            JSONObject().put("expiresIn", 3600).put("paths", JSONArray(missing))
        )
        if (status !in 200..299) error("ছবি/ভিডিও নিরাপদভাবে লোড হয়নি ($status): $body")
        val rows = JSONArray(body)
        val storageBase = BuildConfig.SUPABASE_URL.trimEnd('/') + "/storage/v1"
        for (i in 0 until rows.length()) {
            val row = rows.getJSONObject(i)
            val path = row.optString("path")
            val signed = row.optString("signedURL").ifBlank { row.optString("signedUrl") }
            if (path.isBlank() || signed.isBlank() || row.optString("error").isNotBlank()) continue
            val url = when {
                signed.startsWith("http://") || signed.startsWith("https://") -> signed
                signed.startsWith("/storage/v1/") -> BuildConfig.SUPABASE_URL.trimEnd('/') + signed
                signed.startsWith("/") -> storageBase + signed
                else -> "$storageBase/$signed"
            }
            resolved[path] = url
            synchronized(signedUrlCache) {
                signedUrlCache["$token|$path"] = CachedSignedUrl(url, now + 50 * 60 * 1000L)
            }
        }
        return resolved
    }


    suspend fun feed(token: String? = null, userId: String? = null, authorId: String? = null, authorIds: List<String>? = null): Result<List<Post>> = withContext(Dispatchers.IO) {
        runCatching {
            val authorFilter = when {
                !authorIds.isNullOrEmpty() -> "&user_id=in.(${authorIds.distinct().joinToString(",")})"
                authorIds != null -> "&user_id=eq.00000000-0000-0000-0000-000000000000"
                !authorId.isNullOrBlank() -> "&user_id=eq.${URLEncoder.encode(authorId, "UTF-8")}"
                else -> ""
            }
            // Smaller first page limits database payload and Storage signing requests.
            val (status, body) = request("/rest/v1/media_posts?select=id,user_id,media_type,storage_path,media_urls,caption,visibility,created_at,author_name,author_avatar_url,like_count,comment_count&order=created_at.desc&limit=20$authorFilter", token)
            if (status !in 200..299) error("ভিডিও ফিড লোড হয়নি ($status): $body")
            val rows = JSONArray(body)
            val auth = token ?: error("পোস্ট দেখতে লগইন করুন।")
            val allMediaPaths = (0 until rows.length()).flatMap { i ->
                val row = rows.getJSONObject(i)
                val urls = row.optJSONArray("media_urls") ?: JSONArray()
                (0 until urls.length()).map { urls.optString(it) }.filter { it.isNotBlank() }
                    .ifEmpty { listOf(row.optString("storage_path")).filter { it.isNotBlank() } }
            }
            val signedUrls = signedMediaUrls(auth, allMediaPaths)
            val visiblePostIds = (0 until rows.length()).map { rows.getJSONObject(it).optString("id") }.filter { it.isNotBlank() }
            val postIdFilter = if (visiblePostIds.isEmpty()) "" else "&post_id=in.(${visiblePostIds.joinToString(",")})"
            val likedIds = if (!token.isNullOrBlank() && !userId.isNullOrBlank() && visiblePostIds.isNotEmpty()) {
                val uid = URLEncoder.encode(userId, "UTF-8")
                val (s, b) = request("/rest/v1/media_post_likes?select=post_id&user_id=eq.$uid$postIdFilter&limit=100", token)
                if (s !in 200..299) emptySet() else {
                    val arr = JSONArray(b)
                    (0 until arr.length()).map { arr.getJSONObject(it).optString("post_id") }.toSet()
                }
            } else emptySet()
            val savedIds = if (!token.isNullOrBlank() && !userId.isNullOrBlank() && visiblePostIds.isNotEmpty()) {
                val uid = URLEncoder.encode(userId, "UTF-8")
                val (s, b) = request("/rest/v1/saved_media_posts?select=post_id&user_id=eq.$uid$postIdFilter&limit=100", token)
                if (s !in 200..299) emptySet() else {
                    val arr = JSONArray(b)
                    (0 until arr.length()).map { arr.getJSONObject(it).optString("post_id") }.toSet()
                }
            } else emptySet()
            (0 until rows.length()).map { i ->
                val row = rows.getJSONObject(i)
                val rawPath = row.optString("storage_path")
                val rawUrls = row.optJSONArray("media_urls") ?: JSONArray()
                val paths = (0 until rawUrls.length()).map { rawUrls.optString(it) }.filter { it.isNotBlank() }
                    .ifEmpty { listOf(rawPath).filter { it.isNotBlank() } }
                val mediaUrls = paths.mapNotNull { path -> signedUrls[path] }
                val mediaLoadError = if (mediaUrls.size < paths.size) "কিছু ছবি/ভিডিও লোড করা যায়নি।" else null
                val mediaUrl = mediaUrls.firstOrNull().orEmpty()
                Post(row.getString("id"), row.getString("user_id"), row.getString("media_type"),
                    mediaUrl, mediaUrls,
                    row.optString("caption"), row.optString("created_at"), row.optString("author_name", "ব্যবহারকারী"),
                    row.optString("author_avatar_url"), row.optLong("like_count"), row.optLong("comment_count"),
                    row.getString("id") in likedIds, row.optString("visibility", "public"),
                    row.getString("id") in savedIds, mediaLoadError)
            }
        }
    }

    suspend fun followingFeed(token: String, userId: String): Result<List<Post>> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(token.isNotBlank() && userId.isNotBlank()) { "অনুসরণ ফিড দেখতে লগইন করুন।" }
                val uid = URLEncoder.encode(userId, "UTF-8")
                val (status, body) = request(
                    "/rest/v1/profile_follows?select=followed_id&follower_id=eq.$uid&order=created_at.desc&limit=500",
                    token
                )
                if (status !in 200..299) error("অনুসরণ করা ব্যক্তিদের তালিকা লোড হয়নি ($status): $body")
                val rows = JSONArray(body)
                val followedIds = (0 until rows.length())
                    .map { rows.getJSONObject(it).optString("followed_id") }
                    .filter { it.isNotBlank() && it != userId }
                    .distinct()
                if (followedIds.isEmpty()) emptyList()
                else feed(token, userId, authorIds = followedIds).getOrThrow()
            }
        }

    suspend fun updatePost(token: String, postId: String, caption: String, visibility: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val clean = caption.trim()
                require(clean.length <= 500) { "পোস্টের লেখা সর্বোচ্চ ৫০০ অক্ষরের হতে পারবে।" }
                val (status, response) = request(
                    "/rest/v1/rpc/update_my_media_post", token, "POST",
                    JSONObject().put("p_post_id", postId).put("p_caption", clean).put("p_visibility", visibility)
                )
                if (status !in 200..299) error("পোস্ট এডিট হয়নি ($status): $response")
            }
        }

    suspend fun deletePost(token: String, post: Post): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                // Remove the media through the Storage API before deleting its post row.
                val paths = post.mediaUrls.mapNotNull { url ->
                    // Feed media URLs are signed URLs (not public object URLs).
                    // Extract the bucket-relative object path from either URL form.
                    val encodedPath = android.net.Uri.parse(url).encodedPath.orEmpty()
                    val marker = listOf(
                        "/storage/v1/object/sign/community-media/",
                        "/storage/v1/object/public/community-media/"
                    ).firstOrNull { encodedPath.contains(it) }
                    marker?.let {
                        encodedPath.substringAfter(it).split("/").joinToString("/") { segment ->
                            java.net.URLDecoder.decode(segment, "UTF-8")
                        }
                    }?.takeIf { it.isNotBlank() }
                }.distinct()
                if (paths.isNotEmpty()) {
                    // Supabase Storage removes objects with DELETE /object/{bucket}
                    // and a JSON body containing the object paths.
                    val (storageStatus, storageResponse) = request(
                        "/storage/v1/object/community-media", token, "DELETE",
                        JSONObject().put("prefixes", JSONArray(paths))
                    )
                    if (storageStatus !in 200..299) {
                        error("পোস্টের ছবি/ভিডিও মুছতে পারেনি ($storageStatus): $storageResponse")
                    }
                }
                val postId = URLEncoder.encode(post.id, "UTF-8")
                val ownerId = URLEncoder.encode(post.userId, "UTF-8")
                val (status, response) = request(
                    "/rest/v1/media_posts?id=eq.$postId&user_id=eq.$ownerId", token, "DELETE"
                )
                if (status !in 200..299) error("পোস্ট রিমুভ হয়নি ($status): $response")
            }
        }

    suspend fun setSaved(token: String, postId: String, userId: String, saved: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val pid = URLEncoder.encode(postId, "UTF-8")
                val uid = URLEncoder.encode(userId, "UTF-8")
                val result = if (saved) request("/rest/v1/saved_media_posts", token, "POST",
                    JSONObject().put("post_id", postId).put("user_id", userId))
                else request("/rest/v1/saved_media_posts?post_id=eq.$pid&user_id=eq.$uid", token, "DELETE")
                if (result.first !in 200..299) error("সংরক্ষণ আপডেট হয়নি (${result.first}): ${result.second}")
            }
        }
    suspend fun setLiked(token: String, postId: String, userId: String, liked: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val pid = URLEncoder.encode(postId, "UTF-8")
                val uid = URLEncoder.encode(userId, "UTF-8")
                val result = if (liked) request("/rest/v1/media_post_likes?on_conflict=post_id,user_id", token, "POST",
                    JSONObject().put("post_id", postId).put("user_id", userId),
                    prefer = "resolution=merge-duplicates,return=minimal")
                else request("/rest/v1/media_post_likes?post_id=eq.$pid&user_id=eq.$uid", token, "DELETE")
                if (result.first !in 200..299) error("লাইক আপডেট হয়নি (${result.first}): ${result.second}")
            }
        }

    suspend fun getComments(token: String, postId: String): Result<List<Comment>> = withContext(Dispatchers.IO) {
        runCatching {
            require(token.isNotBlank()) { "মন্তব্য দেখতে লগইন করুন।" }
            val pid = URLEncoder.encode(postId, "UTF-8")
            val (status, body) = request("/rest/v1/media_post_comments?select=id,post_id,user_id,body,created_at,author_name,author_avatar_url&post_id=eq.$pid&order=created_at.asc&limit=200", token)
            if (status !in 200..299) error("মন্তব্য লোড হয়নি ($status): $body")
            val rows = JSONArray(body)
            (0 until rows.length()).map { i ->
                val row = rows.getJSONObject(i)
                Comment(row.getString("id"), row.getString("post_id"), row.getString("user_id"),
                    row.optString("body"), row.optString("created_at"), row.optString("author_name", "ব্যবহারকারী"),
                    row.optString("author_avatar_url"))
            }
        }
    }

    suspend fun addComment(token: String, postId: String, userId: String, body: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(body.trim().isNotEmpty() && body.length <= 2000) { "মন্তব্য ১ থেকে ২০০০ অক্ষরের মধ্যে লিখুন।" }
                val json = JSONObject().put("post_id", postId).put("user_id", userId).put("body", body.trim())
                val (status, response) = request("/rest/v1/media_post_comments", token, "POST", json)
                if (status !in 200..299) error("মন্তব্য প্রকাশ হয়নি ($status): $response")
            }
        }
}
