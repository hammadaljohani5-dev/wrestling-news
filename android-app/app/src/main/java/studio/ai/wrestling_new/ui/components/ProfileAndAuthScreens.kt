package studio.ai.wrestling_new.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import studio.ai.wrestling_new.BuildConfig
import studio.ai.wrestling_new.R
import studio.ai.wrestling_new.data.Post
import studio.ai.wrestling_new.data.PublicProfile
import studio.ai.wrestling_new.data.UserInteractions
import studio.ai.wrestling_new.data.WrestlingLimits
import studio.ai.wrestling_new.ui.theme.ChampionshipGold
import studio.ai.wrestling_new.ui.theme.CrimsonAccent
import studio.ai.wrestling_new.ui.theme.CrimsonBright

@Composable
fun ProfileScreen(
    viewedProfile: PublicProfile,
    currentProfile: PublicProfile?,
    isAdmin: Boolean,
    isFollowing: Boolean,
    posts: List<Post>,
    interactions: UserInteractions,
    onBack: () -> Unit,
    onToggleFollow: (String) -> Unit,
    onUpdateProfile: (displayName: String, handle: String, bio: String, favoritePromotion: String) -> Unit,
    onSignOut: () -> Unit,
    onLike: (Post) -> Unit,
    onRepost: (Post) -> Unit,
    onBookmark: (Post) -> Unit,
    onOpenComments: (Post) -> Unit,
    onSelectAuthor: (String) -> Unit,
    onSelectHashtag: (String) -> Unit,
    onDelete: (Post) -> Unit,
    onTogglePin: (Post) -> Unit
) {
    val isOwn = currentProfile?.uid == viewedProfile.uid
    val userPosts = remember(posts, viewedProfile.uid) {
        posts.filter { it.authorId == viewedProfile.uid }
    }
    var subTab by remember { mutableStateOf("posts") }
    val visiblePosts = remember(userPosts, subTab) {
        if (subTab == "clips") {
            userPosts.filter { it.clipType != "none" && it.clipUrl.isNotBlank() }
        } else {
            userPosts
        }
    }
    var showEditDialog by remember { mutableStateOf(false) }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "العودة للتغذية",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text(
                            text = viewedProfile.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${userPosts.size} مشاركة",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (isOwn) {
                    IconButton(onClick = onSignOut) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "تسجيل الخروج",
                            tint = CrimsonBright
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .background(Color(0xFF18181B))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.arena_hero_banner),
                    contentDescription = "حلبة المصارعة",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.75f)
                                )
                            )
                        )
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .offset(y = (-34).dp)
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.background)
                            .padding(4.dp)
                    ) {
                        UserAvatar(
                            avatarUrl = viewedProfile.avatarUrl,
                            displayName = viewedProfile.displayName,
                            sizeDp = 72
                        )
                    }

                    if (isOwn) {
                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.padding(top = 10.dp)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تعديل الملف", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = { onToggleFollow(viewedProfile.uid) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFollowing) MaterialTheme.colorScheme.surfaceVariant else CrimsonAccent,
                                contentColor = if (isFollowing) MaterialTheme.colorScheme.onSurface else Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.padding(top = 10.dp)
                        ) {
                            if (!isFollowing) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = if (isFollowing) "تتابعه" else "متابعة",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Column(modifier = Modifier.offset(y = (-18).dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = viewedProfile.displayName,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (viewedProfile.isVerified) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = ChampionshipGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "@${viewedProfile.handle}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "·",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "الاتحاد المفضل: ",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (viewedProfile.favoritePromotion == "ALL") "الكل" else viewedProfile.favoritePromotion,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = CrimsonBright
                        )
                    }

                    if (viewedProfile.bio.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = viewedProfile.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            text = "${viewedProfile.followingCount} يتابع",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${viewedProfile.followersCount} متابع",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${userPosts.size} مشاركة",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        }

        item {
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("posts" to "المنشورات", "clips" to "اللقطات والوسائط").forEach { (id, label) ->
                    val active = subTab == id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { subTab = id }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.height(44.dp)
                        ) {
                            Text(
                                text = label,
                                fontSize = 14.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(if (active) CrimsonAccent else Color.Transparent)
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        }

        if (visiblePosts.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (subTab == "clips") "لا توجد لقطات في هذا الحساب حتى الآن." else "لا توجد منشورات في هذا الحساب حتى الآن.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(visiblePosts, key = { it.postId }) { post ->
                PostCard(
                    post = post,
                    currentUid = currentProfile?.uid,
                    isAdmin = isAdmin,
                    isLiked = interactions.likedIds.contains(post.postId),
                    isReposted = interactions.repostedIds.contains(post.postId),
                    isBookmarked = interactions.bookmarkedIds.contains(post.postId),
                    onLike = onLike,
                    onRepost = onRepost,
                    onBookmark = onBookmark,
                    onOpenComments = onOpenComments,
                    onSelectAuthor = onSelectAuthor,
                    onSelectHashtag = onSelectHashtag,
                    onDelete = onDelete,
                    onTogglePin = onTogglePin
                )
            }
        }
    }

    if (showEditDialog && isOwn) {
        var name by remember { mutableStateOf(viewedProfile.displayName) }
        var handle by remember { mutableStateOf(viewedProfile.handle) }
        var bio by remember { mutableStateOf(viewedProfile.bio) }
        var fav by remember { mutableStateOf(viewedProfile.favoritePromotion) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("تعديل الملف الشخصي") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(WrestlingLimits.MAX_DISPLAY_NAME) },
                        label = { Text("الاسم الظاهر") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = handle,
                        onValueChange = { handle = it.take(WrestlingLimits.MAX_HANDLE) },
                        label = { Text("اسم المستخدم") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it.take(WrestlingLimits.MAX_BIO) },
                        label = { Text("النبذة التعريفية") },
                        maxLines = 3
                    )
                    OutlinedTextField(
                        value = fav,
                        onValueChange = { fav = it.uppercase().take(6) },
                        label = { Text("الاتحاد المفضل (WWE / AEW / NXT)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val safePromo = if (fav in listOf("WWE", "AEW", "NXT", "NJPW", "TNA", "ALL")) fav else "WWE"
                        onUpdateProfile(name, handle, bio, safePromo)
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
                ) {
                    Text("حفظ التعديلات")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
fun AuthPromptDialog(
    loading: Boolean,
    authStep: String,
    authError: String?,
    appSha1: String = "",
    appSha256: String = "",
    onDismiss: () -> Unit,
    onGoogleSignIn: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    var copiedLabel by remember(authError) { mutableStateOf<String?>(null) }
    val showCertHelper = !authError.isNullOrBlank() && (
        authError.contains("SHA-1", ignoreCase = true) ||
            authError.contains("certificate hash", ignoreCase = true) ||
            authError.contains("INVALID_CERT_HASH", ignoreCase = true)
        )

    Dialog(
        onDismissRequest = { if (!loading) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !loading,
            dismissOnClickOutside = !loading
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    CrimsonAccent.copy(alpha = 0.22f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(top = 14.dp, start = 16.dp, end = 16.dp, bottom = 6.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "إغلاق",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    ) {
                        WrestlingBrandMark(size = 54.dp)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Wrestling News",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 20.dp)
                ) {
                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = "انضم إلى مجتمع المصارعة لنشر الأخبار، رفع اللقطات، والتفاعل المباشر مع الجماهير.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(20.dp))

                    Button(
                        onClick = onGoogleSignIn,
                        enabled = !loading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF18181B),
                            disabledContainerColor = Color.White.copy(alpha = 0.88f),
                            disabledContentColor = Color(0xFF18181B)
                        ),
                        border = BorderStroke(1.dp, Color(0xFFE4E4E7)),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (loading) {
                            CircularProgressIndicator(
                                color = CrimsonAccent,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            GoogleGLogo(size = 20.dp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (loading) "جاري تسجيل الدخول..." else "المتابعة عبر حساب Google",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (loading) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = authStep.ifBlank { "جاري الاتصال بحساب Google..." },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (!authError.isNullOrBlank()) {
                        Spacer(Modifier.height(14.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CrimsonAccent.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                .border(1.dp, CrimsonAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = authError,
                                style = MaterialTheme.typography.labelMedium,
                                color = CrimsonBright
                            )
                            if (showCertHelper && appSha1.isNotBlank()) {
                                HorizontalDivider(color = CrimsonAccent.copy(alpha = 0.25f))
                                Text(
                                    text = "SHA-1:\n$appSha1",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(appSha1))
                                            copiedLabel = "تم نسخ SHA-1"
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("نسخ SHA-1", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    if (appSha256.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(appSha256))
                                                copiedLabel = "تم نسخ SHA-256"
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("نسخ SHA-256", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        runCatching {
                                            uriHandler.openUri("https://console.firebase.google.com/project/${BuildConfig.FIREBASE_PROJECT_ID}/settings/general")
                                        }
                                    },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "فتح إعدادات Firebase لإضافة البصمة",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CrimsonBright
                                    )
                                }
                                if (copiedLabel != null) {
                                    Text(
                                        text = copiedLabel.orEmpty(),
                                        fontSize = 11.sp,
                                        color = ChampionshipGold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}
