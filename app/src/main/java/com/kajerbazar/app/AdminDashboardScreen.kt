package com.kajerbazar.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun AdminDashboardScreen(
    profile: MarketplaceRepository.Profile,
    pendingJobs: Int,
    pendingEmployers: Int,
    onEditProfile: () -> Unit,
    onManageUsers: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(shape = RoundedCornerShape(22.dp), elevation = CardDefaults.cardElevation(3.dp)) {
            Column {
                Box(
                    Modifier.fillMaxWidth().height(150.dp).background(
                        Brush.linearGradient(listOf(Color(0xFF102F55), Color(0xFF176B83), Color(0xFF37A58C)))
                    ).padding(18.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = Color.White)
                            Text("কাজের বাজার প্রশাসন", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Text("ADMIN CONTROL CENTER", color = Color.White.copy(alpha = .82f), style = MaterialTheme.typography.labelSmall)
                    }
                }
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.size(86.dp).clip(CircleShape).background(Color(0xFFE7EEF7)).padding(3.dp)) {
                            if (profile.avatarUrl.isNotBlank()) {
                                AsyncImage(profile.avatarUrl, contentDescription = "অ্যাডমিন প্রোফাইল ছবি",
                                    modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                            } else {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("র", color = Color(0xFF174B78), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(profile.fullName.ifBlank { "রাজিব হাসান" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Surface(color = Color(0xFFE4F2EA), shape = RoundedCornerShape(50)) {
                                Text("প্রধান অ্যাডমিন • যাচাইকৃত ভূমিকা", modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    color = Color(0xFF17633C), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            }
                            Text("কাজের বাজারের প্রতিষ্ঠাতা ও প্রশাসক", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (profile.district.isNotBlank() || profile.upazila.isNotBlank()) {
                        Text(listOf(profile.upazila, profile.district).filter { it.isNotBlank() }.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = onEditProfile, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("অ্যাডমিন পরিচিতি সম্পাদনা")
                    }
                }
            }
        }

        Text("প্রশাসনিক সারসংক্ষেপ", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminSummaryCard("অপেক্ষমাণ কাজ", pendingJobs.toString(), Icons.Default.BusinessCenter, Modifier.weight(1f))
            AdminSummaryCard("কাজদাতা আবেদন", pendingEmployers.toString(), Icons.Default.Assignment, Modifier.weight(1f))
        }
        Text("অ্যাডমিন টুলস", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        AdminActionCard("ব্যবহারকারী পরিচালনা", "সদস্যদের তথ্য ও অ্যাকাউন্টের অবস্থা দেখুন", Icons.Default.Group, onManageUsers)
        AdminActionCard("কাজ ও নিয়োগদাতা পর্যালোচনা", "অপেক্ষমাণ কাজ এবং আবেদন হালনাগাদ করুন", Icons.Default.Refresh, onRefresh)
        AdminActionCard("অ্যাপ সেটিংস", "ঘোষণা, সহায়তা ও পরিচালনাসংক্রান্ত সেটিংস", Icons.Default.Settings, onOpenSettings)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .55f))) {
            Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("নিরাপত্তা", fontWeight = FontWeight.Bold)
                    Text("অ্যাডমিন সুবিধা শুধু সার্ভারে admin ভূমিকা পাওয়া অ্যাকাউন্টে দেখানো হবে। OTP দিয়ে নতুন নিবন্ধন করলেই কেউ অ্যাডমিন হতে পারবে না।",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Text("অ্যাডমিন সহায়তা ও রিপোর্ট ব্যবস্থাপনা", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("অভিযোগ, যাচাইকরণ ও কনটেন্ট রিপোর্টের বিস্তারিত ব্যবস্থাপনা বিদ্যমান অ্যাডমিন পর্যালোচনা অংশে রাখা হয়েছে।",
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun AdminSummaryCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminActionCard(title: String, detail: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}
