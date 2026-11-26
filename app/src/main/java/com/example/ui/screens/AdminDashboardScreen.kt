package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.ActivityLog
import com.example.data.model.AdminSecurity
import com.example.data.model.Channel
import com.example.data.model.PublicAppConfig
import com.example.data.model.QuotaRequest
import com.example.data.model.QuotaRequestStatus
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.data.model.Video
import com.example.data.model.VideoStatus
import com.example.ui.components.StatusPill
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.UtvCrimson
import com.example.ui.theme.UtvCyan
import com.example.ui.theme.UtvEmerald
import com.example.ui.theme.UtvGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    adminEmail: String,
    adminSecurity: AdminSecurity?,
    unlocked: Boolean,
    publicConfig: PublicAppConfig,
    websiteHtml: String,
    videosState: UiState<List<Video>>,
    channels: List<Channel>,
    users: List<UserAccount>,
    quotaRequests: List<QuotaRequest>,
    activityLogs: List<ActivityLog>,
    onBack: () -> Unit,
    onSetupOrUnlockAdmin: (email: String, mobile: String, pin: String) -> Unit,
    onSetVideoStatus: (String, VideoStatus) -> Unit,
    onDeleteVideo: (String) -> Unit,
    onSetChannelVerified: (String, Boolean) -> Unit,
    onSetChannelBlocked: (String, Boolean) -> Unit,
    onSetChannelQuota: (String, Long) -> Unit,
    onResolveQuotaRequest: (QuotaRequest, Boolean, Long, String) -> Unit,
    onSavePublicConfig: (PublicAppConfig) -> Unit,
    onSeedSamples: () -> Unit
) {
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
    ) {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = UtvCrimson)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ইউ টিভি এডমিন কন্ট্রোল", fontWeight = FontWeight.Bold)
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "ফিরে যান")
                }
            }
        )

        if (!unlocked) {
            AdminSecurityGateScreen(
                defaultEmail = adminEmail,
                existingSecurity = adminSecurity,
                onSubmit = onSetupOrUnlockAdmin
            )
            return@Column
        }

        var selectedTab by remember { mutableIntStateOf(0) }
        val tabs = listOf("ভিডিও", "চ্যানেল ও কোটা", "অনুরোধ", "হিস্টরি", "সেটিংস ও আপডেট")

        PrimaryScrollableTabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title) }
                )
            }
        }

        when (selectedTab) {
            0 -> AdminVideosTab(
                videosState = videosState,
                onSetStatus = onSetVideoStatus,
                onDelete = onDeleteVideo,
                onSeedSamples = onSeedSamples
            )

            1 -> AdminChannelsTab(
                channels = channels,
                users = users,
                onSetVerified = onSetChannelVerified,
                onSetBlocked = onSetChannelBlocked,
                onSetQuota = onSetChannelQuota
            )

            2 -> AdminQuotaRequestsTab(
                requests = quotaRequests,
                onResolve = onResolveQuotaRequest
            )

            3 -> AdminHistoryTab(logs = activityLogs, users = users)

            4 -> AdminSettingsAndUpdateTab(
                publicConfig = publicConfig,
                websiteHtml = websiteHtml,
                onSaveConfig = onSavePublicConfig,
                onUpdateAdminLock = onSetupOrUnlockAdmin
            )
        }
    }
}

