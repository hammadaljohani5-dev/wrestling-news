package studio.ai.wrestling_new.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Login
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.ai.wrestling_new.data.Post
import studio.ai.wrestling_new.data.PublicProfile
import studio.ai.wrestling_new.data.UserInteractions
import studio.ai.wrestling_new.data.WrestlingLimits
import studio.ai.wrestling_new.ui.theme.ChampionshipGold
import studio.ai.wrestling_new.ui.theme.CrimsonAccent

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
    var showEditDialog by remember { mutableStateOf(false) }

    LazyColumn {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = viewedProfile.displayName,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    if (isOwn) {
                        IconButton(onClick = onSignOut) {
                            Icon(
                                Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "تسجيل الخروج",
                                tint = CrimsonAccent
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    UserAvatar(
                        avatarUrl = viewedProfile.avatarUrl,
                        displayName = viewedProfile.displayName,
                        sizeDp = 64
                    )

                    if (isOwn) {
                        OutlinedButton(onClick = { showEditDialog = true }) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تعديل الملف")
                        }
                    } else {
                        Button(
                            onClick = { onToggleFollow(viewedProfile.uid) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFollowing) MaterialTheme.colorScheme.surfaceVariant else CrimsonAccent,
                                contentColor = if (isFollowing) MaterialTheme.colorScheme.onSurface else Color.White
                            )
                        ) {
                            Text(if (isFollowing) "تتابعه" else "متابعة")
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = viewedProfile.displayName,
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (viewedProfile.isVerified) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Filled.Verified,
                            contentDescription = null,
                            tint = ChampionshipGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = "@${viewedProfile.handle} · الاتحاد المفضل: ${viewedProfile.favoritePromotion}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (viewedProfile.bio.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = viewedProfile.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "${viewedProfile.followingCount} متابَعاً · ${viewedProfile.followersCount} متابعاً · ${userPosts.size} منشور",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }

        if (userPosts.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "لا توجد منشورات لهذا الحساب حتى الآن.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(userPosts, key = { it.postId }) { post ->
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
            title = { Text("تعديل الملف الشخصي") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(WrestlingLimits.MAX_DISPLAY_NAME) },
                        label = { Text("الاسم") },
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
                        label = { Text("النبذة") },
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
                    Text("حفظ")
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
    authError: String?,
    appSha1: String,
    onDismiss: () -> Unit,
    onGoogleSignIn: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Wrestling News",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "سجّل دخولك بحساب Google لنشر أخبار المصارعة، رفع اللقطات، والتفاعل مع الجماهير.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!authError.isNullOrBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CrimsonAccent.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = authError,
                            style = MaterialTheme.typography.labelMedium,
                            color = CrimsonAccent
                        )
                        if (appSha1.isNotBlank()) {
                            Text(
                                text = "SHA-1: $appSha1",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            TextButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(appSha1))
                                    copied = true
                                }
                            ) {
                                Text(if (copied) "تم نسخ البصمة" else "نسخ SHA-1")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onGoogleSignIn,
                enabled = !loading,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (loading) "جاري تسجيل الدخول..." else "المتابعة عبر حساب Google",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("إلغاء")
            }
        }
    )
}
