package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.Channel
import com.example.data.model.PublicAppConfig
import com.example.data.model.QuotaRequest
import com.example.data.model.UtvCategories
import com.example.ui.components.LivePulseBadge
import com.example.ui.theme.UtvCoral
import com.example.ui.theme.UtvCrimson
import com.example.ui.theme.UtvEmerald
import com.example.ui.theme.UtvGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAndLiveScreen(
    myChannel: Channel?,
    userEmail: String,
    publicConfig: PublicAppConfig,
    myQuotaRequests: List<QuotaRequest>,
    isAdmin: Boolean,
    onNavigateToChannelSetup: () -> Unit,
    onUploadOrGoLive: (
        title: String,
        description: String,
        category: String,
        videoUrl: String,
        thumbnailUrl: String?,
        palette: Long,
        duration: String,
        isShort: Boolean,
        isLive: Boolean
    ) -> Unit,
    onSubmitQuotaRequest: (phone: String, requestedVideos: Long, reason: String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) }

    if (myChannel == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = null,
                tint = UtvCrimson,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "প্রথমে আপনার ইউ টিভি চ্যানেল খুলুন",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "ভিডিও আপলোড ও লাইভ স্ট্রিম করার জন্য চ্যানেলের নাম ও হ্যান্ডেল সেট করে নিন। নতুন চ্যানেলে প্রথম ১টি ভিডিও ফ্রি আপলোড করতে পারবেন।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onNavigateToChannelSetup,
                colors = ButtonDefaults.buttonColors(containerColor = UtvCrimson),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("go_create_channel_button")
            ) {
                Text("চ্যানেল তৈরি করুন")
            }
        }
        return
    }

    val quotaReached = !isAdmin && myChannel.uploadedCount >= myChannel.uploadQuota

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("ভিডিও আপলোড") },
                icon = { Icon(Icons.Rounded.CloudUpload, contentDescription = null) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("লাইভ স্ট্রিম") },
                icon = { Icon(Icons.Rounded.LiveTv, contentDescription = null) }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Quota & Status Banner
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "আপলোড কোটা: ${myChannel.uploadedCount} / ${myChannel.uploadQuota} টি",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (myChannel.blocked) {
                            Surface(color = MaterialTheme.colorScheme.error.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                                Text("চ্যানেল ব্লকড", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        } else {
                            Surface(color = UtvEmerald.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = if (isAdmin) "এডমিন আনলিমিটেড" else "সক্রিয়",
                                    color = UtvEmerald,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val progress = if (myChannel.uploadQuota > 0) {
                        (myChannel.uploadedCount.toFloat() / myChannel.uploadQuota.toFloat()).coerceIn(0f, 1f)
                    } else 1f
                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (quotaReached) UtvCrimson else UtvEmerald,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            if (myChannel.blocked && !isAdmin) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("আপনার চ্যানেলটি বর্তমানে এডমিন কর্তৃক ব্লক করা আছে। বিস্তারিত জানতে এডমিনের নাম্বারে (${publicConfig.adminMobile}) যোগাযোগ করুন।")
                    }
                }
                return@Column
            }

            if (quotaReached) {
                QuotaExhaustedCard(
                    adminMobile = publicConfig.adminMobile,
                    channelName = myChannel.channelName,
                    userEmail = userEmail,
                    myQuotaRequests = myQuotaRequests,
                    onCopyPhone = {
                        clipboard.setText(AnnotatedString(publicConfig.adminMobile))
                    },
                    onCallAdmin = {
                        runCatching {
                            val telDigits = publicConfig.adminMobile.filter { it.isDigit() || it == '+' }
                            context.startActivity(
                                Intent(Intent.ACTION_DIAL, Uri.parse("tel:$telDigits"))
                            )
                        }
                    },
                    onSmsAdmin = {
                        runCatching {
                            val telDigits = publicConfig.adminMobile.filter { it.isDigit() || it == '+' }
                            val body = "হ্যালো এডমিন, আমি ইউ টিভি (U TV) অ্যাপে আমার চ্যানেল '${myChannel.channelName}' ($userEmail) এর জন্য পরবর্তী ভিডিও আপলোডের অনুমতি চাই।"
                            val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$telDigits")).apply {
                                putExtra("sms_body", body)
                            }
                            context.startActivity(smsIntent)
                        }
                    },
                    onWhatsAppAdmin = {
                        runCatching {
                            val digitsOnly = publicConfig.adminMobile.filter { it.isDigit() }
                            val body = Uri.encode("হ্যালো এডমিন, আমি ইউ টিভি (U TV) অ্যাপে আমার চ্যানেল '${myChannel.channelName}' ($userEmail) এর জন্য পরবর্তী ভিডিও আপলোডের অনুমতি চাই।")
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digitsOnly?text=$body"))
                            )
                        }
                    },
                    onSubmitRequest = onSubmitQuotaRequest
                )
                return@Column
            }

            if (selectedTab == 0) {
                UploadVideoForm(onUploadOrGoLive = onUploadOrGoLive)
            } else {
                LiveBroadcastStudioForm(onGoLive = onUploadOrGoLive)
            }
        }
    }
}