@Composable
private fun AdminSecurityGateScreen(
    defaultEmail: String,
    existingSecurity: AdminSecurity?,
    onSubmit: (String, String, String) -> Unit
) {
    var email by remember { mutableStateOf(existingSecurity?.adminEmail ?: defaultEmail) }
    var mobile by remember { mutableStateOf(existingSecurity?.adminMobile ?: "") }
    var pin by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (existingSecurity == null) "প্রথমবার এডমিন একাউন্ট সেটআপ" else "এডমিন লক আনলক করুন",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (existingSecurity == null) {
                        "আপনার ইমেইল আইডি, কন্টাক্ট মোবাইল নাম্বার (যা ভিডিও আপলোডের অনুমতির জন্য অ্যাপে দেখাবে) এবং এডমিন পাসওয়ার্ড সেট করুন।"
                    } else {
                        "নিরাপত্তার জন্য আপনার এডমিন ইমেইল, মোবাইল নাম্বার ও পাসওয়ার্ড দিয়ে প্রবেশ করুন।"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("এডমিন ইমেইল আইডি") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it },
                    label = { Text("এডমিন মোবাইল নাম্বার") },
                    placeholder = { Text("+880 17XX-XXXXXX") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it },
                    label = { Text("এডমিন পাসওয়ার্ড / পিন (কমপক্ষে ৪ অক্ষর)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_pin_input")
                )

                Button(
                    onClick = { onSubmit(email, mobile, pin) },
                    enabled = email.isNotBlank() && mobile.trim().length >= 4 && pin.trim().length >= 4,
                    colors = ButtonDefaults.buttonColors(containerColor = UtvCrimson),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("admin_unlock_button")
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (existingSecurity == null) "এডমিন প্যানেল সেটআপ ও চালু করুন" else "আনলক করুন")
                }
            }
        }
    }
}

