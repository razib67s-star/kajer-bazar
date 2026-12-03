package com.kajerbazar.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun ProductMarketplaceScreen(
    token: String?,
    userId: String?,
    onLogin: () -> Unit,
    onOpenSeller: (String) -> Unit = {},
    onMessageSeller: (String) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    var products by remember { mutableStateOf<List<MarketplaceProductRepository.Product>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var showForm by remember { mutableStateOf(false) }
    var selectedProduct by remember { mutableStateOf<MarketplaceProductRepository.Product?>(null) }
    var editingProductId by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("অন্যান্য") }
    var price by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var upazila by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var productSearch by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("সব") }
    var showOnlyMyProducts by remember { mutableStateOf(false) }
    var productSort by remember { mutableStateOf("নতুন") }
    var districtFilter by remember { mutableStateOf("") }
    var productImagePath by remember { mutableStateOf("") }
    var editingImageUrl by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    val appContext = LocalContext.current
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            val auth = token
            val seller = userId
            if (auth.isNullOrBlank() || seller.isNullOrBlank()) onLogin()
            else scope.launch {
                saving = true
                val mime = appContext.contentResolver.getType(uri).orEmpty()
                val ext = when (mime.lowercase()) { "image/png" -> "png"; "image/webp" -> "webp"; "image/jpeg", "image/jpg" -> "jpg"; else -> "" }
                val uploaded = runCatching {
                    require(ext.isNotBlank()) { "JPG, PNG অথবা WebP ছবি নির্বাচন করুন।" }
                    val bytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("ছবি পড়া যায়নি।")
                    }
                    MarketplaceProductRepository.uploadProductImage(auth, seller, bytes, mime, ext).getOrThrow()
                }
                saving = false
                if (uploaded.isSuccess) {
                    productImagePath = uploaded.getOrThrow()
                    status = "ছবি আপলোড হয়েছে। এখন বিজ্ঞাপন প্রকাশ করুন।"
                } else {
                    productImagePath = ""
                    status = uploaded.exceptionOrNull()?.message ?: "ছবি আপলোড ব্যর্থ।"
                }
            }
        }
    }

    fun refresh() {
        scope.launch {
            loading = true
            val result = MarketplaceProductRepository.list(token, userId)
            if (result.isSuccess) {
                products = result.getOrThrow()
                status = "বাংলাদেশের প্রকাশিত পণ্য"
            } else {
                status = result.exceptionOrNull()?.message ?: "পণ্য লোড হয়নি।"
            }
            loading = false
        }
    }

    LaunchedEffect(token, userId) { refresh() }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text("কেনাবেচার বাজার", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("পণ্য দেখুন, নিজের পণ্য বিক্রির জন্য প্রকাশ করুন", style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = { refresh() }, enabled = !loading) { Text("রিফ্রেশ") }
        }

        Button(
            onClick = { if (token.isNullOrBlank() || userId.isNullOrBlank()) onLogin() else showForm = !showForm },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (showForm) "ফর্ম বন্ধ করুন" else "＋ পণ্য বিক্রির বিজ্ঞাপন দিন") }

        if (showForm) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("নতুন পণ্য প্রকাশ", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = { imagePicker.launch("image/*") }, enabled = !saving, modifier = Modifier.fillMaxWidth()) { Text(if (selectedImageUri != null || editingImageUrl.isNotBlank()) "নতুন ছবি নির্বাচন করুন" else "＋ পণ্যের ছবি যোগ করুন (ঐচ্ছিক)") }
                    if (selectedImageUri != null) {
                        AsyncImage(model = selectedImageUri, contentDescription = "নতুন নির্বাচিত পণ্যের ছবি", modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp).clip(RoundedCornerShape(12.dp)))
                    } else if (editingImageUrl.isNotBlank()) {
                        AsyncImage(model = editingImageUrl, contentDescription = "বর্তমান পণ্যের ছবি", modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp).clip(RoundedCornerShape(12.dp)))
                        Text("এটি বর্তমান ছবি। নতুন ছবি নির্বাচন করলে এটি বদলে যাবে।", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(title, { title = it.take(100) }, modifier = Modifier.fillMaxWidth(),
                        label = { Text("পণ্যের নাম") }, singleLine = true)
                    OutlinedTextField(description, { description = it.take(2000) }, modifier = Modifier.fillMaxWidth(),
                        label = { Text("বিস্তারিত বিবরণ") }, minLines = 3)
                    OutlinedTextField(category, { category = it.take(60) }, modifier = Modifier.fillMaxWidth(),
                        label = { Text("বিভাগ") }, singleLine = true)
                    OutlinedTextField(price, { price = it.filter(Char::isDigit).take(9) }, modifier = Modifier.fillMaxWidth(),
                        label = { Text("দাম (টাকা)") }, singleLine = true)
                    OutlinedTextField(district, { district = it.take(80) }, modifier = Modifier.fillMaxWidth(),
                        label = { Text("জেলা") }, singleLine = true)
                    OutlinedTextField(upazila, { upazila = it.take(80) }, modifier = Modifier.fillMaxWidth(),
                        label = { Text("উপজেলা") }, singleLine = true)
                    Button(
                        onClick = {
                            val auth = token
                            val uid = userId
                            if (auth.isNullOrBlank() || uid.isNullOrBlank()) onLogin()
                            else scope.launch {
                                saving = true
                                val amount = price.toLongOrNull()
                                val result = if (amount == null) Result.failure(IllegalArgumentException("সঠিক দাম লিখুন।"))
                                    else editingProductId?.let { productId ->
                                        MarketplaceProductRepository.update(auth, uid, productId, title, description, category, amount, district, upazila, productImagePath.takeIf { it.isNotBlank() })
                                    } ?: MarketplaceProductRepository.create(auth, uid, title, description, category, amount, district, upazila, productImagePath)
                                saving = false
                                if (result.isSuccess) {
                                    title = ""; description = ""; price = ""; district = ""; upazila = ""; productImagePath = ""; selectedImageUri = null
                                    showForm = false
                                    status = "আপনার পণ্যের বিজ্ঞাপন প্রকাশ হয়েছে।"
                                    refresh()
                                } else status = result.exceptionOrNull()?.message ?: "পণ্য প্রকাশ হয়নি।"
                            }
                        },
                        enabled = !saving && title.trim().length >= 2 && price.isNotBlank() && district.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (saving) "সংরক্ষণ হচ্ছে…" else if (editingProductId != null) "পরিবর্তন সংরক্ষণ করুন" else "বিজ্ঞাপন প্রকাশ করুন") }
                }
            }
        }

        OutlinedTextField(
            value = productSearch,
            onValueChange = { productSearch = it.take(100) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("পণ্যের নাম বা বিবরণ দিয়ে খুঁজুন") }
        )
        OutlinedTextField(
            value = districtFilter,
            onValueChange = { districtFilter = it.take(80) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("জেলা দিয়ে বাছাই করুন") }
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = showOnlyMyProducts,
                onClick = { showOnlyMyProducts = !showOnlyMyProducts },
                label = { Text("আমার পণ্য") }
            )
            val categories = listOf("সব") + products.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
            categories.forEach { item ->
                FilterChip(selected = selectedCategory == item, onClick = { selectedCategory = item },
                    label = { Text(item) })
            }
        }
        if (status.isNotBlank()) {
            Text(status, style = MaterialTheme.typography.labelSmall,
                color = if (status.contains("হয়নি") || status.contains("ব্যর্থ")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            if (products.isNotEmpty() && !loading) TextButton(onClick = { refresh() }) { Text("আবার চেষ্টা করুন") }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        val filteredProducts = products.filter { product ->
            (!showOnlyMyProducts || (!userId.isNullOrBlank() && product.sellerId == userId)) &&
                (selectedCategory == "সব" || product.category == selectedCategory) &&
                (districtFilter.isBlank() || product.district.contains(districtFilter.trim(), ignoreCase = true) ||
                    product.upazila.contains(districtFilter.trim(), ignoreCase = true)) &&
                (productSearch.isBlank() || listOf(product.title, product.description, product.category,
                    product.sellerName, product.district, product.upazila)
                    .any { it.contains(productSearch.trim(), ignoreCase = true) })
        }

        Text("পণ্য সাজান", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("নতুন", "দাম কম", "দাম বেশি").forEach { option ->
                FilterChip(
                    selected = productSort == option,
                    onClick = { productSort = option },
                    label = { Text(option) }
                )
            }
        }
        val sortedProducts = when (productSort) {
            "দাম কম" -> filteredProducts.sortedBy { it.pricePaisa }
            "দাম বেশি" -> filteredProducts.sortedByDescending { it.pricePaisa }
            else -> filteredProducts.sortedByDescending { it.createdAt }
        }
        if (!loading && sortedProducts.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(22.dp)) {
                    Text(
                        if (products.isEmpty()) "এখনো কোনো পণ্য প্রকাশ করা হয়নি।"
                        else "আপনার খোঁজ বা বাছাইয়ের সঙ্গে মেলে এমন পণ্য পাওয়া যায়নি।",
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        if (products.isEmpty()) "প্রথম বিক্রেতা হিসেবে আপনার পণ্য প্রকাশ করতে পারেন।"
                        else "অন্য শব্দ, বিভাগ বা জেলা দিয়ে আবার খুঁজুন।",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (productSearch.isNotBlank() || districtFilter.isNotBlank() || selectedCategory != "সব") {
                        TextButton(onClick = {
                            productSearch = ""
                            districtFilter = ""
                            selectedCategory = "সব"
                            showOnlyMyProducts = false
                        }) { Text("সব পণ্য দেখুন") }
                    }
                }
            }
        }
        sortedProducts.forEach { product ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    if (product.imageUrl.isNotBlank()) AsyncImage(model = product.imageUrl, contentDescription = product.title, modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp).clip(RoundedCornerShape(12.dp)))
                    Text(product.title, translate = false, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (product.description.isNotBlank()) Text(product.description, translate = false)
                    Text(product.category, translate = false, style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary)
                    Text("৳${product.pricePaisa / 100}", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("📍 ${product.district}${if (product.upazila.isNotBlank()) ", ${product.upazila}" else ""}",
                        style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("বিক্রেতা: ${product.sellerName}", translate = true, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { onOpenSeller(product.sellerId) }) { Text("প্রোফাইল দেখুন") }
                    }
                    if (product.sellerId == userId) {
                        Text(
                            when (product.status) {
                                "sold" -> "অবস্থা: বিক্রি হয়েছে"
                                "hidden" -> "অবস্থা: লুকানো"
                                else -> "অবস্থা: বিক্রির জন্য প্রকাশিত"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                enabled = !saving && product.status != "sold",
                                onClick = {
                                    val auth = token
                                    val owner = userId
                                    if (auth.isNullOrBlank() || owner.isNullOrBlank()) onLogin()
                                    else scope.launch {
                                        saving = true
                                        val result = MarketplaceProductRepository.updateStatus(auth, owner, product.id, "sold")
                                        saving = false
                                        status = if (result.isSuccess) "পণ্যটি বিক্রি হয়েছে হিসেবে চিহ্নিত করা হয়েছে।" else result.exceptionOrNull()?.message ?: "অবস্থা পরিবর্তন হয়নি।"
                                        if (result.isSuccess) refresh()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("বিক্রি হয়েছে") }
                            OutlinedButton(
                                enabled = !saving && product.status != "hidden",
                                onClick = {
                                    val auth = token
                                    val owner = userId
                                    val target = if (product.status == "hidden") "published" else "hidden"
                                    if (auth.isNullOrBlank() || owner.isNullOrBlank()) onLogin()
                                    else scope.launch {
                                        saving = true
                                        val result = MarketplaceProductRepository.updateStatus(auth, owner, product.id, target)
                                        saving = false
                                        status = if (result.isSuccess) {
                                            if (target == "hidden") "পণ্যটি বাজার থেকে লুকানো হয়েছে।" else "পণ্যটি আবার প্রকাশ করা হয়েছে।"
                                        } else result.exceptionOrNull()?.message ?: "অবস্থা পরিবর্তন হয়নি।"
                                        if (result.isSuccess) refresh()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text(if (product.status == "hidden") "আবার প্রকাশ" else "লুকান") }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { selectedProduct = product }, modifier = Modifier.weight(1f)) {
                            Text("বিস্তারিত দেখুন")
                        }
                        Button(
                            onClick = {
                                if (token.isNullOrBlank() || userId.isNullOrBlank()) onLogin()
                                else if (product.sellerId != userId) onMessageSeller(product.sellerId)
                                else status = "এটি আপনার নিজের প্রকাশিত পণ্য।"
                            },
                            enabled = product.sellerId != userId,
                            modifier = Modifier.weight(1f)
                        ) { Text(if (product.sellerId == userId) "আপনার পণ্য" else "মেসেজ করুন") }
                    }
                }
            }
        }
    }
    selectedProduct?.let { product ->
        AlertDialog(
            onDismissRequest = { selectedProduct = null },
            title = { Text(product.title, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (product.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = product.imageUrl,
                            contentDescription = product.title,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Text("৳${product.pricePaisa / 100}", style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text("বিভাগ: ${product.category}")
                    Text("অবস্থান: ${product.district}${if (product.upazila.isNotBlank()) ", ${product.upazila}" else ""}")
                    Text("বিক্রেতা: ${product.sellerName}", fontWeight = FontWeight.SemiBold)
                    if (product.description.isNotBlank()) Text(product.description)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    selectedProduct = null
                    onOpenSeller(product.sellerId)
                }) { Text("বিক্রেতার প্রোফাইল") }
            },
            dismissButton = {
                Row {
                    if (product.sellerId == userId) {
                        TextButton(onClick = {
                            editingProductId = product.id
                            title = product.title
                            editingImageUrl = product.imageUrl
                            description = product.description
                            category = product.category
                            price = (product.pricePaisa / 100).toString()
                            district = product.district
                            upazila = product.upazila
                            selectedImageUri = null
                            productImagePath = ""
                            selectedProduct = null
                            showForm = true
                        }) { Text("সম্পাদনা") }
                        TextButton(onClick = { showDeleteConfirm = true }) { Text("মুছুন", color = MaterialTheme.colorScheme.error) }
                    }
                    if (product.sellerId != userId) {
                        TextButton(onClick = {
                            selectedProduct = null
                            if (token.isNullOrBlank() || userId.isNullOrBlank()) onLogin()
                            else onMessageSeller(product.sellerId)
                        }) { Text("মেসেজ করুন") }
                    }
                    TextButton(onClick = { selectedProduct = null }) { Text("বন্ধ") }
                }
            }
        )
    }
    if (showDeleteConfirm) {
        val product = selectedProduct
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("পণ্য মুছে ফেলবেন?") },
            text = { Text("“${product?.title.orEmpty()}” বিজ্ঞাপনটি বাজার থেকে সরিয়ে দেওয়া হবে। এই কাজটি আর ফিরিয়ে নেওয়া যাবে না।") },
            confirmButton = {
                TextButton(enabled = !saving, onClick = {
                    val auth = token
                    val owner = userId
                    if (auth.isNullOrBlank() || owner.isNullOrBlank() || product == null) onLogin()
                    else scope.launch {
                        saving = true
                        val result = MarketplaceProductRepository.delete(auth, owner, product.id)
                        saving = false
                        showDeleteConfirm = false
                        selectedProduct = null
                        status = if (result.isSuccess) "আপনার পণ্য মুছে ফেলা হয়েছে।" else result.exceptionOrNull()?.message ?: "পণ্য মুছে ফেলা যায়নি।"
                        if (result.isSuccess) refresh()
                    }
                }) { Text(if (saving) "মুছে ফেলা হচ্ছে…" else "হ্যাঁ, মুছুন", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(enabled = !saving, onClick = { showDeleteConfirm = false }) { Text("বাতিল") } }
        )
    }
}