@Composable
private fun QuotaExhaustedCard(
    adminMobile: String,
    channelName: String,
    userEmail: String,
    myQuotaRequests: List<QuotaRequest>,
    onCopyPhone: () -> Unit,
    onCallAdmin: () -> Unit,
    onSmsAdmin: () -> Unit,
    onWhatsAppAdmin: () -> Unit,
    onSubmitRequest: (String, Long, String) -> Unit
) {
    var phone by remember { mutableStateOf("") }
    var countText by remember { mutableStateOf("5") }
    var reason by remember { mutableStateOf("") }

    Card(
        colors = CardDefaults.cardColors(containerColor = UtvCrimson.copy(alpha = 0.12f)),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = UtvCrimson)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "পরবর্তী ভিডিও আপলোডের অনুমতি প্রয়োজন",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "চ্যানেল '$channelName' প্রথম ১টি ফ্রি ভিডিও আপলোড সম্পন্ন করেছে। পরবর্তী ভিডিও তৈরি ও আপলোডের জন্য এডমিনের মোবাইল নাম্বারে মেসেজ করে অনুমতি নিন।",
                style = MaterialTheme.typography.bodyMedium
            )
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("এডমিন মোবাইল নাম্বার:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(adminMobile, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = UtvCrimson)
                        }
                        Row {
                            IconButton(
                                onClick = onCopyPhone,
                                modifier = Modifier.testTag("copy_admin_phone_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "নাম্বার কপি")
                            }
                            IconButton(
                                onClick = onCallAdmin,
                                modifier = Modifier.testTag("call_admin_button")
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = "এডমিনকে কল", tint = UtvEmerald)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onSmsAdmin,
                            colors = ButtonDefaults.buttonColors(containerColor = UtvEmerald, contentColor = Color.Black),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sms_admin_button")
                        ) {
                            Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("মোবাইলে মেসেজ", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onWhatsAppAdmin,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("whatsapp_admin_button")
                        ) {
                            Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("WhatsApp")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("আপনার মোবাইল নাম্বার") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = countText,
                onValueChange = { countText = it.filter { ch -> ch.isDigit() } },
                label = { Text("কতটি ভিডিও আপলোডের অনুমতি চান?") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text("অনুরোধের কারণ (যেমন: নতুন নাটক/শিক্ষামূলক সিরিজ)") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    val count = countText.toLongOrNull()?.coerceIn(1L, 100L) ?: 5L
                    onSubmitRequest(phone, count, reason)
                    reason = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = UtvCrimson),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Send, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("এডমিনের কাছে অনুমতির অনুরোধ পাঠান")
            }

            if (myQuotaRequests.isNotEmpty()) {
                Text("আপনার পূর্ববর্তী অনুরোধ:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                myQuotaRequests.take(3).forEach { req ->
                    Text(
                        text = "• +${req.requestedVideos} ভিডিও — ${req.parsedStatus.labelBn} ${req.adminNote?.let { "($it)" } ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun UploadVideoForm(
    onUploadOrGoLive: (String, String, String, String, String?, Long, String, Boolean, Boolean) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(UtvCategories.uploadCategories.first()) }
    var videoUrl by remember { mutableStateOf("") }
    var thumbnailUrl by remember { mutableStateOf<String?>(null) }
    var durationLabel by remember { mutableStateOf("04:30") }
    var isShort by remember { mutableStateOf(false) }
    var palette by remember { mutableLongStateOf(0L) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            runCatching {
                context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            videoUrl = it.toString()
        }
    }

    val thumbPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            runCatching {
                context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            thumbnailUrl = it.toString()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.VideoFile, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("গ্যালারি থেকে ভিডিও")
            }
            OutlinedButton(
                onClick = {
                    thumbPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("থাম্বনেইল ছবি")
            }
        }

        OutlinedTextField(
            value = videoUrl,
            onValueChange = { videoUrl = it },
            label = { Text("ভিডিও URL (MP4 / HLS) বা গ্যালারি URI") },
            placeholder = { Text("https://...mp4 অথবা গ্যালারি থেকে বেছে নিন") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedButton(
            onClick = {
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"
                if (title.isBlank()) title = "ইউ টিভি HD নতুন ভিডিও"
            },
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("নমুনা HD ক্লাউড ভিডিও URL বসান")
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("ভিডিওর শিরোনাম *") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("upload_title_input")
        )

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("বিস্তারিত বিবরণ") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Text("ক্যাটাগরি বেছে নিন", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(UtvCategories.uploadCategories) { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("শর্টস ভিডিও হিসেবে আপলোড (Shorts)", style = MaterialTheme.typography.titleSmall)
                Text("উল্লম্ব শর্টস ফিডে প্রদর্শিত হবে", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = isShort, onCheckedChange = { isShort = it })
        }

        Button(
            onClick = {
                onUploadOrGoLive(
                    title,
                    description,
                    category,
                    videoUrl,
                    thumbnailUrl,
                    palette,
                    if (isShort) "00:45" else durationLabel,
                    isShort,
                    false
                )
            },
            enabled = title.trim().length >= 2 && videoUrl.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = UtvCrimson),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("submit_upload_button")
        ) {
            Icon(Icons.Rounded.CloudUpload, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("ভিডিও প্রকাশ করুন", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LiveBroadcastStudioForm(
    onGoLive: (String, String, String, String, String?, Long, String, Boolean, Boolean) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCamPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var useFrontCamera by remember { mutableStateOf(true) }
    var liveTitle by remember { mutableStateOf("") }
    var liveCategory by remember { mutableStateOf("সংবাদ") }
    var streamUrl by remember {
        mutableStateOf("https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4")
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCamPermission = result[Manifest.permission.CAMERA] == true
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // CameraX Live Studio Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (hasCamPermission) {
                val previewView = remember(context) { PreviewView(context) }
                DisposableEffect(useFrontCamera, lifecycleOwner) {
                    val future = ProcessCameraProvider.getInstance(context)
                    val executor = ContextCompat.getMainExecutor(context)
                    future.addListener({
                        runCatching {
                            val provider = future.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val selector = if (useFrontCamera) {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            } else {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            }
                            provider.unbindAll()
                            provider.bindToLifecycle(lifecycleOwner, selector, preview)
                        }
                    }, executor)
                    onDispose {
                        runCatching { future.get().unbindAll() }
                    }
                }
                AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
                LivePulseBadge(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                )
                IconButton(
                    onClick = { useFrontCamera = !useFrontCamera },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(50))
                ) {
                    Icon(Icons.Rounded.Cameraswitch, contentDescription = "ক্যামেরা ঘোরান", tint = Color.White)
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                    Icon(Icons.Rounded.Videocam, contentDescription = null, tint = UtvCrimson, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("লাইভ স্টুডিও ক্যামেরা প্রিভিউ চালু করতে অনুমতি দিন", color = Color.White)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = UtvCrimson)
                    ) {
                        Text("ক্যামেরা ও মাইক চালু করুন")
                    }
                }
            }
        }

        OutlinedTextField(
            value = liveTitle,
            onValueChange = { liveTitle = it },
            label = { Text("লাইভ স্ট্রিমের শিরোনাম *") },
            placeholder = { Text("যেমন: সরাসরি আড্ডা ও প্রশ্নোত্তর পর্ব") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = streamUrl,
            onValueChange = { streamUrl = it },
            label = { Text("লাইভ HLS / RTMP-Gateway / স্ট্রিম URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(UtvCategories.uploadCategories) { cat ->
                FilterChip(
                    selected = liveCategory == cat,
                    onClick = { liveCategory = cat },
                    label = { Text(cat) }
                )
            }
        }

        Button(
            onClick = {
                onGoLive(
                    liveTitle,
                    "ইউ টিভি লাইভ ব্রডকাস্ট স্টুডিও থেকে সরাসরি সম্প্রচার",
                    liveCategory,
                    streamUrl,
                    null,
                    0L,
                    "LIVE",
                    false,
                    true
                )
            },
            enabled = liveTitle.trim().length >= 2 && streamUrl.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = UtvCrimson),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("go_live_button")
        ) {
            Icon(Icons.Rounded.LiveTv, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("সরাসরি লাইভ শুরু করুন", fontWeight = FontWeight.Bold)
        }
    }
}
