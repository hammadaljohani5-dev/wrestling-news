package studio.ai.wrestling_new.ui.components

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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
import studio.ai.wrestling_new.data.formatCountAr
import studio.ai.wrestling_new.ui.theme.ChampionshipGold
import studio.ai.wrestling_new.ui.theme.EmeraldAction
import studio.ai.wrestling_new.ui.theme.SkyReply
import studio.ai.wrestling_new.ui.theme.appAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    viewedProfile: PublicProfile,
    currentProfile: PublicProfile?,
    currentUserEmail: String = "",
    isAdmin: Boolean,
    isFollowing: Boolean,
    uploadingAvatar: Boolean = false,
    boostingFollowers: Boolean = false,
    posts: List<Post>,
    interactions: UserInteractions,
    onBack: () -> Unit,
    onToggleFollow: (String) -> Unit,
    onUpdateProfile: (displayName: String, handle: String, bio: String, favoritePromotion: String, avatarUrl: String) -> Unit,
    onUploadAvatar: (Context, Uri, (String) -> Unit) -> Unit,
    onBoostFollowers: (targetUid: String, delta: Long) -> Unit,
    onSetExactFollowers: (targetUid: String, exactCount: Long) -> Unit,
    onToggleVerifyUser: (targetUid: String, currentlyVerified: Boolean) -> Unit,
    onOpenColorPicker: () -> Unit,
    onSendAdminVerification: () -> Unit,
    onRefreshAdminStatus: () -> Unit,
    onSwitchToGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onLike: (Post) -> Unit,
    onRepost: (Post) -> Unit,
    onBookmark: (Post) -> Unit,
    onOpenComments: (Post) -> Unit,
    onSelectAuthor: (String) -> Unit,
    onSelectHashtag: (String) -> Unit,
    onDelete: (Post) -> Unit,
    onTogglePin: (Post) -> Unit,
    onSelectCommunity: (String) -> Unit = {}
) {
    val accent = MaterialTheme.appAccent
    val context = LocalContext.current
    val isOwn = currentProfile?.uid == viewedProfile.uid
    val userPosts = remember(posts, viewedProfile.uid) {
        posts.filter { it.authorId == viewedProfile.uid }
    }
    var subTab by remember(viewedProfile.uid) { mutableStateOf("posts") }
    val visiblePosts = remember(userPosts, posts, interactions.bookmarkedIds, subTab) {
        when (subTab) {
            "clips" -> userPosts.filter { it.clipType != "none" && it.clipUrl.isNotBlank() }
            "bookmarks" -> posts.filter { interactions.bookmarkedIds.contains(it.postId) }
            else -> userPosts
        }
    }
    var showEditDialog by remember { mutableStateOf(false) }
    var customFollowersText by remember(viewedProfile.uid) { mutableStateOf("") }

    val quickAvatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null && isOwn) {
            onUploadAvatar(context, uri) { dataUri ->
                onUpdateProfile(
                    viewedProfile.displayName,
                    viewedProfile.handle,
                    viewedProfile.bio,
                    viewedProfile.favoritePromotion,
                    dataUri
                )
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 88.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onOpenColorPicker) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = "لون التطبيق",
                                tint = accent.bright
                            )
                        }
                        IconButton(onClick = onSignOut) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "تسجيل الخروج",
                                tint = accent.bright
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(Color(0xFF18181B))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.arena_hero_banner),
                    contentDescription = "حلبة المصارعة",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(150.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.78f)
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
                    .padding(bottom = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .offset(y = (-34).dp)
                            .size(82.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.background)
                                .padding(4.dp)
                                .then(
                                    if (isOwn) {
                                        Modifier.clickable(enabled = !uploadingAvatar) {
                                            quickAvatarPicker.launch("image/*")
                                        }
                                    } else Modifier
                                )
                        ) {
                            UserAvatar(
                                avatarUrl = viewedProfile.avatarUrl,
                                displayName = viewedProfile.displayName,
                                sizeDp = 74
                            )
                        }
                        if (isOwn) {
                            Surface(
                                onClick = { if (!uploadingAvatar) quickAvatarPicker.launch("image/*") },
                                shape = CircleShape,
                                color = accent.primary,
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.background),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (uploadingAvatar) {
                                        CircularProgressIndicator(
                                            color = accent.onPrimary,
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.CameraAlt,
                                            contentDescription = "تغيير الصورة",
                                            tint = accent.onPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (isOwn) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenColorPicker,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.5f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Filled.Palette, contentDescription = null, tint = accent.bright, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("اللون", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = accent.bright)
                            }
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("تعديل الملف", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Button(
                            onClick = { onToggleFollow(viewedProfile.uid) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFollowing) MaterialTheme.colorScheme.surfaceVariant else accent.primary,
                                contentColor = if (isFollowing) MaterialTheme.colorScheme.onSurface else accent.onPrimary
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

                Column(modifier = Modifier.offset(y = (-16).dp)) {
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
                        if (viewedProfile.isAiBot || viewedProfile.uid.startsWith("ai_")) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = SkyReply.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, SkyReply.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = SkyReply,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "AI",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SkyReply
                                    )
                                }
                            }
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
                            color = accent.bright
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
                            text = "${formatCountAr(viewedProfile.followingCount)} يتابع",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${formatCountAr(viewedProfile.followersCount)} متابع",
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

                    if (isAdmin) {
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ChampionshipGold.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AdminPanelSettings,
                                            contentDescription = null,
                                            tint = ChampionshipGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (isOwn) "صلاحيات المشرف — زيادة المتابعين والتوثيق" else "لوحة المشرف لهذا الحساب",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ChampionshipGold
                                        )
                                    }
                                    Surface(
                                        onClick = { onToggleVerifyUser(viewedProfile.uid, viewedProfile.isVerified) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (viewedProfile.isVerified) ChampionshipGold else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = if (viewedProfile.isVerified) "موثق ✓" else "توثيق الحساب",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (viewedProfile.isVerified) Color.Black else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = "المتابعون الحاليون: ${viewedProfile.followersCount}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        100L to "+100",
                                        500L to "+500",
                                        1000L to "+1,000",
                                        10000L to "+10,000",
                                        -100L to "-100"
                                    ).forEach { (delta, label) ->
                                        Surface(
                                            onClick = {
                                                if (!boostingFollowers) {
                                                    onBoostFollowers(viewedProfile.uid, delta)
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (delta > 0) accent.primary else MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                if (delta > 0) {
                                                    Icon(
                                                        imageVector = Icons.Filled.GroupAdd,
                                                        contentDescription = null,
                                                        tint = accent.onPrimary,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                }
                                                Text(
                                                    text = label,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (delta > 0) accent.onPrimary else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = customFollowersText,
                                        onValueChange = { raw ->
                                            customFollowersText = raw.filter { it.isDigit() }.take(9)
                                        },
                                        placeholder = { Text("تعيين عدد مخصص", fontSize = 12.sp) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            val parsed = customFollowersText.toLongOrNull()
                                            if (parsed != null && !boostingFollowers) {
                                                onSetExactFollowers(viewedProfile.uid, parsed)
                                                customFollowersText = ""
                                            }
                                        },
                                        enabled = customFollowersText.isNotBlank() && !boostingFollowers,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ChampionshipGold,
                                            contentColor = Color.Black
                                        ),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = if (boostingFollowers) "..." else "تعيين",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    } else if (isOwn && currentUserEmail.equals(WrestlingLimits.ADMIN_EMAIL, ignoreCase = true)) {
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ChampionshipGold.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(
                                    text = "تفعيل صلاحيات المشرف (زيادة المتابعين)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ChampionshipGold
                                )
                                Text(
                                    text = "بريدك مسجل كحساب الإدارة، لكن البريد يحتاج تأكيداً لتفعيل صلاحيات زيادة المتابعين والتوثيق:",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = onSendAdminVerification,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ChampionshipGold,
                                            contentColor = Color.Black
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("إرسال رابط التفعيل", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = onRefreshAdminStatus,
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("تحقق الآن", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                TextButton(
                                    onClick = onSwitchToGoogle,
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text(
                                        text = "أو سجّل الدخول بنفس البريد عبر Google للتفعيل الفوري",
                                        fontSize = 11.sp,
                                        color = accent.bright,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        }

        item {
            val tabs = if (isOwn) {
                listOf("posts" to "المنشورات", "clips" to "اللقطات", "bookmarks" to "المحفوظات")
            } else {
                listOf("posts" to "المنشورات", "clips" to "اللقطات والوسائط")
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                tabs.forEach { (id, label) ->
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
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(if (active) accent.primary else Color.Transparent)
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
                        text = when (subTab) {
                            "clips" -> "لا توجد لقطات في هذا الحساب حتى الآن."
                            "bookmarks" -> "لا توجد منشورات محفوظة حتى الآن."
                            else -> "لا توجد منشورات في هذا الحساب حتى الآن."
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(visiblePosts, key = { "${subTab}_${it.postId}" }) { post ->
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
                    onTogglePin = onTogglePin,
                    onSelectCommunity = onSelectCommunity
                )
            }
        }
    }

    if (showEditDialog && isOwn) {
        var name by remember { mutableStateOf(viewedProfile.displayName) }
        var handle by remember { mutableStateOf(viewedProfile.handle) }
        var bio by remember { mutableStateOf(viewedProfile.bio) }
        var fav by remember { mutableStateOf(viewedProfile.favoritePromotion) }
        var avatarUrl by remember { mutableStateOf(viewedProfile.avatarUrl) }
        var showAvatarLinkField by remember { mutableStateOf(false) }

        val dialogAvatarPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri ->
            if (uri != null) {
                onUploadAvatar(context, uri) { dataUri ->
                    avatarUrl = dataUri
                }
            }
        }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("تعديل الملف الشخصي") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        UserAvatar(
                            avatarUrl = avatarUrl,
                            displayName = name.ifBlank { viewedProfile.displayName },
                            sizeDp = 56
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { dialogAvatarPicker.launch("image/*") },
                                    enabled = !uploadingAvatar,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    if (uploadingAvatar) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(15.dp))
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (uploadingAvatar) "جاري..." else "تغيير الصورة", fontSize = 11.sp)
                                }
                                if (avatarUrl.isNotBlank()) {
                                    IconButton(
                                        onClick = { avatarUrl = "" },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = "إزالة الصورة",
                                            tint = accent.bright,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (showAvatarLinkField) "إخفاء رابط الصورة" else "أو لصق رابط صورة مباشر",
                                fontSize = 11.sp,
                                color = accent.bright,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { showAvatarLinkField = !showAvatarLinkField }
                            )
                        }
                    }

                    if (showAvatarLinkField) {
                        OutlinedTextField(
                            value = if (avatarUrl.startsWith("data:image/")) "" else avatarUrl,
                            onValueChange = { avatarUrl = it.take(WrestlingLimits.MAX_AVATAR_URL) },
                            label = { Text("رابط صورة (https://...)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(WrestlingLimits.MAX_DISPLAY_NAME) },
                        label = { Text("الاسم الظاهر") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = handle,
                        onValueChange = { handle = it.take(WrestlingLimits.MAX_HANDLE) },
                        label = { Text("اسم المستخدم") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it.take(WrestlingLimits.MAX_BIO) },
                        label = { Text("النبذة التعريفية") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "الاتحاد المفضل",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        listOf("WWE", "AEW", "NXT", "NJPW", "TNA", "ALL").forEach { p ->
                            val active = fav == p
                            Surface(
                                onClick = { fav = p },
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) accent.primary else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = if (p == "ALL") "الكل" else p,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) accent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val safePromo = if (fav in listOf("WWE", "AEW", "NXT", "NJPW", "TNA", "ALL")) fav else "WWE"
                        onUpdateProfile(name, handle, bio, safePromo, avatarUrl)
                        showEditDialog = false
                    },
                    enabled = !uploadingAvatar,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.primary,
                        contentColor = accent.onPrimary
                    )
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
    authNotice: String? = null,
    pendingVerificationEmail: String? = null,
    appSha1: String = "",
    appSha256: String = "",
    onDismiss: () -> Unit,
    onEmailSignIn: (email: String, password: String) -> Unit,
    onEmailSignUp: (displayName: String, email: String, password: String) -> Unit,
    onForgotPassword: (email: String) -> Unit,
    onVerifyEmailContinue: () -> Unit,
    onResendVerification: () -> Unit,
    onCancelVerification: () -> Unit,
    onGoogleSignIn: () -> Unit
) {
    val accent = MaterialTheme.appAccent
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    var copiedLabel by remember(authError) { mutableStateOf<String?>(null) }
    var isRegisterMode by remember { mutableStateOf(false) }
    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val showCertHelper = !authError.isNullOrBlank() && (
        authError.contains("SHA-1", ignoreCase = true) ||
            authError.contains("certificate hash", ignoreCase = true) ||
            authError.contains("INVALID_CERT_HASH", ignoreCase = true)
        )
    val showEmailProviderHelper = !authError.isNullOrBlank() && (
        authError.contains("Email/Password", ignoreCase = true) ||
            authError.contains("غير مفعّل بعد في Firebase", ignoreCase = true)
        )

    Dialog(
        onDismissRequest = { if (!loading) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !loading,
            dismissOnClickOutside = !loading,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    accent.primary.copy(alpha = 0.22f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(top = 14.dp, start = 16.dp, end = 16.dp, bottom = 6.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        enabled = !loading,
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
                            .padding(top = 8.dp)
                    ) {
                        WrestlingBrandMark(size = 52.dp)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Saudi Wrestling News",
                            fontSize = 20.sp,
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
                        .padding(horizontal = 18.dp)
                        .padding(bottom = 18.dp)
                ) {
                    if (!pendingVerificationEmail.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(EmeraldAction.copy(alpha = 0.14f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MarkEmailRead,
                                contentDescription = null,
                                tint = EmeraldAction,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "تفعيل البريد الإلكتروني",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "أرسلنا رابط التفعيل إلى $pendingVerificationEmail. افتح بريدك (أو مجلد الرسائل غير المرغوب فيها Spam) واضغط الرابط، ثم اضغط زر الدخول بالأسفل.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onVerifyEmailContinue,
                            enabled = !loading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent.primary,
                                contentColor = accent.onPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            if (loading) {
                                CircularProgressIndicator(
                                    color = accent.onPrimary,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = if (loading) "جاري التحقق..." else "تحققت من بريدي — دخول الآن",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onResendVerification,
                            enabled = !loading,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("إعادة إرسال رابط التفعيل", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(
                            onClick = onCancelVerification,
                            enabled = !loading
                        ) {
                            Text(
                                text = "استخدام بريد أو حساب آخر",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(
                            text = "سجّل دخولك لنشر الأخبار، رفع اللقطات، والتفاعل مع الجماهير.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(14.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp)
                            ) {
                                listOf(false to "تسجيل الدخول", true to "حساب جديد").forEach { (registerTab, label) ->
                                    val active = isRegisterMode == registerTab
                                    Surface(
                                        onClick = { if (!loading) isRegisterMode = registerTab },
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (active) accent.primary else Color.Transparent,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 13.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) accent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        if (isRegisterMode) {
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                enabled = !loading,
                                label = { Text("الاسم") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                        }

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            enabled = !loading,
                            label = { Text("البريد الإلكتروني") },
                            leadingIcon = {
                                Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            enabled = !loading,
                            label = { Text("كلمة المرور") },
                            leadingIcon = {
                                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = if (showPassword) "إخفاء" else "إظهار",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (!loading) {
                                        if (isRegisterMode) {
                                            onEmailSignUp(displayName, email, password)
                                        } else {
                                            onEmailSignIn(email, password)
                                        }
                                    }
                                }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (!isRegisterMode) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                TextButton(
                                    onClick = { onForgotPassword(email) },
                                    enabled = !loading,
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                    modifier = Modifier.align(Alignment.CenterStart)
                                ) {
                                    Text(
                                        text = "نسيت كلمة المرور؟",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            Spacer(Modifier.height(12.dp))
                        }

                        Button(
                            onClick = {
                                if (isRegisterMode) {
                                    onEmailSignUp(displayName, email, password)
                                } else {
                                    onEmailSignIn(email, password)
                                }
                            },
                            enabled = !loading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent.primary,
                                contentColor = accent.onPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            if (loading) {
                                CircularProgressIndicator(
                                    color = accent.onPrimary,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = when {
                                    loading -> "جاري المتابعة..."
                                    isRegisterMode -> "إنشاء حساب بالبريد الإلكتروني"
                                    else -> "دخول بالبريد الإلكتروني"
                                },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "أو",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(12.dp))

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
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            GoogleGLogo(size = 18.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "المتابعة عبر حساب Google",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (loading && authStep.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = authStep,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (!authNotice.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(EmeraldAction.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                .border(1.dp, EmeraldAction.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = authNotice,
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldAction
                            )
                        }
                    }

                    if (!authError.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(accent.primary.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                .border(1.dp, accent.primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = authError,
                                style = MaterialTheme.typography.labelMedium,
                                color = accent.bright
                            )
                            if (showEmailProviderHelper) {
                                TextButton(
                                    onClick = {
                                        runCatching {
                                            uriHandler.openUri("https://console.firebase.google.com/project/${BuildConfig.FIREBASE_PROJECT_ID}/authentication/providers")
                                        }
                                    },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "فتح إعدادات Firebase لتفعيل البريد الإلكتروني",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent.bright
                                    )
                                }
                            }
                            if (showCertHelper && appSha1.isNotBlank()) {
                                HorizontalDivider(color = accent.primary.copy(alpha = 0.25f))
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
                                        color = accent.bright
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

                    Spacer(Modifier.height(10.dp))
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
