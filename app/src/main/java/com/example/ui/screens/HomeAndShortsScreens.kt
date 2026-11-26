package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.OfflineDownloadItem
import com.example.data.model.PublicAppConfig
import com.example.data.model.UiState
import com.example.data.model.UserInteractionRef
import com.example.data.model.UtvCategories
import com.example.data.model.Video
import com.example.data.model.VideoStatus
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.Media3VideoPlayer
import com.example.ui.components.ThumbnailArtwork
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.VideoFeedCard
import com.example.ui.components.formatCountBn
import com.example.ui.theme.UtvCoral
import com.example.ui.theme.UtvCrimson
import com.example.ui.theme.UtvCyan
import com.example.ui.theme.UtvGold

@Composable
fun HomeScreen(
    videosState: UiState<List<Video>>,
    filteredVideos: List<Video>,
    selectedCategory: String,
    searchQuery: String,
    publicConfig: PublicAppConfig,
    offlineDownloads: List<OfflineDownloadItem>,
    isAdmin: Boolean,
    onSelectCategory: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenVideo: (Video) -> Unit,
    onNavigateToCreate: () -> Unit,
    onSeedSamples: () -> Unit
) {
    val context = LocalContext.current
    var showSearchBar by remember { mutableStateOf(false) }
    val downloadedIds = remember(offlineDownloads) { offlineDownloads.map { it.videoId }.toSet() }
    val liveVideos = remember(filteredVideos) {
        filteredVideos.filter { it.status == VideoStatus.LIVE.name || it.liveStream }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Optional Inline Search Row
        if (showSearchBar || searchQuery.isNotEmpty()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("ইউ টিভিতে ভিডিও বা চ্যানেল খুঁজুন...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = {
                        onSearchQueryChange("")
                        showSearchBar = false
                    }) {
                        Icon(Icons.Rounded.Close, contentDescription = "অনুসন্ধান বন্ধ করুন")
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("home_search_input")
            )
        }

        // Category Filter Row + Search Pill
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .clickable { showSearchBar = !showSearchBar }
                        .testTag("toggle_search_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "খুঁজুন",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("খুঁজুন", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            items(UtvCategories.all) { category ->
                val selected = selectedCategory == category
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCategory(category) },
                    label = { Text(category) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        when (videosState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = UtvCrimson)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = videosState.message,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }

            is UiState.Success -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val columns = when {
                        maxWidth >= 900.dp -> 3
                        maxWidth >= 600.dp -> 2
                        else -> 1
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp, top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Remote Update Banner if Admin bumped versionCode > 1
                        if (publicConfig.latestVersionCode > 1L || publicConfig.updateMessage.isNotBlank()) {
                            item(span = { GridItemSpan(columns) }) {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = UtvCrimson.copy(alpha = 0.14f)
                                    ),
                                    shape = RoundedCornerShape(18.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SystemUpdate,
                                            contentDescription = null,
                                            tint = UtvCrimson,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "নতুন আপডেট (v${publicConfig.latestVersionName})",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (publicConfig.updateMessage.isNotBlank()) {
                                                Text(
                                                    text = publicConfig.updateMessage,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (publicConfig.downloadApkUrl.startsWith("http")) {
                                            OutlinedButton(onClick = {
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, Uri.parse(publicConfig.downloadApkUrl))
                                                    )
                                                }
                                            }) {
                                                Text("আপডেট")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Live Broadcasts Spotlight Carousel
                        if (liveVideos.isNotEmpty() && selectedCategory != "শর্টস") {
                            item(span = { GridItemSpan(columns) }) {
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LiveTv,
                                            contentDescription = null,
                                            tint = UtvCrimson,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "এখন সরাসরি লাইভ",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        items(liveVideos, key = { "live_${it.id}" }) { live ->
                                            Card(
                                                shape = RoundedCornerShape(18.dp),
                                                modifier = Modifier
                                                    .width(260.dp)
                                                    .clickable { onOpenVideo(live) }
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(138.dp)
                                                ) {
                                                    ThumbnailArtwork(
                                                        thumbnailUrl = live.thumbnailUrl,
                                                        paletteIndex = live.thumbnailPalette,
                                                        isLive = true,
                                                        title = live.title,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .background(
                                                                Brush.verticalGradient(
                                                                    listOf(Color.Transparent, Color(0xCC0A0C12))
                                                                )
                                                            )
                                                    )
                                                    LivePulseBadge(
                                                        modifier = Modifier
                                                            .align(Alignment.TopStart)
                                                            .padding(10.dp)
                                                    )
                                                    Column(
                                                        modifier = Modifier
                                                            .align(Alignment.BottomStart)
                                                            .padding(12.dp)
                                                    ) {
                                                        Text(
                                                            text = live.title,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = Color.White,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Text(
                                                                text = live.channelName,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = Color.White.copy(alpha = 0.85f)
                                                            )
                                                            if (live.channelVerified) {
                                                                Spacer(modifier = Modifier.width(4.dp))
                                                                VerifiedBadge(size = 12.dp)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (filteredVideos.isEmpty()) {
                            item(span = { GridItemSpan(columns) }) {
                                EmptyFeedCard(
                                    isAdmin = isAdmin,
                                    onNavigateToCreate = onNavigateToCreate,
                                    onSeedSamples = onSeedSamples
                                )
                            }
                        } else {
                            items(filteredVideos, key = { it.id }) { video ->
                                VideoFeedCard(
                                    video = video,
                                    isDownloaded = downloadedIds.contains(video.id),
                                    onClick = { onOpenVideo(video) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyFeedCard(
    isAdmin: Boolean,
    onNavigateToCreate: () -> Unit,
    onSeedSamples: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_live_banner_1795681315616),
                    contentDescription = "ইউ টিভি স্টুডিও",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Icon(
                imageVector = Icons.Rounded.VideoLibrary,
                contentDescription = null,
                tint = UtvCrimson,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "এখনও কোনো ভিডিও পাওয়া যায়নি",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "আপনার চ্যানেল খুলে প্রথম ভিডিও আপলোড করুন অথবা লাইভ স্ট্রিম শুরু করুন!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onNavigateToCreate,
                colors = ButtonDefaults.buttonColors(containerColor = UtvCrimson),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.AddCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("ভিডিও / লাইভ তৈরি করুন")
            }
            if (isAdmin) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onSeedSamples,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = UtvGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("এডমিন: নমুনা স্ট্রিম ভিডিও যোগ করুন")
                }
            }
        }
    }
}

@Composable
fun ShortsScreen(
    shorts: List<Video>,
    likedVideos: List<UserInteractionRef>,
    subscriptions: List<UserInteractionRef>,
    offlineDownloads: List<OfflineDownloadItem>,
    onToggleLike: (Video) -> Unit,
    onToggleSubscribe: (String, String) -> Unit,
    onDownloadOffline: (Video) -> Unit,
    onOpenFullPlayer: (Video) -> Unit
) {
    val context = LocalContext.current
    if (shorts.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "এখনও কোনো শর্টস ভিডিও নেই",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { shorts.size })
    val likedIds = remember(likedVideos) { likedVideos.map { it.targetId }.toSet() }
    val subIds = remember(subscriptions) { subscriptions.map { it.targetId }.toSet() }
    val offlineMap = remember(offlineDownloads) { offlineDownloads.associateBy { it.videoId } }

    VerticalPager(
        state = pagerState,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) { page ->
        val video = shorts[page]
        val isLiked = likedIds.contains(video.id)
        val isSubbed = subIds.contains(video.channelId)
        val isActivePage = pagerState.currentPage == page
        val offlinePath = offlineMap[video.id]?.localFilePath

        Box(modifier = Modifier.fillMaxSize()) {
            if (isActivePage) {
                Media3VideoPlayer(
                    mediaUrl = video.videoUrl,
                    localOfflinePath = offlinePath,
                    autoPlay = true,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                ThumbnailArtwork(
                    thumbnailUrl = video.thumbnailUrl,
                    paletteIndex = video.thumbnailPalette,
                    isLive = video.liveStream,
                    title = video.title,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Bottom Gradient Overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color(0xD9000000)))
                    )
            )

            // Right Vertical Action Rail
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = { onToggleLike(video) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "লাইক",
                            tint = if (isLiked) UtvCrimson else Color.White
                        )
                    }
                    Text(
                        text = formatCountBn(video.likeCount),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                IconButton(
                    onClick = { onDownloadOffline(video) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DownloadForOffline,
                        contentDescription = "অফলাইন ডাউনলোড",
                        tint = if (offlinePath != null) UtvCyan else Color.White
                    )
                }

                IconButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "ইউ টিভিতে দেখুন: ${video.title}\n${video.videoUrl}")
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "শেয়ার করুন"))
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "শেয়ার",
                        tint = Color.White
                    )
                }
            }

            // Bottom Channel & Caption
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, end = 80.dp, bottom = 24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ChannelAvatar(name = video.channelName, size = 34.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = video.channelName,
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (video.channelVerified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        VerifiedBadge(size = 14.dp)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        color = if (isSubbed) Color.White.copy(alpha = 0.25f) else UtvCrimson,
                        shape = CircleShape,
                        modifier = Modifier.clickable {
                            onToggleSubscribe(video.channelId, video.channelName)
                        }
                    ) {
                        Text(
                            text = if (isSubbed) "সাবস্ক্রাইবড" else "সাবস্ক্রাইব",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = video.title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { onOpenFullPlayer(video) }
                )
            }
        }
    }
}
