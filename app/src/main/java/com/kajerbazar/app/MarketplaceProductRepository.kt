package com.kajerbazar.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object MarketplaceProductRepository {
    data class Product(
        val id: String, val sellerId: String, val title: String, val description: String,
        val category: String, val pricePaisa: Long, val district: String, val upazila: String,
        val status: String, val createdAt: String, val sellerName: String, val imageUrl: String
    )

    private fun enc(value: String) = URLEncoder.encode(value, "UTF-8")

    private fun request(path: String, token: String?, method: String = "GET", body: JSONObject? = null): Pair<Int, String> {
        val conn = (URL(BuildConfig.SUPABASE_URL.trimEnd('/') + path).openConnection() as HttpURLConnection)
        try {
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            conn.requestMethod = method
            conn.setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            if (!token.isNullOrBlank()) conn.setRequestProperty("Authorization", "Bearer $token")
            conn.setRequestProperty("Accept", "application/json")
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("Prefer", "return=minimal")
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            return status to (stream?.bufferedReader()?.use { it.readText() }.orEmpty())
        } finally { conn.disconnect() }
    }

    suspend fun list(token: String?, sellerId: String? = null): Result<List<Product>> = withContext(Dispatchers.IO) {
        runCatching {
            val ownerFilter = if (sellerId.isNullOrBlank()) "" else "&seller_id=eq.${enc(sellerId)}"
            val visibilityFilter = if (sellerId.isNullOrBlank()) {
                "&status=eq.published"
            } else {
                "&or=(status.eq.published,seller_id.eq.${enc(sellerId)})"
            }
            val (status, body) = request(
                "/rest/v1/marketplace_products?select=id,seller_id,title,description,category,price_paisa,district,upazila,image_path,status,created_at&order=created_at.desc&limit=100$visibilityFilter$ownerFilter",
                token
            )
            if (status !in 200..299) error("পণ্য লোড হয়নি ($status): $body")
            val rows = JSONArray(body)
            val sellerIds = (0 until rows.length()).map { rows.getJSONObject(it).optString("seller_id") }.distinct()
            val names = if (sellerIds.isEmpty()) emptyMap() else {
                val filter = sellerIds.joinToString(",") { it }
                val (profileStatus, profileBody) = request(
                    "/rest/v1/profiles?select=id,full_name&id=in.($filter)", token
                )
                if (profileStatus !in 200..299) emptyMap() else {
                    val profiles = JSONArray(profileBody)
                    (0 until profiles.length()).associate {
                        val row = profiles.getJSONObject(it)
                        row.optString("id") to row.optString("full_name", "বিক্রেতা")
                    }
                }
            }
            (0 until rows.length()).map { i ->
                val row = rows.getJSONObject(i)
                val seller = row.optString("seller_id")
                Product(
                    row.optString("id"), seller, row.optString("title"), row.optString("description"),
                    row.optString("category"), row.optLong("price_paisa"), row.optString("district"),
                    row.optString("upazila"), row.optString("status"), row.optString("created_at"),
                    names[seller].orEmpty().ifBlank { "বিক্রেতা" },
                    row.optString("image_path").takeIf { it.isNotBlank() }?.let { path ->
                        if (path.startsWith("http")) path else BuildConfig.SUPABASE_URL.trimEnd('/') + "/storage/v1/object/public/marketplace-products/$path"
                    }.orEmpty()
                )
            }
        }
    }

    suspend fun uploadProductImage(
        token: String, sellerId: String, bytes: ByteArray, mimeType: String, extension: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(bytes.isNotEmpty() && bytes.size <= 5 * 1024 * 1024) { "ছবির আকার ৫ MB-এর মধ্যে হতে হবে।" }
            require(mimeType in setOf("image/jpeg", "image/png", "image/webp")) { "শুধু JPG, PNG অথবা WebP ছবি ব্যবহার করুন।" }
            val filePath = "${sellerId}/${System.currentTimeMillis()}.${extension}"
            val path = "/storage/v1/object/marketplace-products/${filePath}"
            val conn = (URL(BuildConfig.SUPABASE_URL.trimEnd('/') + path).openConnection() as HttpURLConnection)
            try {
                conn.requestMethod = "POST"
                conn.connectTimeout = 20000
                conn.readTimeout = 20000
                conn.doOutput = true
                conn.setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                conn.setRequestProperty("Authorization", "Bearer ${token}")
                conn.setRequestProperty("Content-Type", mimeType)
                conn.setRequestProperty("x-upsert", "false")
                conn.outputStream.use { it.write(bytes) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) error("পণ্যের ছবি আপলোড হয়নি (${code}): ${response}")
                filePath
            } finally { conn.disconnect() }
        }
    }

    suspend fun update(
        token: String, sellerId: String, productId: String, title: String, description: String,
        category: String, priceTaka: Long, district: String, upazila: String, imagePath: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTitle = title.trim()
            require(cleanTitle.length in 2..100) { "পণ্যের নাম ২ থেকে ১০০ অক্ষরের মধ্যে লিখুন।" }
            require(priceTaka >= 0 && priceTaka <= 100000000) { "সঠিক দাম লিখুন।" }
            require(district.trim().isNotEmpty()) { "জেলার নাম লিখুন।" }
            val json = JSONObject()
                .put("title", cleanTitle)
                .put("description", description.trim().take(2000))
                .put("category", category.trim().ifBlank { "অন্যান্য" })
                .put("price_paisa", priceTaka * 100)
                .put("district", district.trim().take(80))
                .put("upazila", upazila.trim().take(80))
            if (!imagePath.isNullOrBlank()) json.put("image_path", imagePath)
            val path = "/rest/v1/marketplace_products?id=eq.${enc(productId)}&seller_id=eq.${enc(sellerId)}"
            val (status, body) = request(path, token, "PATCH", json)
            if (status !in 200..299) error("পণ্যের তথ্য আপডেট হয়নি ($status): $body")
        }
    }

    suspend fun updateStatus(
        token: String, sellerId: String, productId: String, newStatus: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(newStatus in setOf("published", "sold", "hidden")) { "অবৈধ পণ্যের অবস্থা।" }
            val json = JSONObject().put("status", newStatus)
            val path = "/rest/v1/marketplace_products?id=eq.${enc(productId)}&seller_id=eq.${enc(sellerId)}"
            val (status, body) = request(path, token, "PATCH", json)
            if (status !in 200..299) error("পণ্যের অবস্থা পরিবর্তন হয়নি ($status): $body")
        }
    }

    suspend fun delete(token: String, sellerId: String, productId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val path = "/rest/v1/marketplace_products?id=eq.${enc(productId)}&seller_id=eq.${enc(sellerId)}"
            val (status, body) = request(path, token, "DELETE")
            if (status !in 200..299) error("পণ্য মুছে ফেলা যায়নি ($status): $body")
        }
    }

    suspend fun create(
        token: String, sellerId: String, title: String, description: String,
        category: String, priceTaka: Long, district: String, upazila: String, imagePath: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTitle = title.trim()
            require(cleanTitle.length in 2..100) { "পণ্যের নাম ২ থেকে ১০০ অক্ষরের মধ্যে লিখুন।" }
            require(priceTaka >= 0 && priceTaka <= 100000000) { "সঠিক দাম লিখুন।" }
            require(district.trim().isNotEmpty()) { "জেলার নাম লিখুন।" }
            val json = JSONObject()
                .put("seller_id", sellerId)
                .put("title", cleanTitle)
                .put("description", description.trim().take(2000))
                .put("category", category.trim().ifBlank { "অন্যান্য" })
                .put("price_paisa", priceTaka * 100)
                .put("district", district.trim().take(80))
                .put("upazila", upazila.trim().take(80))
                .put("image_path", imagePath)
            val (status, body) = request("/rest/v1/marketplace_products", token, "POST", json)
            if (status !in 200..299) error("পণ্য প্রকাশ হয়নি ($status): $body")
        }
    }
}
