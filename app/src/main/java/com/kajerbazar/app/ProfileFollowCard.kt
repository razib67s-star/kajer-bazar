package com.kajerbazar.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProfileFollowCard(token: String?, viewerId: String?, profileId: String?, onLogin: () -> Unit, onOpenProfile: (String) -> Unit = {}) {
    if (profileId.isNullOrBlank()) return
    val scope = rememberCoroutineScope()
    var followers by remember(profileId) { mutableStateOf(0) }
    var following by remember(profileId) { mutableStateOf(0) }
    var isFollowing by remember(profileId, viewerId) { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    val self = viewerId == profileId
    var peopleDialog by remember(profileId) { mutableStateOf(false) }
    var peopleTitle by remember(profileId) { mutableStateOf("") }
    var peopleLoading by remember(profileId) { mutableStateOf(false) }
    var people by remember(profileId) { mutableStateOf<List<SocialFollowRepository.Person>>(emptyList()) }
    var peopleError by remember(profileId) { mutableStateOf("") }
    var peopleSearch by remember(profileId) { mutableStateOf("") }
    var statsError by remember(profileId) { mutableStateOf("") }
    var statsLoading by remember(profileId) { mutableStateOf(false) }
    var showingFollowers by remember(profileId) { mutableStateOf(true) }

    suspend fun refresh() {
        statsLoading = true
        val stats = SocialFollowRepository.stats(profileId)
        if (stats.isSuccess) {
            followers = stats.getOrThrow().first
            following = stats.getOrThrow().second
            statsError = ""
        } else {
            statsError = stats.exceptionOrNull()?.message ?: "ফলো তথ্য লোড করা যায়নি"
        }
        if (viewerId != null && token != null) {
            isFollowing = SocialFollowRepository.isFollowing(token, viewerId, profileId)
        }
        statsLoading = false
    }

    suspend fun loadPeople(showFollowers: Boolean) {
        val auth = token ?: return
        showingFollowers = showFollowers
        peopleTitle = if (showFollowers) "ফলোয়ার তালিকা" else "যাদের ফলো করছেন"
        peopleSearch = ""
        peopleLoading = true
        peopleError = ""
        peopleDialog = true
        val result = SocialFollowRepository.people(auth, profileId, showFollowers)
        if (result.isSuccess) {
            people = result.getOrThrow()
        } else {
            peopleError = result.exceptionOrNull()?.message ?: "তালিকা লোড করা যায়নি"
        }
        peopleLoading = false
    }
    LaunchedEffect(profileId, viewerId, token) { refresh() }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                    ) {
                        Text(followers.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        TextButton(contentPadding = PaddingValues(0.dp), onClick = {
                            val auth = token
                            if (auth == null) onLogin() else scope.launch {
                                scope.launch { loadPeople(true) }
                            }
                        }) { Text("ফলোয়ার") }
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                    ) {
                        Text(following.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        TextButton(contentPadding = PaddingValues(0.dp), onClick = {
                            val auth = token
                            if (auth == null) onLogin() else scope.launch {
                                scope.launch { loadPeople(false) }
                            }
                        }) { Text("ফলো করছেন") }
                    }
                }
            }
            if (statsError.isNotBlank()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(statsError, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    TextButton(enabled = !statsLoading, onClick = { scope.launch { refresh() } }) { Text(if (statsLoading) "লোড হচ্ছে…" else "আবার চেষ্টা") }
                }
            }
            if (!self) {
                Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                    val currentToken = token
                    val currentViewer = viewerId
                    if (currentToken == null || currentViewer == null) {
                        onLogin()
                    } else {
                        scope.launch {
                            busy = true
                            status = ""
                            val result = SocialFollowRepository.setFollowing(
                                currentToken, currentViewer, profileId, !isFollowing
                            )
                            if (result.isSuccess) {
                                status = if (isFollowing) "আনফলো করা হয়েছে" else "ফলো করা হয়েছে"
                            } else {
                                status = result.exceptionOrNull()?.message ?: "অনুরোধটি সম্পন্ন হয়নি"
                            }
                            refresh()
                            busy = false
                        }
                    }
                }) {
                    Text(if (busy) "অপেক্ষা করুন…" else if (isFollowing) "ফলো করছেন · আনফলো" else "＋ ফলো করুন")
                }
            } else {
                Text("এটি আপনার নিজের প্রোফাইল।", style = MaterialTheme.typography.bodySmall)
            }
            if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)
        }
    }
    if (peopleDialog) {
        AlertDialog(
            onDismissRequest = { if (!peopleLoading) peopleDialog = false },
            title = { Text(peopleTitle) },
            text = {
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (peopleLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
                    else if (peopleError.isNotBlank()) {
                        Text(peopleError, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { scope.launch { loadPeople(showingFollowers) } }) { Text("আবার চেষ্টা করুন") }
                    } else if (people.isEmpty()) Text("এখনো কাউকে পাওয়া যায়নি।")
                    else {
                        OutlinedTextField(
                            value = peopleSearch,
                            onValueChange = { peopleSearch = it.take(80) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("নাম বা এলাকা দিয়ে খুঁজুন") },
                            placeholder = { Text("নাম, জেলা বা উপজেলা") }
                        )
                        val visiblePeople = people.filter { person ->
                            val query = peopleSearch.trim()
                            query.isBlank() || listOf(person.name, person.district, person.upazila)
                                .any { it.contains(query, ignoreCase = true) }
                        }
                        if (visiblePeople.isEmpty()) Text("এই নামে বা এলাকায় কাউকে পাওয়া যায়নি।")
                        visiblePeople.forEach { person ->
                        Row(
                            Modifier.fillMaxWidth().clickable { peopleDialog = false; onOpenProfile(person.id) },
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            if (person.avatarUrl.isNotBlank()) {
                                AsyncImage(
                                    model = person.avatarUrl,
                                    contentDescription = person.name + " প্রোফাইল ছবি",
                                    modifier = Modifier.size(44.dp).clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                                    Box(Modifier.size(44.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                                        Text(person.name.take(1), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                                    }
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(person.name, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                                val location = listOf(person.district, person.upazila).filter { it.isNotBlank() }.joinToString(", ")
                                if (location.isNotBlank()) Text(location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { peopleDialog = false }) { Text("বন্ধ") } }
        )
    }
}

private object SocialFollowRepository {
    data class Person(val id: String, val name: String, val district: String, val upazila: String, val avatarUrl: String)
    private fun request(path: String, token: String? = null, method: String = "GET"): Pair<Int, String> {
        val conn = (java.net.URL(BuildConfig.SUPABASE_URL.trimEnd('/') + path).openConnection() as java.net.HttpURLConnection)
        try {
            conn.requestMethod = method
            conn.connectTimeout = 15000
            conn.readTimeout = 15000
            conn.setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            if (!token.isNullOrBlank()) conn.setRequestProperty("Authorization", "Bearer $token")
            conn.setRequestProperty("Accept", "application/json")
            if (method == "POST") conn.setRequestProperty("Prefer", "resolution=ignore-duplicates,return=minimal")
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            return code to (stream?.bufferedReader()?.use { it.readText() }.orEmpty())
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun exactCount(filter: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (java.net.URL(
                BuildConfig.SUPABASE_URL.trimEnd('/') + "/rest/v1/profile_follows?select=follower_id&$filter"
            ).openConnection() as java.net.HttpURLConnection)
            try {
                conn.requestMethod = "HEAD"
                conn.connectTimeout = 15000
                conn.readTimeout = 15000
                conn.setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                conn.setRequestProperty("Prefer", "count=exact")
                conn.setRequestProperty("Range", "0-0")
                val code = conn.responseCode
                if (code !in 200..299) error("ফলো সংখ্যা লোড হয়নি (HTTP $code)")
                val contentRange = conn.getHeaderField("Content-Range")
                    ?: error("ফলো সংখ্যার তথ্য পাওয়া যায়নি")
                contentRange.substringAfterLast("/")
                    .toIntOrNull() ?: error("ফলো সংখ্যার তথ্য সঠিক নয়")
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun people(token: String, profileId: String, showFollowers: Boolean): Result<List<Person>> = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = java.net.URLEncoder.encode(profileId, "UTF-8")
            val filter = if (showFollowers) "followed_id=eq.$encoded" else "follower_id=eq.$encoded"
            val (followCode, followBody) = request("/rest/v1/profile_follows?select=follower_id,followed_id&$filter&order=created_at.desc&limit=100", token)
            if (followCode !in 200..299) error("ফলোয়ার তালিকা লোড হয়নি")
            val followRows = org.json.JSONArray(followBody)
            val idField = if (showFollowers) "follower_id" else "followed_id"
            val ids = (0 until followRows.length()).map { followRows.getJSONObject(it).optString(idField) }.filter { it.isNotBlank() }.distinct()
            if (ids.isEmpty()) return@runCatching emptyList<Person>()
            val inList = ids.joinToString(",")
            val (directoryCode, directoryBody) = request("/rest/v1/messaging_directory?select=id,full_name,district,upazila,avatar_url&id=in.($inList)&limit=100", token)
            if (directoryCode !in 200..299) error("ব্যবহারকারীর তালিকা লোড হয়নি")
            val rows = org.json.JSONArray(directoryBody)
            val byId = (0 until rows.length()).map { rows.getJSONObject(it) }.associateBy { it.optString("id") }
            ids.mapNotNull { id -> byId[id]?.let { row ->
                Person(id, row.optString("full_name").ifBlank { "কাজের বাজার ব্যবহারকারী" }, row.optString("district"), row.optString("upazila"), row.optString("avatar_url"))
            } }
        }
    }

    suspend fun stats(profileId: String): Result<Pair<Int, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = java.net.URLEncoder.encode(profileId, "UTF-8")
            val followers = exactCount("followed_id=eq.$encoded").getOrThrow()
            val following = exactCount("follower_id=eq.$encoded").getOrThrow()
            followers to following
        }
    }

    suspend fun isFollowing(token: String, viewerId: String, profileId: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val follower = java.net.URLEncoder.encode(viewerId, "UTF-8")
            val followed = java.net.URLEncoder.encode(profileId, "UTF-8")
            val (code, body) = request(
                "/rest/v1/profile_follows?select=follower_id&follower_id=eq.$follower&followed_id=eq.$followed",
                token
            )
            code in 200..299 && org.json.JSONArray(body).length() > 0
        }.getOrDefault(false)
    }

    suspend fun setFollowing(
        token: String,
        viewerId: String,
        profileId: String,
        follow: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(viewerId != profileId) { "নিজেকে ফলো করা যাবে না" }
            val follower = java.net.URLEncoder.encode(viewerId, "UTF-8")
            val followed = java.net.URLEncoder.encode(profileId, "UTF-8")
            val path = "/rest/v1/profile_follows?follower_id=eq.$follower&followed_id=eq.$followed"
            val (code, body) = if (follow) {
                val conn = (java.net.URL(
                    BuildConfig.SUPABASE_URL.trimEnd('/') + "/rest/v1/profile_follows"
                ).openConnection() as java.net.HttpURLConnection)
                try {
                    conn.requestMethod = "POST"
                    conn.doOutput = true
                    conn.connectTimeout = 15000
                    conn.readTimeout = 15000
                    conn.setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                    conn.setRequestProperty("Authorization", "Bearer $token")
                    conn.setRequestProperty("Content-Type", "application/json")
                    conn.setRequestProperty("Prefer", "resolution=ignore-duplicates,return=minimal")
                    conn.outputStream.use {
                        it.write(
                            org.json.JSONObject()
                                .put("follower_id", viewerId)
                                .put("followed_id", profileId)
                                .toString()
                                .toByteArray()
                        )
                    }
                    val responseCode = conn.responseCode
                    val stream = if (responseCode in 200..299) conn.inputStream else conn.errorStream
                    responseCode to (stream?.bufferedReader()?.use { it.readText() }.orEmpty())
                } finally {
                    conn.disconnect()
                }
            } else {
                request(path, token, "DELETE")
            }
            if (code !in 200..299) error("ফলো পরিবর্তন ব্যর্থ: $body")
        }
    }
}
