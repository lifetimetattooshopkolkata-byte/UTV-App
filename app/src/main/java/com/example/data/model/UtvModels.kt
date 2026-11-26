package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class VideoStatus(val labelBn: String) {
    PUBLISHED("প্রকাশিত"),
    PENDING("অপেক্ষমান"),
    BLOCKED("ব্লকড"),
    LIVE("লাইভ"),
    ENDED("সমাপ্ত");

    companion object {
        fun fromRaw(raw: String): VideoStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PUBLISHED
    }
}

enum class QuotaRequestStatus(val labelBn: String) {
    PENDING("অপেক্ষমান"),
    APPROVED("অনুমোদিত"),
    REJECTED("বাতিল");

    companion object {
        fun fromRaw(raw: String): QuotaRequestStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class PublicAppConfig(
    @DocumentId val id: String = "public",
    val adminEmail: String = "kasmir4970@gmail.com",
    val adminMobile: String = "+880 1700-000000",
    val defaultUploadQuota: Long = 1L,
    val autoApproveVideos: Boolean = true,
    val latestVersionName: String = "1.0.0",
    val latestVersionCode: Long = 1L,
    val updateMessage: String = "",
    val websiteUrl: String = "https://ais-pre-ysmaxdziwahbgxbmcyb6o5-494616510436.asia-east1.run.app",
    val downloadApkUrl: String = "https://ais-pre-ysmaxdziwahbgxbmcyb6o5-494616510436.asia-east1.run.app",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminSecurity(
    @DocumentId val id: String = "admin_security",
    val adminEmail: String = "kasmir4970@gmail.com",
    val adminMobile: String = "+880 1700-000000",
    val pinHash: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val darkMode: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Channel(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val channelName: String = "",
    val handle: String = "",
    val description: String = "",
    val category: String = "বিনোদন",
    val avatarUrl: String? = null,
    val bannerStyle: Long = 0L,
    val verified: Boolean = false,
    val blocked: Boolean = false,
    val uploadQuota: Long = 1L,
    val uploadedCount: Long = 0L,
    val subscriberCount: Long = 0L,
    val totalViews: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Video(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val channelId: String = "",
    val channelName: String = "",
    val channelVerified: Boolean = false,
    val title: String = "",
    val description: String = "",
    val category: String = "বিনোদন",
    val videoUrl: String = "",
    val thumbnailUrl: String? = null,
    val thumbnailPalette: Long = 0L,
    val durationLabel: String = "03:45",
    val status: String = VideoStatus.PUBLISHED.name,
    val shortClip: Boolean = false,
    val liveStream: Boolean = false,
    val viewCount: Long = 0L,
    val likeCount: Long = 0L,
    val commentCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: VideoStatus
        get() = VideoStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Comment(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorVerified: Boolean = false,
    val text: String = "",
    val liveChat: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchHistoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val videoId: String = "",
    val videoTitle: String = "",
    val channelName: String = "",
    val thumbnailUrl: String? = null,
    val watchedSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserInteractionRef(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetId: String = "",
    val title: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val action: String = "WATCH",
    val targetId: String = "",
    val targetTitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuotaRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val channelId: String = "",
    val channelName: String = "",
    val userEmail: String = "",
    val contactPhone: String = "",
    val requestedVideos: Long = 5L,
    val reason: String = "",
    val status: String = QuotaRequestStatus.PENDING.name,
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: QuotaRequestStatus
        get() = QuotaRequestStatus.fromRaw(status)
}

data class OfflineDownloadItem(
    val videoId: String,
    val title: String,
    val channelName: String,
    val durationLabel: String,
    val category: String,
    val localFilePath: String,
    val fileSizeBytes: Long,
    val downloadedAtMillis: Long
)

object UtvCategories {
    val all = listOf(
        "সব",
        "লাইভ",
        "শর্টস",
        "বাংলা গান",
        "সংবাদ",
        "টেক",
        "গেমিং",
        "শিক্ষা",
        "বিনোদন",
        "ভ্লগ"
    )

    val uploadCategories = listOf(
        "বিনোদন",
        "বাংলা গান",
        "সংবাদ",
        "টেক",
        "গেমিং",
        "শিক্ষা",
        "ভ্লগ",
        "খেলাধুলা"
    )
}
