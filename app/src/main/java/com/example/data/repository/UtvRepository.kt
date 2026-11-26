package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.ActivityLog
import com.example.data.model.AdminSecurity
import com.example.data.model.Channel
import com.example.data.model.Comment
import com.example.data.model.PublicAppConfig
import com.example.data.model.QuotaRequest
import com.example.data.model.QuotaRequestStatus
import com.example.data.model.UserAccount
import com.example.data.model.UserInteractionRef
import com.example.data.model.Video
import com.example.data.model.VideoStatus
import com.example.data.model.WatchHistoryItem
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.UUID

class UtvRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val PRIMARY_ADMIN_EMAIL = "kasmir4970@gmail.com"

        fun isPrimaryAdminEmail(email: String?): Boolean =
            email?.trim()?.equals(PRIMARY_ADMIN_EMAIL, ignoreCase = true) == true

        fun sha256(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
            return digest.joinToString("") { "%02x".format(it) }
        }
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Google দিয়ে সাইন ইন করা আবশ্যক।")

    private fun requireValidDocId(prefix: String): String {
        val raw = "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        return raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    }

    private fun <T> Flow<T>.logAndRethrowFirestoreErrors(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- Account Bootstrap ---
    suspend fun ensureUserAccount(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val existing = docRef.get().await()
            val email = (user.email ?: "user@utv.app").take(120)
            val name = (user.displayName ?: email.substringBefore("@")).ifBlank { "ইউ টিভি ব্যবহারকারী" }.take(80)
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to user.uid,
                    "email" to email,
                    "displayName" to name,
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "darkMode" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val update = mapOf(
                    "displayName" to name,
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(update).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Observations ---
    fun observePublicConfig(): Flow<PublicAppConfig> = flow {
        val uid = requireUserId()
        val path = "app_config/public"
        emitAll(
            db.collection("app_config").document("public")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(PublicAppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: PublicAppConfig()
                    } else {
                        PublicAppConfig()
                    }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeAdminSecurityForAdmin(): Flow<AdminSecurity?> = flow {
        val uid = requireUserId()
        val path = "app_config/admin_security"
        emitAll(
            db.collection("app_config").document("admin_security")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(AdminSecurity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeMyChannel(uid: String): Flow<Channel?> = flow {
        require(uid.isNotBlank())
        val path = "channels/$uid"
        emitAll(
            db.collection("channels").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(Channel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeAllChannels(): Flow<List<Channel>> = flow {
        val uid = requireUserId()
        val path = "channels"
        emitAll(
            db.collection("channels")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Channel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.subscriberCount }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observePublicVideos(): Flow<List<Video>> = flow {
        val uid = requireUserId()
        val path = "videos"
        emitAll(
            db.collection("videos")
                .whereIn("status", listOf(VideoStatus.PUBLISHED.name, VideoStatus.LIVE.name, VideoStatus.ENDED.name))
                .snapshots()
                .map { snap ->
                    snap.toObjects(Video::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Video> { it.status == VideoStatus.LIVE.name }
                                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMyVideos(uid: String): Flow<List<Video>> = flow {
        require(uid.isNotBlank())
        val path = "videos"
        emitAll(
            db.collection("videos")
                .whereEqualTo("authorId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Video::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAllVideosForAdmin(): Flow<List<Video>> = flow {
        val uid = requireUserId()
        val path = "videos"
        emitAll(
            db.collection("videos")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Video::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeComments(videoId: String): Flow<List<Comment>> = flow {
        val uid = requireUserId()
        val path = "videos/$videoId/comments"
        emitAll(
            db.collection("videos").document(videoId).collection("comments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Comment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeSubscriptions(uid: String): Flow<List<UserInteractionRef>> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid/subscriptions"
        emitAll(
            db.collection("users").document(uid).collection("subscriptions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserInteractionRef::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeLikedVideos(uid: String): Flow<List<UserInteractionRef>> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid/liked_videos"
        emitAll(
            db.collection("users").document(uid).collection("liked_videos")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserInteractionRef::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeWatchLater(uid: String): Flow<List<UserInteractionRef>> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid/watch_later"
        emitAll(
            db.collection("users").document(uid).collection("watch_later")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserInteractionRef::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeUserHistory(uid: String): Flow<List<WatchHistoryItem>> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid/history"
        emitAll(
            db.collection("users").document(uid).collection("history")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WatchHistoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMyQuotaRequests(uid: String): Flow<List<QuotaRequest>> = flow {
        require(uid.isNotBlank())
        val path = "quota_requests"
        emitAll(
            db.collection("quota_requests")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(QuotaRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAllQuotaRequestsForAdmin(): Flow<List<QuotaRequest>> = flow {
        val uid = requireUserId()
        val path = "quota_requests"
        emitAll(
            db.collection("quota_requests")
                .snapshots()
                .map { snap ->
                    snap.toObjects(QuotaRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAllUsersForAdmin(): Flow<List<UserAccount>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAllActivityLogsForAdmin(): Flow<List<ActivityLog>> = flow {
        val uid = requireUserId()
        val path = "activity_logs"
        emitAll(
            db.collection("activity_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    // --- Creator & Viewer Mutations ---
    suspend fun createChannel(
        channelName: String,
        handle: String,
        description: String,
        category: String,
        bannerStyle: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("সাইন ইন করুন"))
        val path = "channels/$uid"
        return try {
            val cleanName = channelName.trim()
            require(cleanName.length in 2..60) { "চ্যানেলের নাম ২ থেকে ৬০ অক্ষরের মধ্যে হতে হবে" }
            val cleanHandle = handle.trim().let { if (it.startsWith("@")) it else "@$it" }
            require(cleanHandle.length in 2..40) { "হ্যান্ডেল ২ থেকে ৪০ অক্ষরের মধ্যে হতে হবে" }

            val payload = mapOf(
                "ownerId" to uid,
                "channelName" to cleanName,
                "handle" to cleanHandle,
                "description" to description.trim().take(500),
                "category" to category.trim().ifBlank { "বিনোদন" }.take(40),
                "bannerStyle" to bannerStyle.coerceIn(0L, 10L),
                "verified" to false,
                "blocked" to false,
                "uploadQuota" to 1L,
                "uploadedCount" to 0L,
                "subscriberCount" to 0L,
                "totalViews" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("channels").document(uid).set(payload).await()
            logActivity(uid, "CHANNEL_CREATE", uid, cleanName)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateChannelProfile(
        channelName: String,
        handle: String,
        description: String,
        category: String,
        bannerStyle: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("সাইন ইন করুন"))
        val path = "channels/$uid"
        return try {
            val cleanName = channelName.trim()
            require(cleanName.length in 2..60) { "চ্যানেলের নাম ২ থেকে ৬০ অক্ষরের মধ্যে হতে হবে" }
            val cleanHandle = handle.trim().let { if (it.startsWith("@")) it else "@$it" }
            db.collection("channels").document(uid).update(
                mapOf(
                    "channelName" to cleanName,
                    "handle" to cleanHandle.take(40),
                    "description" to description.trim().take(500),
                    "category" to category.trim().take(40),
                    "bannerStyle" to bannerStyle.coerceIn(0L, 10L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun uploadOrGoLiveVideo(
        channel: Channel,
        title: String,
        description: String,
        category: String,
        videoUrl: String,
        thumbnailUrl: String?,
        thumbnailPalette: Long,
        durationLabel: String,
        isShort: Boolean,
        isLive: Boolean,
        autoApprove: Boolean
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("সাইন ইন করুন"))
        val videoId = requireValidDocId(if (isLive) "live" else "vid")
        val path = "videos/$videoId"
        return try {
            val isAdminUser = isPrimaryAdminEmail(auth.currentUser?.email)
            if (channel.blocked && !isAdminUser) {
                return Result.failure(IllegalStateException("আপনার চ্যানেলটি এডমিন কর্তৃক ব্লক করা হয়েছে।"))
            }
            if (channel.uploadedCount >= channel.uploadQuota && !isAdminUser) {
                return Result.failure(IllegalStateException("আপনার ভিডিও আপলোডের সীমা (${channel.uploadQuota}টি) শেষ হয়েছে। নতুন অনুমতির জন্য এডমিনের সাথে যোগাযোগ করুন।"))
            }
            val cleanTitle = title.trim()
            require(cleanTitle.length in 2..150) { "শিরোনাম ২ থেকে ১৫০ অক্ষরের মধ্যে হতে হবে" }
            val cleanUrl = videoUrl.trim()
            require(cleanUrl.isNotBlank() && cleanUrl.length <= 1000) { "ভিডিও বা স্ট্রিম URL প্রয়োজন" }

            val status = when {
                isLive -> VideoStatus.LIVE.name
                autoApprove || isAdminUser -> VideoStatus.PUBLISHED.name
                else -> VideoStatus.PENDING.name
            }

            val videoPayload = mapOf(
                "authorId" to uid,
                "channelId" to channel.id.ifBlank { uid },
                "channelName" to channel.channelName.take(80),
                "channelVerified" to channel.verified,
                "title" to cleanTitle,
                "description" to description.trim().take(2000),
                "category" to category.trim().ifBlank { "বিনোদন" }.take(40),
                "videoUrl" to cleanUrl,
                "thumbnailUrl" to thumbnailUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1000),
                "thumbnailPalette" to thumbnailPalette.coerceIn(0L, 10L),
                "durationLabel" to (if (isLive) "LIVE" else durationLabel.trim().ifBlank { "03:30" }).take(20),
                "status" to status,
                "shortClip" to isShort,
                "liveStream" to isLive,
                "viewCount" to 0L,
                "likeCount" to 0L,
                "commentCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.collection("videos").document(videoId).set(videoPayload).await()
            db.collection("channels").document(uid).update(
                mapOf(
                    "uploadedCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logActivity(uid, if (isLive) "LIVE_START" else "UPLOAD", videoId, cleanTitle)
            Result.success(videoId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun endLiveStream(videoId: String): Result<Unit> {
        val path = "videos/$videoId"
        return try {
            requireUserId()
            db.collection("videos").document(videoId).update(
                mapOf(
                    "status" to VideoStatus.ENDED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordWatch(video: Video): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("সাইন ইন করুন"))
        val uid = user.uid
        val historyPath = "users/$uid/history/${video.id}"
        return try {
            val historyRef = db.collection("users").document(uid).collection("history").document(video.id)
            val existing = historyRef.get().await()
            if (!existing.exists()) {
                historyRef.set(
                    mapOf(
                        "userId" to uid,
                        "userEmail" to (user.email ?: "user@utv.app").take(120),
                        "videoId" to video.id,
                        "videoTitle" to video.title.take(150),
                        "channelName" to video.channelName.take(80),
                        "thumbnailUrl" to video.thumbnailUrl?.take(500),
                        "watchedSeconds" to 10L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                ).await()
            } else {
                historyRef.update(
                    mapOf(
                        "videoTitle" to video.title.take(150),
                        "channelName" to video.channelName.take(80),
                        "watchedSeconds" to FieldValue.increment(10L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            db.collection("videos").document(video.id).update(
                mapOf(
                    "viewCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (video.channelId.isNotBlank()) {
                db.collection("channels").document(video.channelId).update(
                    mapOf(
                        "totalViews" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logActivity(uid, "WATCH", video.id, video.title)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, historyPath)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(video: Video, currentlyLiked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("সাইন ইন করুন"))
        val likeRef = db.collection("users").document(uid).collection("liked_videos").document(video.id)
        return try {
            if (currentlyLiked) {
                likeRef.delete().await()
                if (video.likeCount > 0L) {
                    db.collection("videos").document(video.id).update(
                        mapOf("likeCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
            } else {
                likeRef.set(
                    mapOf(
                        "userId" to uid,
                        "targetId" to video.id,
                        "title" to video.title.take(150),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("videos").document(video.id).update(
                    mapOf("likeCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, likeRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleSubscribe(channelId: String, channelName: String, currentlySubscribed: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("সাইন ইন করুন"))
        val subRef = db.collection("users").document(uid).collection("subscriptions").document(channelId)
        return try {
            if (currentlySubscribed) {
                subRef.delete().await()
                db.collection("channels").document(channelId).update(
                    mapOf("subscriberCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            } else {
                subRef.set(
                    mapOf(
                        "userId" to uid,
                        "targetId" to channelId,
                        "title" to channelName.take(150),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("channels").document(channelId).update(
                    mapOf("subscriberCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, subRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleWatchLater(video: Video, currentlySaved: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("সাইন ইন করুন"))
        val ref = db.collection("users").document(uid).collection("watch_later").document(video.id)
        return try {
            if (currentlySaved) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "targetId" to video.id,
                        "title" to video.title.take(150),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun postComment(
        videoId: String,
        authorName: String,
        authorVerified: Boolean,
        text: String,
        isLiveChat: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("সাইন ইন করুন"))
        val commentId = requireValidDocId("cmt")
        val path = "videos/$videoId/comments/$commentId"
        return try {
            val cleanText = text.trim()
            require(cleanText.length in 1..500) { "মন্তব্য ১ থেকে ৫০০ অক্ষরের মধ্যে হতে হবে" }
            db.collection("videos").document(videoId).collection("comments").document(commentId).set(
                mapOf(
                    "videoId" to videoId,
                    "authorId" to uid,
                    "authorName" to authorName.ifBlank { "দর্শক" }.take(80),
                    "authorVerified" to authorVerified,
                    "text" to cleanText,
                    "liveChat" to isLiveChat,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("videos").document(videoId).update(
                mapOf("commentCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitQuotaRequest(
        channel: Channel,
        contactPhone: String,
        requestedVideos: Long,
        reason: String
    ): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("সাইন ইন করুন"))
        val requestId = requireValidDocId("qreq")
        val path = "quota_requests/$requestId"
        return try {
            val cleanPhone = contactPhone.trim()
            require(cleanPhone.length in 4..30) { "সঠিক মোবাইল নাম্বার দিন" }
            val cleanReason = reason.trim()
            require(cleanReason.length in 2..300) { "অনুরোধের কারণ লিখুন" }
            db.collection("quota_requests").document(requestId).set(
                mapOf(
                    "userId" to user.uid,
                    "channelId" to channel.id.ifBlank { user.uid },
                    "channelName" to channel.channelName.take(80),
                    "userEmail" to (user.email ?: "user@utv.app").take(120),
                    "contactPhone" to cleanPhone,
                    "requestedVideos" to requestedVideos.coerceIn(1L, 100L),
                    "reason" to cleanReason,
                    "status" to QuotaRequestStatus.PENDING.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logActivity(user.uid, "QUOTA_REQUEST", requestId, "${channel.channelName} (+$requestedVideos)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Admin Controls ---
    suspend fun adminSetVideoStatus(videoId: String, status: VideoStatus): Result<Unit> {
        val path = "videos/$videoId"
        return try {
            requireUserId()
            db.collection("videos").document(videoId).update(
                mapOf("status" to status.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteVideo(videoId: String): Result<Unit> {
        val path = "videos/$videoId"
        return try {
            requireUserId()
            db.collection("videos").document(videoId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetChannelVerified(channelId: String, verified: Boolean): Result<Unit> {
        val path = "channels/$channelId"
        return try {
            requireUserId()
            db.collection("channels").document(channelId).update(
                mapOf("verified" to verified, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            // Sync badge onto existing videos of this channel
            val vids = db.collection("videos").whereEqualTo("channelId", channelId).get().await()
            vids.documents.forEach { doc ->
                doc.reference.update(
                    mapOf("channelVerified" to verified, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetChannelBlocked(channelId: String, blocked: Boolean): Result<Unit> {
        val path = "channels/$channelId"
        return try {
            requireUserId()
            db.collection("channels").document(channelId).update(
                mapOf("blocked" to blocked, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetChannelQuota(channelId: String, newQuota: Long): Result<Unit> {
        val path = "channels/$channelId"
        return try {
            requireUserId()
            db.collection("channels").document(channelId).update(
                mapOf("uploadQuota" to newQuota.coerceIn(0L, 10000L), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminResolveQuotaRequest(
        request: QuotaRequest,
        approve: Boolean,
        grantedVideos: Long,
        adminNote: String
    ): Result<Unit> {
        val path = "quota_requests/${request.id}"
        return try {
            requireUserId()
            val newStatus = if (approve) QuotaRequestStatus.APPROVED.name else QuotaRequestStatus.REJECTED.name
            db.collection("quota_requests").document(request.id).update(
                mapOf(
                    "status" to newStatus,
                    "adminNote" to adminNote.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (approve) {
                db.collection("channels").document(request.channelId).update(
                    mapOf(
                        "uploadQuota" to FieldValue.increment(grantedVideos.coerceIn(1L, 1000L)),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSavePublicConfig(config: PublicAppConfig): Result<Unit> {
        val path = "app_config/public"
        return try {
            requireUserId()
            db.collection("app_config").document("public").set(
                mapOf(
                    "adminEmail" to config.adminEmail.trim().ifBlank { PRIMARY_ADMIN_EMAIL }.take(120),
                    "adminMobile" to config.adminMobile.trim().ifBlank { "+880 1700-000000" }.take(30),
                    "defaultUploadQuota" to config.defaultUploadQuota.coerceIn(1L, 100L),
                    "autoApproveVideos" to config.autoApproveVideos,
                    "latestVersionName" to config.latestVersionName.trim().ifBlank { "1.0.0" }.take(30),
                    "latestVersionCode" to config.latestVersionCode.coerceAtLeast(1L),
                    "updateMessage" to config.updateMessage.trim().take(300),
                    "websiteUrl" to config.websiteUrl.trim().take(300),
                    "downloadApkUrl" to config.downloadApkUrl.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSaveSecurityCredentials(
        email: String,
        mobile: String,
        pin: String,
        currentConfig: PublicAppConfig
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("সাইন ইন করুন"))
        val secPath = "app_config/admin_security"
        return try {
            val cleanEmail = email.trim().ifBlank { auth.currentUser?.email ?: PRIMARY_ADMIN_EMAIL }.take(120)
            val cleanMobile = mobile.trim().take(30)
            require(cleanMobile.length >= 4) { "সঠিক মোবাইল নাম্বার দিন" }
            require(pin.trim().length >= 4) { "পাসওয়ার্ড/পিন কমপক্ষে ৪ অক্ষরের হতে হবে" }
            val pinHash = sha256(pin.trim())
            db.collection("app_config").document("admin_security").set(
                mapOf(
                    "adminEmail" to cleanEmail,
                    "adminMobile" to cleanMobile,
                    "pinHash" to pinHash,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("admins").document(uid).set(
                mapOf(
                    "uid" to uid,
                    "email" to cleanEmail,
                    "mobile" to cleanMobile,
                    "displayName" to (auth.currentUser?.displayName ?: "U TV Admin").take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            adminSavePublicConfig(currentConfig.copy(adminEmail = cleanEmail, adminMobile = cleanMobile))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, secPath)
            Result.failure(e)
        }
    }

    suspend fun adminSeedSampleStreams(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("সাইন ইন করুন"))
        val uid = user.uid
        return try {
            // Ensure admin has a verified channel first
            val channelRef = db.collection("channels").document(uid)
            if (!channelRef.get().await().exists()) {
                channelRef.set(
                    mapOf(
                        "ownerId" to uid,
                        "channelName" to "ইউ টিভি অফিশিয়াল",
                        "handle" to "@utvofficial",
                        "description" to "ইউ টিভি বাংলা ও আন্তর্জাতিক লাইভ, শর্টস এবং এইচডি ভিডিও স্ট্রিমিং।",
                        "category" to "বিনোদন",
                        "bannerStyle" to 0L,
                        "verified" to true,
                        "blocked" to false,
                        "uploadQuota" to 999L,
                        "uploadedCount" to 0L,
                        "subscriberCount" to 1240L,
                        "totalViews" to 8500L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val samples = listOf(
                Triple("Big Buck Bunny — ইউ টিভি এইচডি প্রিমিয়ার", "বিনোদন", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"),
                Triple("সরাসরি লাইভ: ইউ টিভি ২৪/৭ ব্রডকাস্ট স্টুডিও", "সংবাদ", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"),
                Triple("ইউ টিভি শর্টস: প্রকৃতি ও অ্যানিমেশন ঝলক", "শর্টস", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4"),
                Triple("টেক রিভিউ: আধুনিক স্মার্ট স্ট্রিমিং গাইড", "টেক", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4")
            )

            samples.forEachIndexed { idx, (title, cat, url) ->
                val vidId = requireValidDocId("sample_$idx")
                val isLive = idx == 1
                val isShort = idx == 2
                db.collection("videos").document(vidId).set(
                    mapOf(
                        "authorId" to uid,
                        "channelId" to uid,
                        "channelName" to "ইউ টিভি অফিশিয়াল",
                        "channelVerified" to true,
                        "title" to title,
                        "description" to "ইউ টিভি ক্লাউড স্ট্রিমিং নমুনা ভিডিও — অফলাইন ডাউনলোড ও এইচডি প্লেব্যাক সমর্থিত।",
                        "category" to cat,
                        "videoUrl" to url,
                        "thumbnailPalette" to idx.toLong(),
                        "durationLabel" to if (isLive) "LIVE" else if (isShort) "00:15" else "09:56",
                        "status" to if (isLive) VideoStatus.LIVE.name else VideoStatus.PUBLISHED.name,
                        "shortClip" to isShort,
                        "liveStream" to isLive,
                        "viewCount" to 0L,
                        "likeCount" to 0L,
                        "commentCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "videos")
            Result.failure(e)
        }
    }

    private suspend fun logActivity(uid: String, action: String, targetId: String, targetTitle: String) {
        try {
            val logId = requireValidDocId("log")
            val email = (auth.currentUser?.email ?: "user@utv.app").take(120)
            db.collection("activity_logs").document(logId).set(
                mapOf(
                    "userId" to uid,
                    "userEmail" to email,
                    "action" to action,
                    "targetId" to targetId.take(128),
                    "targetTitle" to targetTitle.take(150),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-fatal audit log
        }
    }
}
