package com.kajerbazar.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun CommunityPagesScreen(token: String?, userId: String?, onLogin: () -> Unit) {
    val scope = rememberCoroutineScope()
    var pages by remember { mutableStateOf<List<CommunityPagesRepository.Page>>(emptyList()) }
    var selected by remember { mutableStateOf<CommunityPagesRepository.Page?>(null) }
    var posts by remember { mutableStateOf<List<CommunityPagesRepository.PagePost>>(emptyList()) }
    var feedPosts by remember { mutableStateOf<List<CommunityPagesRepository.PagePost>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("পেজ লোড হচ্ছে…") }
    var showCreate by remember { mutableStateOf(false) }
    var pageName by remember { mutableStateOf("") }
    var pageCategory by remember { mutableStateOf("") }
    var pageDescription by remember { mutableStateOf("") }
    var postText by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var pageFilter by remember { mutableStateOf("সব") }
    val visiblePages = pages.filter { page ->
        val matchesQuery = searchQuery.isBlank() || page.name.contains(searchQuery.trim(), ignoreCase = true) ||
            page.category.contains(searchQuery.trim(), ignoreCase = true) ||
            page.description.contains(searchQuery.trim(), ignoreCase = true)
        val matchesFilter = when (pageFilter) {
            "আমার পেজ" -> page.ownerId == userId
            "অনুসরণ করছি" -> page.followedByMe
            else -> true
        }
        matchesQuery && matchesFilter
    }

    fun loadPages() {
        scope.launch {
            loading = true
            CommunityPagesRepository.pages(token, userId)
                .onSuccess { list ->
                    pages = list
                    status = if (list.isEmpty()) "এখনো কোনো পেজ নেই। নতুন পেজ তৈরি করুন।" else "পেজের তালিকা"
                    selected = list.firstOrNull { it.id == selected?.id } ?: selected ?: list.firstOrNull()
                    CommunityPagesRepository.latestPageFeed(token, list)
                        .onSuccess { feedPosts = it }
                        .onFailure { status = it.message ?: "পেজ নিউজ ফিড লোড হয়নি" }
                }
                .onFailure { status = it.message ?: "পেজ লোড হয়নি।" }
            loading = false
        }
    }

    fun loadPosts(page: CommunityPagesRepository.Page?) {
        if (page == null) {
            posts = emptyList()
            return
        }
        scope.launch {
            CommunityPagesRepository.posts(token, page.id, page.name)
                .onSuccess { posts = it }
                .onFailure { status = it.message ?: "পোস্ট লোড হয়নি" }
        }
    }

    LaunchedEffect(token, userId) { loadPages() }
    LaunchedEffect(selected?.id) { loadPosts(selected) }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("পেজ", style = MaterialTheme.typography.headlineSmall)
        Text("পেজ তৈরি করুন, অনুসরণ করুন এবং পেজের পোস্ট দেখুন।", style = MaterialTheme.typography.bodyMedium)
        Text(status, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { showCreate = true }, enabled = !loading) { Text("＋ নতুন পেজ তৈরি") }
            OutlinedButton(onClick = { loadPages() }, enabled = !loading) { Text("রিফ্রেশ") }
        }

        if (showCreate) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("নতুন পেজ", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(pageName, { pageName = it.take(80) }, label = { Text("পেজের নাম") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(pageCategory, { pageCategory = it.take(60) }, label = { Text("বিভাগ (যেমন ব্যবসা, কমিউনিটি)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(pageDescription, { pageDescription = it.take(1000) }, label = { Text("পেজ পরিচিতি") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val t = token
                                val u = userId
                                if (t.isNullOrBlank() || u.isNullOrBlank()) onLogin()
                                else scope.launch {
                                    loading = true
                                    CommunityPagesRepository.createPage(t, u, pageName, pageCategory, pageDescription)
                                        .onSuccess {
                                            status = "পেজ তৈরি হয়েছে।"
                                            pageName = ""; pageCategory = ""; pageDescription = ""; showCreate = false
                                            loadPages()
                                        }
                                        .onFailure { status = it.message ?: "পেজ তৈরি হয়নি" }
                                    loading = false
                                }
                            },
                            enabled = !loading && pageName.trim().length >= 2
                        ) { Text("তৈরি করুন") }
                        OutlinedButton(onClick = { showCreate = false }) { Text("বাতিল") }
                    }
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("পেজ নিউজ ফিড", style = MaterialTheme.typography.titleLarge)
                if (feedPosts.isEmpty()) Text("পেজের পোস্ট প্রকাশ হলে এখানে দেখা যাবে।")
                feedPosts.forEach { item ->
                    Text(item.pageName, translate = false, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text(item.body, translate = false)
                    HorizontalDivider()
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it.take(80) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("পেজ খুঁজুন") },
            placeholder = { Text("পেজের নাম বা বিভাগ লিখুন") }
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("সব", "আমার পেজ", "অনুসরণ করছি").forEach { filter ->
                FilterChip(
                    selected = pageFilter == filter,
                    onClick = { pageFilter = filter },
                    label = { Text(filter) }
                )
            }
        }
        if (visiblePages.isEmpty()) {
            Text(
                if (pages.isEmpty()) "আপনার বা অন্যদের পেজ এখানে দেখা যাবে।" else "এই অনুসন্ধানে কোনো পেজ পাওয়া যায়নি।",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        visiblePages.forEach { page ->
            Card(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (page.coverUrl.isNotBlank()) {
                        AsyncImage(model = page.coverUrl, contentDescription = "পেজ কভার",
                            modifier = Modifier.fillMaxWidth().height(132.dp), contentScale = ContentScale.Crop)
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        if (page.avatarUrl.isNotBlank()) {
                            AsyncImage(model = page.avatarUrl, contentDescription = "পেজ ছবি",
                                modifier = Modifier.size(60.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                        } else {
                            Surface(modifier = Modifier.size(60.dp), shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                                Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                                    Text(page.name.take(1), style = MaterialTheme.typography.headlineSmall)
                                }
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(page.name, translate = false, style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                            Text(if (page.category.isBlank()) "সাধারণ" else page.category, translate = false, style = MaterialTheme.typography.bodySmall)
                            Text("${page.followerCount} অনুসারী", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (page.description.isNotBlank()) Text(page.description, translate = false, modifier = Modifier.padding(horizontal = 12.dp))
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { selected = page }, enabled = selected?.id != page.id) { Text("পেজ দেখুন") }
                        if (userId != null && page.ownerId != userId) {
                            Button(
                                onClick = {
                                    val t = token
                                    val u = userId
                                    if (t.isNullOrBlank()) onLogin()
                                    else scope.launch {
                                        loading = true
                                        CommunityPagesRepository.follow(t, u, page.id, !page.followedByMe)
                                            .onSuccess {
                                                status = if (page.followedByMe) "আনফলো করা হয়েছে" else "পেজ ফলো করেছেন"
                                                loadPages()
                                            }
                                            .onFailure { status = it.message ?: "ফলো আপডেট ব্যর্থ" }
                                        loading = false
                                    }
                                },
                                enabled = !loading
                            ) { Text(if (page.followedByMe) "ফলো করা আছে" else "ফলো") }
                        }
                    }
                }
            }
        }

        selected?.let { page ->
            Card(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (page.coverUrl.isNotBlank()) {
                        AsyncImage(model = page.coverUrl, contentDescription = "পেজ কভার",
                            modifier = Modifier.fillMaxWidth().height(180.dp), contentScale = ContentScale.Crop)
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        if (page.avatarUrl.isNotBlank()) {
                            AsyncImage(model = page.avatarUrl, contentDescription = "পেজ ছবি",
                                modifier = Modifier.size(68.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                        } else {
                            Surface(modifier = Modifier.size(68.dp), shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                                Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                                    Text(page.name.take(1), style = MaterialTheme.typography.headlineMedium)
                                }
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(page.name, translate = false, style = MaterialTheme.typography.titleLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                            Text("${page.followerCount} অনুসারী", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (page.description.isBlank()) Text("এই পেজের পরিচিতি যোগ করা হয়নি।")
                    else Text(page.description, translate = false)
                    if (userId == page.ownerId) {
                        Text("আপনি এই পেজের মালিক।", color = MaterialTheme.colorScheme.primary)
                        OutlinedTextField(postText, { postText = it.take(2000) }, label = { Text("পেজ থেকে পোস্ট লিখুন") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                        Button(
                            onClick = {
                                val t = token
                                val u = userId
                                if (t.isNullOrBlank() || u.isNullOrBlank()) onLogin()
                                else scope.launch {
                                    loading = true
                                    CommunityPagesRepository.publish(t, u, page.id, postText)
                                        .onSuccess { postText = ""; status = "পেজ পোস্ট প্রকাশ হয়েছে"; loadPosts(page); loadPages() }
                                        .onFailure { status = it.message ?: "পোস্ট হয়নি" }
                                    loading = false
                                }
                            },
                            enabled = !loading && postText.trim().isNotEmpty()
                        ) { Text("পেজ থেকে পোস্ট প্রকাশ") }
                    }
                    Text("পেজের পোস্ট", style = MaterialTheme.typography.titleMedium)
                    if (posts.isEmpty()) Text("এই পেজে এখনো কোনো পোস্ট নেই।")
                    posts.forEach { post ->
                        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(page.name, translate = false, style = MaterialTheme.typography.titleSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                                Text(post.body, translate = false, style = MaterialTheme.typography.bodyLarge)
                                Text(post.createdAt.take(16).replace("T", " "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}