@Composable
private fun AdminVideosTab(
    videosState: UiState<List<Video>>,
    onSetStatus: (String, VideoStatus) -> Unit,
    onDelete: (String) -> Unit,
    onSeedSamples: () -> Unit
) {
    when (videosState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = UtvCrimson)
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(videosState.message, color = MaterialTheme.colorScheme.error)
        }
        is UiState.Success -> {
            val videos = videosState.data
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedButton(
                        onClick = onSeedSamples,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = UtvGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("নমুনা ডেমো ভিডিও ও লাইভ স্ট্রিম যোগ করুন")
                    }
                }
                items(videos, key = { "adm_vid_${it.id}" }) { video ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(video.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${video.channelName} • ${video.category} • ${video.viewCount} ভিউ",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(status = video.parsedStatus)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onSetStatus(video.id, VideoStatus.PUBLISHED) },
                                    colors = ButtonDefaults.buttonColors(containerColor = UtvEmerald),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("প্রকাশ করুন", color = Color.Black)
                                }
                                Button(
                                    onClick = { onSetStatus(video.id, VideoStatus.BLOCKED) },
                                    colors = ButtonDefaults.buttonColors(containerColor = UtvCrimson),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ব্লক করুন", color = Color.White)
                                }
                                IconButton(onClick = { onDelete(video.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminChannelsTab(
    channels: List<Channel>,
    users: List<UserAccount>,
    onSetVerified: (String, Boolean) -> Unit,
    onSetBlocked: (String, Boolean) -> Unit,
    onSetQuota: (String, Long) -> Unit
) {
    val userMap = remember(users) { users.associateBy { it.userId } }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "মোট কাস্টমার: ${users.size} • মোট চ্যানেল: ${channels.size}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(channels, key = { "adm_ch_${it.id}" }) { ch ->
            val ownerEmail = userMap[ch.ownerId]?.email ?: ""
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(ch.channelName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (ch.verified) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    VerifiedBadge(size = 16.dp)
                                }
                            }
                            Text(
                                text = "${ch.handle} • $ownerEmail",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (ch.blocked) {
                            Surface(color = UtvCrimson.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                                Text("ব্লকড", color = UtvCrimson, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }

                    // Quota Control Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "ভিডিও সীমা: ${ch.uploadedCount} / ${ch.uploadQuota} টি",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (ch.uploadQuota > 0) onSetQuota(ch.id, ch.uploadQuota - 1) }
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "কোটা কমান")
                            }
                            IconButton(
                                onClick = { onSetQuota(ch.id, ch.uploadQuota + 1) }
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "কোটা বাড়ান (+১)")
                            }
                            OutlinedButton(onClick = { onSetQuota(ch.id, ch.uploadQuota + 5) }) {
                                Text("+৫")
                            }
                        }
                    }

                    // Verify / Block Buttons
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSetVerified(ch.id, !ch.verified) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (ch.verified) MaterialTheme.colorScheme.surfaceContainerHigh else UtvCyan
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (ch.verified) "ভেরিফাই সরান" else "ভেরিফাই সাকসেস",
                                color = if (ch.verified) MaterialTheme.colorScheme.onSurface else Color.Black
                            )
                        }
                        Button(
                            onClick = { onSetBlocked(ch.id, !ch.blocked) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (ch.blocked) UtvEmerald else UtvCrimson
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (ch.blocked) "আনব্লক করুন" else "চ্যানেল ব্লক",
                                color = if (ch.blocked) Color.Black else Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminQuotaRequestsTab(
    requests: List<QuotaRequest>,
    onResolve: (QuotaRequest, Boolean, Long, String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (requests.isEmpty()) {
            item {
                Text("কোনো আপলোড অনুমতির অনুরোধ নেই।", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(requests, key = { "adm_req_${it.id}" }) { req ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(req.channelName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(req.parsedStatus.labelBn, color = UtvGold, style = MaterialTheme.typography.labelMedium)
                    }
                    Text("${req.userEmail} • ফোন: ${req.contactPhone}", style = MaterialTheme.typography.bodySmall)
                    Text("চাহিদা: +${req.requestedVideos} ভিডিও • কারণ: ${req.reason}", style = MaterialTheme.typography.bodyMedium)
                    if (req.status == QuotaRequestStatus.PENDING.name) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onResolve(req, true, req.requestedVideos, "এডমিন অনুমোদিত") },
                                colors = ButtonDefaults.buttonColors(containerColor = UtvEmerald),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("অনুমতি দিন (+${req.requestedVideos})", color = Color.Black)
                            }
                            OutlinedButton(
                                onClick = { onResolve(req, false, 0L, "এখন অনুমোদিত নয়") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("বাতিল")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminHistoryTab(
    logs: List<ActivityLog>,
    users: List<UserAccount>
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "নিবন্ধিত কাস্টমার (${users.size}) ও সমস্ত হিস্টরি (${logs.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        items(logs, key = { "log_${it.id}" }) { log ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = UtvCyan)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${log.action}: ${log.targetTitle}", style = MaterialTheme.typography.titleSmall)
                        Text(log.userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSettingsAndUpdateTab(
    publicConfig: PublicAppConfig,
    websiteHtml: String,
    onSaveConfig: (PublicAppConfig) -> Unit,
    onUpdateAdminLock: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showWebsitePreview by remember { mutableStateOf(false) }

    if (showWebsitePreview) {
        WebsitePreviewDialog(
            publicConfig = publicConfig,
            websiteHtml = websiteHtml,
            onDismiss = { showWebsitePreview = false }
        )
    }

    var adminMobile by remember(publicConfig) { mutableStateOf(publicConfig.adminMobile) }
    var autoApprove by remember(publicConfig) { mutableStateOf(publicConfig.autoApproveVideos) }
    var versionName by remember(publicConfig) { mutableStateOf(publicConfig.latestVersionName) }
    var versionCode by remember(publicConfig) { mutableStateOf(publicConfig.latestVersionCode.toString()) }
    var updateMsg by remember(publicConfig) { mutableStateOf(publicConfig.updateMessage) }
    var websiteUrl by remember(publicConfig) { mutableStateOf(publicConfig.websiteUrl) }
    var apkUrl by remember(publicConfig) { mutableStateOf(publicConfig.downloadApkUrl) }

    var newPin by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Settings, contentDescription = null, tint = UtvCrimson)
            Spacer(modifier = Modifier.width(8.dp))
            Text("অ্যাপ কন্ট্রোল ও রিমোট আপডেট সেটিংস", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        OutlinedTextField(
            value = adminMobile,
            onValueChange = { adminMobile = it },
            label = { Text("এডমিন কন্টাক্ট মোবাইল নাম্বার (ইউজাররা দেখবে)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("স্বয়ংক্রিয় ভিডিও প্রকাশ (Auto-Publish)", style = MaterialTheme.typography.titleSmall)
                Text("বন্ধ থাকলে সব নতুন ভিডিও এডমিন অনুমোদনের অপেক্ষায় থাকবে", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = autoApprove, onCheckedChange = { autoApprove = it })
        }

        OutlinedTextField(
            value = versionName,
            onValueChange = { versionName = it },
            label = { Text("লেটেস্ট অ্যাপ ভার্সন (যেমন: 1.1.0)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = versionCode,
            onValueChange = { versionCode = it.filter { c -> c.isDigit() } },
            label = { Text("ভার্সন কোড (১-এর বেশি হলে আপডেট ব্যানার দেখাবে)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = updateMsg,
            onValueChange = { updateMsg = it },
            label = { Text("আপডেট নোটিশ মেসেজ") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = websiteUrl,
            onValueChange = { websiteUrl = it },
            label = { Text("ইউ টিভি অফিশিয়াল ওয়েবসাইট URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = apkUrl,
            onValueChange = { apkUrl = it },
            label = { Text("অ্যাপ ডাউনলোড APK / Play লিংক") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                onSaveConfig(
                    publicConfig.copy(
                        adminMobile = adminMobile,
                        autoApproveVideos = autoApprove,
                        latestVersionName = versionName,
                        latestVersionCode = versionCode.toLongOrNull() ?: 1L,
                        updateMessage = updateMsg,
                        websiteUrl = websiteUrl,
                        downloadApkUrl = apkUrl
                    )
                )
            },
            colors = ButtonDefaults.buttonColors(containerColor = UtvCrimson),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("কনফিগারেশন ও আপডেট সেভ করুন", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text("এডমিন পাসওয়ার্ড / মোবাইল পরিবর্তন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = newPin,
            onValueChange = { newPin = it },
            label = { Text("নতুন এডমিন পিন / পাসওয়ার্ড") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedButton(
            onClick = {
                onUpdateAdminLock(publicConfig.adminEmail, adminMobile, newPin)
                newPin = ""
            },
            enabled = newPin.trim().length >= 4 && adminMobile.trim().length >= 4,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("এডমিন পাসওয়ার্ড আপডেট করুন")
        }

        Spacer(modifier = Modifier.height(6.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Language, contentDescription = null, tint = UtvCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("কাস্টমার ডাউনলোড ওয়েবসাইট ও লিংক", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "উপরে আপনার APK ডাউনলোড লিংক ও মোবাইল নাম্বার সেভ করে কাস্টমারদের সাথে ওয়েবসাইট লিংক শেয়ার করুন অথবা index.html কপি করে হোস্ট করুন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { showWebsitePreview = true },
                    colors = ButtonDefaults.buttonColors(containerColor = UtvCyan, contentColor = Color.Black),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Preview, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ওয়েবসাইট প্রিভিউ দেখুন", fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val inviteText = "ইউ টিভি (U TV) অ্যাপ ডাউনলোড করুন, নিজের চ্যানেল খুলুন (১ম ভিডিও ফ্রি) এবং পরবর্তী ভিডিওর অনুমতির জন্য মেসেজ করুন (${publicConfig.adminMobile}): ${publicConfig.websiteUrl}"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, inviteText)
                            }
                            context.startActivity(Intent.createChooser(intent, "ডাউনলোড ওয়েবসাইট লিংক শেয়ার করুন"))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("লিংক শেয়ার")
                    }
                    OutlinedButton(
                        onClick = { clipboard.setText(AnnotatedString(websiteHtml)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("HTML কপি")
                    }
                }
            }
        }
    }
}
