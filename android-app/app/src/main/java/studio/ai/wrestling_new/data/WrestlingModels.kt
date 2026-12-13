package studio.ai.wrestling_new.data

import com.google.firebase.Timestamp
import studio.ai.wrestling_new.BuildConfig
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.random.Random

object WrestlingLimits {
    const val MAX_DISPLAY_NAME = 60
    const val MAX_HANDLE = 32
    const val MAX_BIO = 240
    const val MAX_AVATAR_URL = 45000
    const val MAX_POST_CONTENT = 600
    const val MAX_COMMENT_CONTENT = 300
    const val MAX_CLIP_URL = 180000
    const val MAX_COMMUNITY_NAME = 60
    const val MAX_COMMUNITY_DESC = 240
    const val MAX_COMMUNITY_ALLOWED_USERS = 100
    val HANDLE_REGEX = Regex("^[a-zA-Z0-9_]+$")
    val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")
    const val ADMIN_EMAIL = "hammadaljohani5@gmail.com"
}

enum class NavTab(val label: String) {
    HOME("الرئيسية"),
    EXPLORE("استكشف"),
    COMMUNITIES("المجتمعات"),
    CLIPS("اللقطات"),
    GAME("اللعبة"),
    BOOKMARKS("المحفوظات"),
    PROFILE("ملفي")
}

enum class FeedFilterTab(val label: String) {
    LATEST("الأحدث"),
    CLIPS("لقطات الفيديو"),
    BREAKING("عاجل"),
    FOLLOWING("تتابعهم"),
    TOP("الأكثر تفاعلاً")
}

enum class PromotionFilter(val wireValue: String, val label: String) {
    ALL("ALL", "الكل"),
    WWE("WWE", "WWE"),
    AEW("AEW", "AEW"),
    NXT("NXT", "NXT"),
    NJPW("NJPW", "NJPW"),
    TNA("TNA", "TNA"),
    GENERAL("عام", "عام")
}

enum class PostCategory(val wireValue: String, val label: String) {
    BREAKING("breaking", "خبر عاجل"),
    CLIP("clip", "لقطة مميزة"),
    ANALYSIS("analysis", "نقاش وتحليل"),
    RUMOR("rumor", "إشاعة وتقارير");

    companion object {
        fun fromWire(value: String): PostCategory =
            entries.firstOrNull { it.wireValue == value } ?: BREAKING
    }
}

enum class ClipType(val wireValue: String) {
    NONE("none"),
    UPLOADED("uploaded"),
    YOUTUBE("youtube"),
    DIRECT_VIDEO("direct_video"),
    IMAGE("image");

    companion object {
        fun fromWire(value: String): ClipType =
            entries.firstOrNull { it.wireValue == value } ?: NONE
    }
}

enum class CommunityFontStyle(val wireValue: String, val label: String) {
    DEFAULT("default", "خط قياسي"),
    DISPLAY("display", "خط عريض بارز"),
    CLASSIC("classic", "خط كلاسيكي فاخر"),
    MONO("mono", "خط رقمي تقني");

    companion object {
        fun fromWire(value: String): CommunityFontStyle =
            entries.firstOrNull { it.wireValue == value } ?: DEFAULT
    }
}

enum class CommunityCardStyle(val wireValue: String, val label: String) {
    ROUNDED("rounded", "بطاقة ناعمة"),
    SHARP("sharp", "إطار حاد"),
    BANNER("banner", "غلاف سينمائي"),
    GLASS("glass", "بطاقة زجاجية");

    companion object {
        fun fromWire(value: String): CommunityCardStyle =
            entries.firstOrNull { it.wireValue == value } ?: ROUNDED
    }
}

data class AiReporterPersona(
    val uid: String,
    val displayName: String,
    val handle: String,
    val bio: String,
    val favoritePromotion: String,
    val avatarUrl: String
)

