package com.adritaenterprise.ledger

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val SHOP_NAME = "আদ্রিতা এন্টারপ্রাইজ"
private const val OWNER_NAME = "রাজিব হাসান"
private const val SHOP_PHONE = "+8801712386967"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (FirebaseApp.getApps(this).isEmpty() &&
            BuildConfig.FIREBASE_API_KEY.isNotBlank() &&
            BuildConfig.FIREBASE_APP_ID.isNotBlank() &&
            BuildConfig.FIREBASE_PROJECT_ID.isNotBlank()
        ) {
            val options = FirebaseOptions.Builder()
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                .build()
            FirebaseApp.initializeApp(this, options)
        }
        setContent { MaterialTheme { AdritaLedgerApp() } }
    }
}

private data class PendingEntry(
    val ref: DocumentReference,
    val customerName: String,
    val type: String,
    val amount: Long
)

@Composable
private fun AdritaLedgerApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val configured = remember(context) { FirebaseApp.getApps(context).isNotEmpty() }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("") }
    var profileStatus by remember { mutableStateOf<String?>(null) }
    var balance by remember { mutableLongStateOf(0L) }
    var isAdmin by remember { mutableStateOf(false) }
    var showAdminLogin by remember { mutableStateOf(false) }
    var adminEmail by remember { mutableStateOf("") }
    var adminPassword by remember { mutableStateOf("") }
    var customerList by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var pendingEntries by remember { mutableStateOf<List<PendingEntry>>(emptyList()) }
    var entryAmount by remember { mutableStateOf("") }
    var depositAmount by remember { mutableStateOf("") }
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val auth = remember(configured) { if (configured) FirebaseAuth.getInstance() else null }
    val db = remember(configured) { if (configured) FirebaseFirestore.getInstance() else null }
    val uid = auth?.currentUser?.uid

    suspend fun loadCustomerData() {
        val currentUid = auth?.currentUser?.uid ?: return
        val profile = db!!.collection("customers").document(currentUid).get().await()
        profileStatus = profile.getString("status")
        customerName = profile.getString("name") ?: customerName
        val amount = db.collection("customers").document(currentUid)
            .collection("private").document("balance").get().await().getLong("amount") ?: 0L
        balance = amount
    }

    suspend fun refreshAdmin() {
        val customers = db!!.collection("customers").get().await()
        customerList = customers.documents.filter { it.getString("status") == "pending" }.map {
            it.id to (it.getString("name") ?: "নাম নেই")
        }
        val allPending = mutableListOf<PendingEntry>()
        for (customer in customers.documents) {
            val entries = db.collection("customers").document(customer.id)
                .collection("entries").whereEqualTo("status", "pending").get().await()
            entries.documents.forEach { doc ->
                allPending += PendingEntry(
                    doc.reference,
                    customer.getString("name") ?: "নাম নেই",
                    doc.getString("type") ?: "credit",
                    doc.getLong("amount") ?: 0L
                )
            }
        }
        pendingEntries = allPending
    }

    LaunchedEffect(configured) {
        if (configured) {
            try {
                busy = true
                if (auth!!.currentUser == null) auth.signInAnonymously().await()
                isAdmin = db!!.collection("adminUsers").document(auth.currentUser!!.uid).get().await().exists()
                if (isAdmin) refreshAdmin() else loadCustomerData()
            } catch (e: Exception) {
                message = "সংযোগ করা যায়নি: ${e.localizedMessage ?: "আবার চেষ্টা করুন"}"
            } finally { busy = false }
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(SHOP_NAME, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("কাস্টমারের বাকি হিসাব", style = MaterialTheme.typography.titleMedium)
            if (configured && !isAdmin) {
                TextButton(onClick = { showAdminLogin = !showAdminLogin }) {
                    Text(if (showAdminLogin) "কাস্টমার স্ক্রিনে ফিরুন" else "অ্যাডমিন লগইন")
                }
            }
            if (!configured) {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("নতুন Firebase সংযোগ এখনো সেট করা হয়নি", fontWeight = FontWeight.Bold)
                        Text("Adrita Enterprise-এর নিজস্ব Firebase project-এর তথ্য যোগ হলে অ্যাপটি সংযুক্ত হবে। এখনো কোনো গ্রাহকের হিসাব সংরক্ষণ হচ্ছে না।")
                    }
                }
            } else if (busy) {
                CircularProgressIndicator()
                Text("তথ্য আনা হচ্ছে…")
            } else if (showAdminLogin && !isAdmin) {
                Text("অ্যাডমিন লগইন", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = adminEmail, onValueChange = { adminEmail = it }, label = { Text("অ্যাডমিন ইমেইল") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = adminPassword, onValueChange = { adminPassword = it },
                    label = { Text("পাসওয়ার্ড") }, modifier = Modifier.fillMaxWidth(),
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()
                )
                Button(onClick = {
                    scope.launch {
                        try {
                            busy = true
                            val result = auth!!.signInWithEmailAndPassword(adminEmail.trim(), adminPassword).await()
                            val adminRecord = db!!.collection("adminUsers").document(result.user!!.uid).get().await()
                            if (adminRecord.exists()) {
                                isAdmin = true
                                showAdminLogin = false
                                refreshAdmin()
                                message = "অ্যাডমিন হিসেবে প্রবেশ সফল"
                            } else {
                                auth.signOut()
                                val guest = auth.signInAnonymously().await().user!!
                                profileStatus = null
                                loadCustomerData()
                                message = "এই অ্যাকাউন্টে অ্যাডমিন অনুমতি নেই"
                            }
                        } catch (e: Exception) {
                            message = "লগইন হয়নি: ${e.localizedMessage}"
                        } finally { busy = false }
                    }
                }, enabled = !busy && adminEmail.isNotBlank() && adminPassword.isNotBlank()) { Text("লগইন") }
                Text("অ্যাডমিনের ইমেইল অ্যাকাউন্ট Firebase-এ তৈরি এবং admin অনুমতি নিরাপদভাবে সেট করা থাকতে হবে।")
            } else if (isAdmin) {
                Text("অ্যাডমিন প্যানেল", style = MaterialTheme.typography.titleLarge)
                Button(onClick = {
                    scope.launch {
                        try { refreshing = true; refreshAdmin(); message = "তথ্য হালনাগাদ হয়েছে" }
                        catch (e: Exception) { message = "তথ্য আনা যায়নি: ${e.localizedMessage}" }
                        finally { refreshing = false }
                    }
                }, enabled = !refreshing) { Text(if (refreshing) "অপেক্ষা করুন…" else "তালিকা হালনাগাদ") }
                Text("কাস্টমার তালিকা", fontWeight = FontWeight.Bold)
                customerList.forEach { (customerUid, name) ->
                    Card {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(name, modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                scope.launch {
                                    try {
                                        db!!.collection("customers").document(customerUid)
                                            .update("status", "approved", "approvedAt", FieldValue.serverTimestamp()).await()
                                        message = "$name অনুমোদিত হয়েছে"
                                        refreshAdmin()
                                    } catch (e: Exception) { message = "অনুমোদন হয়নি: ${e.localizedMessage}" }
                                }
                            }) { Text("অনুমোদন") }
                        }
                    }
                }
                Text("অনুমোদনের অপেক্ষায় থাকা লেনদেন", fontWeight = FontWeight.Bold)
                if (pendingEntries.isEmpty()) Text("কোনো অপেক্ষমাণ লেনদেন নেই")
                pendingEntries.forEach { item ->
                    Card {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(item.customerName, fontWeight = FontWeight.Bold)
                            Text("${if (item.type == "credit") "বাকি কেনাকাটা" else "টাকা জমা"}: ৳${item.amount}")
                            Button(onClick = {
                                scope.launch {
                                    try {
                                        val customerRef = item.ref.parent.parent!!
                                        val balanceRef = customerRef.collection("private").document("balance")
                                        db!!.runTransaction { tx ->
                                            val current = tx.get(balanceRef).getLong("amount") ?: 0L
                                            val delta = if (item.type == "credit") item.amount else -item.amount
                                            tx.set(balanceRef, mapOf("amount" to current + delta, "updatedAt" to FieldValue.serverTimestamp()))
                                            tx.update(item.ref, mapOf(
                                                "status" to "approved",
                                                "approvedAt" to FieldValue.serverTimestamp(),
                                                "approvedBy" to auth!!.currentUser!!.uid
                                            ))
                                        }.await()
                                        message = "লেনদেন অনুমোদিত হয়েছে"
                                        refreshAdmin()
                                    } catch (e: Exception) { message = "অনুমোদন হয়নি: ${e.localizedMessage}" }
                                }
                            }) { Text("অনুমোদন করুন") }
                        }
                    }
                }
            } else if (profileStatus == null) {
                Text("আপনার নাম লিখে নিবন্ধনের অনুরোধ পাঠান")
                OutlinedTextField(value = customerName, onValueChange = { customerName = it }, label = { Text("আপনার নাম") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    scope.launch {
                        try {
                            if (customerName.isBlank()) { message = "নাম লিখুন"; return@launch }
                            busy = true
                            val currentUid = auth!!.currentUser!!.uid
                            db!!.collection("customers").document(currentUid).set(mapOf(
                                "name" to customerName.trim(),
                                "status" to "pending",
                                "createdAt" to FieldValue.serverTimestamp()
                            )).await()
                            profileStatus = "pending"
                            message = "নিবন্ধনের অনুরোধ পাঠানো হয়েছে"
                        } catch (e: Exception) { message = "অনুরোধ পাঠানো যায়নি: ${e.localizedMessage}" }
                        finally { busy = false }
                    }
                }, enabled = !busy) { Text("নিবন্ধনের অনুরোধ পাঠান") }
            } else if (profileStatus == "pending") {
                Text("আপনার নিবন্ধন দোকান কর্তৃপক্ষের অনুমোদনের অপেক্ষায় আছে। অনুমোদনের পর হিসাব দেখা যাবে।")
            } else {
                Text("স্বাগতম, $customerName")
                Card {
                    Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("আপনার বর্তমান মোট বাকি", style = MaterialTheme.typography.titleMedium)
                        Text("৳$balance", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                    }
                }
                Text("নতুন বাকি কেনাকাটা জমা দিন", fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = entryAmount, onValueChange = { entryAmount = it.filter(Char::isDigit) },
                    label = { Text("টাকার পরিমাণ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = {
                    scope.launch {
                        val amount = entryAmount.toLongOrNull()
                        if (amount == null || amount <= 0) { message = "সঠিক টাকার পরিমাণ লিখুন"; return@launch }
                        try {
                            db!!.collection("customers").document(uid!!).collection("entries").add(mapOf(
                                "type" to "credit", "amount" to amount, "status" to "pending",
                                "createdAt" to FieldValue.serverTimestamp(), "createdBy" to uid
                            )).await()
                            entryAmount = ""
                            message = "বাকি কেনাকাটার অনুরোধ পাঠানো হয়েছে; অনুমোদনের পর হিসাব বদলাবে"
                        } catch (e: Exception) { message = "পাঠানো যায়নি: ${e.localizedMessage}" }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("বাকি জমা দিন") }
                Text("টাকা জমা দেওয়ার তথ্য পাঠান", fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = depositAmount, onValueChange = { depositAmount = it.filter(Char::isDigit) },
                    label = { Text("জমার পরিমাণ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = {
                    scope.launch {
                        val amount = depositAmount.toLongOrNull()
                        if (amount == null || amount <= 0) { message = "সঠিক টাকার পরিমাণ লিখুন"; return@launch }
                        try {
                            db!!.collection("customers").document(uid!!).collection("entries").add(mapOf(
                                "type" to "deposit", "amount" to amount, "status" to "pending",
                                "createdAt" to FieldValue.serverTimestamp(), "createdBy" to uid
                            )).await()
                            depositAmount = ""
                            message = "জমার অনুরোধ পাঠানো হয়েছে; অনুমোদনের পর হিসাব কমবে"
                        } catch (e: Exception) { message = "পাঠানো যায়নি: ${e.localizedMessage}" }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("জমার অনুরোধ পাঠান") }
                OutlinedButton(onClick = {
                    scope.launch { try { loadCustomerData(); message = "হিসাব হালনাগাদ হয়েছে" } catch (e: Exception) { message = "হালনাগাদ হয়নি" } }
                }, modifier = Modifier.fillMaxWidth()) { Text("বর্তমান বাকি হালনাগাদ") }
            }
            if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
            HorizontalDivider()
            Text("যোগাযোগ", fontWeight = FontWeight.Bold)
            Text(SHOP_NAME)
            Text("মালিক: $OWNER_NAME")
            Text("ফোন: $SHOP_PHONE")
            Text("কাস্টমাররা শুধু নিজের বর্তমান বাকি দেখতে পারবেন। জমা বা বাকি অনুমোদনের আগে মোট হিসাব বদলাবে না।")
        }
    }
}
