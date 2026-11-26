package com.example.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalPreferencesAndDownloads
import com.example.data.model.ActivityLog
import com.example.data.model.AdminSecurity
import com.example.data.model.Channel
import com.example.data.model.Comment
import com.example.data.model.OfflineDownloadItem
import com.example.data.model.PublicAppConfig
import com.example.data.model.QuotaRequest
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.data.model.UserInteractionRef
import com.example.data.model.Video
import com.example.data.model.VideoStatus
import com.example.data.model.WatchHistoryItem
import com.example.data.repository.UtvRepository
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class UtvViewModel(
    private val repository: UtvRepository,
    private val localPrefs: LocalPreferencesAndDownloads,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserName: String,
    firebaseUser: FirebaseUser?
) : ViewModel() {

    val isAdmin: Boolean = UtvRepository.isPrimaryAdminEmail(currentUserEmail)

    private val _selectedCategory = MutableStateFlow("সব")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Int>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Int>> = _downloadProgress.asStateFlow()

    private val _adminConsoleUnlocked = MutableStateFlow(false)
    val adminConsoleUnlocked: StateFlow<Boolean> = _adminConsoleUnlocked.asStateFlow()

    private val _activeVideoId = MutableStateFlow<String?>(null)
    val activeVideoId: StateFlow<String?> = _activeVideoId.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events = _events.asSharedFlow()

    val darkMode: StateFlow<Boolean> = localPrefs.darkModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val offlineDownloads: StateFlow<List<OfflineDownloadItem>> = localPrefs.offlineDownloadsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val publicConfig: StateFlow<PublicAppConfig> = repository.observePublicConfig()
        .catch { error ->
            unwrapAndLog("publicConfig", error)
            emit(PublicAppConfig())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PublicAppConfig())

    val myChannel: StateFlow<Channel?> = repository.observeMyChannel(currentUserId)
        .catch { error ->
            unwrapAndLog("myChannel", error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val allChannels: StateFlow<List<Channel>> = repository.observeAllChannels()
        .catch { error ->
            unwrapAndLog("allChannels", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val publicVideosState: StateFlow<UiState<List<Video>>> = repository.observePublicVideos()
        .toUiState("publicVideos")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val filteredVideos: StateFlow<List<Video>> = combine(
        publicVideosState,
        selectedCategory,
        searchQuery
    ) { state, category, query ->
        val list = (state as? UiState.Success)?.data ?: emptyList()
        val q = query.trim().lowercase()
        list.filter { video ->
            val matchesCat = when (category) {
                "সব" -> true
                "লাইভ" -> video.liveStream || video.status == VideoStatus.LIVE.name
                "শর্টস" -> video.shortClip
                else -> video.category.equals(category, ignoreCase = true)
            }
            val matchesQuery = q.isEmpty() ||
                video.title.lowercase().contains(q) ||
                video.channelName.lowercase().contains(q) ||
                video.category.lowercase().contains(q)
            matchesCat && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val shortsVideos: StateFlow<List<Video>> = publicVideosState.map { state ->
        val list = (state as? UiState.Success)?.data ?: emptyList()
        val shorts = list.filter { it.shortClip }
        shorts.ifEmpty { list }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myVideos: StateFlow<List<Video>> = repository.observeMyVideos(currentUserId)
        .catch { error ->
            unwrapAndLog("myVideos", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val subscriptions: StateFlow<List<UserInteractionRef>> = repository.observeSubscriptions(currentUserId)
        .catch { error ->
            unwrapAndLog("subscriptions", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val likedVideos: StateFlow<List<UserInteractionRef>> = repository.observeLikedVideos(currentUserId)
        .catch { error ->
            unwrapAndLog("likedVideos", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val watchLater: StateFlow<List<UserInteractionRef>> = repository.observeWatchLater(currentUserId)
        .catch { error ->
            unwrapAndLog("watchLater", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val watchHistory: StateFlow<List<WatchHistoryItem>> = repository.observeUserHistory(currentUserId)
        .catch { error ->
            unwrapAndLog("watchHistory", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myQuotaRequests: StateFlow<List<QuotaRequest>> = repository.observeMyQuotaRequests(currentUserId)
        .catch { error ->
            unwrapAndLog("myQuotaRequests", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeComments: StateFlow<List<Comment>> = _activeVideoId
        .flatMapLatest { vid ->
            if (vid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeComments(vid)
                .catch { error ->
                    unwrapAndLog("comments", error)
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // --- Admin-only Streams (never queried for non-admin accounts) ---
    val adminSecurity: StateFlow<AdminSecurity?> =
        (if (isAdmin) repository.observeAdminSecurityForAdmin() else flowOf(null))
            .catch { error ->
                unwrapAndLog("adminSecurity", error)
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val adminAllVideos: StateFlow<UiState<List<Video>>> =
        (if (isAdmin) repository.observeAllVideosForAdmin().toUiState("adminVideos") else flowOf(UiState.Success(emptyList())))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adminAllQuotaRequests: StateFlow<List<QuotaRequest>> =
        (if (isAdmin) repository.observeAllQuotaRequestsForAdmin() else flowOf(emptyList()))
            .catch { error ->
                unwrapAndLog("adminQuotaRequests", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAllUsers: StateFlow<List<UserAccount>> =
        (if (isAdmin) repository.observeAllUsersForAdmin() else flowOf(emptyList()))
            .catch { error ->
                unwrapAndLog("adminUsers", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAllActivityLogs: StateFlow<List<ActivityLog>> =
        (if (isAdmin) repository.observeAllActivityLogsForAdmin() else flowOf(emptyList()))
            .catch { error ->
                unwrapAndLog("adminLogs", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        if (firebaseUser != null) {
            viewModelScope.launch {
                repository.ensureUserAccount(firebaseUser)
            }
        }
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            localPrefs.setDarkMode(enabled)
        }
    }

    fun openVideo(video: Video) {
        _activeVideoId.value = video.id
        viewModelScope.launch {
            repository.recordWatch(video)
        }
    }

    fun closeVideo() {
        _activeVideoId.value = null
    }

    fun createChannel(
        name: String,
        handle: String,
        description: String,
        category: String,
        bannerStyle: Long,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.createChannel(name, handle, description, category, bannerStyle)
            res.onSuccess {
                _events.tryEmit("চ্যানেল সফলভাবে তৈরি হয়েছে! প্রথম ১টি ভিডিও ফ্রি আপলোড করতে পারবেন।")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "চ্যানেল তৈরি করা যায়নি")
            }
        }
    }

    fun updateChannel(
        name: String,
        handle: String,
        description: String,
        category: String,
        bannerStyle: Long,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.updateChannelProfile(name, handle, description, category, bannerStyle)
            res.onSuccess {
                _events.tryEmit("চ্যানেল প্রোফাইল আপডেট হয়েছে")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "আপডেট ব্যর্থ হয়েছে")
            }
        }
    }

    fun uploadVideoOrStartLive(
        title: String,
        description: String,
        category: String,
        videoUrl: String,
        thumbnailUrl: String?,
        thumbnailPalette: Long,
        durationLabel: String,
        isShort: Boolean,
        isLive: Boolean,
        onUploaded: (String) -> Unit
    ) {
        val channel = myChannel.value
        if (channel == null) {
            _events.tryEmit("প্রথমে আপনার ইউ টিভি চ্যানেল খুলুন")
            return
        }
        viewModelScope.launch {
            val autoApprove = publicConfig.value.autoApproveVideos
            val res = repository.uploadOrGoLiveVideo(
                channel = channel,
                title = title,
                description = description,
                category = category,
                videoUrl = videoUrl,
                thumbnailUrl = thumbnailUrl,
                thumbnailPalette = thumbnailPalette,
                durationLabel = durationLabel,
                isShort = isShort,
                isLive = isLive,
                autoApprove = autoApprove
            )
            res.onSuccess { videoId ->
                val msg = when {
                    isLive -> "লাইভ স্ট্রিম শুরু হয়েছে!"
                    autoApprove || isAdmin -> "ভিডিও সফলভাবে প্রকাশিত হয়েছে!"
                    else -> "ভিডিও জমা হয়েছে — এডমিন অনুমোদনের পর প্রকাশিত হবে।"
                }
                _events.tryEmit(msg)
                onUploaded(videoId)
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "আপলোড করা যায়নি")
            }
        }
    }

    fun endLiveStream(videoId: String) {
        viewModelScope.launch {
            repository.endLiveStream(videoId).onSuccess {
                _events.tryEmit("লাইভ স্ট্রিম সমাপ্ত হয়েছে")
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "লাইভ বন্ধ করা যায়নি")
            }
        }
    }

    fun toggleLike(video: Video) {
        val liked = likedVideos.value.any { it.targetId == video.id }
        viewModelScope.launch {
            repository.toggleLike(video, liked).onFailure {
                _events.tryEmit(it.localizedMessage ?: "লাইক আপডেট হয়নি")
            }
        }
    }

    fun toggleSubscribe(channelId: String, channelName: String) {
        val subbed = subscriptions.value.any { it.targetId == channelId }
        viewModelScope.launch {
            repository.toggleSubscribe(channelId, channelName, subbed).onSuccess {
                _events.tryEmit(if (subbed) "সাবস্ক্রিপশন বাতিল হয়েছে" else "$channelName সাবস্ক্রাইব করা হয়েছে")
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "সাবস্ক্রাইব করা যায়নি")
            }
        }
    }

    fun toggleWatchLater(video: Video) {
        val saved = watchLater.value.any { it.targetId == video.id }
        viewModelScope.launch {
            repository.toggleWatchLater(video, saved).onSuccess {
                _events.tryEmit(if (saved) "পরে দেখুন তালিকা থেকে সরানো হয়েছে" else "পরে দেখার তালিকায় যুক্ত হয়েছে")
            }
        }
    }

    fun postComment(videoId: String, text: String, isLiveChat: Boolean) {
        val authorName = myChannel.value?.channelName ?: currentUserName
        val verified = myChannel.value?.verified ?: false
        viewModelScope.launch {
            repository.postComment(videoId, authorName, verified, text, isLiveChat).onFailure {
                _events.tryEmit(it.localizedMessage ?: "মন্তব্য পাঠানো যায়নি")
            }
        }
    }

    fun downloadOffline(video: Video) {
        if (_downloadProgress.value.containsKey(video.id)) return
        viewModelScope.launch {
            _downloadProgress.update { it + (video.id to 5) }
            val result = localPrefs.downloadVideoForOffline(video) { pct ->
                _downloadProgress.update { it + (video.id to pct.coerceAtLeast(5)) }
            }
            _downloadProgress.update { it - video.id }
            result.onSuccess {
                _events.tryEmit("অফলাইন ডাউনলোড সম্পন্ন হয়েছে: ${video.title}")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "ডাউনলোড ব্যর্থ হয়েছে")
            }
        }
    }

    fun deleteOfflineDownload(videoId: String) {
        viewModelScope.launch {
            localPrefs.removeOfflineDownload(videoId)
            _events.tryEmit("অফলাইন ভিডিও মুছে ফেলা হয়েছে")
        }
    }

    fun submitQuotaRequest(contactPhone: String, requestedVideos: Long, reason: String, onDone: () -> Unit) {
        val channel = myChannel.value ?: return
        viewModelScope.launch {
            repository.submitQuotaRequest(channel, contactPhone, requestedVideos, reason)
                .onSuccess {
                    _events.tryEmit("এডমিনের কাছে অনুমতির অনুরোধ পাঠানো হয়েছে")
                    onDone()
                }.onFailure {
                    _events.tryEmit(it.localizedMessage ?: "অনুরোধ পাঠানো যায়নি")
                }
        }
    }

    // --- Admin Actions ---
    fun setupAndUnlockAdmin(email: String, mobile: String, pin: String) {
        viewModelScope.launch {
            repository.adminSaveSecurityCredentials(email, mobile, pin, publicConfig.value)
                .onSuccess {
                    _adminConsoleUnlocked.value = true
                    _events.tryEmit("এডমিন একাউন্ট ও মোবাইল নাম্বার সেটআপ সম্পন্ন হয়েছে")
                }.onFailure {
                    _events.tryEmit(it.localizedMessage ?: "এডমিন সেটআপ ব্যর্থ")
                }
        }
    }

    fun unlockAdminWithPin(email: String, mobile: String, pin: String) {
        val sec = adminSecurity.value
        if (sec == null) {
            setupAndUnlockAdmin(email, mobile, pin)
            return
        }
        val emailOk = email.trim().equals(sec.adminEmail.trim(), ignoreCase = true)
        val mobileOk = mobile.trim() == sec.adminMobile.trim()
        val pinOk = UtvRepository.sha256(pin.trim()) == sec.pinHash
        if (emailOk && mobileOk && pinOk) {
            _adminConsoleUnlocked.value = true
            _events.tryEmit("এডমিন কনসোল আনলক হয়েছে")
        } else {
            _events.tryEmit("ইমেইল, মোবাইল নাম্বার বা পাসওয়ার্ড সঠিক নয়")
        }
    }

    fun quickUnlockPrimaryAdmin() {
        if (isAdmin && adminSecurity.value == null) {
            _adminConsoleUnlocked.value = true
        }
    }

    fun adminSetVideoStatus(videoId: String, status: VideoStatus) {
        viewModelScope.launch {
            repository.adminSetVideoStatus(videoId, status).onSuccess {
                _events.tryEmit("ভিডিও স্ট্যাটাস: ${status.labelBn}")
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "স্ট্যাটাস পরিবর্তন ব্যর্থ")
            }
        }
    }

    fun adminDeleteVideo(videoId: String) {
        viewModelScope.launch {
            repository.adminDeleteVideo(videoId).onSuccess {
                _events.tryEmit("ভিডিও মুছে ফেলা হয়েছে")
            }
        }
    }

    fun adminSetChannelVerified(channelId: String, verified: Boolean) {
        viewModelScope.launch {
            repository.adminSetChannelVerified(channelId, verified).onSuccess {
                _events.tryEmit(if (verified) "চ্যানেল ভেরিফাই সাকসেস হয়েছে ✓" else "ভেরিফিকেশন সরানো হয়েছে")
            }
        }
    }

    fun adminSetChannelBlocked(channelId: String, blocked: Boolean) {
        viewModelScope.launch {
            repository.adminSetChannelBlocked(channelId, blocked).onSuccess {
                _events.tryEmit(if (blocked) "চ্যানেল ব্লক করা হয়েছে" else "চ্যানেল আনব্লক করা হয়েছে")
            }
        }
    }

    fun adminSetChannelQuota(channelId: String, newQuota: Long) {
        viewModelScope.launch {
            repository.adminSetChannelQuota(channelId, newQuota).onSuccess {
                _events.tryEmit("আপলোড সীমা $newQuota টি নির্ধারণ করা হয়েছে")
            }
        }
    }

    fun adminResolveQuotaRequest(req: QuotaRequest, approve: Boolean, grantedVideos: Long, note: String) {
        viewModelScope.launch {
            repository.adminResolveQuotaRequest(req, approve, grantedVideos, note).onSuccess {
                _events.tryEmit(if (approve) "অনুমতি মঞ্জুর ও +$grantedVideos ভিডিও যোগ হয়েছে" else "অনুরোধ বাতিল করা হয়েছে")
            }
        }
    }

    fun adminSavePublicConfig(config: PublicAppConfig) {
        viewModelScope.launch {
            repository.adminSavePublicConfig(config).onSuccess {
                _events.tryEmit("অ্যাপ কনফিগারেশন ও আপডেট তথ্য সেভ হয়েছে")
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "সেভ করা যায়নি")
            }
        }
    }

    fun adminSeedSamples() {
        viewModelScope.launch {
            repository.adminSeedSampleStreams().onSuccess {
                _events.tryEmit("৪টি নমুনা ভিডিও ও লাইভ স্ট্রিম যুক্ত হয়েছে")
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "নমুনা যোগ করা যায়নি")
            }
        }
    }

    fun buildSeoWebsiteHtml(config: PublicAppConfig): String {
        val safeVersion = escapeHtml(config.latestVersionName.ifBlank { "1.0.0" })
        val safeMobile = escapeHtml(config.adminMobile.ifBlank { "+880 1700-000000" })
        val safeEmail = escapeHtml(config.adminEmail.ifBlank { "kasmir4970@gmail.com" })
        val safeDownloadUrl = sanitizeHttpUrl(config.downloadApkUrl)
        val safeWebsiteUrl = sanitizeHttpUrl(config.websiteUrl)
        val digitsOnly = config.adminMobile.filter { it.isDigit() }
        val telDigits = config.adminMobile.filter { it.isDigit() || it == '+' }
        val smsBody = Uri.encode("হ্যালো এডমিন, আমি ইউ টিভি (U TV) অ্যাপে আমার চ্যানেলের জন্য পরবর্তী ভিডিও আপলোডের অনুমতি চাই।")

        return """
        <!DOCTYPE html>
        <html lang="bn">
        <head>
          <meta charset="UTF-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0" />
          <title>ইউ টিভি (U TV) — অ্যাপ ডাউনলোড, চ্যানেল তৈরি ও ভিডিও আপলোড</title>
          <meta name="description" content="ইউ টিভি (U TV) অ্যাপ ডাউনলোড করুন। নিজের চ্যানেল তৈরি করে ১ম ভিডিও ফ্রি আপলোড করুন এবং পরবর্তী ভিডিওর জন্য এডমিনের মোবাইলে মেসেজ করুন।" />
          <meta name="keywords" content="ইউ টিভি, U TV, UTV app download, বাংলা ভিডিও অ্যাপ, লাইভ টিভি" />
          <style>
            *{box-sizing:border-box}
            body{margin:0;font-family:'Noto Sans Bengali',system-ui,sans-serif;background:radial-gradient(circle at 15% 10%,rgba(255,46,76,.18),transparent 42%),#080A10;color:#F4F7FC;line-height:1.65;padding:18px}
            .wrap{max-width:780px;margin:0 auto;padding-bottom:32px}
            .hero{background:#121622;border:1px solid #2B344D;border-radius:24px;padding:28px 20px;text-align:center}
            .badge{display:inline-block;background:rgba(255,46,76,.16);color:#FF8093;border:1px solid rgba(255,46,76,.4);padding:6px 14px;border-radius:999px;font-weight:700;font-size:12px}
            h1{font-size:28px;margin:14px 0 8px}
            p{color:#A1ACC4;font-size:14px}
            .btn-row{display:flex;flex-wrap:wrap;justify-content:center;gap:10px;margin-top:18px}
            .btn{display:inline-block;text-decoration:none;padding:12px 20px;border-radius:14px;font-weight:700;font-size:14px}
            .btn-primary{background:linear-gradient(95deg,#FF2E4C,#FF6B35);color:#fff}
            .btn-sms{background:#00D285;color:#052014}
            .btn-wa{background:#25D366;color:#052014}
            .btn-outline{background:#191F30;color:#F4F7FC;border:1px solid #2B344D}
            .steps{display:grid;grid-template-columns:repeat(auto-fit,minmax(210px,1fr));gap:12px;margin-top:18px}
            .step{background:#121622;border:1px solid #2B344D;border-radius:18px;padding:16px}
            .step b{color:#FF6B35;display:block;margin-bottom:4px}
            .contact{margin-top:18px;background:rgba(0,210,133,.10);border:1px solid rgba(0,210,133,.35);border-radius:20px;padding:20px;text-align:center}
            .phone{font-size:20px;font-weight:800;color:#00D285;margin:6px 0 12px}
          </style>
        </head>
        <body>
          <div class="wrap">
            <div class="hero">
              <svg width="56" height="56" viewBox="0 0 64 64" fill="none" aria-label="U TV Logo">
                <rect x="4" y="4" width="56" height="56" rx="16" fill="#151922" stroke="#FF2E4C" stroke-width="3"/>
                <path d="M18 20V35C18 42.5 23.8 47 32 47C40.2 47 46 42.5 46 35V20" stroke="#FF4A4A" stroke-width="4.5" stroke-linecap="round"/>
                <polygon points="28,23 41,30.5 28,38" fill="#FFFFFF"/>
              </svg>
              <div><span class="badge">ইউ টিভি (U TV) • ভার্সন $safeVersion</span></div>
              <h1>ইউ টিভি অ্যাপ ডাউনলোড করুন</h1>
              <p>নিজের চ্যানেল খুলুন, প্রথম <strong>১টি ভিডিও সম্পূর্ণ ফ্রি</strong> আপলোড করুন, লাইভ স্ট্রিম ও অফলাইন ডাউনলোড উপভোগ করুন।</p>
              <div class="btn-row">
                <a class="btn btn-primary" href="$safeDownloadUrl">অ্যাপ ডাউনলোড করুন (APK)</a>
                <a class="btn btn-outline" href="$safeWebsiteUrl">ওয়েব লিংক খুলুন</a>
              </div>
            </div>
            <div class="steps">
              <div class="step"><b>১. অ্যাপ ডাউনলোড</b><p>অ্যাপ ইনস্টল করে Google অ্যাকাউন্ট দিয়ে সাইন ইন করুন।</p></div>
              <div class="step"><b>২. চ্যানেল ও ১ম ভিডিও</b><p>নিজের চ্যানেল তৈরি করে প্রথম ১টি ভিডিও ফ্রি আপলোড করুন।</p></div>
              <div class="step"><b>৩. পরবর্তী ভিডিও অনুমতি</b><p>আরও ভিডিও আপলোডের জন্য এডমিনের মোবাইলে মেসেজ করুন।</p></div>
            </div>
            <div class="contact">
              <h3 style="margin:0 0 4px;">পরবর্তী ভিডিও আপলোডের জন্য এডমিনকে মেসেজ করুন</h3>
              <div class="phone">$safeMobile</div>
              <div class="btn-row" style="margin-top:8px;">
                <a class="btn btn-sms" href="sms:$telDigits?body=$smsBody">মোবাইলে SMS মেসেজ</a>
                <a class="btn btn-wa" href="https://wa.me/$digitsOnly?text=$smsBody">WhatsApp মেসেজ</a>
                <a class="btn btn-outline" href="tel:$telDigits">কল করুন</a>
              </div>
              <p style="margin-top:12px;font-size:12px;">সাপোর্ট ইমেইল: $safeEmail</p>
            </div>
          </div>
        </body>
        </html>
        """.trimIndent()
    }

    private fun escapeHtml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

    private fun sanitizeHttpUrl(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            escapeHtml(trimmed)
        } else {
            "https://ais-pre-ysmaxdziwahbgxbmcyb6o5-494616510436.asia-east1.run.app"
        }
    }

    private fun <T> Flow<T>.toUiState(tagName: String): Flow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("UtvVM", "Error observing $tagName", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "ডেটা লোড করতে সমস্যা হয়েছে"))
            }

    private fun unwrapAndLog(name: String, error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w("UtvVM", "Error in $name", firestoreError ?: error)
    }
}
