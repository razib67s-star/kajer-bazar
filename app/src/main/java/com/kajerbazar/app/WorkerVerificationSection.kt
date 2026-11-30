package com.kajerbazar.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private data class WorkerVerificationRequest(
    val status: String,
    val details: String,
    val createdAt: String,
    val reviewerNote: String
)

private object WorkerVerificationRepository {
    private fun connection(path: String, token: String, method: String): HttpURLConnection {
        return (URL(BuildConfig.SUPABASE_URL.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept", "application/json")
        }
    }

    suspend fun latest(token: String, workerId: String): Result<WorkerVerificationRequest?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val id = URLEncoder.encode(workerId, "UTF-8")
                val conn = connection(
                    "/rest/v1/worker_verification_requests?select=status,details,created_at,reviewer_note&worker_id=eq.$id&order=created_at.desc&limit=1",
                    token,
                    "GET"
                )
                try {
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    if (code !in 200..299) error("যাচাইকরণের অবস্থা লোড হয়নি ($code): $body")
                    val rows = JSONArray(body)
                    if (rows.length() == 0) null else rows.getJSONObject(0).let { row ->
                        WorkerVerificationRequest(
                            status = row.optString("status", "pending"),
                            details = row.optString("details"),
                            createdAt = row.optString("created_at"),
                            reviewerNote = row.optString("reviewer_note")
                        )
                    }
                } finally {
                    conn.disconnect()
                }
            }
        }

    suspend fun submit(token: String, workerId: String, details: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val clean = details.trim()
                require(clean.length in 20..1500) { "অনুগ্রহ করে ২০ থেকে ১৫০০ অক্ষরের মধ্যে তথ্য লিখুন।" }
                val conn = connection("/rest/v1/worker_verification_requests", token, "POST")
                try {
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "application/json")
                    conn.setRequestProperty("Prefer", "return=minimal")
                    val body = JSONObject()
                        .put("worker_id", workerId)
                        .put("details", clean)
                    conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    if (code !in 200..299) error("যাচাইকরণের আবেদন জমা হয়নি ($code): $response")
                } finally {
                    conn.disconnect()
                }
            }
        }
}

@Composable
fun WorkerVerificationSection(token: String?, workerId: String?, onLogin: () -> Unit) {
    val scope = rememberCoroutineScope()
    var latest by remember(workerId) { mutableStateOf<WorkerVerificationRequest?>(null) }
    var details by remember(workerId) { mutableStateOf("") }
    var loading by remember(workerId) { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var loadError by remember { mutableStateOf("") }

    suspend fun refresh() {
        val auth = token
        val uid = workerId
        if (auth.isNullOrBlank() || uid.isNullOrBlank()) return
        loading = true
        val result = WorkerVerificationRepository.latest(auth, uid)
        latest = result.getOrNull()
        loadError = if (result.isFailure) result.exceptionOrNull()?.message ?: "যাচাইকরণের অবস্থা লোড হয়নি।" else ""
        loading = false
    }

    LaunchedEffect(token, workerId) { refresh() }

    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("কর্মী যাচাইকরণ", style = MaterialTheme.typography.titleLarge)
            Text(
                "যাচাইকরণের আবেদন করলে কাজদাতা আপনার কর্মী প্রোফাইলের তথ্য পর্যালোচনা করতে পারবেন। OTP, পাসওয়ার্ড বা জাতীয় পরিচয়পত্র নম্বর এখানে লিখবেন না।",
                style = MaterialTheme.typography.bodySmall
            )
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (loadError.isNotBlank()) Text(loadError, color = MaterialTheme.colorScheme.error)
            latest?.let { request ->
                val statusText = when (request.status) {
                    "approved" -> "যাচাইকৃত · আবেদন অনুমোদিত"
                    "rejected" -> "আবেদন অনুমোদিত হয়নি"
                    else -> "আবেদন পর্যালোচনার অপেক্ষায়"
                }
                Text(statusText, style = MaterialTheme.typography.titleMedium,
                    color = if (request.status == "approved") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                if (request.createdAt.isNotBlank()) {
                    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("আবেদনের তারিখ:")
                        Text(request.createdAt.take(10), translate = false)
                    }
                }
                if (request.reviewerNote.isNotBlank()) {
                    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("পর্যালোচকের মন্তব্য:")
                        Text(request.reviewerNote, translate = false)
                    }
                }
                if (request.status == "pending") {
                    Text("নতুন আবেদন পাঠানোর প্রয়োজন নেই। অ্যাডমিনের সিদ্ধান্তের জন্য অপেক্ষা করুন।",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            if (latest?.status != "approved" && latest?.status != "pending") {
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(1500) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("আপনার কাজের পরিচিতি ও যাচাইয়ের তথ্য") },
                    supportingText = { Text("${details.length}/1500") },
                    minLines = 4
                )
                if (token.isNullOrBlank() || workerId.isNullOrBlank()) {
                    Button(onClick = onLogin, modifier = Modifier.fillMaxWidth()) { Text("লগইন করুন") }
                } else {
                    Button(
                        enabled = !submitting && details.trim().length in 20..1500,
                        onClick = {
                            val auth = token
                            val uid = workerId
                            if (auth == null || uid == null) onLogin() else scope.launch {
                                submitting = true
                                message = ""
                                val result = WorkerVerificationRepository.submit(auth, uid, details)
                                if (result.isSuccess) {
                                    details = ""
                                    message = "যাচাইকরণের আবেদন জমা হয়েছে।"
                                    refresh()
                                } else {
                                    message = result.exceptionOrNull()?.message ?: "আবেদন জমা হয়নি।"
                                }
                                submitting = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (submitting) "জমা হচ্ছে…" else "যাচাইকরণের আবেদন পাঠান") }
                }
            }
            if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
        }
    }
}
