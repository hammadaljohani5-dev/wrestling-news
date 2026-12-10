package studio.ai.wrestling_new.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import studio.ai.wrestling_new.data.Post
import studio.ai.wrestling_new.data.PostCategory
import studio.ai.wrestling_new.data.formatRelativeTimeAr
import studio.ai.wrestling_new.data.resolveMediaUrl
import studio.ai.wrestling_new.ui.theme.ChampionshipGold
import studio.ai.wrestling_new.ui.theme.CrimsonAccent
import studio.ai.wrestling_new.ui.theme.EmeraldAction

@Composable
fun UserAvatar(
    avatarUrl: String,
    displayName: String,
    sizeDp: Int = 42,
    modifier: Modifier = Modifier
) {
    val resolved = remember(avatarUrl) { resolveMediaUrl(avatarUrl) }
    val initial = remember(displayName) {
        displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "W"
    }
    if (resolved.isNotBlank()) {
        AsyncImage(
            model = resolved,
            contentDescription = displayName,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
    } else {
        Box(
            modifier = modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(CrimsonAccent),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Suppress("DEPRECATION")
@Composable
fun PostCard(
    post: Post,
    currentUid: String?,
    isAdmin: Boolean,
    isLiked: Boolean,
    isReposted: Boolean,
    isBookmarked: Boolean,
    onLike: (Post) -> Unit,
    onRepost: (Post) -> Unit,
    onBookmark: (Post) -> Unit,
    onOpenComments: (Post) -> Unit,
    onSelectAuthor: (String) -> Unit,
    onSelectHashtag: (String) -> Unit,
    onDelete: (Post) -> Unit,
    onTogglePin: (Post) -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val canDelete = currentUid == post.authorId || isAdmin
    val canManage = canDelete || isAdmin
    val categoryLabel = remember(post.category) { PostCategory.fromWire(post.category).label }
    val timeLabel = remember(post.createdAt) { formatRelativeTimeAr(post.createdAt) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            if (post.isPinned) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = null,
                        tint = ChampionshipGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "خبر مثبت من الإدارة",
                        style = MaterialTheme.typography.labelMedium,
                        color = ChampionshipGold
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                UserAvatar(
                    avatarUrl = post.authorAvatar,
                    displayName = post.authorName,
                    sizeDp = 42,
                    modifier = Modifier.clickable { onSelectAuthor(post.authorId) }
                )

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectAuthor(post.authorId) }
                        ) {
                            Text(
                                text = post.authorName.ifBlank { "مشجع مصارعة" },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (post.authorVerified) {
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "حساب موثق",
                                    tint = ChampionshipGold,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (canManage) {
                            Box {
                                IconButton(
                                    onClick = { menuExpanded = true },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MoreVert,
                                        contentDescription = "خيارات",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false }
                                ) {
                                    if (isAdmin) {
                                        DropdownMenuItem(
                                            text = { Text(if (post.isPinned) "إلغاء التثبيت" else "تثبيت الخبر") },
                                            leadingIcon = {
                                                Icon(Icons.Filled.PushPin, contentDescription = null)
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                onTogglePin(post)
                                            }
                                        )
                                    }
                                    if (canDelete) {
                                        DropdownMenuItem(
                                            text = { Text("حذف المنشور", color = CrimsonAccent) },
                                            leadingIcon = {
                                                Icon(Icons.Filled.Delete, contentDescription = null, tint = CrimsonAccent)
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                onDelete(post)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "@${post.authorHandle} · ${post.promotion} · $categoryLabel · $timeLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(8.dp))

                    val annotated = remember(post.content) {
                        buildAnnotatedString {
                            val text = post.content
                            append(text)
                            val regex = Regex("#[\\w\\u0600-\\u06FF]+")
                            regex.findAll(text).forEach { match ->
                                addStringAnnotation(
                                    tag = "HASHTAG",
                                    annotation = match.value,
                                    start = match.range.first,
                                    end = match.range.last + 1
                                )
                                addStyle(
                                    style = SpanStyle(
                                        color = CrimsonAccent,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    start = match.range.first,
                                    end = match.range.last + 1
                                )
                            }
                        }
                    }

                    ClickableText(
                        text = annotated,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        onClick = { offset ->
                            annotated.getStringAnnotations("HASHTAG", offset, offset)
                                .firstOrNull()
                                ?.let { onSelectHashtag(it.item) }
                        }
                    )

                    if (post.clipUrl.isNotBlank() && post.clipType != "none") {
                        Spacer(Modifier.height(10.dp))
                        PostMediaBlock(
                            clipUrl = post.clipUrl,
                            clipTypeRaw = post.clipType,
                            title = post.content.take(60)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ActionCounterButton(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            count = post.commentsCount,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            contentDescription = "التعليقات",
                            onClick = { onOpenComments(post) }
                        )
                        ActionCounterButton(
                            icon = Icons.Filled.Repeat,
                            count = post.repostsCount,
                            tint = if (isReposted) EmeraldAction else MaterialTheme.colorScheme.onSurfaceVariant,
                            contentDescription = "إعادة نشر",
                            onClick = { onRepost(post) }
                        )
                        ActionCounterButton(
                            icon = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            count = post.likesCount,
                            tint = if (isLiked) CrimsonAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            contentDescription = "إعجاب",
                            onClick = { onLike(post) }
                        )
                        IconButton(
                            onClick = { onBookmark(post) },
                            modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "حفظ",
                                tint = if (isBookmarked) ChampionshipGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
    }
}

@Composable
private fun ActionCounterButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: Long,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = tint
        )
    }
}
