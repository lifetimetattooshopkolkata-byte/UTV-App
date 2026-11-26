package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Video
import com.example.data.model.VideoStatus
import com.example.ui.theme.UtvCoral
import com.example.ui.theme.UtvCrimson
import com.example.ui.theme.UtvCyan
import com.example.ui.theme.UtvEmerald
import com.example.ui.theme.UtvGold
import com.example.ui.theme.UtvVerifiedBlue
import java.io.File

@Composable
fun UtvBrandLogo(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        // Distinct custom geometric U TV shield + play mark (not YouTube's rectangle)
        Canvas(modifier = Modifier.size(34.dp)) {
            val w = size.width
            val h = size.height
            drawRoundRect(
                brush = Brush.linearGradient(listOf(UtvCrimson, UtvCoral)),
                cornerRadius = CornerRadius(w * 0.30f, w * 0.30f)
            )
            // Subtle broadcast arc
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = w * 0.38f,
                center = Offset(w * 0.5f, h * 0.5f)
            )
            // Play triangle inside
            val playPath = Path().apply {
                moveTo(w * 0.39f, h * 0.28f)
                lineTo(w * 0.72f, h * 0.50f)
                lineTo(w * 0.39f, h * 0.72f)
                close()
            }
            drawPath(playPath, color = Color.White)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "ইউ টিভি",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "TV",
                    style = MaterialTheme.typography.labelSmall,
                    color = UtvCrimson,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun VerifiedBadge(
    modifier: Modifier = Modifier,
    size: Dp = 15.dp,
    tint: Color = UtvVerifiedBlue
) {
    Icon(
        imageVector = Icons.Rounded.Verified,
        contentDescription = "ভেরিফাইড চ্যানেল",
        tint = tint,
        modifier = modifier.size(size)
    )
}

@Composable
fun LivePulseBadge(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "live_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    Surface(
        color = UtvCrimson,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(pulse)
                    .clip(CircleShape)
                    .background(Color.White)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "LIVE",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

private val palettePairs = listOf(
    listOf(Color(0xFF1E1B4B), Color(0xFFE11D48)),
    listOf(Color(0xFF0F172A), Color(0xFF0284C7)),
    listOf(Color(0xFF14532D), Color(0xFF10B981)),
    listOf(Color(0xFF4C1D95), Color(0xFFF97316)),
    listOf(Color(0xFF3F1D38), Color(0xFFEC4899)),
    listOf(Color(0xFF1E293B), Color(0xFFF59E0B))
)

@Composable
fun ThumbnailArtwork(
    thumbnailUrl: String?,
    paletteIndex: Long,
    isLive: Boolean,
    title: String,
    modifier: Modifier = Modifier
) {
    val pair = palettePairs[(paletteIndex.toInt().coerceAtLeast(0)) % palettePairs.size]
    Box(modifier = modifier.background(Brush.linearGradient(pair))) {
        if (!thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(
                    id = if (isLive) R.drawable.img_hero_live_banner_1795681315616
                    else R.drawable.img_channel_banner_1795681316066
                ),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.55f)
            )
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

@Composable
fun VideoFeedCard(
    video: Video,
    isDownloaded: Boolean,
    showStatusChip: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("video_card_${video.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp))
        ) {
            ThumbnailArtwork(
                thumbnailUrl = video.thumbnailUrl,
                paletteIndex = video.thumbnailPalette,
                isLive = video.liveStream || video.status == VideoStatus.LIVE.name,
                title = video.title,
                modifier = Modifier.fillMaxSize()
            )

            if (video.status == VideoStatus.LIVE.name || video.liveStream) {
                LivePulseBadge(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                )
            } else if (video.shortClip) {
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "SHORTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = UtvCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (isDownloaded) {
                Surface(
                    color = UtvEmerald.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "অফলাইনে সংরক্ষিত",
                            tint = Color.Black,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "অফলাইন",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Black
                        )
                    }
                }
            }

            if (video.status != VideoStatus.LIVE.name) {
                Surface(
                    color = Color.Black.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = video.durationLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            ChannelAvatar(
                name = video.channelName,
                size = 38.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = video.channelName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (video.channelVerified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        VerifiedBadge(size = 13.dp)
                    }
                    Text(
                        text = " • ${formatCountBn(video.viewCount)} ভিউ • ${video.category}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (showStatusChip) {
                    Spacer(modifier = Modifier.height(5.dp))
                    StatusPill(status = video.parsedStatus)
                }
            }
        }
    }
}

@Composable
fun StatusPill(status: VideoStatus) {
    val bg = when (status) {
        VideoStatus.PUBLISHED -> UtvEmerald.copy(alpha = 0.16f)
        VideoStatus.LIVE -> UtvCrimson.copy(alpha = 0.2f)
        VideoStatus.PENDING -> UtvGold.copy(alpha = 0.2f)
        VideoStatus.BLOCKED -> Color(0xFFFF4D4D).copy(alpha = 0.22f)
        VideoStatus.ENDED -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = when (status) {
        VideoStatus.PUBLISHED -> UtvEmerald
        VideoStatus.LIVE -> UtvCrimson
        VideoStatus.PENDING -> UtvGold
        VideoStatus.BLOCKED -> Color(0xFFFF6E6E)
        VideoStatus.ENDED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
        Text(
            text = status.labelBn,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun ChannelAvatar(
    name: String,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "U"
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(UtvCrimson, UtvCoral))),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
fun Media3VideoPlayer(
    mediaUrl: String,
    localOfflinePath: String?,
    autoPlay: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val playableUri = remember(mediaUrl, localOfflinePath) {
        if (!localOfflinePath.isNullOrBlank() && File(localOfflinePath).exists()) {
            Uri.fromFile(File(localOfflinePath))
        } else {
            Uri.parse(mediaUrl)
        }
    }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = autoPlay
        }
    }

    DisposableEffect(playableUri) {
        exoPlayer.setMediaItem(MediaItem.fromUri(playableUri))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = autoPlay
        onDispose { }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> exoPlayer.pause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.release()
        }
    }

    Box(
        modifier = modifier
            .background(Color.Black)
    ) {
        if (mediaUrl.isBlank() && localOfflinePath.isNullOrBlank()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayCircleFilled,
                    contentDescription = null,
                    tint = UtvCrimson,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("ভিডিও সোর্স পাওয়া যায়নি", color = Color.White)
            }
        } else {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = true
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    view.player = exoPlayer
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

fun formatCountBn(count: Long): String = when {
    count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0)
    count >= 1_000 -> String.format("%.1fK", count / 1_000.0)
    else -> count.toString()
}
