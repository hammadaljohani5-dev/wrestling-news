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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import studio.ai.wrestling_new.data.AI_REPORTER_PERSONAS
import studio.ai.wrestling_new.data.Community
import studio.ai.wrestling_new.data.CommunityCardStyle
import studio.ai.wrestling_new.data.CommunityFontStyle
import studio.ai.wrestling_new.data.Post
import studio.ai.wrestling_new.data.PromotionFilter
import studio.ai.wrestling_new.data.PublicProfile
import studio.ai.wrestling_new.data.UserInteractions
import studio.ai.wrestling_new.data.WrestlingLimits
import studio.ai.wrestling_new.data.formatCountAr
import studio.ai.wrestling_new.data.resolveMediaUrl
import studio.ai.wrestling_new.ui.theme.AccentColorPresets
import studio.ai.wrestling_new.ui.theme.AppFontStyle
import studio.ai.wrestling_new.ui.theme.AppShapeStyle
import studio.ai.wrestling_new.ui.theme.BottomNavStyle
import studio.ai.wrestling_new.ui.theme.SkyReply
import studio.ai.wrestling_new.ui.theme.appAccent
import studio.ai.wrestling_new.ui.theme.appAppearance
import studio.ai.wrestling_new.ui.theme.brightenAccentColor
import studio.ai.wrestling_new.ui.theme.colorToHex
import studio.ai.wrestling_new.ui.theme.contrastOnColor
import studio.ai.wrestling_new.ui.theme.parseHexColorOrNull
import studio.ai.wrestling_new.ui.theme.resolveFontFamily