val AI_REPORTER_PERSONAS = listOf(
    AiReporterPersona(
        uid = "ai_ring_insider",
        displayName = "مراسل الحلبة AI",
        handle = "ai_ring_insider",
        bio = "حساب ذكاء اصطناعي ينشر الأخبار العاجلة والكواليس من عروض WWE والمهرجانات الكبرى.",
        favoritePromotion = "WWE",
        avatarUrl = "/src/assets/images/clip_thumb_championship_1796821504276.jpg"
    ),
    AiReporterPersona(
        uid = "ai_elite_pulse",
        displayName = "نبض النخبة AI",
        handle = "ai_elite_pulse",
        bio = "حساب ذكاء اصطناعي متخصص في أخبار AEW و NJPW والتعاقدات ونزالات النخبة.",
        favoritePromotion = "AEW",
        avatarUrl = "/src/assets/images/arena_hero_banner_1796821502724.jpg"
    ),
    AiReporterPersona(
        uid = "ai_saudi_arena",
        displayName = "ملعب السعودية AI",
        handle = "ai_saudi_arena",
        bio = "حساب ذكاء اصطناعي لتغطية عروض المصارعة في المملكة العربية السعودية وموسم الرياض.",
        favoritePromotion = "WWE",
        avatarUrl = "/src/assets/images/promo_feature_graphic_1796828142436.jpg"
    ),
    AiReporterPersona(
        uid = "ai_tactics_lab",
        displayName = "محلل النزالات AI",
        handle = "ai_tactics_lab",
        bio = "حساب ذكاء اصطناعي للتحليل الفني وتوقعات الألقاب ومتابعة مواهب NXT و TNA.",
        favoritePromotion = "NXT",
        avatarUrl = "/src/assets/images/clip_thumb_slam_1796821504120.jpg"
    )
)

