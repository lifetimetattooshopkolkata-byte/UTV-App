package com.example.ui.screens

import android.content.Intent
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Channel
import com.example.data.model.OfflineDownloadItem
import com.example.data.model.PublicAppConfig
import com.example.data.model.UserInteractionRef
import com.example.data.model.UtvCategories
import com.example.data.model.Video
import com.example.data.model.WatchHistoryItem
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.VideoFeedCard
import com.example.ui.components.formatCountBn
import com.example.ui.theme.UtvCrimson
import com.example.ui.theme.UtvCyan
import com.example.ui.theme.UtvEmerald

@Composable
fun ChannelsScreen(
    myChannel: Channel?,
    myVideos: List<Video>,
    allChannels: List<Channel>,
    subscriptions: List<UserInteractionRef>,
    offlineDownloads: List<OfflineDownloadItem>,
    userEmail: String,
    onCreateChannel: (String, String, String, String, Long) -> Unit,
    onUpdateChannel: (String, String, String, String, Long) -> Unit,
    onOpenVideo: (Video) -> Unit,
    onToggleSubscribe: (String, String) -> Unit
) {
    val subIds = remember(subscriptions) { subscriptions.map { it.targetId }.toSet() }
    val downloadedIds = remember(offlineDownloads) { offlineDownloads.map { it.videoId }.toSet() }
    var editingChannel by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // My Channel Card or Create Channel Wizard
        item {
            if (myChannel == null || editingChannel) {
                ChannelFormCard(
                    existing = if (editingChannel) myChannel else null,
                    userEmail = userEmail,
                    onCancel = if (editingChannel) ({ editingChannel = false }) else null,
                    onSubmit = { name, handle, desc, cat, style ->
                        if (editingChannel) {
                            onUpdateChannel(name, handle, desc, cat, style)
                            editingChannel = false
                        } else {
                            onCreateChannel(name, handle, desc, cat, style)
                        }
                    }
                )
            } else {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_channel_banner_1795681316066),
                                contentDescription = "চ্যানেল ব্যানার",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x99000000))))
                            )
                            IconButton(
                                onClick = { editingChannel = true },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "চ্যানেল এডিট", tint = Color.White)
                            }
                        }

                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ChannelAvatar(name = myChannel.channelName, size = 54.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = myChannel.channelName,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (myChannel.verified) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            VerifiedBadge(size = 18.dp)
                                        }
                                    }
                                    Text(
                                        text = "${myChannel.handle} • ${myChannel.category}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (myChannel.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = myChannel.description,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                StatMini("সাবস্ক্রাইবার", formatCountBn(myChannel.subscriberCount))
                                StatMini("মোট ভিউ", formatCountBn(myChannel.totalViews))
                                StatMini("আপলোড কোটা", "${myChannel.uploadedCount}/${myChannel.uploadQuota}")
                                StatMini(
                                    "স্ট্যাটাস",
                                    if (myChannel.verified) "ভেরিফাইড ✓" else if (myChannel.blocked) "ব্লকড" else "সাধারণ"
                                )
                            }
                        }
                    }
                }
            }
        }

        // My Videos List
        if (myVideos.isNotEmpty()) {
            item {
                Text(
                    text = "আমার আপলোড করা ভিডিও (${myVideos.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(myVideos, key = { "my_${it.id}" }) { video ->
                VideoFeedCard(
                    video = video,
                    isDownloaded = downloadedIds.contains(video.id),
                    showStatusChip = true,
                    onClick = { onOpenVideo(video) }
                )
            }
        }

        // Discover & Subscribed Channels
        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Subscriptions, contentDescription = null, tint = UtvCrimson)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "সকল ইউ টিভি চ্যানেল (${allChannels.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        items(allChannels, key = { "ch_${it.id}" }) { ch ->
            val isSub = subIds.contains(ch.id)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChannelAvatar(name = ch.channelName, size = 44.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = ch.channelName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (ch.verified) {
                                Spacer(modifier = Modifier.width(4.dp))
                                VerifiedBadge(size = 14.dp)
                            }
                        }
                        Text(
                            text = "${ch.handle} • ${formatCountBn(ch.subscriberCount)} সাবস্ক্রাইবার",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (ch.ownerId != myChannel?.ownerId) {
                        Button(
                            onClick = { onToggleSubscribe(ch.id, ch.channelName) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSub) MaterialTheme.colorScheme.surfaceContainerHigh else UtvCrimson
                            ),
                            shape = CircleShape
                        ) {
                            Text(
                                text = if (isSub) "সাবস্ক্রাইবড" else "সাবস্ক্রাইব",
                                color = if (isSub) MaterialTheme.colorScheme.onSurface else Color.White,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMini(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ChannelFormCard(
    existing: Channel?,
    userEmail: String,
    onCancel: (() -> Unit)?,
    onSubmit: (String, String, String, String, Long) -> Unit
) {
    var name by remember { mutableStateOf(existing?.channelName ?: "") }
    var handle by remember { mutableStateOf(existing?.handle ?: userEmail.substringBefore("@")) }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: UtvCategories.uploadCategories.first()) }
    val bannerStyle by remember { mutableLongStateOf(existing?.bannerStyle ?: 0L) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (existing == null) "নতুন ইউ টিভি চ্যানেল খুলুন" else "চ্যানেল প্রোফাইল এডিট করুন",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "ইমেইল: $userEmail",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("চ্যানেলের নাম *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("channel_name_input")
            )
            OutlinedTextField(
                value = handle,
                onValueChange = { handle = it },
                label = { Text("চ্যানেল হ্যান্ডেল (@handle) *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = desc,
                onValueChange = { desc = it },
                label = { Text("চ্যানেলের বিবরণ") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(UtvCategories.uploadCategories) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (onCancel != null) {
                    OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                        Text("বাতিল")
                    }
                }
                Button(
                    onClick = { onSubmit(name, handle, desc, category, bannerStyle) },
                    enabled = name.trim().length >= 2 && handle.trim().length >= 2,
                    colors = ButtonDefaults.buttonColors(containerColor = UtvCrimson),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_channel_button")
                ) {
                    Text(if (existing == null) "চ্যানেল খুলুন" else "সেভ করুন")
                }
            }
        }
    }
}

@Composable
fun LibraryScreen(
    userEmail: String,
    userName: String,
    isAdmin: Boolean,
    darkMode: Boolean,
    offlineDownloads: List<OfflineDownloadItem>,
    watchHistory: List<WatchHistoryItem>,
    watchLater: List<UserInteractionRef>,
    allVideos: List<Video>,
    publicConfig: PublicAppConfig,
    websiteHtml: String,
    onToggleDarkMode: (Boolean) -> Unit,
    onPlayOfflineItem: (OfflineDownloadItem) -> Unit,
    onDeleteOfflineItem: (String) -> Unit,
    onOpenVideoById: (String) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedSection by remember { mutableIntStateOf(0) }
    var showWebsitePreview by remember { mutableStateOf(false) }

    if (showWebsitePreview) {
        WebsitePreviewDialog(
            publicConfig = publicConfig,
            websiteHtml = websiteHtml,
            onDismiss = { showWebsitePreview = false }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Profile + Dark Mode + Admin Entry
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ChannelAvatar(name = userName, size = 48.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(userName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = onSignOut) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "সাইন আউট")
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (darkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                contentDescription = null,
                                tint = UtvCrimson
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("ডার্ক মোড থিম", style = MaterialTheme.typography.titleSmall)
                        }
                        Switch(
                            checked = darkMode,
                            onCheckedChange = onToggleDarkMode,
                            modifier = Modifier.testTag("dark_mode_switch")
                        )
                    }

                    if (isAdmin) {
                        Button(
                            onClick = onOpenAdminPanel,
                            colors = ButtonDefaults.buttonColors(containerColor = UtvCrimson),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_admin_panel_button")
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("এডমিন কন্ট্রোল প্যানেল খুলুন", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Section Filter Pills: Offline / History / Watch Later
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedSection == 0,
                    onClick = { selectedSection = 0 },
                    label = { Text("অফলাইন (${offlineDownloads.size})") },
                    leadingIcon = { Icon(Icons.Rounded.DownloadDone, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = selectedSection == 1,
                    onClick = { selectedSection = 1 },
                    label = { Text("হিস্টরি (${watchHistory.size})") },
                    leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = selectedSection == 2,
                    onClick = { selectedSection = 2 },
                    label = { Text("পরে দেখুন (${watchLater.size})") },
                    leadingIcon = { Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
        }

        when (selectedSection) {
            0 -> {
                if (offlineDownloads.isEmpty()) {
                    item {
                        EmptySectionBanner("কোনো অফলাইন ভিডিও ডাউনলোড করা নেই। যেকোনো ভিডিও থেকে 'অফলাইন সেভ' চাপুন।")
                    }
                } else {
                    items(offlineDownloads, key = { "off_${it.videoId}" }) { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.clickable { onPlayOfflineItem(item) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(UtvEmerald.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "চালান", tint = UtvEmerald)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val mb = String.format("%.1f MB", item.fileSizeBytes / (1024.0 * 1024.0))
                                    Text("${item.channelName} • $mb • অফলাইন প্রস্তুত", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onDeleteOfflineItem(item.videoId) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন")
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (watchHistory.isEmpty()) {
                    item { EmptySectionBanner("আপনার দেখার ইতিহাস এখনও খালি।") }
                } else {
                    items(watchHistory, key = { "hist_${it.id}" }) { h ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.clickable { onOpenVideoById(h.videoId) }
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = UtvCyan)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(h.videoTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(h.channelName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                if (watchLater.isEmpty()) {
                    item { EmptySectionBanner("'পরে দেখুন' তালিকায় কোনো ভিডিও সেভ করা নেই।") }
                } else {
                    items(watchLater, key = { "wl_${it.targetId}" }) { ref ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.clickable { onOpenVideoById(ref.targetId) }
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = UtvCrimson)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(ref.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // Shareable Download Website & SEO Landing Page Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = UtvCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ইউ টিভি ডাউনলোড ওয়েবসাইট ও শেয়ারিং", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "এই ওয়েবসাইট লিংক শেয়ার করলে কাস্টমাররা অ্যাপ ডাউনলোড করতে পারবে, নিজের চ্যানেল খুলে ১ম ভিডিও ফ্রি আপলোড করতে পারবে এবং পরবর্তী ভিডিওর জন্য এডমিনের নাম্বারে মেসেজ করতে পারবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "ওয়েবসাইট / ডাউনলোড লিংক: ${publicConfig.websiteUrl}",
                        style = MaterialTheme.typography.labelMedium,
                        color = UtvCyan,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Button(
                        onClick = { showWebsitePreview = true },
                        colors = ButtonDefaults.buttonColors(containerColor = UtvCyan, contentColor = Color.Black),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preview_website_button")
                    ) {
                        Icon(Icons.Rounded.Preview, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ওয়েবসাইট লাইভ প্রিভিউ দেখুন", fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val inviteText = buildString {
                                    appendLine("ইউ টিভি (U TV) অ্যাপ ডাউনলোড করুন!")
                                    appendLine("নিজের চ্যানেল খুলুন, ১ম ভিডিও ফ্রি আপলোড করুন এবং পরবর্তী ভিডিওর অনুমতির জন্য এডমিনকে মেসেজ করুন (${publicConfig.adminMobile})।")
                                    appendLine("ডাউনলোড ও ওয়েবসাইট লিংক: ${publicConfig.websiteUrl}")
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "ইউ টিভি (U TV) অ্যাপ ডাউনলোড লিংক")
                                    putExtra(Intent.EXTRA_TEXT, inviteText)
                                }
                                context.startActivity(Intent.createChooser(intent, "ওয়েবসাইট লিংক শেয়ার করুন"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_website_link_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("লিংক শেয়ার")
                        }
                        Button(
                            onClick = { clipboard.setText(AnnotatedString(websiteHtml)) },
                            colors = ButtonDefaults.buttonColors(containerColor = UtvCrimson),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("copy_website_html_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("HTML কপি")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "ইউ টিভি (U TV) ওয়েবসাইট index.html")
                                putExtra(Intent.EXTRA_TEXT, websiteHtml)
                            }
                            context.startActivity(Intent.createChooser(intent, "ওয়েবসাইট HTML শেয়ার করুন"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("ওয়েবসাইট HTML ফাইল কোড শেয়ার করুন")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebsitePreviewDialog(
    publicConfig: PublicAppConfig,
    websiteHtml: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("ইউ টিভি ওয়েবসাইট প্রিভিউ", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "বন্ধ করুন")
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                val inviteText = "ইউ টিভি (U TV) অ্যাপ ডাউনলোড করুন ও চ্যানেল খুলুন: ${publicConfig.websiteUrl}"
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, inviteText)
                                }
                                context.startActivity(Intent.createChooser(intent, "ওয়েবসাইট শেয়ার করুন"))
                            }
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "লিংক শেয়ার")
                        }
                    }
                )
            }
        ) { innerPadding ->
            androidx.compose.ui.viewinterop.AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = false
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        loadDataWithBaseURL(publicConfig.websiteUrl, websiteHtml, "text/html", "UTF-8", null)
                    }
                },
                update = { webView ->
                    webView.loadDataWithBaseURL(publicConfig.websiteUrl, websiteHtml, "text/html", "UTF-8", null)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        }
    }
}

@Composable
private fun EmptySectionBanner(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}
