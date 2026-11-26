package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.ThumbUpOffAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Channel
import com.example.data.model.Comment
import com.example.data.model.OfflineDownloadItem
import com.example.data.model.Video
import com.example.data.model.VideoStatus
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.Media3VideoPlayer
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatCountBn
import com.example.ui.theme.UtvCrimson
import com.example.ui.theme.UtvEmerald

@Composable
fun VideoPlayerScreen(
    video: Video,
    channel: Channel?,
    comments: List<Comment>,
    isLiked: Boolean,
    isSubscribed: Boolean,
    isSavedWatchLater: Boolean,
    offlineItem: OfflineDownloadItem?,
    downloadPercent: Int?,
    isOwner: Boolean,
    onBack: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onToggleWatchLater: () -> Unit,
    onDownloadOffline: () -> Unit,
    onDeleteOffline: () -> Unit,
    onPostComment: (String, Boolean) -> Unit,
    onEndLiveStream: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var showDescription by remember { mutableStateOf(false) }
    var commentInput by remember { mutableStateOf("") }
    val isLive = video.status == VideoStatus.LIVE.name || video.liveStream

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
    ) {
        // 16:9 Media3 Video Player Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black)
        ) {
            Media3VideoPlayer(
                mediaUrl = video.videoUrl,
                localOfflinePath = offlineItem?.localFilePath,
                autoPlay = true,
                modifier = Modifier.fillMaxSize()
            )

            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .testTag("player_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "ফিরে যান",
                    tint = Color.White
                )
            }

            if (isLive && video.status == VideoStatus.LIVE.name) {
                LivePulseBadge(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Video Title & Meta
            item {
                Column(modifier = Modifier.clickable { showDescription = !showDescription }) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${formatCountBn(video.viewCount)} বার দেখা হয়েছে • ${video.category} • ${if (offlineItem != null) "অফলাইনে সংরক্ষিত" else "ক্লাউড স্ট্রিম"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (showDescription && video.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = video.description,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // End Live CTA for broadcaster
            if (isOwner && video.status == VideoStatus.LIVE.name) {
                item {
                    Button(
                        onClick = onEndLiveStream,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.StopCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("লাইভ স্ট্রিম শেষ করুন")
                    }
                }
            }

            // Action Pills Row
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        ActionPill(
                            icon = if (isLiked) Icons.Rounded.ThumbUp else Icons.Rounded.ThumbUpOffAlt,
                            label = "লাইক (${formatCountBn(video.likeCount)})",
                            active = isLiked,
                            onClick = onToggleLike
                        )
                    }
                    item {
                        if (downloadPercent != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = CircleShape
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        progress = { downloadPercent / 100f },
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("$downloadPercent%", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        } else if (offlineItem != null) {
                            ActionPill(
                                icon = Icons.Rounded.CheckCircle,
                                label = "ডাউনলোড হয়েছে",
                                active = true,
                                activeColor = UtvEmerald,
                                onClick = onDeleteOffline
                            )
                        } else {
                            ActionPill(
                                icon = Icons.Rounded.DownloadForOffline,
                                label = "অফলাইন সেভ",
                                active = false,
                                onClick = onDownloadOffline
                            )
                        }
                    }
                    item {
                        ActionPill(
                            icon = if (isSavedWatchLater) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            label = if (isSavedWatchLater) "সেভড" else "পরে দেখুন",
                            active = isSavedWatchLater,
                            onClick = onToggleWatchLater
                        )
                    }
                    item {
                        ActionPill(
                            icon = Icons.Rounded.Share,
                            label = "শেয়ার",
                            active = false,
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "ইউ টিভিতে দেখুন: ${video.title}\n${video.videoUrl}")
                                }
                                context.startActivity(Intent.createChooser(intent, "ভিডিও শেয়ার করুন"))
                            }
                        )
                    }
                    if (offlineItem != null) {
                        item {
                            ActionPill(
                                icon = Icons.Rounded.DeleteOutline,
                                label = "অফলাইন মুছুন",
                                active = false,
                                onClick = onDeleteOffline
                            )
                        }
                    }
                }
            }

            // Channel Row + Subscribe
            item {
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
                        ChannelAvatar(name = video.channelName, size = 44.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = video.channelName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (video.channelVerified || channel?.verified == true) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    VerifiedBadge(size = 15.dp)
                                }
                            }
                            Text(
                                text = "${formatCountBn(channel?.subscriberCount ?: 0L)} সাবস্ক্রাইবার",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!isOwner) {
                            Button(
                                onClick = onToggleSubscribe,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSubscribed) MaterialTheme.colorScheme.surfaceContainerHigh else UtvCrimson
                                ),
                                shape = CircleShape,
                                modifier = Modifier.testTag("subscribe_button")
                            ) {
                                Text(
                                    text = if (isSubscribed) "সাবস্ক্রাইবড" else "সাবস্ক্রাইব",
                                    color = if (isSubscribed) MaterialTheme.colorScheme.onSurface else Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Comments / Live Chat Input
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    text = if (isLive) "লাইভ চ্যাট (${comments.size})" else "মন্তব্য (${comments.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = commentInput,
                        onValueChange = { commentInput = it },
                        placeholder = { Text(if (isLive) "লাইভ চ্যাটে লিখুন..." else "একটি মন্তব্য লিখুন...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (commentInput.isNotBlank()) {
                                onPostComment(commentInput, isLive)
                                commentInput = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(UtvCrimson)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "পাঠান",
                            tint = Color.White
                        )
                    }
                }
            }

            items(comments, key = { it.id }) { comment ->
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    ChannelAvatar(name = comment.authorName, size = 32.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = comment.authorName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (comment.authorVerified) {
                                Spacer(modifier = Modifier.width(4.dp))
                                VerifiedBadge(size = 12.dp)
                            }
                        }
                        Text(
                            text = comment.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color = UtvCrimson,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) activeColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
        shape = CircleShape,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) activeColor else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) activeColor else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