@Composable
private fun CommunityImageBox(
    imageUrl: String,
    contentDescription: String,
    fallbackColor: Color,
    isDarkSurface: Boolean,
    modifier: Modifier = Modifier,
    isBanner: Boolean = false
) {
    val decodedBitmap = remember(imageUrl) { decodeDataImageBitmap(imageUrl) }
    val localDrawable = remember(imageUrl) { resolveStarterDrawableRes(imageUrl) }
    val resolvedUrl = remember(imageUrl) { resolveMediaUrl(imageUrl) }
    val ink = brightenAccentColor(fallbackColor, darkTheme = isDarkSurface)

    when {
        decodedBitmap != null -> {
            Image(
                bitmap = decodedBitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        localDrawable != null -> {
            Image(
                painter = painterResource(id = localDrawable),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        resolvedUrl.isNotBlank() -> {
            AsyncImage(
                model = resolvedUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        isBanner -> {
            Box(
                modifier = modifier.background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            fallbackColor.copy(alpha = 0.55f),
                            fallbackColor.copy(alpha = 0.18f),
                            MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                )
            )
        }
        else -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier.background(
                    if (fallbackColor.luminance() < 0.08f && isDarkSurface) Color(0xFF1F2430)
                    else fallbackColor.copy(alpha = 0.18f)
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Groups,
                    contentDescription = contentDescription,
                    tint = ink,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

private fun communityCardCornerRadius(cardStyle: String): Int = when (cardStyle) {
    "sharp" -> 4
    "glass" -> 18
    "banner" -> 16
    else -> 16
}

@Composable
fun CommunitiesScreen(
    communities: List<Community>,
    loading: Boolean,
    seeding: Boolean,
    creating: Boolean,
    updatingCommunity: Boolean,
    updatingAccess: Boolean,
    uploadingCommunityImage: Boolean,
    joinedCommunityIds: Set<String>,
    currentProfile: PublicProfile?,
    isAdmin: Boolean,
    profiles: List<PublicProfile>,
    onOpenCommunity: (String) -> Unit,
    onToggleJoin: (String) -> Unit,
    onCreateCommunity: (
        name: String,
        desc: String,
        promo: String,
        hex: String,
        avatarUrl: String,
        bannerUrl: String,
        fontStyle: String,
        cardStyle: String,
        visibility: String,
        onDone: () -> Unit
    ) -> Unit,
    onUpdateCommunity: (
        communityId: String,
        name: String,
        desc: String,
        promo: String,
        hex: String,
        avatarUrl: String,
        bannerUrl: String,
        fontStyle: String,
        cardStyle: String,
        visibility: String,
        onDone: () -> Unit
    ) -> Unit,
    onUpdateCommunityAccess: (
        communityId: String,
        allowedUserIds: List<String>,
        onDone: () -> Unit
    ) -> Unit,
    onUploadCommunityImage: (Context, Uri, (String) -> Unit) -> Unit,
    onSeedStarters: () -> Unit,
    onRequireAuth: () -> Unit
) {
    val accent = MaterialTheme.appAccent
    val appearance = MaterialTheme.appAppearance
    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var search by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf("ALL") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingCommunity by remember { mutableStateOf<Community?>(null) }
    var accessCommunity by remember { mutableStateOf<Community?>(null) }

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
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
                        text = if (isAdmin) {
                            "إدارة المجتمعات الخاصة وتصميمها ومنح الصلاحيات"
                        } else {
                            "المجتمعات المتاحة والمصرح لك بدخولها"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isAdmin) {
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.primary,
                        contentColor = accent.onPrimary
                    ),
                    border = if (accent.isUltraDark) BorderStroke(1.dp, accent.border) else null,
                    shape = RoundedCornerShape(appearance.buttonRadiusDp.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إنشاء مجتمع", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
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
                shape = RoundedCornerShape(appearance.buttonRadiusDp.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = if (accent.isUltraDark) accent.border else accent.primary,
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
                        shape = RoundedCornerShape(appearance.buttonRadiusDp.dp),
                        color = if (active) accent.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (active) accent.border else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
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
                    CircularProgressIndicator(color = accent.bright)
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
                            imageVector = if (!isAdmin && communities.isEmpty()) Icons.Filled.Lock else Icons.Filled.Groups,
                            contentDescription = null,
                            tint = accent.bright.copy(alpha = 0.8f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = when {
                                communities.isEmpty() && isAdmin -> "لا توجد مجتمعات منشورة بعد."
                                communities.isEmpty() -> "المجتمعات خاصة حالياً — لا يمكنك رؤيتها إلا إذا منحك المشرف صلاحية الدخول."
                                else -> "لا توجد مجتمعات مطابقة لبحثك."
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (communities.isEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            if (isAdmin) {
                                Button(
                                    onClick = onSeedStarters,
                                    enabled = !seeding,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent.primary,
                                        contentColor = accent.onPrimary
                                    ),
                                    border = if (accent.isUltraDark) BorderStroke(1.dp, accent.border) else null,
                                    shape = RoundedCornerShape(appearance.buttonRadiusDp.dp)
                                ) {
                                    Text(
                                        text = if (seeding) "جاري الإنشاء..." else "إضافة مجتمعات المصارعة الافتتاحية",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else if (currentProfile == null) {
                                TextButton(onClick = onRequireAuth) {
                                    Text("سجّل دخولك للتحقق من صلاحياتك", color = accent.bright)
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
                        val commInk = brightenAccentColor(commColor, darkTheme = isDarkSurface)
                        val commUltraDark = commColor.luminance() < 0.08f
                        val commBorderColor = when {
                            comm.cardStyle == "glass" -> commInk.copy(alpha = 0.45f)
                            commUltraDark && isDarkSurface -> Color(0xFF3F3F46)
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)
                        }
                        val cardBg = if (comm.cardStyle == "glass") {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                        val radiusDp = communityCardCornerRadius(comm.cardStyle)
                        val commFontFamily = resolveFontFamily(comm.fontStyle)
                        val commTitleWeight = if (comm.fontStyle == "display") FontWeight.ExtraBold else FontWeight.Bold
                        val showBannerStrip = comm.cardStyle == "banner" || comm.bannerUrl.isNotBlank()

                        Surface(
                            onClick = { onOpenCommunity(comm.communityId) },
                            shape = RoundedCornerShape(radiusDp.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, commBorderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (showBannerStrip) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(if (comm.cardStyle == "banner") 86.dp else 56.dp)
                                    ) {
                                        CommunityImageBox(
                                            imageUrl = comm.bannerUrl,
                                            contentDescription = comm.name,
                                            fallbackColor = commColor,
                                            isDarkSurface = isDarkSurface,
                                            isBanner = true,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        colors = listOf(Color.Transparent, cardBg.copy(alpha = 0.88f))
                                                    )
                                                )
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp)
                                ) {
                                    CommunityImageBox(
                                        imageUrl = comm.avatarUrl,
                                        contentDescription = comm.name,
                                        fallbackColor = commColor,
                                        isDarkSurface = isDarkSurface,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(if (comm.cardStyle == "sharp") 4.dp else 14.dp))
                                            .border(
                                                1.dp,
                                                if (commUltraDark && isDarkSurface) Color(0xFF3F3F46) else commColor.copy(alpha = 0.45f),
                                                RoundedCornerShape(if (comm.cardStyle == "sharp") 4.dp else 14.dp)
                                            )
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = comm.name,
                                                fontSize = 15.sp,
                                                fontFamily = commFontFamily,
                                                fontWeight = commTitleWeight,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (commUltraDark && isDarkSurface) Color(0xFF1F2430) else commColor.copy(alpha = 0.15f)
                                            ) {
                                                Text(
                                                    text = comm.promotion,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = commInk,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            if (comm.visibility == "private") {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Filled.Lock,
                                                            contentDescription = "خاص",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(10.dp)
                                                        )
                                                        Spacer(Modifier.width(2.dp))
                                                        Text(
                                                            text = "خاص",
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (comm.description.isNotBlank()) {
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = comm.description,
                                                fontSize = 12.sp,
                                                fontFamily = commFontFamily,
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

                                        if (isAdmin) {
                                            Spacer(Modifier.height(8.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Surface(
                                                    onClick = { editingCommunity = comm },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    ) {
                                                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(12.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("تصميم", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                Surface(
                                                    onClick = { accessCommunity = comm },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    ) {
                                                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(12.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(
                                                            "الصلاحيات (${comm.allowedUserIds.size})",
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        onClick = { onToggleJoin(comm.communityId) },
                                        shape = RoundedCornerShape(appearance.buttonRadiusDp.dp),
                                        color = if (joined) Color.Transparent else accent.primary,
                                        border = BorderStroke(
                                            1.dp,
                                            if (joined) MaterialTheme.colorScheme.outline else accent.border
                                        )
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
    }

    if (showCreateDialog && isAdmin) {
        CommunityEditorDialog(
            initialCommunity = null,
            submitting = creating,
            uploadingImage = uploadingCommunityImage,
            onUploadImage = onUploadCommunityImage,
            onDismiss = { showCreateDialog = false },
            onSave = { name, desc, promo, hex, avatarUrl, bannerUrl, fontStyle, cardStyle, visibility ->
                onCreateCommunity(name, desc, promo, hex, avatarUrl, bannerUrl, fontStyle, cardStyle, visibility) {
                    showCreateDialog = false
                }
            }
        )
    }

    editingCommunity?.let { target ->
        if (isAdmin) {
            CommunityEditorDialog(
                initialCommunity = target,
                submitting = updatingCommunity,
                uploadingImage = uploadingCommunityImage,
                onUploadImage = onUploadCommunityImage,
                onDismiss = { editingCommunity = null },
                onSave = { name, desc, promo, hex, avatarUrl, bannerUrl, fontStyle, cardStyle, visibility ->
                    onUpdateCommunity(target.communityId, name, desc, promo, hex, avatarUrl, bannerUrl, fontStyle, cardStyle, visibility) {
                        editingCommunity = null
                    }
                }
            )
        }
    }

    accessCommunity?.let { target ->
        if (isAdmin) {
            ManageCommunityAccessDialog(
                community = target,
                profiles = profiles,
                saving = updatingAccess,
                onDismiss = { accessCommunity = null },
                onSave = { allowedIds ->
                    onUpdateCommunityAccess(target.communityId, allowedIds) {
                        accessCommunity = null
                    }
                }
            )
        }
    }
}

@Composable
fun CommunityDetailScreen(
    community: Community,
    posts: List<Post>,
    communityPrivatePosts: List<Post>,
    communityPostsLoading: Boolean,
    joined: Boolean,
    currentProfile: PublicProfile?,
    isAdmin: Boolean,
    profiles: List<PublicProfile>,
    updatingCommunity: Boolean,
    updatingAccess: Boolean,
    uploadingCommunityImage: Boolean,
    interactions: UserInteractions,
    onBack: () -> Unit,
    onToggleJoin: (String) -> Unit,
    onComposeInCommunity: (String) -> Unit,
    onUpdateCommunity: (
        communityId: String,
        name: String,
        desc: String,
        promo: String,
        hex: String,
        avatarUrl: String,
        bannerUrl: String,
        fontStyle: String,
        cardStyle: String,
        visibility: String,
        onDone: () -> Unit
    ) -> Unit,
    onUpdateCommunityAccess: (
        communityId: String,
        allowedUserIds: List<String>,
        onDone: () -> Unit
    ) -> Unit,
    onUploadCommunityImage: (Context, Uri, (String) -> Unit) -> Unit,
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
    val appearance = MaterialTheme.appAppearance
    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val commColor = parseHexColorOrNull(community.accentColor) ?: accent.primary
    val commInk = brightenAccentColor(commColor, darkTheme = isDarkSurface)
    val commFontFamily = resolveFontFamily(community.fontStyle)
    val commTitleWeight = if (community.fontStyle == "display") FontWeight.ExtraBold else FontWeight.Bold

    var showEditDialog by remember { mutableStateOf(false) }
    var showAccessDialog by remember { mutableStateOf(false) }

    val communityPosts = remember(posts, communityPrivatePosts, community.communityId) {
        (communityPrivatePosts + posts.filter { it.communityId == community.communityId })
            .distinctBy { it.postId }
            .sortedWith(
                compareByDescending<Post> { it.isPinned }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
            )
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
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = commFontFamily,
                                fontWeight = commTitleWeight
                            ),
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
                    shape = RoundedCornerShape(appearance.buttonRadiusDp.dp),
                    color = if (joined) Color.Transparent else accent.primary,
                    border = BorderStroke(
                        1.dp,
                        if (joined) MaterialTheme.colorScheme.outline else accent.border
                    )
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
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (community.bannerUrl.isNotBlank() || community.cardStyle == "banner") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                        ) {
                            CommunityImageBox(
                                imageUrl = community.bannerUrl,
                                contentDescription = community.name,
                                fallbackColor = commColor,
                                isDarkSurface = isDarkSurface,
                                isBanner = true,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, MaterialTheme.colorScheme.background)
                                        )
                                    )
                            )
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        commColor.copy(alpha = 0.22f),
                                        MaterialTheme.colorScheme.background
                                    )
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CommunityImageBox(
                                imageUrl = community.avatarUrl,
                                contentDescription = community.name,
                                fallbackColor = commColor,
                                isDarkSurface = isDarkSurface,
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(if (community.cardStyle == "sharp") 4.dp else 16.dp))
                                    .border(1.dp, commInk.copy(alpha = 0.45f), RoundedCornerShape(if (community.cardStyle == "sharp") 4.dp else 16.dp))
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = commColor,
                                        border = if (commColor.luminance() < 0.08f && isDarkSurface) {
                                            BorderStroke(1.dp, Color(0xFF3F3F46))
                                        } else null
                                    ) {
                                        Text(
                                            text = community.promotion,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = contrastOnColor(commColor),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (community.visibility == "private") Icons.Filled.Lock else Icons.Filled.Public,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (community.visibility == "private") "خاص بتصريح" else "عام",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "أسسه ${community.creatorName} · ${CommunityFontStyle.fromWire(community.fontStyle).label}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (community.description.isNotBlank()) {
                            Text(
                                text = community.description,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = commFontFamily),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        if (isAdmin) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = { showEditDialog = true },
                                    shape = RoundedCornerShape(appearance.buttonRadiusDp.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("تصميم المجتمع", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { showAccessDialog = true },
                                    shape = RoundedCornerShape(appearance.buttonRadiusDp.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("الصلاحيات (${community.allowedUserIds.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Button(
                            onClick = { onComposeInCommunity(community.communityId) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent.primary,
                                contentColor = accent.onPrimary
                            ),
                            border = if (accent.isUltraDark) BorderStroke(1.dp, accent.border) else null,
                            shape = RoundedCornerShape(appearance.buttonRadiusDp.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("انشر داخل مجتمع ${community.name}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        }

        when {
            communityPostsLoading && communityPosts.isEmpty() -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = accent.bright)
                    }
                }
            }
            communityPosts.isEmpty() -> {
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
            }
            else -> {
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

    if (showEditDialog && isAdmin) {
        CommunityEditorDialog(
            initialCommunity = community,
            submitting = updatingCommunity,
            uploadingImage = uploadingCommunityImage,
            onUploadImage = onUploadCommunityImage,
            onDismiss = { showEditDialog = false },
            onSave = { name, desc, promo, hex, avatarUrl, bannerUrl, fontStyle, cardStyle, visibility ->
                onUpdateCommunity(
                    community.communityId,
                    name,
                    desc,
                    promo,
                    hex,
                    avatarUrl,
                    bannerUrl,
                    fontStyle,
                    cardStyle,
                    visibility
                ) {
                    showEditDialog = false
                }
            }
        )
    }

    if (showAccessDialog && isAdmin) {
        ManageCommunityAccessDialog(
            community = community,
            profiles = profiles,
            saving = updatingAccess,
            onDismiss = { showAccessDialog = false },
            onSave = { allowedIds ->
                onUpdateCommunityAccess(community.communityId, allowedIds) {
                    showAccessDialog = false
                }
            }
        )
    }
}

@Composable
private fun CommunityEditorDialog(
    initialCommunity: Community?,
    submitting: Boolean,
    uploadingImage: Boolean,
    onUploadImage: (Context, Uri, (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        desc: String,
        promo: String,
        accentHex: String,
        avatarUrl: String,
        bannerUrl: String,
        fontStyle: String,
        cardStyle: String,
        visibility: String
    ) -> Unit
) {
    val accent = MaterialTheme.appAccent
    val context = LocalContext.current
    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var name by remember(initialCommunity) { mutableStateOf(initialCommunity?.name.orEmpty()) }
    var description by remember(initialCommunity) { mutableStateOf(initialCommunity?.description.orEmpty()) }
    var promotion by remember(initialCommunity) { mutableStateOf(initialCommunity?.promotion ?: "WWE") }
    var selectedHex by remember(initialCommunity) { mutableStateOf(initialCommunity?.accentColor ?: "#DC2626") }
    var avatarUrl by remember(initialCommunity) { mutableStateOf(initialCommunity?.avatarUrl.orEmpty()) }
    var bannerUrl by remember(initialCommunity) { mutableStateOf(initialCommunity?.bannerUrl.orEmpty()) }
    var fontStyle by remember(initialCommunity) { mutableStateOf(initialCommunity?.fontStyle ?: "default") }
    var cardStyle by remember(initialCommunity) { mutableStateOf(initialCommunity?.cardStyle ?: "rounded") }
    var visibility by remember(initialCommunity) { mutableStateOf(initialCommunity?.visibility ?: "private") }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            onUploadImage(context, uri) { dataUri -> avatarUrl = dataUri }
        }
    }
    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            onUploadImage(context, uri) { dataUri -> bannerUrl = dataUri }
        }
    }

    val previewColor = parseHexColorOrNull(selectedHex) ?: accent.primary

    AlertDialog(
        onDismissRequest = { if (!submitting && !uploadingImage) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(if (initialCommunity == null) "إنشاء مجتمع خاص/جديد" else "تعديل تصميم وإعدادات المجتمع")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(WrestlingLimits.MAX_COMMUNITY_NAME) },
                    label = { Text("اسم المجتمع") },
                    placeholder = { Text("مثال: مجلس كبار الشخصيات") },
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
                    text = "صورة وغلاف المجتمع",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CommunityImageBox(
                        imageUrl = avatarUrl,
                        contentDescription = "أيقونة المجتمع",
                        fallbackColor = previewColor,
                        isDarkSurface = isDarkSurface,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                    )
                    OutlinedButton(
                        onClick = { avatarPicker.launch("image/*") },
                        enabled = !uploadingImage && !submitting,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (uploadingImage) "جاري الرفع..." else "اختيار أيقونة", fontSize = 11.sp)
                    }
                    if (avatarUrl.isNotBlank()) {
                        TextButton(onClick = { avatarUrl = "" }) {
                            Text("حذف", fontSize = 11.sp)
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CommunityImageBox(
                        imageUrl = bannerUrl,
                        contentDescription = "غلاف المجتمع",
                        fallbackColor = previewColor,
                        isDarkSurface = isDarkSurface,
                        isBanner = true,
                        modifier = Modifier
                            .width(74.dp)
                            .height(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    )
                    OutlinedButton(
                        onClick = { bannerPicker.launch("image/*") },
                        enabled = !uploadingImage && !submitting,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("اختيار صورة غلاف", fontSize = 11.sp)
                    }
                    if (bannerUrl.isNotBlank()) {
                        TextButton(onClick = { bannerUrl = "" }) {
                            Text("حذف", fontSize = 11.sp)
                        }
                    }
                }

                Text(
                    text = "خط المجتمع",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    CommunityFontStyle.entries.forEach { fs ->
                        val active = fontStyle == fs.wireValue
                        Surface(
                            onClick = { fontStyle = fs.wireValue },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) accent.primary else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (active && accent.isUltraDark) BorderStroke(1.dp, accent.border) else null
                        ) {
                            Text(
                                text = fs.label,
                                fontSize = 11.sp,
                                fontFamily = resolveFontFamily(fs.wireValue),
                                fontWeight = FontWeight.Bold,
                                color = if (active) accent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "شكل بطاقة المجتمع",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    CommunityCardStyle.entries.forEach { cs ->
                        val active = cardStyle == cs.wireValue
                        Surface(
                            onClick = { cardStyle = cs.wireValue },
                            shape = RoundedCornerShape(communityCardCornerRadius(cs.wireValue).dp),
                            color = if (active) accent.primary else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (active && accent.isUltraDark) BorderStroke(1.dp, accent.border) else null
                        ) {
                            Text(
                                text = cs.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) accent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "الخصوصية ومن يرى المجتمع",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "private" to "خاص (بتصريح فقط)",
                        "public" to "عام (يظهر للجميع)"
                    ).forEach { (key, label) ->
                        val active = visibility == key
                        Surface(
                            onClick = { visibility = key },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) accent.primary else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (active && accent.isUltraDark) BorderStroke(1.dp, accent.border) else null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = if (key == "private") Icons.Filled.Lock else Icons.Filled.Public,
                                    contentDescription = null,
                                    tint = if (active) accent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) accent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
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
                        val active = promotion == promo.wireValue
                        Surface(
                            onClick = { promotion = promo.wireValue },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) accent.primary else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (active && accent.isUltraDark) BorderStroke(1.dp, accent.border) else null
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
                                    contentDescription = preset.name,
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
                onClick = {
                    onSave(name, description, promotion, selectedHex, avatarUrl, bannerUrl, fontStyle, cardStyle, visibility)
                },
                enabled = name.isNotBlank() && !submitting && !uploadingImage,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent.primary,
                    contentColor = accent.onPrimary
                ),
                border = if (accent.isUltraDark) BorderStroke(1.dp, accent.border) else null
            ) {
                Text(
                    when {
                        submitting -> "جاري الحفظ..."
                        initialCommunity == null -> "إنشاء المجتمع"
                        else -> "حفظ التصميم"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !submitting && !uploadingImage) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
private fun ManageCommunityAccessDialog(
    community: Community,
    profiles: List<PublicProfile>,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    val accent = MaterialTheme.appAccent
    var search by remember { mutableStateOf("") }
    var manualUid by remember { mutableStateOf("") }
    var selectedIds by remember(community.communityId, community.allowedUserIds) {
        mutableStateOf(
            (community.allowedUserIds + listOfNotNull(community.creatorId.takeIf { it.isNotBlank() }))
                .distinct()
                .take(WrestlingLimits.MAX_COMMUNITY_ALLOWED_USERS)
        )
    }

    val filteredProfiles = remember(profiles, search) {
        val q = search.trim().lowercase()
        profiles.filter {
            !it.isAiBot && (q.isEmpty() ||
                it.displayName.lowercase().contains(q) ||
                it.handle.lowercase().contains(q) ||
                it.uid.lowercase().contains(q))
        }
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text("صلاحية دخول «${community.name}»")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "فقط الحسابات المحددة هنا والمشرف يمكنهم رؤية هذا المجتمع والدخول إليه (${selectedIds.size}/${WrestlingLimits.MAX_COMMUNITY_ALLOWED_USERS}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("ابحث بالاسم أو @handle...", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = manualUid,
                        onValueChange = { manualUid = it.trim() },
                        placeholder = { Text("أو أضف UID مباشرة", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            if (manualUid.isNotBlank() && !selectedIds.contains(manualUid) &&
                                selectedIds.size < WrestlingLimits.MAX_COMMUNITY_ALLOWED_USERS
                            ) {
                                selectedIds = selectedIds + manualUid
                                manualUid = ""
                            }
                        },
                        enabled = manualUid.isNotBlank()
                    ) {
                        Text("إضافة", fontSize = 11.sp)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                ) {
                    items(filteredProfiles, key = { it.uid }) { user ->
                        val isCreator = user.uid == community.creatorId
                        val checked = selectedIds.contains(user.uid) || isCreator
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isCreator) {
                                    selectedIds = if (checked) {
                                        selectedIds - user.uid
                                    } else if (selectedIds.size < WrestlingLimits.MAX_COMMUNITY_ALLOWED_USERS) {
                                        selectedIds + user.uid
                                    } else {
                                        selectedIds
                                    }
                                }
                                .padding(vertical = 6.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                enabled = !isCreator,
                                onCheckedChange = { wantChecked ->
                                    if (!isCreator) {
                                        selectedIds = if (wantChecked) {
                                            if (selectedIds.size < WrestlingLimits.MAX_COMMUNITY_ALLOWED_USERS) {
                                                (selectedIds + user.uid).distinct()
                                            } else selectedIds
                                        } else {
                                            selectedIds - user.uid
                                        }
                                    }
                                }
                            )
                            UserAvatar(
                                avatarUrl = user.avatarUrl,
                                displayName = user.displayName,
                                sizeDp = 32
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.displayName + if (isCreator) " (المشرف)" else "",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "@${user.handle}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedIds) },
                enabled = !saving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent.primary,
                    contentColor = accent.onPrimary
                ),
                border = if (accent.isUltraDark) BorderStroke(1.dp, accent.border) else null
            ) {
                Text(if (saving) "جاري الحفظ..." else "حفظ الصلاحيات")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text("إلغاء")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppColorPickerDialog(
    currentColorArgb: Long,
    currentFontStyle: AppFontStyle,
    currentShapeStyle: AppShapeStyle,
    currentBottomNavStyle: BottomNavStyle,
    currentShowBottomBookmarks: Boolean,
    onDismiss: () -> Unit,
    onApplyAppearance: (
        argb: Long,
        fontStyle: AppFontStyle,
        shapeStyle: AppShapeStyle,
        bottomNavStyle: BottomNavStyle,
        showBottomBookmarks: Boolean
    ) -> Unit,
    onResetAppearance: () -> Unit
) {
    val initialColor = remember(currentColorArgb) { Color(currentColorArgb.toInt()) }
    val initialHsv = remember(currentColorArgb) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(initialColor.toArgb(), it) }
    }
    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }
    var hexInput by remember { mutableStateOf(colorToHex(initialColor)) }

    var selectedFont by remember(currentFontStyle) { mutableStateOf(currentFontStyle) }
    var selectedShape by remember(currentShapeStyle) { mutableStateOf(currentShapeStyle) }
    var selectedBottomNav by remember(currentBottomNavStyle) { mutableStateOf(currentBottomNavStyle) }
    var showBookmarksInBottom by remember(currentShowBottomBookmarks) { mutableStateOf(currentShowBottomBookmarks) }

    val previewInt = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))
    val previewColor = Color(previewInt)
    val previewInk = brightenAccentColor(previewColor, darkTheme = isDarkSurface)
    val previewOnColor = contrastOnColor(previewColor)
    val previewArgb = previewInt.toLong() and 0xFFFFFFFFL
    val previewIsUltraDark = previewColor.luminance() < 0.08f
    val previewRadius = when (selectedShape) {
        AppShapeStyle.SHARP -> 4.dp
        AppShapeStyle.PILL -> 22.dp
        AppShapeStyle.ROUNDED -> 10.dp
    }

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
                .padding(horizontal = 16.dp, vertical = 20.dp)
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
                        Icon(Icons.Filled.Palette, contentDescription = null, tint = previewInk)
                        Text(
                            text = "تخصيص المظهر والألوان والخط",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                    }
                }

                // Live Preview Banner
                Surface(
                    shape = RoundedCornerShape(previewRadius),
                    color = if (previewIsUltraDark && isDarkSurface) Color(0xFF181B24) else previewColor.copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.dp,
                        if (previewIsUltraDark && isDarkSurface) Color(0xFF3F3F46) else previewColor.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Column {
                            Text(
                                text = "معاينة المظهر المختار",
                                fontSize = 13.sp,
                                fontFamily = resolveFontFamily(selectedFont.wireValue),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = colorToHex(previewColor),
                                fontSize = 12.sp,
                                color = previewInk,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(previewRadius),
                            color = previewColor,
                            border = if (previewIsUltraDark) BorderStroke(1.dp, Color(0xFF3F3F46)) else null
                        ) {
                            Text(
                                text = "زر رئيسي",
                                fontSize = 12.sp,
                                fontFamily = resolveFontFamily(selectedFont.wireValue),
                                fontWeight = FontWeight.Bold,
                                color = previewOnColor,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "ألوان جاهزة (تشمل الأسود الملكي)",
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
                        val isBlack = (preset.argb and 0x00FFFFFFL) == 0L
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (selected) 3.dp else 1.5.dp,
                                    color = when {
                                        selected -> MaterialTheme.colorScheme.onSurface
                                        isBlack -> Color(0xFF52525B)
                                        else -> MaterialTheme.colorScheme.outline
                                    },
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
                    text = "درجة لون مخصصة",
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
                        colors = SliderDefaults.colors(thumbColor = previewInk, activeTrackColor = previewInk)
                    )
                    Text("التشبع", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = sat,
                        onValueChange = {
                            sat = it
                            val c = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, it, value)))
                            hexInput = colorToHex(c)
                        },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(thumbColor = previewInk, activeTrackColor = previewInk)
                    )
                    Text("الإضاءة (0 للأسود)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = value,
                        onValueChange = {
                            value = it
                            val c = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, it)))
                            hexInput = colorToHex(c)
                        },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(thumbColor = previewInk, activeTrackColor = previewInk)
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
                            sat = arr[1]
                            value = arr[2]
                        }
                    },
                    label = { Text("كود اللون (Hex)") },
                    placeholder = { Text("#000000") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                Text(
                    text = "خط التطبيق",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    AppFontStyle.entries.forEach { fs ->
                        val active = selectedFont == fs
                        Surface(
                            onClick = { selectedFont = fs },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) previewColor else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (active && previewIsUltraDark) BorderStroke(1.dp, Color(0xFF3F3F46)) else null
                        ) {
                            Text(
                                text = fs.label,
                                fontSize = 11.sp,
                                fontFamily = resolveFontFamily(fs.wireValue),
                                fontWeight = FontWeight.Bold,
                                color = if (active) previewOnColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "شكل الأزرار والبطاقات",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AppShapeStyle.entries.forEach { ss ->
                        val active = selectedShape == ss
                        val chipRadius = when (ss) {
                            AppShapeStyle.SHARP -> 4.dp
                            AppShapeStyle.PILL -> 20.dp
                            AppShapeStyle.ROUNDED -> 10.dp
                        }
                        Surface(
                            onClick = { selectedShape = ss },
                            shape = RoundedCornerShape(chipRadius),
                            color = if (active) previewColor else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (active && previewIsUltraDark) BorderStroke(1.dp, Color(0xFF3F3F46)) else null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = ss.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = if (active) previewOnColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "خيارات الشريط السفلي",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    BottomNavStyle.entries.forEach { bns ->
                        val active = selectedBottomNav == bns
                        Surface(
                            onClick = { selectedBottomNav = bns },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) previewColor else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (active && previewIsUltraDark) BorderStroke(1.dp, Color(0xFF3F3F46)) else null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = bns.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = if (active) previewOnColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "إظهار تبويب المحفوظات في الشريط السفلي",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(
                        checked = showBookmarksInBottom,
                        onCheckedChange = { showBookmarksInBottom = it }
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onResetAppearance,
                        shape = RoundedCornerShape(previewRadius),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("الافتراضي", fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            onApplyAppearance(
                                previewArgb,
                                selectedFont,
                                selectedShape,
                                selectedBottomNav,
                                showBookmarksInBottom
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = previewColor,
                            contentColor = previewOnColor
                        ),
                        border = if (previewIsUltraDark) BorderStroke(1.dp, Color(0xFF3F3F46)) else null,
                        shape = RoundedCornerShape(previewRadius),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Text("تطبيق المظهر", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AiNewsroomDialog(
    communities: List<Community>,
    generating: Boolean,
    onDismiss: () -> Unit,
    onGenerateAndPublish: (
        reporterId: String,
        topic: String,
        count: Int,
        communityId: String
    ) -> Unit
) {
    val accent = MaterialTheme.appAccent
    val appearance = MaterialTheme.appAppearance
    var selectedReporterId by remember { mutableStateOf("all") }
    var topic by remember { mutableStateOf("") }
    var count by remember { mutableIntStateOf(2) }
    var targetCommunityId by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!generating) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = SkyReply)
                Text("غرفة أخبار الذكاء الاصطناعي")
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "تنشر حسابات الذكاء الاصطناعي أخباراً وتحليلات مصارعة محترفة مباشرة باسم المراسلين الآليين.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "اختر حساب الذكاء الاصطناعي",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    val allActive = selectedReporterId == "all"
                    Surface(
                        onClick = { selectedReporterId = "all" },
                        shape = RoundedCornerShape(8.dp),
                        color = if (allActive) SkyReply else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "جميع الحسابات",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (allActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    AI_REPORTER_PERSONAS.forEach { persona ->
                        val active = selectedReporterId == persona.uid
                        Surface(
                            onClick = { selectedReporterId = persona.uid },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) SkyReply else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = persona.displayName,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it.take(120) },
                    label = { Text("موضوع أو حدث معين (اختياري)") },
                    placeholder = { Text("مثال: عرض راو، موسم الرياض، عودة رومان رينز") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "عدد المنشورات",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3, 4).forEach { n ->
                        val active = count == n
                        Surface(
                            onClick = { count = n },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) accent.primary else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (active && accent.isUltraDark) BorderStroke(1.dp, accent.border) else null
                        ) {
                            Text(
                                text = "$n",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) accent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (communities.isNotEmpty()) {
                    Text(
                        text = "وجهة النشر",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        val publicActive = targetCommunityId.isBlank()
                        Surface(
                            onClick = { targetCommunityId = "" },
                            shape = RoundedCornerShape(8.dp),
                            color = if (publicActive) accent.primary else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (publicActive && accent.isUltraDark) BorderStroke(1.dp, accent.border) else null
                        ) {
                            Text(
                                text = "الخط الزمني العام",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (publicActive) accent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        communities.forEach { comm ->
                            val active = targetCommunityId == comm.communityId
                            Surface(
                                onClick = { targetCommunityId = comm.communityId },
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) accent.primary else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (active && accent.isUltraDark) BorderStroke(1.dp, accent.border) else null
                            ) {
                                Text(
                                    text = comm.name,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) accent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onGenerateAndPublish(selectedReporterId, topic, count, targetCommunityId)
                },
                enabled = !generating,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent.primary,
                    contentColor = accent.onPrimary
                ),
                border = if (accent.isUltraDark) BorderStroke(1.dp, accent.border) else null,
                shape = RoundedCornerShape(appearance.buttonRadiusDp.dp)
            ) {
                if (generating) {
                    CircularProgressIndicator(
                        color = accent.onPrimary,
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("جاري التوليد والنشر...")
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("توليد ونشر الأخبار")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !generating) {
                Text("إلغاء")
            }
        }
    )
}
