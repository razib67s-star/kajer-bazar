package com.kajerbazar.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class OfficialBroadcastLink(
    val name: String,
    val detail: String,
    val url: String
)

@Composable
fun RadioTvSection() {
    val context = LocalContext.current
    var selectedType by remember { mutableStateOf("tv") }
    var openError by remember { mutableStateOf("") }

    val tvChannels = listOf(
        OfficialBroadcastLink("বাংলাদেশ টেলিভিশন (BTV)", "সরকারি টিভি সম্প্রচার", "https://btvlive.gov.bd/"),
        OfficialBroadcastLink("বিটিভি নিউজ", "সংবাদ ও সাম্প্রতিক অনুষ্ঠান", "https://btvlive.gov.bd/"),
        OfficialBroadcastLink("বিটিভি চট্টগ্রাম", "আঞ্চলিক অনুষ্ঠান", "https://btvlive.gov.bd/"),
        OfficialBroadcastLink("সংসদ টেলিভিশন", "সংসদীয় অধিবেশন ও কার্যক্রম", "https://btvlive.gov.bd/")
    )
    val radioStations = listOf(
        OfficialBroadcastLink("বাংলাদেশ বেতার", "সরকারি AM/FM অনলাইন সম্প্রচার", "https://betar.gov.bd/"),
        OfficialBroadcastLink("Radio Foorti 88.0 FM", "অফিশিয়াল ওয়েবসাইটে ২৪ ঘণ্টা লাইভ", "https://radiofoorti.fm/"),
        OfficialBroadcastLink("Radio Today 89.6 FM", "অফিশিয়াল ওয়েবসাইটে লাইভ সম্প্রচার", "https://radiotodaybd.fm/")
    )
    val channels = if (selectedType == "tv") tvChannels else radioStations

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("📻 রেডিও ও 📺 টিভি", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("ফ্রি অনলাইন রেডিও ও টিভি", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedType == "tv",
                    onClick = { selectedType = "tv"; openError = "" },
                    label = { Text("টিভি") }
                )
                FilterChip(
                    selected = selectedType == "radio",
                    onClick = { selectedType = "radio"; openError = "" },
                    label = { Text("রেডিও") }
                )
            }
            Text(
                if (selectedType == "tv") "লাইভ টিভি চ্যানেল" else "অনলাইন রেডিও স্টেশন",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            channels.forEach { channel ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(channel.name, fontWeight = FontWeight.SemiBold)
                        Text(channel.detail, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(
                            onClick = {
                                openError = ""
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(channel.url)))
                                }.onFailure {
                                    openError = "ওয়েবসাইট খোলা যায়নি। ইন্টারনেট সংযোগ পরীক্ষা করুন।"
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("অফিশিয়াল ওয়েবসাইট খুলুন")
                        }
                    }
                }
            }
            Text(
                "এই অ্যাপে কোনো সম্প্রচার কপি বা পুনঃপ্রচার করা হচ্ছে না; অফিসিয়াল সাইটে খুলবে।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (openError.isNotBlank()) {
                Text(openError, color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
