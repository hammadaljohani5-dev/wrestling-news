package studio.ai.wrestling_new.data

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Base64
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
import okhttp3.FormBody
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
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.URLEncoder
import java.net.UnknownHostException
import java.security.MessageDigest
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min

data class RestAuthSession(
    val uid: String,
    val email: String,
    val displayName: String,
    val photoUrl: String,
    val idToken: String,
    val refreshToken: String,
    val expiresAtMs: Long,
    val emailVerified: Boolean
)

data class AccountSyncResult(
    val profile: PublicProfile,
    val isAdmin: Boolean,
    val email: String,
    val emailVerified: Boolean
)

class FirebaseRestAuthException(
    val code: String,
    override val message: String
) : Exception(message)

class WrestlingRepository(private val appContext: Context) {
    private val dbPath =
        "projects/${BuildConfig.FIREBASE_PROJECT_ID}/databases/${BuildConfig.FIRESTORE_DB_ID}/documents"
    private val restBase = "https://firestore.googleapis.com/v1/$dbPath"
    private val authRestBase = "https://identitytoolkit.googleapis.com/v1"
    private val secureTokenUrl = "https://securetoken.googleapis.com/v1/token"
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val refreshSignal = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    private val authPrefs = appContext.getSharedPreferences("wn_auth_session", Context.MODE_PRIVATE)
    private val certSha1Hex: String by lazy { readPackageCertSha1Hex(appContext) }
    private val dnsExecutor = Executors.newCachedThreadPool()

    private val dohBootstrapClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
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

            // Query system DNS with 1.5s cap: prefer IPv4 first, retain IPv6 fallback for IPv6-only networks.
            val sysAll = runCatching {
                val fut = dnsExecutor.submit<List<InetAddress>> { Dns.SYSTEM.lookup(hostname) }
                val rawList = fut.get(1500, TimeUnit.MILLISECONDS)
                val v4 = rawList.filterIsInstance<Inet4Address>()
                val v6 = rawList.filter { it !is Inet4Address }
                v4 + v6
            }.getOrDefault(emptyList())

            if (sysAll.isNotEmpty()) {
                cache[hostname] = (now + 180_000L) to sysAll
                return sysAll
            }

