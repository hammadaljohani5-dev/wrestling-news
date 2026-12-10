package studio.ai.wrestling_new.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import studio.ai.wrestling_new.BuildConfig
import studio.ai.wrestling_new.WrestlingApplication
import java.util.concurrent.TimeUnit

class WrestlingRepository {
    private val db = WrestlingApplication.firestore()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    fun observePublicPosts(): Flow<List<Post>> = callbackFlow {
        val query = db.collection("posts")
            .whereEqualTo("visibility", "public")
            .limit(60)

        val registration: ListenerRegistration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val items = snapshot.documents
                    .mapNotNull { it.toObject(Post::class.java) }
                    .sortedWith(compareByDescending<Post> { it.isPinned }.thenBy { it.postId })
                trySend(items)
            }
        }

        awaitClose { registration.remove() }
    }

    suspend fun fetchPublicProfiles(limitCount: Long = 30): List<PublicProfile> {
        val snap = db.collection("publicProfiles")
            .whereEqualTo("isPublic", true)
            .limit(limitCount)
            .get()
            .await()
        return snap.documents.mapNotNull { it.toObject(PublicProfile::class.java) }
    }

    suspend fun ensureUserAccount(user: FirebaseUser): Pair<PublicProfile, Boolean> = coroutineScope {
        val uid = user.uid
        val isBootstrapAdmin = user.isEmailVerified &&
            user.email?.equals(WrestlingLimits.ADMIN_EMAIL, ignoreCase = true) == true

        val adminDeferred = async {
            if (isBootstrapAdmin) {
                true
            } else {
                try {
                    db.collection("admins").document(uid).get().await().exists()
                } catch (_: Exception) {
                    false
                }
            }
        }
        val userRef = db.collection("users").document(uid)
        val profileRef = db.collection("publicProfiles").document(uid)
        val userSnapDeferred = async { userRef.get().await() }
        val profileSnapDeferred = async { profileRef.get().await() }

        val isAdmin = adminDeferred.await()
        val userSnap = userSnapDeferred.await()
        val existingSnap = profileSnapDeferred.await()

        val createUserJob = if (!userSnap.exists()) {
            val email = (user.email ?: "$uid@wrestling.local").take(254)
            async {
                userRef.set(
                    mapOf(
                        "uid" to uid,
                        "email" to email,
                        "role" to "member",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } else null

        val existingProfile = existingSnap.toObject(PublicProfile::class.java)
        if (existingSnap.exists() && existingProfile != null) {
            createUserJob?.await()
            return@coroutineScope existingProfile to isAdmin
        }

        val baseHandle = user.email?.substringBefore('@') ?: user.displayName ?: "wrestler"
        val handle = sanitizeHandle(baseHandle, uid)
        val displayName = (user.displayName ?: handle)
            .trim()
            .ifEmpty { "مشجع مصارعة" }
            .take(WrestlingLimits.MAX_DISPLAY_NAME)
        val avatarUrl = (user.photoUrl?.toString() ?: "").take(WrestlingLimits.MAX_CLIP_URL)

        profileRef.set(
            mapOf(
                "uid" to uid,
                "displayName" to displayName,
                "handle" to handle,
                "bio" to "متابع لأخبار المصارعة الحرة واللقطات الحصرية",
                "avatarUrl" to avatarUrl,
                "favoritePromotion" to "WWE",
                "isVerified" to false,
                "isPublic" to true,
                "followersCount" to 0L,
                "followingCount" to 0L,
                "postsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        createUserJob?.await()

        val created = PublicProfile(
            uid = uid,
            displayName = displayName,
            handle = handle,
            bio = "متابع لأخبار المصارعة الحرة واللقطات الحصرية",
            avatarUrl = avatarUrl,
            favoritePromotion = "WWE",
            isVerified = false,
            isPublic = true
        )
        created to isAdmin
    }

    suspend fun fetchUserInteractions(userId: String): UserInteractions = coroutineScope {
        val likesDeferred = async {
            db.collection("users").document(userId).collection("likedPosts")
                .whereEqualTo("userId", userId).limit(100).get().await()
        }
        val repostsDeferred = async {
            db.collection("users").document(userId).collection("repostedPosts")
                .whereEqualTo("userId", userId).limit(100).get().await()
        }
        val bookmarksDeferred = async {
            db.collection("users").document(userId).collection("bookmarks")
                .whereEqualTo("userId", userId).limit(100).get().await()
        }
        val followsDeferred = async {
            db.collection("follows")
                .whereEqualTo("followerId", userId).limit(100).get().await()
        }

        UserInteractions(
            likedIds = likesDeferred.await().documents.map { it.id }.toSet(),
            repostedIds = repostsDeferred.await().documents.map { it.id }.toSet(),
            bookmarkedIds = bookmarksDeferred.await().documents.map { it.id }.toSet(),
            followingIds = followsDeferred.await().documents.mapNotNull { it.getString("followingId") }.toSet()
        )
    }

    suspend fun createPost(
        profile: PublicProfile,
        content: String,
        promotion: String,
        category: PostCategory,
        clipUrl: String,
        clipType: ClipType
    ): String {
        val trimmed = content.trim().take(WrestlingLimits.MAX_POST_CONTENT)
        require(trimmed.isNotEmpty()) { "لا يمكن نشر مشاركة فارغة." }

        val postId = generateReverseId()
        val batch = db.batch()
        batch.set(
            db.collection("posts").document(postId),
            mapOf(
                "postId" to postId,
                "authorId" to profile.uid,
                "authorName" to profile.displayName.take(WrestlingLimits.MAX_DISPLAY_NAME),
                "authorHandle" to sanitizeHandle(profile.handle, profile.uid),
                "authorAvatar" to profile.avatarUrl.take(WrestlingLimits.MAX_CLIP_URL),
                "authorVerified" to profile.isVerified,
                "content" to trimmed,
                "promotion" to promotion,
                "category" to category.wireValue,
                "clipUrl" to clipUrl.trim().take(WrestlingLimits.MAX_CLIP_URL),
                "clipType" to clipType.wireValue,
                "mediaPosterUrl" to "",
                "visibility" to "public",
                "likesCount" to 0L,
                "repostsCount" to 0L,
                "commentsCount" to 0L,
                "isPinned" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            db.collection("publicProfiles").document(profile.uid),
            mapOf(
                "postsCount" to FieldValue.increment(1),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        return postId
    }

    suspend fun deletePost(post: Post, currentUid: String) {
        val batch = db.batch()
        batch.delete(db.collection("posts").document(post.postId))
        if (post.authorId == currentUid) {
            batch.update(
                db.collection("publicProfiles").document(currentUid),
                mapOf(
                    "postsCount" to FieldValue.increment(-1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    suspend fun togglePinPost(post: Post) {
        db.collection("posts").document(post.postId)
            .update(
                mapOf(
                    "isPinned" to !post.isPinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }

    suspend fun toggleLike(postId: String, userId: String, currentlyLiked: Boolean) {
        val batch = db.batch()
        val likeRef = db.collection("users").document(userId).collection("likedPosts").document(postId)
        val postRef = db.collection("posts").document(postId)
        if (currentlyLiked) {
            batch.delete(likeRef)
            batch.update(
                postRef,
                mapOf(
                    "likesCount" to FieldValue.increment(-1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            batch.set(
                likeRef,
                mapOf(
                    "userId" to userId,
                    "postId" to postId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "likesCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    suspend fun toggleRepost(postId: String, userId: String, currentlyReposted: Boolean) {
        val batch = db.batch()
        val repostRef = db.collection("users").document(userId).collection("repostedPosts").document(postId)
        val postRef = db.collection("posts").document(postId)
        if (currentlyReposted) {
            batch.delete(repostRef)
            batch.update(
                postRef,
                mapOf(
                    "repostsCount" to FieldValue.increment(-1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            batch.set(
                repostRef,
                mapOf(
                    "userId" to userId,
                    "postId" to postId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "repostsCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    suspend fun toggleBookmark(postId: String, userId: String, currentlyBookmarked: Boolean) {
        val ref = db.collection("users").document(userId).collection("bookmarks").document(postId)
        if (currentlyBookmarked) {
            ref.delete().await()
        } else {
            ref.set(
                mapOf(
                    "userId" to userId,
                    "postId" to postId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun fetchComments(postId: String): List<Comment> {
        val snap = db.collection("posts").document(postId).collection("comments")
            .whereEqualTo("postId", postId)
            .limit(50)
            .get()
            .await()
        return snap.documents
            .mapNotNull { it.toObject(Comment::class.java) }
            .sortedByDescending { it.commentId }
    }

    suspend fun addComment(postId: String, profile: PublicProfile, content: String): Comment {
        val trimmed = content.trim().take(WrestlingLimits.MAX_COMMENT_CONTENT)
        require(trimmed.isNotEmpty()) { "لا يمكن إرسال تعليق فارغ." }
        val commentId = generateReverseId()
        val batch = db.batch()

        val handle = sanitizeHandle(profile.handle, profile.uid)
        val displayName = profile.displayName.take(WrestlingLimits.MAX_DISPLAY_NAME)
        val avatar = profile.avatarUrl.take(WrestlingLimits.MAX_CLIP_URL)

        batch.set(
            db.collection("posts").document(postId).collection("comments").document(commentId),
            mapOf(
                "commentId" to commentId,
                "postId" to postId,
                "authorId" to profile.uid,
                "authorName" to displayName,
                "authorHandle" to handle,
                "authorAvatar" to avatar,
                "content" to trimmed,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            db.collection("posts").document(postId),
            mapOf(
                "commentsCount" to FieldValue.increment(1),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        return Comment(
            commentId = commentId,
            postId = postId,
            authorId = profile.uid,
            authorName = displayName,
            authorHandle = handle,
            authorAvatar = avatar,
            content = trimmed
        )
    }

    suspend fun deleteComment(postId: String, commentId: String) {
        val batch = db.batch()
        batch.delete(db.collection("posts").document(postId).collection("comments").document(commentId))
        batch.update(
            db.collection("posts").document(postId),
            mapOf(
                "commentsCount" to FieldValue.increment(-1),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    suspend fun toggleFollow(followerId: String, targetUid: String, currentlyFollowing: Boolean) {
        if (followerId == targetUid) return
        val followId = "${followerId}_${targetUid}"
        val batch = db.batch()
        if (currentlyFollowing) {
            batch.delete(db.collection("follows").document(followId))
            batch.update(
                db.collection("publicProfiles").document(targetUid),
                mapOf(
                    "followersCount" to FieldValue.increment(-1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("publicProfiles").document(followerId),
                mapOf(
                    "followingCount" to FieldValue.increment(-1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            batch.set(
                db.collection("follows").document(followId),
                mapOf(
                    "followId" to followId,
                    "followerId" to followerId,
                    "followingId" to targetUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("publicProfiles").document(targetUid),
                mapOf(
                    "followersCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("publicProfiles").document(followerId),
                mapOf(
                    "followingCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    suspend fun updateProfile(
        uid: String,
        displayName: String,
        handle: String,
        bio: String,
        favoritePromotion: String,
        avatarUrl: String
    ): PublicProfile {
        val cleanName = displayName.trim().take(WrestlingLimits.MAX_DISPLAY_NAME).ifEmpty { "مشجع مصارعة" }
        val cleanHandle = sanitizeHandle(handle, uid)
        val cleanBio = bio.trim().take(WrestlingLimits.MAX_BIO)
        val cleanAvatar = avatarUrl.trim().take(WrestlingLimits.MAX_CLIP_URL)

        db.collection("publicProfiles").document(uid).update(
            mapOf(
                "displayName" to cleanName,
                "handle" to cleanHandle,
                "bio" to cleanBio,
                "favoritePromotion" to favoritePromotion,
                "avatarUrl" to cleanAvatar,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        return db.collection("publicProfiles").document(uid).get().await()
            .toObject(PublicProfile::class.java)
            ?: PublicProfile(
                uid = uid,
                displayName = cleanName,
                handle = cleanHandle,
                bio = cleanBio,
                favoritePromotion = favoritePromotion,
                avatarUrl = cleanAvatar
            )
    }

    suspend fun uploadMediaClip(context: Context, uri: Uri): Pair<String, ClipType> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri) ?: "video/mp4"
        var fileName = "clip_${System.currentTimeMillis()}"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) fileName = cursor.getString(idx) ?: fileName
            }
        }
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("تعذر قراءة الملف المختار.")
        if (bytes.size > 35 * 1024 * 1024) {
            throw IllegalArgumentException("حجم الملف يتجاوز 35 ميجابايت.")
        }

        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "clip",
                fileName,
                bytes.toRequestBody(mimeType.toMediaTypeOrNull())
            )
            .build()

        val request = Request.Builder()
            .url("${BuildConfig.MEDIA_BASE_URL}/api/upload-clip")
            .post(requestBody)
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            val json = runCatching { JSONObject(raw) }.getOrNull()
            if (!response.isSuccessful) {
                val msg = json?.optString("error")?.takeIf { it.isNotBlank() } ?: "فشل رفع اللقطة."
                throw IllegalStateException(msg)
            }
            val url = json?.optString("url").orEmpty()
            val mediaKind = json?.optString("mediaKind")
            val clipType = if (mediaKind == "image") ClipType.IMAGE else ClipType.UPLOADED
            url to clipType
        }
    }

    suspend fun publishStarterPack(profile: PublicProfile) {
        val starters = listOf(
            Triple(
                "عاجل: تغطية خاصة لأجواء العروض الأسبوعية وتوتر متصاعد قبل المواجهة الكبرى على لقب العالم! من تتوقعون أن ينتصر؟ #WWE #Raw",
                "WWE",
                PostCategory.BREAKING
            ) to "/src/assets/images/clip_thumb_championship_1796821504276.jpg",
            Triple(
                "لقطة الليلة المذهلة من أعلى الحبال! تنفيذ هوائي متقن أشعل القاعة بالكامل وسط هتافات الجماهير #WWE #SmackDown",
                "WWE",
                PostCategory.CLIP
            ) to "/src/assets/images/clip_thumb_slam_1796821504120.jpg",
            Triple(
                "تحليل فني: مستوى المنافسة في عرض Dynamite يرفع سقف التحدي في النزالات الفردية هذا الأسبوع! #AEW #Dynamite",
                "AEW",
                PostCategory.ANALYSIS
            ) to "/src/assets/images/arena_hero_banner_1796821502724.jpg"
        )
        for ((meta, imagePath) in starters) {
            createPost(
                profile = profile,
                content = meta.first,
                promotion = meta.second,
                category = meta.third,
                clipUrl = imagePath,
                clipType = ClipType.IMAGE
            )
        }
    }
}
