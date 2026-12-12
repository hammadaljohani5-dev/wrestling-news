package studio.ai.wrestling_new.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import studio.ai.wrestling_new.data.ClipType
import studio.ai.wrestling_new.data.Comment
import studio.ai.wrestling_new.data.Community
import studio.ai.wrestling_new.data.Post
import studio.ai.wrestling_new.data.PostCategory
import studio.ai.wrestling_new.data.PromotionFilter
import studio.ai.wrestling_new.data.PublicProfile
import studio.ai.wrestling_new.data.WrestlingLimits
import studio.ai.wrestling_new.data.formatRelativeTimeAr
import studio.ai.wrestling_new.ui.theme.appAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComposePostSheet(
    initialClipMode: Boolean,
    initialCommunityId: String = "",
    communities: List<Community> = emptyList(),
    uploadingMedia: Boolean,
    publishingPost: Boolean,
    onDismiss: () -> Unit,
    onUploadUri: (android.content.Context, android.net.Uri, (String, ClipType) -> Unit) -> Unit,
    onPublish: (
        content: String,
        promotion: String,
        category: PostCategory,
        rawVideoLink: String,
        uploadedUrl: String,
        uploadedType: ClipType,
        communityId: String
    ) -> Unit
) {
    val accent = MaterialTheme.appAccent
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var content by remember { mutableStateOf("") }
    var selectedPromo by remember { mutableStateOf("WWE") }
    var selectedCategory by remember {
        mutableStateOf(if (initialClipMode) PostCategory.CLIP else PostCategory.BREAKING)
    }
    var selectedCommunityId by remember(initialCommunityId) { mutableStateOf(initialCommunityId) }
    var showLinkField by remember { mutableStateOf(false) }
    var rawLink by remember { mutableStateOf("") }
    var uploadedUrl by remember { mutableStateOf("") }
    var uploadedType by remember { mutableStateOf(ClipType.NONE) }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onUploadUri(context, uri) { url, kind ->
                uploadedUrl = url
                uploadedType = kind
                rawLink = ""
                showLinkField = false
                if (kind == ClipType.UPLOADED) {
                    selectedCategory = PostCategory.CLIP
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "نشر خبر أو لقطة مصارعة",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }

            OutlinedTextField(
                value = content,
                onValueChange = { content = it.take(WrestlingLimits.MAX_POST_CONTENT) },
                placeholder = { Text("اكتب خبر المصارعة أو وصف اللقطة هنا... (#WWE #AEW)") },
                minLines = 4,
                maxLines = 7,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            if (communities.isNotEmpty()) {
                Text(
                    text = "النشر في مجتمع (اختياري)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    Surface(
                        onClick = { selectedCommunityId = "" },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selectedCommunityId.isBlank()) accent.primary else MaterialTheme.colorScheme.surfaceVariant,
                        tonalElevation = 0.dp
                    ) {
                        Text(
                            text = "العام (الجميع)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selectedCommunityId.isBlank()) accent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                    communities.forEach { comm ->
                        val active = selectedCommunityId == comm.communityId
                        Surface(
                            onClick = { selectedCommunityId = comm.communityId },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) accent.primary else MaterialTheme.colorScheme.surfaceVariant,
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Groups,
                                    contentDescription = null,
                                    tint = if (active) accent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = comm.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) accent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "الاتحاد",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                PromotionFilter.entries.filter { it != PromotionFilter.ALL }.forEach { promo ->
                    val active = selectedPromo == promo.wireValue
                    Surface(
                        onClick = { selectedPromo = promo.wireValue },
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) accent.primary else MaterialTheme.colorScheme.surfaceVariant,
                        tonalElevation = 0.dp
                    ) {
                        Text(
                            text = promo.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) accent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Text(
                text = "التصنيف",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                PostCategory.entries.forEach { cat ->
                    val active = selectedCategory == cat
                    Surface(
                        onClick = { selectedCategory = cat },
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) accent.primary else MaterialTheme.colorScheme.surfaceVariant,
                        tonalElevation = 0.dp
                    ) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) accent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { mediaPicker.launch("*/*") },
                    enabled = !uploadingMedia && !publishingPost,
                    modifier = Modifier.weight(1f)
                ) {
                    if (uploadingMedia) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = accent.primary)
                    } else {
                        Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(if (uploadingMedia) "جاري التجهيز..." else "رفع صورة / فيديو", maxLines = 1)
                }

                OutlinedButton(
                    onClick = { showLinkField = !showLinkField },
                    enabled = !uploadingMedia && !publishingPost,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("رابط يوتيوب/MP4", maxLines = 1)
                }
            }

            if (showLinkField) {
                OutlinedTextField(
                    value = rawLink,
                    onValueChange = { rawLink = it.take(WrestlingLimits.MAX_CLIP_URL) },
                    label = { Text("رابط يوتيوب أو رابط فيديو/صورة مباشر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (uploadedUrl.isNotBlank() && uploadedType != ClipType.NONE) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "تم إرفاق الملف بنجاح",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "إزالة",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent.bright,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            uploadedUrl = ""
                            uploadedType = ClipType.NONE
                        }
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${WrestlingLimits.MAX_POST_CONTENT - content.length} حرف متبقٍ",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        onPublish(
                            content,
                            selectedPromo,
                            selectedCategory,
                            rawLink,
                            uploadedUrl,
                            uploadedType,
                            selectedCommunityId
                        )
                    },
                    enabled = content.isNotBlank() && !uploadingMedia && !publishingPost,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.primary,
                        contentColor = accent.onPrimary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (publishingPost) {
                        CircularProgressIndicator(
                            color = accent.onPrimary,
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(if (publishingPost) "جاري النشر..." else "نشر")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    post: Post,
    comments: List<Comment>,
    loading: Boolean,
    currentProfile: PublicProfile?,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onSendComment: (String) -> Unit,
    onDeleteComment: (Comment) -> Unit
) {
    val accent = MaterialTheme.appAccent
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "الردود والنقاش (${post.commentsCount})",
                    style = MaterialTheme.typography.titleMedium
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UserAvatar(
                        avatarUrl = post.authorAvatar,
                        displayName = post.authorName,
                        sizeDp = 28
                    )
                    Text(
                        text = post.authorName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "@${post.authorHandle} · ${post.promotion}",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent.bright
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = post.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                    maxLines = 4
                )
            }

            Spacer(Modifier.height(10.dp))

            if (loading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = accent.primary)
                }
            } else if (comments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "لا توجد تعليقات حتى الآن. كن أول من يعلق!",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(comments, key = { it.commentId }) { comment ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            UserAvatar(
                                avatarUrl = comment.authorAvatar,
                                displayName = comment.authorName,
                                sizeDp = 34
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${comment.authorName} · @${comment.authorHandle} · ${formatRelativeTimeAr(comment.createdAt)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = comment.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (currentProfile?.uid == comment.authorId || isAdmin) {
                                IconButton(
                                    onClick = { onDeleteComment(comment) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "حذف",
                                        tint = accent.bright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(WrestlingLimits.MAX_COMMENT_CONTENT) },
                    placeholder = {
                        Text(
                            if (currentProfile != null) "أضف تعليقك..." else "سجّل دخولك للتعليق..."
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                Button(
                    onClick = {
                        val text = draft.trim()
                        if (text.isNotEmpty()) {
                            onSendComment(text)
                            if (currentProfile != null) {
                                draft = ""
                            }
                        }
                    },
                    enabled = draft.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.primary,
                        contentColor = accent.onPrimary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