            val encoded = URLEncoder.encode(hostname, "UTF-8")
            val dohEndpoints = listOf(
                "https://1.1.1.1/dns-query?name=$encoded&type=A",
                "https://8.8.8.8/resolve?name=$encoded&type=A",
                "https://1.0.0.1/dns-query?name=$encoded&type=A"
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
        .connectTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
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
                .put("limit", 80)
        )
        val docs = runQuery(parentDocPath = null, queryBody = queryObj, includeAuth = false)
        return docs.mapNotNull { docToPost(it) }
            .sortedWith(compareByDescending<Post> { it.isPinned }.thenBy { it.postId })
    }

    suspend fun fetchPublicProfiles(limitCount: Long = 40): List<PublicProfile> {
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

    suspend fun fetchPublicProfile(uid: String): PublicProfile? {
        if (uid.isBlank()) return null
        val token = optionalAuthToken()
        return getDoc("publicProfiles/$uid", token)?.let { docToProfile(it) }
    }

    suspend fun fetchCommunities(isAdmin: Boolean = false, currentUid: String? = null): List<Community> {
        if (isAdmin) {
            val queryObj = JSONObject().put(
                "structuredQuery",
                JSONObject()
                    .put("from", JSONArray().put(JSONObject().put("collectionId", "communities")))
                    .put("limit", 60)
            )
            val docs = runQuery(parentDocPath = null, queryBody = queryObj, includeAuth = true)
            return docs.mapNotNull { docToCommunity(it) }
                .sortedWith(compareByDescending<Community> { it.membersCount }.thenByDescending { it.postsCount })
        }

        val publicQuery = singleEqualQuery("communities", "visibility", "public", 50)
        val merged = linkedMapOf<String, Community>()
        val publicDocs = runCatching {
            runQuery(parentDocPath = null, queryBody = publicQuery, includeAuth = false)
        }.getOrDefault(emptyList())
        publicDocs.mapNotNull { docToCommunity(it) }.forEach { merged[it.communityId] = it }

        if (!currentUid.isNullOrBlank()) {
            val allowedQuery = singleArrayContainsQuery("communities", "allowedUserIds", currentUid, 50)
            val allowedDocs = runCatching {
                runQuery(parentDocPath = null, queryBody = allowedQuery, includeAuth = true)
            }.getOrDefault(emptyList())
            allowedDocs.mapNotNull { docToCommunity(it) }.forEach { merged[it.communityId] = it }
        }

        return merged.values.sortedWith(
            compareByDescending<Community> { it.membersCount }.thenByDescending { it.postsCount }
        )
    }

    suspend fun fetchCommunityPosts(
        communityId: String,
        isAdmin: Boolean,
        currentUid: String?
    ): List<Post> {
        val cleanId = communityId.trim()
        if (cleanId.isEmpty()) return emptyList()
        if (isAdmin) {
            val q = singleEqualQuery("posts", "communityId", cleanId, 80)
            val docs = runQuery(parentDocPath = null, queryBody = q, includeAuth = true)
            return docs.mapNotNull { docToPost(it) }
                .sortedWith(compareByDescending<Post> { it.isPinned }.thenBy { it.postId })
        }
        if (currentUid.isNullOrBlank()) return emptyList()
        val q = singleArrayContainsQuery("posts", "allowedUserIds", currentUid, 80)
        val docs = runQuery(parentDocPath = null, queryBody = q, includeAuth = true)
        return docs.mapNotNull { docToPost(it) }
            .filter { it.communityId == cleanId }
            .sortedWith(compareByDescending<Post> { it.isPinned }.thenBy { it.postId })
    }

    suspend fun createCommunity(
        profile: PublicProfile,
        name: String,
        description: String,
        promotion: String,
        accentColor: String,
        avatarUrl: String = "",
        bannerUrl: String = "",
        fontStyle: String = "default",
        cardStyle: String = "rounded",
        visibility: String = "private"
    ): Community {
        val cleanName = name.trim().take(WrestlingLimits.MAX_COMMUNITY_NAME)
        require(cleanName.isNotEmpty()) { "يرجى كتابة اسم المجتمع." }
        val cleanDesc = description.trim().take(WrestlingLimits.MAX_COMMUNITY_DESC)
        val safePromo = if (promotion in listOf("WWE", "AEW", "NXT", "NJPW", "TNA", "عام")) promotion else "WWE"
        val safeHex = if (WrestlingLimits.HEX_COLOR_REGEX.matches(accentColor.trim())) {
            accentColor.trim().uppercase()
        } else {
            "#DC2626"
        }
        val safeAvatar = avatarUrl.trim().take(WrestlingLimits.MAX_AVATAR_URL)
        val safeBanner = bannerUrl.trim().take(WrestlingLimits.MAX_AVATAR_URL)
        val safeFont = if (fontStyle in listOf("default", "display", "classic", "mono")) fontStyle else "default"
        val safeCard = if (cardStyle in listOf("rounded", "sharp", "banner", "glass")) cardStyle else "rounded"
        val safeVisibility = if (visibility == "public") "public" else "private"
        val allowedUsers = listOf(profile.uid)

        val token = requireAuthToken()
        val communityId = generateReverseId()
        val creatorName = profile.displayName.take(WrestlingLimits.MAX_DISPLAY_NAME).ifBlank { "عضو الحلبة" }

        val communityFields = JSONObject()
            .put("communityId", strVal(communityId))
            .put("name", strVal(cleanName))
            .put("description", strVal(cleanDesc))
            .put("promotion", strVal(safePromo))
            .put("accentColor", strVal(safeHex))
            .put("avatarUrl", strVal(safeAvatar))
            .put("bannerUrl", strVal(safeBanner))
            .put("fontStyle", strVal(safeFont))
            .put("cardStyle", strVal(safeCard))
            .put("creatorId", strVal(profile.uid))
            .put("creatorName", strVal(creatorName))
            .put("visibility", strVal(safeVisibility))
            .put("allowedUserIds", arrayVal(allowedUsers))
            .put("membersCount", intVal(1L))
            .put("postsCount", intVal(0L))

        val communityWrite = JSONObject()
            .put("update", JSONObject().put("name", "$dbPath/communities/$communityId").put("fields", communityFields))
            .put(
                "updateTransforms",
                JSONArray()
                    .put(serverTimeTransform("createdAt"))
                    .put(serverTimeTransform("updatedAt"))
            )
            .put("currentDocument", JSONObject().put("exists", false))

        val membershipFields = JSONObject()
            .put("userId", strVal(profile.uid))
            .put("communityId", strVal(communityId))
            .put("role", strVal("owner"))

        val membershipWrite = JSONObject()
            .put(
                "update",
                JSONObject()
                    .put("name", "$dbPath/users/${profile.uid}/joinedCommunities/$communityId")
                    .put("fields", membershipFields)
            )
            .put("updateTransforms", JSONArray().put(serverTimeTransform("createdAt")))
            .put("currentDocument", JSONObject().put("exists", false))

        commitWrites(listOf(communityWrite, membershipWrite), token)
        return Community(
            communityId = communityId,
            name = cleanName,
            description = cleanDesc,
            promotion = safePromo,
            accentColor = safeHex,
            avatarUrl = safeAvatar,
            bannerUrl = safeBanner,
            fontStyle = safeFont,
            cardStyle = safeCard,
            creatorId = profile.uid,
            creatorName = creatorName,
            visibility = safeVisibility,
            allowedUserIds = allowedUsers,
            membersCount = 1L,
            postsCount = 0L
        )
    }

    suspend fun updateCommunity(
        communityId: String,
        name: String,
        description: String,
        promotion: String,
        accentColor: String,
        avatarUrl: String,
        bannerUrl: String,
        fontStyle: String,
        cardStyle: String,
        visibility: String
    ): Community {
        val cleanName = name.trim().take(WrestlingLimits.MAX_COMMUNITY_NAME)
        require(cleanName.isNotEmpty()) { "يرجى كتابة اسم المجتمع." }
        val cleanDesc = description.trim().take(WrestlingLimits.MAX_COMMUNITY_DESC)
        val safePromo = if (promotion in listOf("WWE", "AEW", "NXT", "NJPW", "TNA", "عام")) promotion else "WWE"
        val safeHex = if (WrestlingLimits.HEX_COLOR_REGEX.matches(accentColor.trim())) {
            accentColor.trim().uppercase()
        } else {
            "#DC2626"
        }
        val safeAvatar = avatarUrl.trim().take(WrestlingLimits.MAX_AVATAR_URL)
        val safeBanner = bannerUrl.trim().take(WrestlingLimits.MAX_AVATAR_URL)
        val safeFont = if (fontStyle in listOf("default", "display", "classic", "mono")) fontStyle else "default"
        val safeCard = if (cardStyle in listOf("rounded", "sharp", "banner", "glass")) cardStyle else "rounded"
        val safeVisibility = if (visibility == "public") "public" else "private"
        val token = requireAuthToken()

        val fields = JSONObject()
            .put("name", strVal(cleanName))
            .put("description", strVal(cleanDesc))
            .put("promotion", strVal(safePromo))
            .put("accentColor", strVal(safeHex))
            .put("avatarUrl", strVal(safeAvatar))
            .put("bannerUrl", strVal(safeBanner))
            .put("fontStyle", strVal(safeFont))
            .put("cardStyle", strVal(safeCard))
            .put("visibility", strVal(safeVisibility))

        val write = JSONObject()
            .put("update", JSONObject().put("name", "$dbPath/communities/$communityId").put("fields", fields))
            .put(
                "updateMask",
                JSONObject().put(
                    "fieldPaths",
                    JSONArray()
                        .put("name")
                        .put("description")
                        .put("promotion")
                        .put("accentColor")
                        .put("avatarUrl")
                        .put("bannerUrl")
                        .put("fontStyle")
                        .put("cardStyle")
                        .put("visibility")
                )
            )
            .put("updateTransforms", JSONArray().put(serverTimeTransform("updatedAt")))
            .put("currentDocument", JSONObject().put("exists", true))

        commitWrites(listOf(write), token)
        return getDoc("communities/$communityId", token)?.let { docToCommunity(it) }
            ?: throw IllegalStateException("تعذر قراءة بيانات المجتمع بعد التحديث.")
    }

    suspend fun updateCommunityAccess(
        communityId: String,
        allowedUserIds: List<String>
    ): Community {
        val cleanIds = allowedUserIds
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(WrestlingLimits.MAX_COMMUNITY_ALLOWED_USERS)
        val token = requireAuthToken()

        val commWrite = JSONObject()
            .put(
                "update",
                JSONObject()
                    .put("name", "$dbPath/communities/$communityId")
                    .put("fields", JSONObject().put("allowedUserIds", arrayVal(cleanIds)))
            )
            .put("updateMask", JSONObject().put("fieldPaths", JSONArray().put("allowedUserIds")))
            .put("updateTransforms", JSONArray().put(serverTimeTransform("updatedAt")))
            .put("currentDocument", JSONObject().put("exists", true))

        val writes = mutableListOf(commWrite)
        val postsQuery = singleEqualQuery("posts", "communityId", communityId, 100)
        val existingPostDocs = runCatching {
            runQuery(parentDocPath = null, queryBody = postsQuery, includeAuth = true)
        }.getOrDefault(emptyList())

        for (postDoc in existingPostDocs) {
            val postId = docId(postDoc) ?: continue
            writes.add(
                JSONObject()
                    .put(
                        "update",
                        JSONObject()
                            .put("name", "$dbPath/posts/$postId")
                            .put("fields", JSONObject().put("allowedUserIds", arrayVal(cleanIds)))
                    )
                    .put("updateMask", JSONObject().put("fieldPaths", JSONArray().put("allowedUserIds")))
                    .put("updateTransforms", JSONArray().put(serverTimeTransform("updatedAt")))
                    .put("currentDocument", JSONObject().put("exists", true))
            )
        }

        commitWrites(writes, token)
        return getDoc("communities/$communityId", token)?.let { docToCommunity(it) }
            ?: throw IllegalStateException("تعذر تحديث صلاحيات المجتمع.")
    }

    suspend fun toggleJoinCommunity(userId: String, communityId: String, currentlyJoined: Boolean) {
        val token = requireAuthToken()
        val membershipDoc = "users/$userId/joinedCommunities/$communityId"
        val writes = if (currentlyJoined) {
            listOf(
                JSONObject().put("delete", "$dbPath/$membershipDoc"),
                incrementTransformWrite("communities/$communityId", "membersCount", -1L)
            )
        } else {
            val fields = JSONObject()
                .put("userId", strVal(userId))
                .put("communityId", strVal(communityId))
                .put("role", strVal("member"))
            listOf(
                JSONObject()
                    .put("update", JSONObject().put("name", "$dbPath/$membershipDoc").put("fields", fields))
                    .put("updateTransforms", JSONArray().put(serverTimeTransform("createdAt")))
                    .put("currentDocument", JSONObject().put("exists", false)),
                incrementTransformWrite("communities/$communityId", "membersCount", 1L)
            )
        }
        commitWrites(writes, token)
    }

    suspend fun publishStarterCommunities(profile: PublicProfile): List<Community> {
        val existing = runCatching { fetchCommunities(isAdmin = true, currentUid = profile.uid) }.getOrDefault(emptyList())
        val existingNames = existing.map { it.name.trim() }.toSet()
        data class StarterSpec(
            val name: String,
            val desc: String,
            val promo: String,
            val hex: String,
            val font: String,
            val card: String
        )
        val starters = listOf(
            StarterSpec("ملوك الحلبة WWE", "نقاشات عروض Raw و SmackDown وتوقعات المهرجانات الكبرى مثل WrestleMania و Royal Rumble.", "WWE", "#DC2626", "display", "banner"),
            StarterSpec("مجلس AEW و Dynamite", "تحليلات مباريات النخبة، أخبار التعاقدات، وتغطية أسبوعية لعروض Dynamite و Collision.", "AEW", "#D97706", "classic", "rounded"),
            StarterSpec("نجوم المستقبل NXT", "متابعة المواهب الصاعدة في NXT وتقييم النزالات القتالية الأسبوعية.", "NXT", "#000000", "mono", "sharp"),
            StarterSpec("أرشيف اللقطات والضربات القاضية", "شارك أقوى اللقطات الكلاسيكية والحركات الجوية التي أشعلت الجماهير.", "عام", "#9333EA", "default", "glass")
        )
        val created = mutableListOf<Community>()
        for (item in starters) {
            if (!existingNames.contains(item.name)) {
                created.add(
                    createCommunity(
                        profile = profile,
                        name = item.name,
                        description = item.desc,
                        promotion = item.promo,
                        accentColor = item.hex,
                        fontStyle = item.font,
                        cardStyle = item.card,
                        visibility = "private"
                    )
                )
            }
        }
        return created
    }

    fun restoreAuthSession(): RestAuthSession? {
        val uid = authPrefs.getString("uid", null)?.takeIf { it.isNotBlank() } ?: return null
        val idToken = authPrefs.getString("idToken", null)?.takeIf { it.isNotBlank() } ?: return null
        val refreshToken = authPrefs.getString("refreshToken", null)?.takeIf { it.isNotBlank() } ?: return null
        return RestAuthSession(
            uid = uid,
            email = authPrefs.getString("email", "") ?: "",
            displayName = authPrefs.getString("displayName", "") ?: "",
            photoUrl = authPrefs.getString("photoUrl", "") ?: "",
            idToken = idToken,
            refreshToken = refreshToken,
            expiresAtMs = authPrefs.getLong("expiresAtMs", 0L),
            emailVerified = authPrefs.getBoolean("emailVerified", false)
        )
    }

    fun clearAuthSession() {
        authPrefs.edit().clear().apply()
    }

    private fun saveAuthSession(session: RestAuthSession) {
        authPrefs.edit()
            .putString("uid", session.uid)
            .putString("email", session.email)
            .putString("displayName", session.displayName)
            .putString("photoUrl", session.photoUrl)
            .putString("idToken", session.idToken)
            .putString("refreshToken", session.refreshToken)
            .putLong("expiresAtMs", session.expiresAtMs)
            .putBoolean("emailVerified", session.emailVerified)
            .apply()
    }

    suspend fun restSignUpWithEmail(
        displayName: String,
        email: String,
        password: String
    ): RestAuthSession {
        val cleanName = displayName.trim().ifEmpty { "مشجع مصارعة" }
        val cleanEmail = email.trim()
        val signUpJson = postAuthJson(
            endpoint = "accounts:signUp",
            payload = JSONObject()
                .put("email", cleanEmail)
                .put("password", password)
                .put("returnSecureToken", true)
        )
        val uid = signUpJson.optString("localId")
        var idToken = signUpJson.optString("idToken")
        var refreshToken = signUpJson.optString("refreshToken")
        var expiresSec = signUpJson.optString("expiresIn", "3600").toLongOrNull() ?: 3600L

        val updateRes = runCatching {
            postAuthJson(
                endpoint = "accounts:update",
                payload = JSONObject()
                    .put("idToken", idToken)
                    .put("displayName", cleanName)
                    .put("returnSecureToken", true)
            )
        }.getOrNull()
        if (updateRes != null) {
            idToken = updateRes.optString("idToken", idToken).ifBlank { idToken }
            refreshToken = updateRes.optString("refreshToken", refreshToken).ifBlank { refreshToken }
            expiresSec = updateRes.optString("expiresIn", expiresSec.toString()).toLongOrNull() ?: expiresSec
        }

        val session = RestAuthSession(
            uid = uid,
            email = cleanEmail,
            displayName = cleanName,
            photoUrl = "",
            idToken = idToken,
            refreshToken = refreshToken,
            expiresAtMs = System.currentTimeMillis() + (expiresSec * 1000L),
            emailVerified = false
        )
        saveAuthSession(session)
        return session
    }

    suspend fun restSignInWithEmail(email: String, password: String): RestAuthSession {
        val cleanEmail = email.trim()
        val loginJson = postAuthJson(
            endpoint = "accounts:signInWithPassword",
            payload = JSONObject()
                .put("email", cleanEmail)
                .put("password", password)
                .put("returnSecureToken", true)
        )
        val uid = loginJson.optString("localId")
        val idToken = loginJson.optString("idToken")
        val refreshToken = loginJson.optString("refreshToken")
        val expiresSec = loginJson.optString("expiresIn", "3600").toLongOrNull() ?: 3600L
        var displayName = loginJson.optString("displayName", "")
        var photoUrl = ""
        var emailVerified = false

        val lookupUser = runCatching { lookupAccount(idToken) }.getOrNull()
        if (lookupUser != null) {
            emailVerified = lookupUser.optBoolean("emailVerified", false)
            displayName = lookupUser.optString("displayName", displayName).ifBlank { displayName }
            photoUrl = lookupUser.optString("photoUrl", "")
        }

        val session = RestAuthSession(
            uid = uid,
            email = loginJson.optString("email", cleanEmail).ifBlank { cleanEmail },
            displayName = displayName,
            photoUrl = photoUrl,
            idToken = idToken,
            refreshToken = refreshToken,
            expiresAtMs = System.currentTimeMillis() + (expiresSec * 1000L),
            emailVerified = emailVerified
        )
        saveAuthSession(session)
        return session
    }

    suspend fun restVerifyEmailAndRefresh(): RestAuthSession? {
        val current = restoreAuthSession() ?: return null
        val refreshed = refreshRestToken(current)
        val lookupUser = lookupAccount(refreshed.idToken)
        val verified = lookupUser?.optBoolean("emailVerified", false) ?: false
        val updated = refreshed.copy(
            emailVerified = verified,
            displayName = lookupUser?.optString("displayName", refreshed.displayName)
                ?.ifBlank { refreshed.displayName } ?: refreshed.displayName,
            photoUrl = lookupUser?.optString("photoUrl", refreshed.photoUrl)
                ?.ifBlank { refreshed.photoUrl } ?: refreshed.photoUrl
        )
        saveAuthSession(updated)
        return updated
    }

    suspend fun restResendVerificationEmail() {
        val session = refreshRestSessionIfNeeded(force = false)
            ?: throw IllegalStateException("انتهت الجلسة، سجل الدخول بالبريد مرة أخرى.")
        postAuthJson(
            endpoint = "accounts:sendOobCode",
            payload = JSONObject()
                .put("requestType", "VERIFY_EMAIL")
                .put("idToken", session.idToken)
        )
    }

    suspend fun restSendPasswordReset(email: String) {
        postAuthJson(
            endpoint = "accounts:sendOobCode",
            payload = JSONObject()
                .put("requestType", "PASSWORD_RESET")
                .put("email", email.trim())
        )
    }

    suspend fun ensureUserAccount(user: FirebaseUser): AccountSyncResult {
        val token = user.getIdToken(false).await()?.token
            ?: throw IllegalStateException("تعذر الحصول على رمز المصادقة من Firebase.")
        return ensureUserAccountInternal(
            uid = user.uid,
            email = user.email,
            displayName = user.displayName,
            photoUrl = user.photoUrl?.toString(),
            emailVerified = user.isEmailVerified,
            token = token
        )
    }

    suspend fun ensureRestUserAccount(session: RestAuthSession): AccountSyncResult {
        val activeSession = refreshRestSessionIfNeeded(force = false) ?: session
        return ensureUserAccountInternal(
            uid = activeSession.uid,
            email = activeSession.email,
            displayName = activeSession.displayName,
            photoUrl = activeSession.photoUrl,
            emailVerified = activeSession.emailVerified,
            token = activeSession.idToken
        )
    }

    private suspend fun ensureUserAccountInternal(
        uid: String,
        email: String?,
        displayName: String?,
        photoUrl: String?,
        emailVerified: Boolean,
        token: String
    ): AccountSyncResult = coroutineScope {
        val isBootstrapAdmin = emailVerified &&
            email?.equals(WrestlingLimits.ADMIN_EMAIL, ignoreCase = true) == true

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
            val safeEmail = (email?.takeIf { it.isNotBlank() } ?: "$uid@wrestling.local").take(254)
            val fields = JSONObject()
                .put("uid", strVal(uid))
                .put("email", strVal(safeEmail))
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
            return@coroutineScope AccountSyncResult(
                profile = existingProfile,
                isAdmin = isAdmin,
                email = email.orEmpty(),
                emailVerified = emailVerified
            )
        }

        val baseHandle = email?.substringBefore('@')?.takeIf { it.isNotBlank() }
            ?: displayName?.takeIf { it.isNotBlank() }
            ?: "wrestler"
        val handle = sanitizeHandle(baseHandle, uid)
        val safeName = (displayName?.takeIf { it.isNotBlank() } ?: handle)
            .trim()
            .ifEmpty { "مشجع مصارعة" }
            .take(WrestlingLimits.MAX_DISPLAY_NAME)
        val safeAvatar = (photoUrl ?: "").take(WrestlingLimits.MAX_AVATAR_URL)

        val profileFields = JSONObject()
            .put("uid", strVal(uid))
            .put("displayName", strVal(safeName))
            .put("handle", strVal(handle))
            .put("bio", strVal("متابع لأخبار المصارعة الحرة واللقطات الحصرية"))
            .put("avatarUrl", strVal(safeAvatar))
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
            displayName = safeName,
            handle = handle,
            bio = "متابع لأخبار المصارعة الحرة واللقطات الحصرية",
            avatarUrl = safeAvatar,
            favoritePromotion = "WWE",
            isVerified = false,
            isPublic = true
        )
        AccountSyncResult(
            profile = created,
            isAdmin = isAdmin,
            email = email.orEmpty(),
            emailVerified = emailVerified
        )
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
        val communitiesDeferred = async {
            val q = singleEqualQuery("joinedCommunities", "userId", userId, 100)
            runQuery(parentDocPath = "users/$userId", queryBody = q, includeAuth = true)
                .mapNotNull { docId(it) }
                .toSet()
        }

        UserInteractions(
            likedIds = likesDeferred.await(),
            repostedIds = repostsDeferred.await(),
            bookmarkedIds = bookmarksDeferred.await(),
            followingIds = followsDeferred.await(),
            joinedCommunityIds = communitiesDeferred.await()
        )
    }

    suspend fun createPost(
        profile: PublicProfile,
        content: String,
        promotion: String,
        category: PostCategory,
        clipUrl: String,
        clipType: ClipType,
        communityId: String = "",
        communityName: String = "",
        communityVisibility: String = "public",
        communityAllowedUserIds: List<String> = emptyList(),
        authorIsAi: Boolean = false
    ): String {
        val trimmed = content.trim().take(WrestlingLimits.MAX_POST_CONTENT)
        require(trimmed.isNotEmpty()) { "لا يمكن نشر مشاركة فارغة." }
        val token = requireAuthToken()

        val postId = generateReverseId()
        val cleanCommunityId = communityId.trim().take(128)
        val cleanCommunityName = if (cleanCommunityId.isNotEmpty()) {
            communityName.trim().take(WrestlingLimits.MAX_COMMUNITY_NAME)
        } else {
            ""
        }
        val isPrivateCommunityPost = cleanCommunityId.isNotEmpty() && communityVisibility == "private"

        val fields = JSONObject()
            .put("postId", strVal(postId))
            .put("authorId", strVal(profile.uid))
            .put("authorName", strVal(profile.displayName.take(WrestlingLimits.MAX_DISPLAY_NAME)))
            .put("authorHandle", strVal(sanitizeHandle(profile.handle, profile.uid)))
            .put("authorAvatar", strVal(profile.avatarUrl.take(WrestlingLimits.MAX_AVATAR_URL)))
            .put("authorVerified", boolVal(profile.isVerified))
            .put("authorIsAi", boolVal(authorIsAi || profile.isAiBot))
            .put("content", strVal(trimmed))
            .put("promotion", strVal(promotion))
            .put("category", strVal(category.wireValue))
            .put("clipUrl", strVal(clipUrl.trim().take(WrestlingLimits.MAX_CLIP_URL)))
            .put("clipType", strVal(clipType.wireValue))
            .put("mediaPosterUrl", strVal(""))
            .put("communityId", strVal(cleanCommunityId))
            .put("communityName", strVal(cleanCommunityName))
            .put("visibility", strVal(if (isPrivateCommunityPost) "community" else "public"))
            .put("likesCount", intVal(0L))
            .put("repostsCount", intVal(0L))
            .put("commentsCount", intVal(0L))
            .put("isPinned", boolVal(false))

        if (isPrivateCommunityPost) {
            val allowed = (listOf(profile.uid) + communityAllowedUserIds)
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .take(WrestlingLimits.MAX_COMMUNITY_ALLOWED_USERS)
            fields.put("allowedUserIds", arrayVal(allowed))
        }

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

        val writes = mutableListOf(postWrite, profileIncWrite)
        if (cleanCommunityId.isNotEmpty()) {
            writes.add(incrementTransformWrite("communities/$cleanCommunityId", "postsCount", 1L))
        }

        commitWrites(writes, token)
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
        if (post.communityId.isNotBlank()) {
            val commExists = runCatching { getDoc("communities/${post.communityId}", token) != null }.getOrDefault(false)
            if (commExists) {
                writes.add(incrementTransformWrite("communities/${post.communityId}", "postsCount", -1L))
            }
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
        val avatar = profile.avatarUrl.take(WrestlingLimits.MAX_AVATAR_URL)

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
        val cleanAvatar = avatarUrl.trim().take(WrestlingLimits.MAX_AVATAR_URL)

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

    suspend fun updateProfileFollowers(targetUid: String, nextFollowersCount: Long): PublicProfile? {
        val token = requireAuthToken()
        val safeCount = max(0L, nextFollowersCount)
        val write = JSONObject()
            .put(
                "update",
                JSONObject()
                    .put("name", "$dbPath/publicProfiles/$targetUid")
                    .put("fields", JSONObject().put("followersCount", intVal(safeCount)))
            )
            .put("updateMask", JSONObject().put("fieldPaths", JSONArray().put("followersCount")))
            .put("updateTransforms", JSONArray().put(serverTimeTransform("updatedAt")))
            .put("currentDocument", JSONObject().put("exists", true))
        commitWrites(listOf(write), token)
        return getDoc("publicProfiles/$targetUid", token)?.let { docToProfile(it) }
    }

    suspend fun toggleVerifyUser(targetUid: String, nextVerified: Boolean): PublicProfile? {
        val token = requireAuthToken()
        val write = JSONObject()
            .put(
                "update",
                JSONObject()
                    .put("name", "$dbPath/publicProfiles/$targetUid")
                    .put("fields", JSONObject().put("isVerified", boolVal(nextVerified)))
            )
            .put("updateMask", JSONObject().put("fieldPaths", JSONArray().put("isVerified")))
            .put("updateTransforms", JSONArray().put(serverTimeTransform("updatedAt")))
            .put("currentDocument", JSONObject().put("exists", true))
        commitWrites(listOf(write), token)
        return getDoc("publicProfiles/$targetUid", token)?.let { docToProfile(it) }
    }

    suspend fun compressImageToDataUri(
        context: Context,
        uri: Uri,
        maxDim: Int,
        maxChars: Int,
        startQuality: Int = 82
    ): String = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            ?: throw IllegalStateException("تعذر قراءة الصورة المختارة.")

        val srcW = bounds.outWidth
        val srcH = bounds.outHeight
        if (srcW <= 0 || srcH <= 0) {
            throw IllegalStateException("الصورة المختارة غير صالحة أو تالفة.")
        }

        var sampleSize = 1
        while ((srcW / sampleSize) > maxDim * 2 || (srcH / sampleSize) > maxDim * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
            ?: throw IllegalStateException("تعذر فك ترميز الصورة.")

        val orientation = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val oriented = applyExifRotation(decoded, orientation)
        val longest = max(oriented.width, oriented.height)
        var working = if (longest > maxDim) {
            val scale = maxDim.toFloat() / longest.toFloat()
            val targetW = max(1, (oriented.width * scale).toInt())
            val targetH = max(1, (oriented.height * scale).toInt())
            Bitmap.createScaledBitmap(oriented, targetW, targetH, true).also {
                if (oriented !== decoded) oriented.recycle()
                decoded.recycle()
            }
        } else {
            if (oriented !== decoded) decoded.recycle()
            oriented
        }

        var quality = startQuality
        var encodedUri = ""
        repeat(8) {
            val out = ByteArrayOutputStream()
            working.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            val candidate = "data:image/jpeg;base64,$b64"
            encodedUri = candidate
            if (candidate.length <= maxChars) {
                if (!working.isRecycled) working.recycle()
                return@withContext candidate
            }
            if (quality > 44) {
                quality -= 12
            } else {
                val nextW = max(96, (working.width * 0.78f).toInt())
                val nextH = max(96, (working.height * 0.78f).toInt())
                val shrunk = Bitmap.createScaledBitmap(working, nextW, nextH, true)
                if (shrunk !== working && !working.isRecycled) working.recycle()
                working = shrunk
                quality = 62
            }
        }
        if (!working.isRecycled) working.recycle()
        if (encodedUri.length > maxChars) {
            throw IllegalStateException("حجم الصورة كبير جداً حتى بعد الضغط. اختر صورة أصغر.")
        }
        encodedUri
    }

    private fun applyExifRotation(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    suspend fun uploadAvatar(context: Context, uri: Uri): String =
        compressImageToDataUri(
            context = context,
            uri = uri,
            maxDim = 200,
            maxChars = WrestlingLimits.MAX_AVATAR_URL - 1500,
            startQuality = 82
        )

    suspend fun uploadCommunityImage(context: Context, uri: Uri): String =
        compressImageToDataUri(
            context = context,
            uri = uri,
            maxDim = 480,
            maxChars = WrestlingLimits.MAX_AVATAR_URL - 1500,
            startQuality = 80
        )

    suspend fun uploadMediaClip(context: Context, uri: Uri): Pair<String, ClipType> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri) ?: "application/octet-stream"

        // Images are compressed reliably into crisp JPEG data URIs so they never depend on external auth redirects.
        if (mimeType.startsWith("image/")) {
            val dataUri = compressImageToDataUri(
                context = context,
                uri = uri,
                maxDim = 760,
                maxChars = WrestlingLimits.MAX_CLIP_URL - 4000,
                startQuality = 84
            )
            return@withContext dataUri to ClipType.IMAGE
        }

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

        val uploadClient = httpClient.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()

        val request = Request.Builder()
            .url("${BuildConfig.MEDIA_BASE_URL}/api/upload-clip")
            .post(requestBody)
            .build()

        uploadClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            val contentType = response.header("Content-Type").orEmpty()
            if (response.code in 300..399 || contentType.contains("text/html", ignoreCase = true)) {
                throw IllegalStateException("خادم رفع الفيديو المباشر محمي حالياً. الصق رابط YouTube أو رابط MP4 مباشر، أو ارفع صورة.")
            }
            val json = runCatching { JSONObject(raw) }.getOrNull()
            if (!response.isSuccessful) {
                val msg = json?.optString("error")?.takeIf { it.isNotBlank() }
                    ?: "تعذر رفع الفيديو (كود ${response.code}). الصق رابط YouTube أو MP4 مباشر."
                throw IllegalStateException(msg)
            }
            val url = json?.optString("url").orEmpty()
            if (url.isBlank()) {
                throw IllegalStateException("لم يُرجع الخادم رابط اللقطة.")
            }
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

    suspend fun ensureAiReporterProfiles(): Map<String, PublicProfile> {
        val token = requireAuthToken()
        val result = linkedMapOf<String, PublicProfile>()
        for (persona in AI_REPORTER_PERSONAS) {
            val existing = getDoc("publicProfiles/${persona.uid}", token)?.let { docToProfile(it) }
            if (existing != null) {
                result[persona.uid] = existing
            } else {
                val fields = JSONObject()
                    .put("uid", strVal(persona.uid))
                    .put("displayName", strVal(persona.displayName))
                    .put("handle", strVal(persona.handle))
                    .put("bio", strVal(persona.bio))
                    .put("avatarUrl", strVal(persona.avatarUrl))
                    .put("favoritePromotion", strVal(persona.favoritePromotion))
                    .put("isVerified", boolVal(true))
                    .put("isPublic", boolVal(true))
                    .put("isAiBot", boolVal(true))
                    .put("followersCount", intVal(1200L))
                    .put("followingCount", intVal(0L))
                    .put("postsCount", intVal(0L))

                val write = JSONObject()
                    .put("update", JSONObject().put("name", "$dbPath/publicProfiles/${persona.uid}").put("fields", fields))
                    .put(
                        "updateTransforms",
                        JSONArray()
                            .put(serverTimeTransform("createdAt"))
                            .put(serverTimeTransform("updatedAt"))
                    )
                    .put("currentDocument", JSONObject().put("exists", false))

                commitWrites(listOf(write), token)
                result[persona.uid] = PublicProfile(
                    uid = persona.uid,
                    displayName = persona.displayName,
                    handle = persona.handle,
                    bio = persona.bio,
                    avatarUrl = persona.avatarUrl,
                    favoritePromotion = persona.favoritePromotion,
                    isVerified = true,
                    isPublic = true,
                    isAiBot = true,
                    followersCount = 1200L
                )
            }
        }
        return result
    }

    suspend fun generateAndPublishAiNews(
        reporterId: String,
        topic: String,
        count: Int,
        community: Community?
    ): Int {
        val payload = JSONObject()
            .put("reporterId", reporterId.ifBlank { "all" })
            .put("topic", topic.trim())
            .put("count", count.coerceIn(1, 4))

        val aiClient = httpClient.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()

        val req = Request.Builder()
            .url("${BuildConfig.MEDIA_BASE_URL}/api/ai/generate-news")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        val generatedPosts = withContext(Dispatchers.IO) {
            aiClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val contentType = resp.header("Content-Type").orEmpty()
                if (resp.code in 300..399 || contentType.contains("text/html", ignoreCase = true)) {
                    throw IllegalStateException("خادم الذكاء الاصطناعي محمي حالياً، استخدم لوحة الويب أو تأكد من اتصال الخادم.")
                }
                val json = runCatching { JSONObject(raw) }.getOrNull()
                if (!resp.isSuccessful) {
                    val errMsg = json?.optString("error")?.takeIf { it.isNotBlank() }
                        ?: "تعذر توليد أخبار الذكاء الاصطناعي (كود ${resp.code})."
                    throw IllegalStateException(errMsg)
                }
                val arr = json?.optJSONArray("posts")
                    ?: throw IllegalStateException("لم يرجع الخادم أخباراً قابلة للنشر.")
                arr
            }
        }

        val botProfiles = ensureAiReporterProfiles()
        var published = 0
        for (i in 0 until generatedPosts.length()) {
            val item = generatedPosts.optJSONObject(i) ?: continue
            val botId = item.optString("botId")
            val botProfile = botProfiles[botId] ?: botProfiles.values.firstOrNull() ?: continue
            val promoRaw = item.optString("promotion", botProfile.favoritePromotion)
            val safePromo = if (promoRaw in listOf("WWE", "AEW", "NXT", "NJPW", "TNA", "عام")) promoRaw else "WWE"
            val category = PostCategory.fromWire(item.optString("category", "analysis"))
            val content = item.optString("content", "").trim()
            if (content.length < 10) continue

            createPost(
                profile = botProfile,
                content = content,
                promotion = safePromo,
                category = category,
                clipUrl = "",
                clipType = ClipType.NONE,
                communityId = community?.communityId.orEmpty(),
                communityName = community?.name.orEmpty(),
                communityVisibility = community?.visibility ?: "public",
                communityAllowedUserIds = community?.allowedUserIds.orEmpty(),
                authorIsAi = true
            )
            published += 1
        }
        return published
    }

    private suspend fun requireAuthToken(): String {
        val firebaseUser = WrestlingApplication.auth().currentUser
        if (firebaseUser != null) {
            return firebaseUser.getIdToken(false).await()?.token
                ?: throw IllegalStateException("انتهت صلاحية الجلسة، أعد تسجيل الدخول.")
        }
        val restSession = refreshRestSessionIfNeeded(force = false)
            ?: throw IllegalStateException("يرجى تسجيل الدخول أولاً.")
        return restSession.idToken
    }

    private suspend fun optionalAuthToken(): String? {
        val firebaseUser = WrestlingApplication.auth().currentUser
        if (firebaseUser != null) {
            return runCatching { firebaseUser.getIdToken(false).await()?.token }.getOrNull()
        }
        return runCatching { refreshRestSessionIfNeeded(force = false)?.idToken }.getOrNull()
    }

    private suspend fun lookupAccount(idToken: String): JSONObject? {
        val res = postAuthJson(
            endpoint = "accounts:lookup",
            payload = JSONObject().put("idToken", idToken)
        )
        return res.optJSONArray("users")?.optJSONObject(0)
    }

    private suspend fun refreshRestSessionIfNeeded(force: Boolean): RestAuthSession? {
        val current = restoreAuthSession() ?: return null
        val needsRefresh = force || System.currentTimeMillis() >= (current.expiresAtMs - 90_000L)
        if (!needsRefresh) return current
        return refreshRestToken(current)
    }

    private suspend fun refreshRestToken(current: RestAuthSession): RestAuthSession = withContext(Dispatchers.IO) {
        val apiKey = URLEncoder.encode(BuildConfig.FIREBASE_API_KEY, "UTF-8")
        val form = FormBody.Builder()
            .add("grant_type", "refresh_token")
            .add("refresh_token", current.refreshToken)
            .build()
        val reqBuilder = Request.Builder()
            .url("$secureTokenUrl?key=$apiKey")
            .post(form)
        addAndroidAppHeaders(reqBuilder)
        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val code = parseAuthErrorCode(raw, resp.code)
                if (code.contains("TOKEN_EXPIRED") || code.contains("USER_NOT_FOUND") || code.contains("INVALID_REFRESH_TOKEN")) {
                    clearAuthSession()
                }
                throw FirebaseRestAuthException(code, "تعذر تجديد جلسة الحساب ($code).")
            }
            val json = JSONObject(raw)
            val newIdToken = json.optString("id_token", current.idToken).ifBlank { current.idToken }
            val newRefresh = json.optString("refresh_token", current.refreshToken).ifBlank { current.refreshToken }
            val expiresSec = json.optString("expires_in", "3600").toLongOrNull() ?: 3600L
            val updated = current.copy(
                idToken = newIdToken,
                refreshToken = newRefresh,
                expiresAtMs = System.currentTimeMillis() + (expiresSec * 1000L)
            )
            saveAuthSession(updated)
            updated
        }
    }

    private suspend fun postAuthJson(endpoint: String, payload: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val apiKey = URLEncoder.encode(BuildConfig.FIREBASE_API_KEY, "UTF-8")
        val reqBuilder = Request.Builder()
            .url("$authRestBase/$endpoint?key=$apiKey")
            .post(payload.toString().toRequestBody(jsonMediaType))
        addAndroidAppHeaders(reqBuilder)
        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val code = parseAuthErrorCode(raw, resp.code)
                throw FirebaseRestAuthException(code, code)
            }
            if (raw.isBlank()) JSONObject() else JSONObject(raw)
        }
    }

    private fun addAndroidAppHeaders(reqBuilder: Request.Builder) {
        reqBuilder.header("X-Android-Package", appContext.packageName)
        if (certSha1Hex.isNotBlank()) {
            reqBuilder.header("X-Android-Cert", certSha1Hex)
        }
    }

    private fun parseAuthErrorCode(raw: String, httpCode: Int): String {
        val json = runCatching { JSONObject(raw) }.getOrNull()
        val msg = json?.optJSONObject("error")?.optString("message")?.trim()
        return if (!msg.isNullOrBlank()) msg else "HTTP_$httpCode"
    }

    @Suppress("DEPRECATION")
    private fun readPackageCertSha1Hex(context: Context): String = runCatching {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.GET_SIGNING_CERTIFICATES
            ).signingInfo?.apkContentsSigners
        } else {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.GET_SIGNATURES
            ).signatures
        }
        val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return@runCatching ""
        MessageDigest.getInstance("SHA-1").digest(certBytes).joinToString("") { "%02X".format(it) }
    }.getOrDefault("")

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
        val msg = json?.optJSONObject("error")?.optString("message")?.trim().orEmpty()
        val status = json?.optJSONObject("error")?.optString("status")?.trim().orEmpty()
        return when {
            code == 401 || status == "UNAUTHENTICATED" ->
                "انتهت جلسة الدخول، يرجى إعادة تسجيل الدخول."
            code == 403 || status == "PERMISSION_DENIED" || msg.contains("permissions", ignoreCase = true) ->
                "ليست لديك صلاحية لتنفيذ هذا الإجراء حالياً."
            code == 404 || status == "NOT_FOUND" ->
                "العنصر المطلوب غير موجود أو تم حذفه."
            status == "RESOURCE_EXHAUSTED" || msg.contains("Quota", ignoreCase = true) ->
                "تم بلوغ الحد اليومي لقاعدة البيانات، يرجى المحاولة لاحقاً."
            status == "ALREADY_EXISTS" ->
                "هذا العنصر مسجل بالفعل."
            code == 429 || code >= 500 || status == "UNAVAILABLE" || status == "DEADLINE_EXCEEDED" ->
                "الخادم مزدحم حالياً، أعد المحاولة بعد لحظات."
            msg.isNotBlank() ->
                "تعذر إتمام الطلب: $msg"
            else ->
                "خطأ في الاتصال بقاعدة البيانات ($code)."
        }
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

    private fun singleArrayContainsQuery(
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
                        .put("op", "ARRAY_CONTAINS")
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
    private fun arrayVal(items: List<String>): JSONObject {
        val valuesArr = JSONArray().apply {
            items.forEach { put(strVal(it)) }
        }
        return JSONObject().put("arrayValue", JSONObject().put("values", valuesArr))
    }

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

    private fun readStrList(fields: JSONObject, key: String): List<String> {
        val obj = fields.optJSONObject(key)?.optJSONObject("arrayValue") ?: return emptyList()
        val values = obj.optJSONArray("values") ?: return emptyList()
        val out = ArrayList<String>(values.length())
        for (i in 0 until values.length()) {
            val s = values.optJSONObject(i)?.optString("stringValue", "").orEmpty().trim()
            if (s.isNotBlank()) out.add(s)
        }
        return out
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
            authorIsAi = readBool(fields, "authorIsAi"),
            content = readStr(fields, "content"),
            promotion = readStr(fields, "promotion", "WWE"),
            category = readStr(fields, "category", "breaking"),
            clipUrl = readStr(fields, "clipUrl"),
            clipType = readStr(fields, "clipType", "none"),
            mediaPosterUrl = readStr(fields, "mediaPosterUrl"),
            communityId = readStr(fields, "communityId"),
            communityName = readStr(fields, "communityName"),
            visibility = readStr(fields, "visibility", "public"),
            allowedUserIds = readStrList(fields, "allowedUserIds"),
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
            isAiBot = readBool(fields, "isAiBot"),
            followersCount = readLong(fields, "followersCount"),
            followingCount = readLong(fields, "followingCount"),
            postsCount = readLong(fields, "postsCount"),
            createdAt = readTimestamp(fields, "createdAt"),
            updatedAt = readTimestamp(fields, "updatedAt")
        )
    }

    private fun docToCommunity(doc: JSONObject): Community? {
        val fields = doc.optJSONObject("fields") ?: return null
        val communityId = readStr(fields, "communityId").ifBlank { docId(doc).orEmpty() }
        if (communityId.isBlank()) return null
        return Community(
            communityId = communityId,
            name = readStr(fields, "name"),
            description = readStr(fields, "description"),
            promotion = readStr(fields, "promotion", "WWE"),
            accentColor = readStr(fields, "accentColor", "#DC2626"),
            avatarUrl = readStr(fields, "avatarUrl"),
            bannerUrl = readStr(fields, "bannerUrl"),
            fontStyle = readStr(fields, "fontStyle", "default"),
            cardStyle = readStr(fields, "cardStyle", "rounded"),
            creatorId = readStr(fields, "creatorId"),
            creatorName = readStr(fields, "creatorName"),
            visibility = readStr(fields, "visibility", "private"),
            allowedUserIds = readStrList(fields, "allowedUserIds"),
            membersCount = readLong(fields, "membersCount"),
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