data class PublicProfile(
    val uid: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val favoritePromotion: String = "WWE",
    val isVerified: Boolean = false,
    val isPublic: Boolean = true,
    val isAiBot: Boolean = false,
    val followersCount: Long = 0,
    val followingCount: Long = 0,
    val postsCount: Long = 0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class Community(
    val communityId: String = "",
    val name: String = "",
    val description: String = "",
    val promotion: String = "WWE",
    val accentColor: String = "#DC2626",
    val avatarUrl: String = "",
    val bannerUrl: String = "",
    val fontStyle: String = "default",
    val cardStyle: String = "rounded",
    val creatorId: String = "",
    val creatorName: String = "",
    val visibility: String = "private",
    val allowedUserIds: List<String> = emptyList(),
    val membersCount: Long = 0,
    val postsCount: Long = 0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class Post(
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatar: String = "",
    val authorVerified: Boolean = false,
    val authorIsAi: Boolean = false,
    val content: String = "",
    val promotion: String = "WWE",
    val category: String = "breaking",
    val clipUrl: String = "",
    val clipType: String = "none",
    val mediaPosterUrl: String = "",
    val communityId: String = "",
    val communityName: String = "",
    val visibility: String = "public",
    val allowedUserIds: List<String> = emptyList(),
    val likesCount: Long = 0,
    val repostsCount: Long = 0,
    val commentsCount: Long = 0,
    val isPinned: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class Comment(
    val commentId: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatar: String = "",
    val content: String = "",
    val createdAt: Timestamp? = null
)

data class UserInteractions(
    val likedIds: Set<String> = emptySet(),
    val repostedIds: Set<String> = emptySet(),
    val bookmarkedIds: Set<String> = emptySet(),
    val followingIds: Set<String> = emptySet(),
    val joinedCommunityIds: Set<String> = emptySet()
)

data class ParsedVideoLink(
    val valid: Boolean,
    val clipType: ClipType,
    val normalizedUrl: String
)

fun generateReverseId(): String {
    val rev = (9999999999999L - System.currentTimeMillis()).toString().padStart(13, '0')
    val chars = "abcdefghijklmnopqrstuvwxyz0123456789"
    val suffix = (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    return "${rev}_${suffix}"
}

fun sanitizeHandle(raw: String, fallbackUid: String): String {
    val cleaned = raw
        .replace(Regex("[^a-zA-Z0-9_]"), "_")
        .replace(Regex("_+"), "_")
        .trim('_')
    return if (cleaned.length >= 2 && WrestlingLimits.HANDLE_REGEX.matches(cleaned)) {
        cleaned.take(WrestlingLimits.MAX_HANDLE)
    } else {
        "wrestler_${fallbackUid.take(6)}".take(WrestlingLimits.MAX_HANDLE)
    }
}

fun resolveMediaUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    if (trimmed.startsWith("data:image/")) return trimmed
    return if (trimmed.startsWith("/")) {
        "${BuildConfig.MEDIA_BASE_URL}$trimmed"
    } else {
        trimmed
    }
}

fun parseVideoLink(rawUrl: String): ParsedVideoLink {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) {
        return ParsedVideoLink(true, ClipType.NONE, "")
    }
    if (trimmed.length > WrestlingLimits.MAX_CLIP_URL) {
        return ParsedVideoLink(false, ClipType.NONE, "")
    }
    if (trimmed.startsWith("data:image/")) {
        return ParsedVideoLink(true, ClipType.IMAGE, trimmed)
    }
    val safeProtocol = trimmed.startsWith("https://") ||
        trimmed.startsWith("http://") ||
        trimmed.startsWith("/uploads/") ||
        trimmed.startsWith("/src/assets/")
    if (!safeProtocol) {
        return ParsedVideoLink(false, ClipType.NONE, "")
    }

    try {
        if (trimmed.startsWith("http")) {
            val uri = URI(trimmed)
            val host = (uri.host ?: "").removePrefix("www.").lowercase(Locale.ROOT)
            if (host == "youtube.com" || host == "m.youtube.com") {
                val queryPairs = (uri.rawQuery ?: "").split("&").mapNotNull {
                    val idx = it.indexOf('=')
                    if (idx > 0) it.substring(0, idx) to it.substring(idx + 1) else null
                }.toMap()
                val v = queryPairs["v"]
                if (!v.isNullOrBlank()) {
                    return ParsedVideoLink(true, ClipType.YOUTUBE, "https://www.youtube.com/embed/$v?rel=0")
                }
                val path = uri.path ?: ""
                val shortsMatch = Regex("^/shorts/([a-zA-Z0-9_-]+)").find(path)
                if (shortsMatch != null) {
                    return ParsedVideoLink(
                        true,
                        ClipType.YOUTUBE,
                        "https://www.youtube.com/embed/${shortsMatch.groupValues[1]}?rel=0"
                    )
                }
                val embedMatch = Regex("^/embed/([a-zA-Z0-9_-]+)").find(path)
                if (embedMatch != null) {
                    return ParsedVideoLink(
                        true,
                        ClipType.YOUTUBE,
                        "https://www.youtube.com/embed/${embedMatch.groupValues[1]}?rel=0"
                    )
                }
            }
            if (host == "youtu.be") {
                val id = (uri.path ?: "").trimStart('/').substringBefore('/')
                if (id.isNotBlank()) {
                    return ParsedVideoLink(true, ClipType.YOUTUBE, "https://www.youtube.com/embed/$id?rel=0")
                }
            }
        }
    } catch (_: Exception) {
        return ParsedVideoLink(false, ClipType.NONE, "")
    }

    val cleanPath = trimmed.lowercase(Locale.ROOT).substringBefore('?')
    return when {
        cleanPath.endsWith(".jpg") ||
            cleanPath.endsWith(".jpeg") ||
            cleanPath.endsWith(".png") ||
            cleanPath.endsWith(".webp") -> ParsedVideoLink(true, ClipType.IMAGE, trimmed)
        trimmed.startsWith("/uploads/") -> ParsedVideoLink(true, ClipType.UPLOADED, trimmed)
        else -> ParsedVideoLink(true, ClipType.DIRECT_VIDEO, trimmed)
    }
}

fun extractYouTubeWatchUrl(embedOrUrl: String): String {
    val match = Regex("/embed/([a-zA-Z0-9_-]+)").find(embedOrUrl)
    return if (match != null) {
        "https://www.youtube.com/watch?v=${match.groupValues[1]}"
    } else {
        embedOrUrl
    }
}

fun extractYouTubeThumbnail(embedOrUrl: String): String? {
    val match = Regex("/embed/([a-zA-Z0-9_-]+)").find(embedOrUrl) ?: return null
    return "https://img.youtube.com/vi/${match.groupValues[1]}/hqdefault.jpg"
}

fun formatRelativeTimeAr(timestamp: Timestamp?): String {
    val date: Date = timestamp?.toDate() ?: return "الآن"
    val diffSec = max(0L, (System.currentTimeMillis() - date.time) / 1000L)
    if (diffSec < 60L) return "الآن"
    val diffMin = diffSec / 60L
    if (diffMin < 60L) return "منذ $diffMin د"
    val diffHr = diffMin / 60L
    if (diffHr < 24L) return "منذ $diffHr س"
    val diffDays = diffHr / 24L
    if (diffDays < 7L) return "منذ $diffDays ي"
    val formatter = SimpleDateFormat("d MMM", Locale("ar"))
    return formatter.format(date)
}

fun formatCountAr(value: Long): String {
    return when {
        value >= 1_000_000L -> String.format(Locale.US, "%.1fM", value / 1_000_000.0).replace(".0M", "M")
        value >= 10_000L -> String.format(Locale.US, "%.1fK", value / 1_000.0).replace(".0K", "K")
        else -> value.toString()
    }
}
