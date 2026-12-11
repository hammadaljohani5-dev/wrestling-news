package studio.ai.wrestling_new.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import studio.ai.wrestling_new.BuildConfig
import studio.ai.wrestling_new.WrestlingApplication
import java.net.InetAddress
import java.net.URLEncoder
import java.net.UnknownHostException
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class WrestlingRepository {
    private val dbPath =
        "projects/${BuildConfig.FIREBASE_PROJECT_ID}/databases/${BuildConfig.FIRESTORE_DB_ID}/documents"
    private val restBase = "https://firestore.googleapis.com/v1/$dbPath"
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val refreshSignal = MutableSharedFlow<Unit>(extraBufferCapacity = 4)

    private val dohBootstrapClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    private val resilientDns = object : Dns {
        private val cache = ConcurrentHashMap<String, Pair<Long, List<InetAddress>>>()
        private val ipLiteralRegex = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")

        override fun lookup(hostname: String): List<InetAddress> {
            val now = System.currentTimeMillis()
            val cached = cache[hostname]
            if (cached != null && cached.first > now && cached.second.isNotEmpty()) {
                return cached.second
            }

            try {
                val sys = Dns.SYSTEM.lookup(hostname)
                if (sys.isNotEmpty()) {
                    cache[hostname] = (now + 120_000L) to sys
                    return sys
                }
            } catch (_: UnknownHostException) {
                // Fall back to DNS-over-HTTPS using raw IP resolvers below.
            }

            val dohEndpoints = listOf(
                "https://1.1.1.1/dns-query?name=${URLEncoder.encode(hostname, "UTF-8")}&type=A",
                "https://8.8.8.8/resolve?name=${URLEncoder.encode(hostname, "UTF-8")}&type=A"
            )
            for (url in dohEndpoints) {
                val resolved = runCatching { queryDohA(url) }.getOrNull()
                if (!resolved.isNullOrEmpty()) {
                    cache[hostname] = (now + 240_000L) to resolved
                    return resolved
                }
            }

            throw UnknownHostException("Unable to resolve host \"$hostname\"")
        }

        private fun queryDohA(url: String): List<InetAddress> {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/dns-json")
                .get()
                .build()
            dohBootstrapClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val raw = resp.body?.string().orEmpty()
                val answers = JSONObject(raw).optJSONArray("Answer") ?: return emptyList()
                val out = ArrayList<InetAddress>(answers.length())
                for (i in 0 until answers.length()) {
                    val item = answers.optJSONObject(i) ?: continue
                    if (item.optInt("type") != 1) continue
                    val ip = item.optString("data", "").trim()
                    if (ipLiteralRegex.matches(ip)) {
                        runCatching { InetAddress.getByName(ip) }.getOrNull()?.let { out.add(it) }
                    }
                }
                return out
            }
        }
    }

    private val httpClient = OkHttpClient.Builder()
        .dns(resilientDns)
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    fun triggerPostsRefresh() {
        refreshSignal.tryEmit(Unit)
    }

    fun observePublicPosts(): Flow<List<Post>> = flow {
        while (currentCoroutineContext().isActive) {
            val items = fetchPublicPostsOnce()
            emit(items)
            withTimeoutOrNull(12_000L) {
                refreshSignal.first()
            }
        }
    }

    private suspend fun fetchPublicPostsOnce(): List<Post> {
        val queryObj = JSONObject().put(
            "structuredQuery",
            JSONObject()
                .put("from", JSONArray().put(JSONObject().put("collectionId", "posts")))
                .put(
                    "where",
                    JSONObject().put(
                        "fieldFilter",
                        JSONObject()
                            .put("field", JSONObject().put("fieldPath", "visibility"))
                            .put("op", "EQUAL")
                            .put("value", strVal("public"))
                    )
                )
                .put("limit", 60)
        )
        val docs = runQuery(parentDocPath = null, queryBody = queryObj, includeAuth = false)
        return docs.mapNotNull { docToPost(it) }
            .sortedWith(compareByDescending<Post> { it.isPinned }.thenBy { it.postId })
    }

    suspend fun fetchPublicProfiles(limitCount: Long = 30): List<PublicProfile> {
        val queryObj = JSONObject().put(
            "structuredQuery",
            JSONObject()
                .put("from", JSONArray().put(JSONObject().put("collectionId", "publicProfiles")))
                .put(
                    "where",
                    JSONObject().put(
                        "fieldFilter",
                        JSONObject()
                            .put("field", JSONObject().put("fieldPath", "isPublic"))
                            .put("op", "EQUAL")
                            .put("value", boolVal(true))
                    )
                )
                .put("limit", limitCount.toInt())
        )
        val docs = runQuery(parentDocPath = null, queryBody = queryObj, includeAuth = false)
        return docs.mapNotNull { docToProfile(it) }
    }

    suspend fun ensureUserAccount(user: FirebaseUser): Pair<PublicProfile, Boolean> = coroutineScope {
        val uid = user.uid
        val token = user.getIdToken(false).await()?.token
            ?: throw IllegalStateException("تعذر الحصول على رمز المصادقة من Firebase.")

        val isBootstrapAdmin = user.isEmailVerified &&
            user.email?.equals(WrestlingLimits.ADMIN_EMAIL, ignoreCase = true) == true

        val adminDeferred = async {
            if (isBootstrapAdmin) {
                true
            } else {
                runCatching { getDoc("admins/$uid", token) != null }.getOrDefault(false)
            }
        }
        val userDocDeferred = async { getDoc("users/$uid", token) }
        val profileDocDeferred = async { getDoc("publicProfiles/$uid", token) }

        val isAdmin = adminDeferred.await()
        val userDoc = userDocDeferred.await()
        val existingProfileDoc = profileDocDeferred.await()

        val createUserDeferred = if (userDoc == null) {
            val email = (user.email ?: "$uid@wrestling.local").take(254)
            val fields = JSONObject()
                .put("uid", strVal(uid))
                .put("email", strVal(email))
                .put("role", strVal("member"))
            val write = JSONObject()
                .put("update", JSONObject().put("name", "$dbPath/users/$uid").put("fields", fields))
                .put(
                    "updateTransforms",
                    JSONArray()
                        .put(serverTimeTransform("createdAt"))
                        .put(serverTimeTransform("updatedAt"))
                )
                .put("currentDocument", JSONObject().put("exists", false))
            async { commitWrites(listOf(write), token) }
        } else {
            null
        }

        val existingProfile = existingProfileDoc?.let { docToProfile(it) }
        if (existingProfile != null) {
            createUserDeferred?.await()
            return@coroutineScope existingProfile to isAdmin
        }

        val baseHandle = user.email?.substringBefore('@') ?: user.displayName ?: "wrestler"
        val handle = sanitizeHandle(baseHandle, uid)
        val displayName = (user.displayName ?: handle)
            .trim()
            .ifEmpty { "مشجع مصارعة" }
            .take(WrestlingLimits.MAX_DISPLAY_NAME)
        val avatarUrl = (user.photoUrl?.toString() ?: "").take(WrestlingLimits.MAX_CLIP_URL)

        val profileFields = JSONObject()
            .put("uid", strVal(uid))
            .put("displayName", strVal(displayName))
            .put("handle", strVal(handle))
            .put("bio", strVal("متابع لأخبار المصارعة الحرة واللقطات الحصرية"))
            .put("avatarUrl", strVal(avatarUrl))
            .put("favoritePromotion", strVal("WWE"))
            .put("isVerified", boolVal(false))
            .put("isPublic", boolVal(true))
            .put("followersCount", intVal(0L))
            .put("followingCount", intVal(0L))
            .put("postsCount", intVal(0L))

        val profileWrite = JSONObject()
            .put("update", JSONObject().put("name", "$dbPath/publicProfiles/$uid").put("fields", profileFields))
            .put(
                "updateTransforms",
                JSONArray()
                    .put(serverTimeTransform("createdAt"))
                    .put(serverTimeTransform("updatedAt"))
            )
            .put("currentDocument", JSONObject().put("exists", false))

        commitWrites(listOf(profileWrite), token)
        createUserDeferred?.await()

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
            val q = singleEqualQuery("likedPosts", "userId", userId, 100)
            runQuery(parentDocPath = "users/$userId", queryBody = q, includeAuth = true)
                .mapNotNull { docId(it) }
                .toSet()
        }
        val repostsDeferred = async {
            val q = singleEqualQuery("repostedPosts", "userId", userId, 100)
            runQuery(parentDocPath = "users/$userId", queryBody = q, includeAuth = true)
                .mapNotNull { docId(it) }
                .toSet()
        }
        val bookmarksDeferred = async {
            val q = singleEqualQuery("bookmarks", "userId", userId, 100)
            runQuery(parentDocPath = "users/$userId", queryBody = q, includeAuth = true)
                .mapNotNull { docId(it) }
                .toSet()
        }
        val followsDeferred = async {
            val q = singleEqualQuery("follows", "followerId", userId, 100)
            runQuery(parentDocPath = null, queryBody = q, includeAuth = true)
                .mapNotNull { doc ->
                    doc.optJSONObject("fields")?.let { readStr(it, "followingId") }.takeIf { !it.isNullOrBlank() }
                }
                .toSet()
        }

        UserInteractions(
            likedIds = likesDeferred.await(),
            repostedIds = repostsDeferred.await(),
            bookmarkedIds = bookmarksDeferred.await(),
            followingIds = followsDeferred.await()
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
        val token = requireAuthToken()

        val postId = generateReverseId()
        val fields = JSONObject()
            .put("postId", strVal(postId))
            .put("authorId", strVal(profile.uid))
            .put("authorName", strVal(profile.displayName.take(WrestlingLimits.MAX_DISPLAY_NAME)))
            .put("authorHandle", strVal(sanitizeHandle(profile.handle, profile.uid)))
            .put("authorAvatar", strVal(profile.avatarUrl.take(WrestlingLimits.MAX_CLIP_URL)))
            .put("authorVerified", boolVal(profile.isVerified))
            .put("content", strVal(trimmed))
            .put("promotion", strVal(promotion))
            .put("category", strVal(category.wireValue))
            .put("clipUrl", strVal(clipUrl.trim().take(WrestlingLimits.MAX_CLIP_URL)))
            .put("clipType", strVal(clipType.wireValue))
            .put("mediaPosterUrl", strVal(""))
            .put("visibility", strVal("public"))
            .put("likesCount", intVal(0L))
            .put("repostsCount", intVal(0L))
            .put("commentsCount", intVal(0L))
            .put("isPinned", boolVal(false))

        val postWrite = JSONObject()
            .put("update", JSONObject().put("name", "$dbPath/posts/$postId").put("fields", fields))
            .put(
                "updateTransforms",
                JSONArray()
                    .put(serverTimeTransform("createdAt"))
                    .put(serverTimeTransform("updatedAt"))
            )
            .put("currentDocument", JSONObject().put("exists", false))

        val profileIncWrite = incrementTransformWrite(
            docRelativePath = "publicProfiles/${profile.uid}",
            fieldName = "postsCount",
            delta = 1L
        )

        commitWrites(listOf(postWrite, profileIncWrite), token)
        triggerPostsRefresh()
        return postId
    }

    suspend fun deletePost(post: Post, currentUid: String) {
        val token = requireAuthToken()
        val writes = mutableListOf(
            JSONObject().put("delete", "$dbPath/posts/${post.postId}")
        )
        if (post.authorId == currentUid) {
            writes.add(
                incrementTransformWrite(
                    docRelativePath = "publicProfiles/$currentUid",
                    fieldName = "postsCount",
                    delta = -1L
                )
            )
        }
        commitWrites(writes, token)
        triggerPostsRefresh()
    }

    suspend fun togglePinPost(post: Post) {
        val token = requireAuthToken()
        val write = JSONObject()
            .put(
                "update",
                JSONObject()
                    .put("name", "$dbPath/posts/${post.postId}")
                    .put("fields", JSONObject().put("isPinned", boolVal(!post.isPinned)))
            )
            .put("updateMask", JSONObject().put("fieldPaths", JSONArray().put("isPinned")))
            .put("updateTransforms", JSONArray().put(serverTimeTransform("updatedAt")))
            .put("currentDocument", JSONObject().put("exists", true))
        commitWrites(listOf(write), token)
        triggerPostsRefresh()
    }

    suspend fun toggleLike(postId: String, userId: String, currentlyLiked: Boolean) {
        val token = requireAuthToken()
        val likeDoc = "users/$userId/likedPosts/$postId"
        val writes = if (currentlyLiked) {
            listOf(
                JSONObject().put("delete", "$dbPath/$likeDoc"),
                incrementTransformWrite("posts/$postId", "likesCount", -1L)
            )
        } else {
            val fields = JSONObject()
                .put("userId", strVal(userId))
                .put("postId", strVal(postId))
            listOf(
                JSONObject()
                    .put("update", JSONObject().put("name", "$dbPath/$likeDoc").put("fields", fields))
                    .put("updateTransforms", JSONArray().put(serverTimeTransform("createdAt")))
                    .put("currentDocument", JSONObject().put("exists", false)),
                incrementTransformWrite("posts/$postId", "likesCount", 1L)
            )
        }
        commitWrites(writes, token)
        triggerPostsRefresh()
    }

    suspend fun toggleRepost(postId: String, userId: String, currentlyReposted: Boolean) {
        val token = requireAuthToken()
        val repostDoc = "users/$userId/repostedPosts/$postId"
        val writes = if (currentlyReposted) {
            listOf(
                JSONObject().put("delete", "$dbPath/$repostDoc"),
                incrementTransformWrite("posts/$postId", "repostsCount", -1L)
            )
        } else {
            val fields = JSONObject()
                .put("userId", strVal(userId))
                .put("postId", strVal(postId))
            listOf(
                JSONObject()
                    .put("update", JSONObject().put("name", "$dbPath/$repostDoc").put("fields", fields))
                    .put("updateTransforms", JSONArray().put(serverTimeTransform("createdAt")))
                    .put("currentDocument", JSONObject().put("exists", false)),
                incrementTransformWrite("posts/$postId", "repostsCount", 1L)
            )
        }
        commitWrites(writes, token)
        triggerPostsRefresh()
    }

    suspend fun toggleBookmark(postId: String, userId: String, currentlyBookmarked: Boolean) {
        val token = requireAuthToken()
        val bookmarkDoc = "users/$userId/bookmarks/$postId"
        val write = if (currentlyBookmarked) {
            JSONObject().put("delete", "$dbPath/$bookmarkDoc")
        } else {
            val fields = JSONObject()
                .put("userId", strVal(userId))
                .put("postId", strVal(postId))
            JSONObject()
                .put("update", JSONObject().put("name", "$dbPath/$bookmarkDoc").put("fields", fields))
                .put("updateTransforms", JSONArray().put(serverTimeTransform("createdAt")))
                .put("currentDocument", JSONObject().put("exists", false))
        }
        commitWrites(listOf(write), token)
    }

    suspend fun fetchComments(postId: String): List<Comment> {
        val q = singleEqualQuery("comments", "postId", postId, 50)
        val docs = runQuery(parentDocPath = "posts/$postId", queryBody = q, includeAuth = false)
        return docs.mapNotNull { docToComment(it) }
            .sortedByDescending { it.commentId }
    }

    suspend fun addComment(postId: String, profile: PublicProfile, content: String): Comment {
        val trimmed = content.trim().take(WrestlingLimits.MAX_COMMENT_CONTENT)
        require(trimmed.isNotEmpty()) { "لا يمكن إرسال تعليق فارغ." }
        val token = requireAuthToken()

        val commentId = generateReverseId()
        val handle = sanitizeHandle(profile.handle, profile.uid)
        val displayName = profile.displayName.take(WrestlingLimits.MAX_DISPLAY_NAME)
        val avatar = profile.avatarUrl.take(WrestlingLimits.MAX_CLIP_URL)

        val fields = JSONObject()
            .put("commentId", strVal(commentId))
            .put("postId", strVal(postId))
            .put("authorId", strVal(profile.uid))
            .put("authorName", strVal(displayName))
            .put("authorHandle", strVal(handle))
            .put("authorAvatar", strVal(avatar))
            .put("content", strVal(trimmed))

        val commentWrite = JSONObject()
            .put(
                "update",
                JSONObject()
                    .put("name", "$dbPath/posts/$postId/comments/$commentId")
                    .put("fields", fields)
            )
            .put("updateTransforms", JSONArray().put(serverTimeTransform("createdAt")))
            .put("currentDocument", JSONObject().put("exists", false))

        val postIncWrite = incrementTransformWrite("posts/$postId", "commentsCount", 1L)
        commitWrites(listOf(commentWrite, postIncWrite), token)
        triggerPostsRefresh()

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
        val token = requireAuthToken()
        val writes = listOf(
            JSONObject().put("delete", "$dbPath/posts/$postId/comments/$commentId"),
            incrementTransformWrite("posts/$postId", "commentsCount", -1L)
        )
        commitWrites(writes, token)
        triggerPostsRefresh()
    }

    suspend fun toggleFollow(followerId: String, targetUid: String, currentlyFollowing: Boolean) {
        if (followerId == targetUid) return
        val token = requireAuthToken()
        val followId = "${followerId}_${targetUid}"
        val writes = if (currentlyFollowing) {
            listOf(
                JSONObject().put("delete", "$dbPath/follows/$followId"),
                incrementTransformWrite("publicProfiles/$targetUid", "followersCount", -1L),
                incrementTransformWrite("publicProfiles/$followerId", "followingCount", -1L)
            )
        } else {
            val fields = JSONObject()
                .put("followId", strVal(followId))
                .put("followerId", strVal(followerId))
                .put("followingId", strVal(targetUid))
            listOf(
                JSONObject()
                    .put("update", JSONObject().put("name", "$dbPath/follows/$followId").put("fields", fields))
                    .put("updateTransforms", JSONArray().put(serverTimeTransform("createdAt")))
                    .put("currentDocument", JSONObject().put("exists", false)),
                incrementTransformWrite("publicProfiles/$targetUid", "followersCount", 1L),
                incrementTransformWrite("publicProfiles/$followerId", "followingCount", 1L)
            )
        }
        commitWrites(writes, token)
    }

    suspend fun updateProfile(
        uid: String,
        displayName: String,
        handle: String,
        bio: String,
        favoritePromotion: String,
        avatarUrl: String
    ): PublicProfile {
        val token = requireAuthToken()
        val cleanName = displayName.trim().take(WrestlingLimits.MAX_DISPLAY_NAME).ifEmpty { "مشجع مصارعة" }
        val cleanHandle = sanitizeHandle(handle, uid)
        val cleanBio = bio.trim().take(WrestlingLimits.MAX_BIO)
        val cleanAvatar = avatarUrl.trim().take(WrestlingLimits.MAX_CLIP_URL)

        val fields = JSONObject()
            .put("displayName", strVal(cleanName))
            .put("handle", strVal(cleanHandle))
            .put("bio", strVal(cleanBio))
            .put("favoritePromotion", strVal(favoritePromotion))
            .put("avatarUrl", strVal(cleanAvatar))

        val write = JSONObject()
            .put("update", JSONObject().put("name", "$dbPath/publicProfiles/$uid").put("fields", fields))
            .put(
                "updateMask",
                JSONObject().put(
                    "fieldPaths",
                    JSONArray()
                        .put("displayName")
                        .put("handle")
                        .put("bio")
                        .put("favoritePromotion")
                        .put("avatarUrl")
                )
            )
            .put("updateTransforms", JSONArray().put(serverTimeTransform("updatedAt")))
            .put("currentDocument", JSONObject().put("exists", true))

        commitWrites(listOf(write), token)
        return getDoc("publicProfiles/$uid", token)?.let { docToProfile(it) }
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

    private suspend fun requireAuthToken(): String {
        val user = WrestlingApplication.auth().currentUser
            ?: throw IllegalStateException("يرجى تسجيل الدخول أولاً.")
        return user.getIdToken(false).await()?.token
            ?: throw IllegalStateException("انتهت صلاحية الجلسة، أعد تسجيل الدخول.")
    }

    private suspend fun optionalAuthToken(): String? {
        val user = WrestlingApplication.auth().currentUser ?: return null
        return runCatching { user.getIdToken(false).await()?.token }.getOrNull()
    }

    private suspend fun getDoc(relativePath: String, token: String?): JSONObject? = withContext(Dispatchers.IO) {
        val apiKey = URLEncoder.encode(BuildConfig.FIREBASE_API_KEY, "UTF-8")
        val reqBuilder = Request.Builder()
            .url("$restBase/$relativePath?key=$apiKey")
            .get()
        if (!token.isNullOrBlank()) {
            reqBuilder.header("Authorization", "Bearer $token")
        }
        httpClient.newCall(reqBuilder.build()).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (response.code == 404) return@withContext null
            if (!response.isSuccessful) {
                throw IllegalStateException(parseFirestoreError(raw, response.code))
            }
            JSONObject(raw)
        }
    }

    private suspend fun runQuery(
        parentDocPath: String?,
        queryBody: JSONObject,
        includeAuth: Boolean
    ): List<JSONObject> {
        val token = if (includeAuth) optionalAuthToken() else null
        return withContext(Dispatchers.IO) {
            val apiKey = URLEncoder.encode(BuildConfig.FIREBASE_API_KEY, "UTF-8")
            val base = if (parentDocPath.isNullOrBlank()) restBase else "$restBase/$parentDocPath"
            val reqBuilder = Request.Builder()
                .url("$base:runQuery?key=$apiKey")
                .post(queryBody.toString().toRequestBody(jsonMediaType))
            if (!token.isNullOrBlank()) {
                reqBuilder.header("Authorization", "Bearer $token")
            }
            httpClient.newCall(reqBuilder.build()).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(parseFirestoreError(raw, response.code))
                }
                val trimmed = raw.trim()
                if (trimmed.isEmpty()) return@withContext emptyList()
                val arr = JSONArray(trimmed)
                val out = ArrayList<JSONObject>(arr.length())
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val doc = item.optJSONObject("document") ?: continue
                    out.add(doc)
                }
                out
            }
        }
    }

    private suspend fun commitWrites(writes: List<JSONObject>, token: String) = withContext(Dispatchers.IO) {
        val apiKey = URLEncoder.encode(BuildConfig.FIREBASE_API_KEY, "UTF-8")
        val body = JSONObject().put("writes", JSONArray().apply {
            writes.forEach { put(it) }
        })
        val req = Request.Builder()
            .url("$restBase:commit?key=$apiKey")
            .header("Authorization", "Bearer $token")
            .post(body.toString().toRequestBody(jsonMediaType))
            .build()
        httpClient.newCall(req).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException(parseFirestoreError(raw, response.code))
            }
        }
    }

    private fun parseFirestoreError(raw: String, code: Int): String {
        val json = runCatching { JSONObject(raw) }.getOrNull()
        val msg = json?.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
        return msg ?: "خطأ في الاتصال بقاعدة البيانات ($code)."
    }

    private fun singleEqualQuery(
        collectionId: String,
        fieldPath: String,
        value: String,
        limit: Int
    ): JSONObject = JSONObject().put(
        "structuredQuery",
        JSONObject()
            .put("from", JSONArray().put(JSONObject().put("collectionId", collectionId)))
            .put(
                "where",
                JSONObject().put(
                    "fieldFilter",
                    JSONObject()
                        .put("field", JSONObject().put("fieldPath", fieldPath))
                        .put("op", "EQUAL")
                        .put("value", strVal(value))
                )
            )
            .put("limit", limit)
    )

    private fun incrementTransformWrite(
        docRelativePath: String,
        fieldName: String,
        delta: Long
    ): JSONObject = JSONObject().put(
        "transform",
        JSONObject()
            .put("document", "$dbPath/$docRelativePath")
            .put(
                "fieldTransforms",
                JSONArray()
                    .put(
                        JSONObject()
                            .put("fieldPath", fieldName)
                            .put("increment", intVal(delta))
                    )
                    .put(serverTimeTransform("updatedAt"))
            )
    )

    private fun serverTimeTransform(fieldPath: String): JSONObject =
        JSONObject()
            .put("fieldPath", fieldPath)
            .put("setToServerValue", "REQUEST_TIME")

    private fun strVal(v: String): JSONObject = JSONObject().put("stringValue", v)
    private fun boolVal(v: Boolean): JSONObject = JSONObject().put("booleanValue", v)
    private fun intVal(v: Long): JSONObject = JSONObject().put("integerValue", v.toString())

    private fun docId(doc: JSONObject): String? {
        val name = doc.optString("name", "")
        if (name.isBlank()) return null
        return name.substringAfterLast('/')
    }

    private fun readStr(fields: JSONObject, key: String, fallback: String = ""): String {
        val obj = fields.optJSONObject(key) ?: return fallback
        return if (obj.has("stringValue")) obj.optString("stringValue", fallback) else fallback
    }

    private fun readBool(fields: JSONObject, key: String, fallback: Boolean = false): Boolean {
        val obj = fields.optJSONObject(key) ?: return fallback
        return if (obj.has("booleanValue")) obj.optBoolean("booleanValue", fallback) else fallback
    }

    private fun readLong(fields: JSONObject, key: String, fallback: Long = 0L): Long {
        val obj = fields.optJSONObject(key) ?: return fallback
        return when {
            obj.has("integerValue") -> obj.optString("integerValue", "0").toLongOrNull() ?: fallback
            obj.has("doubleValue") -> obj.optDouble("doubleValue", fallback.toDouble()).toLong()
            else -> fallback
        }
    }

    private fun readTimestamp(fields: JSONObject, key: String): Timestamp? {
        val obj = fields.optJSONObject(key) ?: return null
        val raw = obj.optString("timestampValue", "").takeIf { it.isNotBlank() } ?: return null
        return runCatching {
            val instant = Instant.parse(raw)
            Timestamp(instant.epochSecond, instant.nano)
        }.getOrNull()
    }

    private fun docToPost(doc: JSONObject): Post? {
        val fields = doc.optJSONObject("fields") ?: return null
        val id = readStr(fields, "postId").ifBlank { docId(doc).orEmpty() }
        if (id.isBlank()) return null
        return Post(
            postId = id,
            authorId = readStr(fields, "authorId"),
            authorName = readStr(fields, "authorName"),
            authorHandle = readStr(fields, "authorHandle"),
            authorAvatar = readStr(fields, "authorAvatar"),
            authorVerified = readBool(fields, "authorVerified"),
            content = readStr(fields, "content"),
            promotion = readStr(fields, "promotion", "WWE"),
            category = readStr(fields, "category", "breaking"),
            clipUrl = readStr(fields, "clipUrl"),
            clipType = readStr(fields, "clipType", "none"),
            mediaPosterUrl = readStr(fields, "mediaPosterUrl"),
            visibility = readStr(fields, "visibility", "public"),
            likesCount = readLong(fields, "likesCount"),
            repostsCount = readLong(fields, "repostsCount"),
            commentsCount = readLong(fields, "commentsCount"),
            isPinned = readBool(fields, "isPinned"),
            createdAt = readTimestamp(fields, "createdAt"),
            updatedAt = readTimestamp(fields, "updatedAt")
        )
    }

    private fun docToProfile(doc: JSONObject): PublicProfile? {
        val fields = doc.optJSONObject("fields") ?: return null
        val uid = readStr(fields, "uid").ifBlank { docId(doc).orEmpty() }
        if (uid.isBlank()) return null
        return PublicProfile(
            uid = uid,
            displayName = readStr(fields, "displayName"),
            handle = readStr(fields, "handle"),
            bio = readStr(fields, "bio"),
            avatarUrl = readStr(fields, "avatarUrl"),
            favoritePromotion = readStr(fields, "favoritePromotion", "WWE"),
            isVerified = readBool(fields, "isVerified"),
            isPublic = readBool(fields, "isPublic", true),
            followersCount = readLong(fields, "followersCount"),
            followingCount = readLong(fields, "followingCount"),
            postsCount = readLong(fields, "postsCount"),
            createdAt = readTimestamp(fields, "createdAt"),
            updatedAt = readTimestamp(fields, "updatedAt")
        )
    }

    private fun docToComment(doc: JSONObject): Comment? {
        val fields = doc.optJSONObject("fields") ?: return null
        val commentId = readStr(fields, "commentId").ifBlank { docId(doc).orEmpty() }
        if (commentId.isBlank()) return null
        return Comment(
            commentId = commentId,
            postId = readStr(fields, "postId"),
            authorId = readStr(fields, "authorId"),
            authorName = readStr(fields, "authorName"),
            authorHandle = readStr(fields, "authorHandle"),
            authorAvatar = readStr(fields, "authorAvatar"),
            content = readStr(fields, "content"),
            createdAt = readTimestamp(fields, "createdAt")
        )
    }
}
