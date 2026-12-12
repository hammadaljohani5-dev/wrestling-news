package studio.ai.wrestling_new.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import studio.ai.wrestling_new.data.Community
import studio.ai.wrestling_new.data.Post
import studio.ai.wrestling_new.data.PromotionFilter
import studio.ai.wrestling_new.data.PublicProfile
import studio.ai.wrestling_new.data.UserInteractions
import studio.ai.wrestling_new.data.WrestlingLimits
import studio.ai.wrestling_new.data.formatCountAr
import studio.ai.wrestling_new.ui.theme.AccentColorPresets
import studio.ai.wrestling_new.ui.theme.DEFAULT_ACCENT_COLOR_ARGB
import studio.ai.wrestling_new.ui.theme.appAccent
import studio.ai.wrestling_new.ui.theme.colorToHex
import studio.ai.wrestling_new.ui.theme.contrastOnColor
import studio.ai.wrestling_new.ui.theme.parseHexColorOrNull

@Composable
fun CommunitiesScreen(
    communities: List<Community>,
    loading: Boolean,
    seeding: Boolean,
    creating: Boolean,
    joinedCommunityIds: Set<String>,
    currentProfile: PublicProfile?,
    onOpenCommunity: (String) -> Unit,
    onToggleJoin: (String) -> Unit,
    onCreateCommunity: (name: String, desc: String, promo: String, hex: String, onDone: () -> Unit) -> Unit,
    onSeedStarters: () -> Unit,
    onRequireAuth: () -> Unit
) {
    val accent = MaterialTheme.appAccent
    var search by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf("ALL") }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filtered = remember(communities, search, filterTab, joinedCommunityIds) {
        val q = search.trim().lowercase()
        communities.filter { comm ->
            val matchesFilter = when (filterTab) {
                "JOINED" -> joinedCommunityIds.contains(comm.communityId)
                "ALL" -> true
                else -> comm.promotion == filterTab
            }
            val matchesSearch = q.isEmpty() ||
                comm.name.lowercase().contains(q) ||
                comm.description.lowercase().contains(q) ||
                comm.promotion.lowercase().contains(q)
            matchesFilter && matchesSearch
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Groups,
                    contentDescription = null,
                    tint = accent.bright,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "مجتمعات المصارعة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "انضم لنقاشات العروض والاتحادات على طريقة X",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = {
                    if (currentProfile == null) onRequireAuth() else showCreateDialog = true
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent.primary,
                    contentColor = accent.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("إنشاء مجتمع", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("ابحث عن مجتمع...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "مسح", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = accent.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                listOf(
                    "ALL" to "الكل",
                    "JOINED" to "مجتمعاتي",
                    "WWE" to "WWE",
                    "AEW" to "AEW",
                    "NXT" to "NXT",
                    "عام" to "عام"
                ).forEach { (key, label) ->
                    val active = filterTab == key
                    Surface(
                        onClick = { filterTab = key },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) accent.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (active) accent.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                        )
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) accent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))

        when {
            loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accent.primary)
                }
            }
            filtered.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = null,
                            tint = accent.bright.copy(alpha = 0.7f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (communities.isEmpty()) {
                                "لا توجد مجتمعات منشورة بعد."
                            } else {
                                "لا توجد مجتمعات مطابقة لبحثك."
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (communities.isEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            if (currentProfile != null) {
                                Button(
                                    onClick = onSeedStarters,
                                    enabled = !seeding,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent.primary,
                                        contentColor = accent.onPrimary
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = if (seeding) "جاري الإنشاء..." else "إضافة مجتمعات المصارعة الافتتاحية",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                TextButton(onClick = onRequireAuth) {
                                    Text("سجّل دخولك لإنشاء أو إضافة المجتمعات", color = accent.bright)
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(top = 8.dp, bottom = 92.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.communityId }) { comm ->
                        val joined = joinedCommunityIds.contains(comm.communityId)
                        val commColor = parseHexColorOrNull(comm.accentColor) ?: accent.primary
                        Surface(
                            onClick = { onOpenCommunity(comm.communityId) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(commColor.copy(alpha = 0.18f))
                                        .border(1.dp, commColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Groups,
                                        contentDescription = null,
                                        tint = commColor,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = comm.name,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = commColor.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = comm.promotion,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = commColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (comm.description.isNotBlank()) {
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = comm.description,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "${formatCountAr(comm.membersCount)} عضو · ${formatCountAr(comm.postsCount)} منشور",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    onClick = { onToggleJoin(comm.communityId) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (joined) Color.Transparent else accent.primary,
                                    border = if (joined) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null
                                ) {
                                    Text(
                                        text = if (joined) "منضم" else "انضمام",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (joined) MaterialTheme.colorScheme.onSurface else accent.onPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateCommunityDialog(
            creating = creating,
            onDismiss = { showCreateDialog = false },
            onCreate = { name, desc, promo, hex ->
                onCreateCommunity(name, desc, promo, hex) {
                    showCreateDialog = false
                }
            }
        )
    }
}

@Composable
fun CommunityDetailScreen(
    community: Community,
    posts: List<Post>,
    joined: Boolean,
    currentProfile: PublicProfile?,
    isAdmin: Boolean,
    interactions: UserInteractions,
    onBack: () -> Unit,
    onToggleJoin: (String) -> Unit,
    onComposeInCommunity: (String) -> Unit,
    onLike: (Post) -> Unit,
    onRepost: (Post) -> Unit,
    onBookmark: (Post) -> Unit,
    onOpenComments: (Post) -> Unit,
    onSelectAuthor: (String) -> Unit,
    onSelectHashtag: (String) -> Unit,
    onDelete: (Post) -> Unit,
    onTogglePin: (Post) -> Unit
) {
    val accent = MaterialTheme.appAccent
    val commColor = parseHexColorOrNull(community.accentColor) ?: accent.primary
    val communityPosts = remember(posts, community.communityId) {
        posts.filter { it.communityId == community.communityId }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 92.dp),
        modifier = Modifier.fillMaxSize()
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "العودة للمجتمعات"
                        )
                    }
                    Column {
                        Text(
                            text = community.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatCountAr(community.membersCount)} عضو · ${communityPosts.size} منشور",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    onClick = { onToggleJoin(community.communityId) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (joined) Color.Transparent else accent.primary,
                    border = if (joined) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null
                ) {
                    Text(
                        text = if (joined) "منضم ✓" else "انضمام",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (joined) MaterialTheme.colorScheme.onSurface else accent.onPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                commColor.copy(alpha = 0.25f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = commColor
                        ) {
                            Text(
                                text = community.promotion,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = contrastOnColor(commColor),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "أسسه ${community.creatorName}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (community.description.isNotBlank()) {
                        Text(
                            text = community.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Button(
                        onClick = { onComposeInCommunity(community.communityId) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent.primary,
                            contentColor = accent.onPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("انشر داخل مجتمع ${community.name}", fontWeight = FontWeight.Bold)
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        }

        if (communityPosts.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "لا توجد منشورات في هذا المجتمع بعد. كن أول من يشارك!",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(communityPosts, key = { it.postId }) { post ->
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
                    onSelectCommunity = {}
                )
            }
        }
    }
}

@Composable
private fun CreateCommunityDialog(
    creating: Boolean,
    onDismiss: () -> Unit,
    onCreate: (name: String, desc: String, promo: String, accentHex: String) -> Unit
) {
    val accent = MaterialTheme.appAccent
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var promotion by remember { mutableStateOf("WWE") }
    var selectedHex by remember { mutableStateOf("#DC2626") }

    AlertDialog(
        onDismissRequest = { if (!creating) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("إنشاء مجتمع مصارعة جديد") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(WrestlingLimits.MAX_COMMUNITY_NAME) },
                    label = { Text("اسم المجتمع") },
                    placeholder = { Text("مثال: عشاق رومان رينز") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(WrestlingLimits.MAX_COMMUNITY_DESC) },
                    label = { Text("وصف المجتمع") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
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
                        val active = promotion == promo.wireValue
                        Surface(
                            onClick = { promotion = promo.wireValue },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) accent.primary else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = promo.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) accent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "لون شارة المجتمع",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    AccentColorPresets.forEach { preset ->
                        val hex = "#%06X".format(preset.argb and 0x00FFFFFF)
                        val active = selectedHex.equals(hex, ignoreCase = true)
                        val color = Color(preset.argb.toInt())
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable { selectedHex = hex }
                        ) {
                            if (active) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = contrastOnColor(color),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, description, promotion, selectedHex) },
                enabled = name.isNotBlank() && !creating,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent.primary,
                    contentColor = accent.onPrimary
                )
            ) {
                Text(if (creating) "جاري الإنشاء..." else "إنشاء المجتمع")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !creating) {
                Text("إلغاء")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppColorPickerDialog(
    currentColorArgb: Long,
    onDismiss: () -> Unit,
    onSelectColor: (Long) -> Unit
) {
    val initialColor = remember(currentColorArgb) { Color(currentColorArgb.toInt()) }
    val initialHsv = remember(currentColorArgb) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(initialColor.toArgb(), it) }
    }

    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember { mutableFloatStateOf(initialHsv[1].coerceAtLeast(0.15f)) }
    var value by remember { mutableFloatStateOf(initialHsv[2].coerceAtLeast(0.35f)) }
    var hexInput by remember { mutableStateOf(colorToHex(initialColor)) }

    val previewInt = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))
    val previewColor = Color(previewInt)
    val previewOnColor = contrastOnColor(previewColor)
    val previewArgb = previewInt.toLong() and 0xFFFFFFFFL

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Palette, contentDescription = null, tint = previewColor)
                        Text(
                            text = "تخصيص لون التطبيق",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                    }
                }

                // Live Preview Banner
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = previewColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, previewColor.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Column {
                            Text(
                                text = "معاينة اللون المختار",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = colorToHex(previewColor),
                                fontSize = 12.sp,
                                color = previewColor,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = previewColor
                        ) {
                            Text(
                                text = "زر رئيسي",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = previewOnColor,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "ألوان جاهزة",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AccentColorPresets.forEach { preset ->
                        val c = Color(preset.argb.toInt())
                        val selected = (previewArgb and 0x00FFFFFFL) == (preset.argb and 0x00FFFFFFL)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable {
                                    val arr = FloatArray(3)
                                    android.graphics.Color.colorToHSV(c.toArgb(), arr)
                                    hue = arr[0]
                                    sat = arr[1]
                                    value = arr[2]
                                    hexInput = colorToHex(c)
                                }
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = preset.name,
                                    tint = contrastOnColor(c),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                Text(
                    text = "لون مخصص على كيفك",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("درجة اللون", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = hue,
                        onValueChange = {
                            hue = it
                            val c = Color(android.graphics.Color.HSVToColor(floatArrayOf(it, sat, value)))
                            hexInput = colorToHex(c)
                        },
                        valueRange = 0f..360f,
                        colors = SliderDefaults.colors(thumbColor = previewColor, activeTrackColor = previewColor)
                    )
                    Text("التشبع", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = sat,
                        onValueChange = {
                            sat = it
                            val c = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, it, value)))
                            hexInput = colorToHex(c)
                        },
                        valueRange = 0.15f..1f,
                        colors = SliderDefaults.colors(thumbColor = previewColor, activeTrackColor = previewColor)
                    )
                    Text("الإضاءة", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = value,
                        onValueChange = {
                            value = it
                            val c = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, it)))
                            hexInput = colorToHex(c)
                        },
                        valueRange = 0.30f..1f,
                        colors = SliderDefaults.colors(thumbColor = previewColor, activeTrackColor = previewColor)
                    )
                }

                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        hexInput = raw.take(7).uppercase()
                        parseHexColorOrNull(hexInput)?.let { parsed ->
                            val arr = FloatArray(3)
                            android.graphics.Color.colorToHSV(parsed.toArgb(), arr)
                            hue = arr[0]
                            sat = arr[1].coerceAtLeast(0.15f)
                            value = arr[2].coerceAtLeast(0.30f)
                        }
                    },
                    label = { Text("كود اللون (Hex)") },
                    placeholder = { Text("#DC2626") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { onSelectColor(DEFAULT_ACCENT_COLOR_ARGB) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("الافتراضي", fontSize = 12.sp)
                    }
                    Button(
                        onClick = { onSelectColor(previewArgb) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = previewColor,
                            contentColor = previewOnColor
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Text("تطبيق اللون", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
