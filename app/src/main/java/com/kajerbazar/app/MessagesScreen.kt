package com.kajerbazar.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

@Composable
fun MessagesScreen(token: String?, userId: String?, onLogin: () -> Unit, initialRecipientId: String? = null) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var people by remember { mutableStateOf<List<MessageRepository.Person>>(emptyList()) }
    var messages by remember { mutableStateOf<List<MessageRepository.Message>>(emptyList()) }
    var selectedPerson by remember { mutableStateOf<MessageRepository.Person?>(null) }
    var search by remember { mutableStateOf("") }
    var showUnreadOnly by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val auth = token
        val uid = userId
        val peer = selectedPerson
        if (uri != null && auth != null && uid != null && peer != null) {
            scope.launch {
                loading = true
                error = ""
                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                val bytes = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("ছবিটি পড়া যায়নি।")
                }.getOrElse {
                    error = it.message ?: "ছবি পড়া যায়নি।"
                    loading = false
                    return@launch
                }
                val uploaded = MessageRepository.uploadChatImage(auth, uid, bytes, mime)
                if (uploaded.isSuccess) {
                    val imageBody = MessageRepository.IMAGE_MESSAGE_PREFIX + uploaded.getOrThrow()
                    val sent = MessageRepository.send(auth, uid, peer.id, imageBody)
                    if (sent.isSuccess) {
                        val refreshed = MessageRepository.thread(auth, uid, peer.id)
                        if (refreshed.isSuccess) {
                            messages = messages.filterNot {
                                (it.senderId == uid && it.receiverId == peer.id) ||
                                    (it.senderId == peer.id && it.receiverId == uid)
                            } + refreshed.getOrNull().orEmpty()
                            val readResult = MessageRepository.markRead(auth, uid, peer.id)
                            if (readResult.isFailure) {
                                error = readResult.exceptionOrNull()?.message ?: "ছবি পাঠানো হয়েছে, তবে পড়ার অবস্থা আপডেট হয়নি।"
                            }
                        } else {
                            error = refreshed.exceptionOrNull()?.message ?: "ছবি পাঠানো হয়েছে, কিন্তু কথোপকথন রিফ্রেশ হয়নি।"
                        }
                    } else error = sent.exceptionOrNull()?.message ?: "ছবির বার্তা পাঠানো যায়নি।"
                } else error = uploaded.exceptionOrNull()?.message ?: "ছবি আপলোড হয়নি।"
                loading = false
            }
        }
    }

    fun refreshInbox() {
        val auth = token
        val uid = userId
        if (auth == null || uid == null) return
        scope.launch {
            loading = true
            val directoryResult = MessageRepository.directory(auth, uid)
            val messageResult = MessageRepository.allMessages(auth, uid)
            if (directoryResult.isSuccess) people = directoryResult.getOrNull().orEmpty()
            if (messageResult.isSuccess) messages = messageResult.getOrNull().orEmpty()
            error = listOfNotNull(
                directoryResult.exceptionOrNull()?.message,
                messageResult.exceptionOrNull()?.message
            ).joinToString("\\n")
            loading = false
        }
    }

    fun refreshThread(person: MessageRepository.Person) {
        val auth = token
        val uid = userId
        if (auth == null || uid == null) return
        scope.launch {
            loading = true
            val result = MessageRepository.thread(auth, uid, person.id)
            if (result.isSuccess) {
                messages = messages.filterNot {
                    (it.senderId == uid && it.receiverId == person.id) ||
                        (it.senderId == person.id && it.receiverId == uid)
                } + result.getOrNull().orEmpty()
                error = ""
                val readResult = MessageRepository.markRead(auth, uid, person.id)
                if (readResult.isSuccess) {
                    val refreshed = MessageRepository.thread(auth, uid, person.id)
                    if (refreshed.isSuccess) {
                        messages = messages.filterNot {
                            (it.senderId == uid && it.receiverId == person.id) ||
                                (it.senderId == person.id && it.receiverId == uid)
                        } + refreshed.getOrNull().orEmpty()
                    }
                } else error = readResult.exceptionOrNull()?.message.orEmpty()
            } else error = result.exceptionOrNull()?.message ?: "কথোপকথন লোড হয়নি।"
            loading = false
        }
    }

    LaunchedEffect(token, userId) {
        if (token != null && userId != null) refreshInbox()
    }

    LaunchedEffect(initialRecipientId, people) {
        val recipientId = initialRecipientId
        if (!recipientId.isNullOrBlank()) {
            val recipient = people.firstOrNull { it.id == recipientId }
            if (recipient != null && selectedPerson?.id != recipient.id) {
                selectedPerson = recipient
                refreshThread(recipient)
            }
        }
    }

    LaunchedEffect(selectedPerson?.id, token, userId) {
        val auth = token
        val uid = userId
        if (auth != null && uid != null) {
            while (true) {
                // Poll less often on the Free plan; only mark the thread read when
                // an actually unread incoming message is present.
                delay(if (selectedPerson == null) 30000L else 10000L)
                val activeChat = selectedPerson
                if (activeChat == null) {
                    val inboxResult = MessageRepository.allMessages(auth, uid)
                    if (inboxResult.isSuccess) {
                        messages = inboxResult.getOrNull().orEmpty()
                        error = ""
                    } else {
                        error = inboxResult.exceptionOrNull()?.message ?: "ইনবক্স আপডেট করা যায়নি।"
                    }
                } else {
                    val result = MessageRepository.thread(auth, uid, activeChat.id)
                    if (result.isSuccess) {
                        val latest = result.getOrNull().orEmpty()
                        messages = messages.filterNot {
                            (it.senderId == uid && it.receiverId == activeChat.id) ||
                                (it.senderId == activeChat.id && it.receiverId == uid)
                        } + latest
                        val hasUnreadIncoming = latest.any {
                            it.senderId == activeChat.id && it.receiverId == uid && it.readAt == null
                        }
                        if (hasUnreadIncoming) {
                            MessageRepository.markRead(auth, uid, activeChat.id)
                        }
                    } else error = result.exceptionOrNull()?.message ?: "মেসেজ আপডেট করা যায়নি।"
                }
            }
        }
    }

    if (token == null || userId == null) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ব্যক্তিগত মেসেজ", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("বার্তা পাঠাতে ও পেতে লগইন করুন।")
                Button(onClick = onLogin, modifier = Modifier.fillMaxWidth()) { Text("লগইন করুন") }
            }
        }
        return
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (selectedPerson == null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("মেসেজ", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                TextButton(onClick = { refreshInbox() }) { Text("রিফ্রেশ") }
            }
            OutlinedTextField(search, { search = it.take(80) }, Modifier.fillMaxWidth(),
                singleLine = true, label = { Text("নাম, জেলা বা উপজেলা দিয়ে খুঁজুন") })
            Text("সাম্প্রতিক কথোপকথন", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showUnreadOnly,
                    onClick = { showUnreadOnly = false },
                    label = { Text("সব") }
                )
                FilterChip(
                    selected = showUnreadOnly,
                    onClick = { showUnreadOnly = true },
                    label = { Text("অপঠিত") }
                )
            }
            val threads = MessageRepository.buildThreads(messages, people, userId)
            val filteredThreads = threads.filter { thread ->
                (!showUnreadOnly || thread.unreadCount > 0) &&
                    (search.isBlank() || listOf(thread.person.name, thread.person.district, thread.person.upazila,
                        thread.lastMessage.body.removePrefix(MessageRepository.IMAGE_MESSAGE_PREFIX))
                        .any { it.contains(search.trim(), ignoreCase = true) })
            }
            val totalUnread = threads.sumOf { it.unreadCount }
            if (totalUnread > 0) {
                Text("অপঠিত মেসেজ: $totalUnread", color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold)
            }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (filteredThreads.isEmpty() && !loading) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(if (search.isBlank()) "💬" else "🔎", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            if (search.isBlank()) "এখনো কোনো কথোপকথন নেই"
                            else "“$search” নামে কোনো কথোপকথন পাওয়া যায়নি",
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            if (search.isBlank()) "নিচের ব্যবহারকারীর তালিকা থেকে কাউকে বেছে নিয়ে মেসেজ শুরু করুন।"
                            else "নাম, জেলা বা উপজেলার বানান বদলে আবার খুঁজুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            filteredThreads.forEach { thread ->
                Card(onClick = {
                    selectedPerson = thread.person
                    refreshThread(thread.person)
                }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PersonAvatar(thread.person)
                        Column(Modifier.weight(1f)) {
                            Text(thread.person.name, translate = false, fontWeight = FontWeight.Bold)
                            if (thread.lastMessage.body.startsWith(MessageRepository.IMAGE_MESSAGE_PREFIX)) {
                                Text("📷 ছবি", maxLines = 1, style = MaterialTheme.typography.bodySmall)
                            } else {
                                Text(thread.lastMessage.body, translate = false, maxLines = 1, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (thread.unreadCount > 0) {
                            Badge { Text(thread.unreadCount.toString()) }
                        }
                    }
                }
            }
            Text("নতুন মেসেজ শুরু করুন", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            val matches = people.filter {
                search.isBlank() || listOf(it.name, it.role, it.district, it.upazila)
                    .any { field -> field.contains(search.trim(), ignoreCase = true) }
            }.take(100)
            if (matches.isEmpty() && !loading) Text("কোনো ব্যবহারকারী পাওয়া যায়নি।")
            matches.forEach { person ->
                Card(onClick = {
                    selectedPerson = person
                    refreshThread(person)
                }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PersonAvatar(person)
                        Column(Modifier.weight(1f)) {
                            Text(person.name, translate = false, fontWeight = FontWeight.SemiBold)
                            Text(buildString {
                                append(when (person.role) { "worker" -> "কর্মী"; "employer" -> "কাজদাতা"; "admin" -> "অ্যাডমিন"; else -> "ব্যবহারকারী" })
                                if (person.district.isNotBlank()) append(" • ${person.district}")
                                if (person.upazila.isNotBlank()) append(", ${person.upazila}")
                            }, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                        }
                        Text("মেসেজ", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        } else {
            val person = selectedPerson!!
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { selectedPerson = null; refreshInbox() }) { Text("← ইনবক্স") }
                PersonAvatar(person)
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(person.name, translate = false, fontWeight = FontWeight.Bold)
                    Text("ব্যক্তিগত কথোপকথন", style = MaterialTheme.typography.labelSmall)
                }
                TextButton(onClick = { refreshThread(person) }) { Text("রিফ্রেশ") }
            }
            val thread = messages.filter {
                (it.senderId == userId && it.receiverId == person.id) ||
                    (it.senderId == person.id && it.receiverId == userId)
            }.sortedBy { it.createdAt }
            Column(Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 520.dp)
                .verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (thread.isEmpty()) {
                    Text("এখনো কোনো বার্তা নেই। প্রথম বার্তাটি পাঠান।",
                        modifier = Modifier.fillMaxWidth().padding(24.dp), color = Color.Gray)
                }
                thread.forEach { message ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement =
                        if (message.senderId == userId) Arrangement.End else Arrangement.Start) {
                        Column(Modifier.widthIn(max = 300.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (message.senderId == userId) Color(0xFFE4F0FF) else Color(0xFFF0F1F3))
                            .padding(horizontal = 13.dp, vertical = 9.dp)) {
                            if (message.body.startsWith(MessageRepository.IMAGE_MESSAGE_PREFIX)) {
                                AsyncImage(
                                    model = message.body.removePrefix(MessageRepository.IMAGE_MESSAGE_PREFIX),
                                    contentDescription = "চ্যাটে পাঠানো ছবি",
                                    modifier = Modifier.widthIn(max = 260.dp).heightIn(max = 280.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            } else Text(message.body, translate = false)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(message.createdAt.take(16).replace("T", " "),
                                    style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                                if (message.senderId == userId) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (message.readAt != null) "✓✓ দেখা হয়েছে" else "✓ পাঠানো হয়েছে",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (message.readAt != null) MaterialTheme.colorScheme.primary else Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = { imagePicker.launch("image/*") }, enabled = !loading) {
                    Text("📷", style = MaterialTheme.typography.titleLarge)
                }
                OutlinedTextField(draft, { draft = it.take(4000) }, Modifier.weight(1f),
                    placeholder = { Text("বার্তা লিখুন…") }, maxLines = 4)
                Button(enabled = draft.isNotBlank() && !loading, onClick = {
                    val text = draft
                    scope.launch {
                        loading = true
                        val result = MessageRepository.send(token, userId, person.id, text)
                        if (result.isSuccess) {
                            draft = ""
                            val refreshed = MessageRepository.thread(token, userId, person.id)
                            if (refreshed.isSuccess) {
                                messages = messages.filterNot {
                                    (it.senderId == userId && it.receiverId == person.id) ||
                                        (it.senderId == person.id && it.receiverId == userId)
                                } + refreshed.getOrNull().orEmpty()
                                MessageRepository.markRead(token, userId, person.id)
                                error = ""
                            } else error = refreshed.exceptionOrNull()?.message ?: "বার্তা পাঠানো হয়েছে, কিন্তু কথোপকথন রিফ্রেশ হয়নি।"
                        } else error = result.exceptionOrNull()?.message ?: "বার্তা পাঠানো যায়নি।"
                        loading = false
                    }
                }) { Text("পাঠান") }
            }
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun PersonAvatar(person: MessageRepository.Person) {
    if (person.avatarUrl.isNotBlank()) {
        AsyncImage(model = person.avatarUrl, contentDescription = "প্রোফাইল ছবি",
            modifier = Modifier.size(44.dp).clip(CircleShape), contentScale = ContentScale.Crop)
    } else {
        Surface(modifier = Modifier.size(44.dp), shape = CircleShape, color = Color(0xFFEAF2FF)) {
            Box(contentAlignment = Alignment.Center) { Text("👤") }
        }
    }
}
