package studio.ai.wrestling_new

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import studio.ai.wrestling_new.data.FeedFilterTab
import studio.ai.wrestling_new.data.NavTab
import studio.ai.wrestling_new.data.Post
import studio.ai.wrestling_new.data.PromotionFilter
import studio.ai.wrestling_new.data.PublicProfile
import studio.ai.wrestling_new.ui.WrestlingUiState
import studio.ai.wrestling_new.ui.WrestlingViewModel
import studio.ai.wrestling_new.ui.components.AiNewsroomDialog
import studio.ai.wrestling_new.ui.components.AppColorPickerDialog
import studio.ai.wrestling_new.ui.components.AuthPromptDialog
import studio.ai.wrestling_new.ui.components.CommentsBottomSheet
import studio.ai.wrestling_new.ui.components.CommunitiesScreen
import studio.ai.wrestling_new.ui.components.CommunityDetailScreen
import studio.ai.wrestling_new.ui.components.ComposePostSheet
import studio.ai.wrestling_new.ui.components.PostCard
import studio.ai.wrestling_new.ui.components.ProfileScreen
import studio.ai.wrestling_new.ui.components.UserAvatar
import studio.ai.wrestling_new.ui.components.WrestlingBrandMark
import studio.ai.wrestling_new.ui.components.WrestlingQuizScreen
import studio.ai.wrestling_new.ui.theme.AppAppearanceConfig
import studio.ai.wrestling_new.ui.theme.BottomNavStyle
import studio.ai.wrestling_new.ui.theme.ChampionshipGold
import studio.ai.wrestling_new.ui.theme.SkyReply
import studio.ai.wrestling_new.ui.theme.WrestlingNewsTheme
import studio.ai.wrestling_new.ui.theme.appAccent
import studio.ai.wrestling_new.ui.theme.appAppearance

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: WrestlingViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WrestlingNewsTheme(
                    darkTheme = state.isDarkTheme,
                    accentColorArgb = state.accentColorArgb,
                    appearance = AppAppearanceConfig(
                        fontStyle = state.appFontStyle,
                        shapeStyle = state.appShapeStyle,
                        bottomNavStyle = state.bottomNavStyle,
                        showBottomBookmarks = state.showBottomBookmarks
                    )
                ) {
                    WrestlingNewsNativeApp(
                        state = state,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@Composable
private fun WrestlingNewsNativeApp(
    state: WrestlingUiState,
    viewModel: WrestlingViewModel
) {
    val activityContext = LocalContext.current
    val accent = MaterialTheme.appAccent
    val appearance = MaterialTheme.appAppearance

    val filteredPosts = remember(
        state.posts,
        state.selectedPromotion,
        state.searchQuery,
        state.navTab,
        state.feedTab,
        state.interactions.followingIds,
        state.interactions.bookmarkedIds,
        state.currentProfile?.uid
    ) {
        var list = state.posts
        if (state.selectedPromotion != PromotionFilter.ALL) {
            list = list.filter { it.promotion == state.selectedPromotion.wireValue }
        }
        val q = state.searchQuery.trim().lowercase()
        if (q.isNotEmpty()) {
            list = list.filter {
                it.content.lowercase().contains(q) ||
                    it.authorName.lowercase().contains(q) ||
                    it.authorHandle.lowercase().contains(q) ||
                    it.promotion.lowercase().contains(q) ||
                    it.communityName.lowercase().contains(q)
            }
        }
        if (state.navTab == NavTab.HOME) {
            list = when (state.feedTab) {
                FeedFilterTab.LATEST -> list
                FeedFilterTab.CLIPS -> list.filter { it.clipType != "none" && it.clipUrl.isNotBlank() }
                FeedFilterTab.BREAKING -> list.filter { it.category == "breaking" }
                FeedFilterTab.FOLLOWING -> list.filter {
                    state.interactions.followingIds.contains(it.authorId) ||
                        it.authorId == state.currentProfile?.uid
                }
                FeedFilterTab.TOP -> list.sortedByDescending {
                    it.likesCount + it.repostsCount * 2 + it.commentsCount
                }
            }
        } else if (state.navTab == NavTab.CLIPS) {
            list = list.filter { it.clipType != "none" && it.clipUrl.isNotBlank() }
        } else if (state.navTab == NavTab.BOOKMARKS) {
            list = list.filter { state.interactions.bookmarkedIds.contains(it.postId) }
        }
        list
    }

    val viewedProfile: PublicProfile? = remember(
        state.navTab,
        state.viewedProfileId,
        state.currentProfile,
        state.profiles,
        state.posts
    ) {
        if (state.navTab != NavTab.PROFILE) return@remember null
        val targetUid = state.viewedProfileId ?: state.currentProfile?.uid ?: return@remember null
        if (state.currentProfile?.uid == targetUid) return@remember state.currentProfile
        state.profiles.firstOrNull { it.uid == targetUid }
            ?: state.posts.firstOrNull { it.authorId == targetUid }?.let { post ->
                PublicProfile(
                    uid = post.authorId,
                    displayName = post.authorName,
                    handle = post.authorHandle,
                    bio = "عضو في مجتمع Saudi Wrestling News",
                    avatarUrl = post.authorAvatar,
                    favoritePromotion = "WWE",
                    isVerified = post.authorVerified,
                    postsCount = state.posts.count { it.authorId == targetUid }.toLong()
                )
            }
    }

    val activeCommunity = remember(state.navTab, state.activeCommunityId, state.communities) {
        if (state.navTab == NavTab.COMMUNITIES && state.activeCommunityId != null) {
            state.communities.firstOrNull { it.communityId == state.activeCommunityId }
        } else {
            null
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.98f),
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .padding(horizontal = 14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.setNavTab(NavTab.HOME) }
                                .padding(vertical = 4.dp)
                        ) {
                            WrestlingBrandMark(size = 30.dp)
                            Spacer(Modifier.width(9.dp))
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onBackground)) {
                                        append("Saudi Wrestling ")
                                    }
                                    withStyle(SpanStyle(color = accent.bright)) {
                                        append("News")
                                    }
                                },
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (state.isAdmin) {
                                Surface(
                                    onClick = viewModel::openAiNewsroom,
                                    shape = CircleShape,
                                    color = SkyReply.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, SkyReply.copy(alpha = 0.45f)),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = "نشر أخبار الذكاء الاصطناعي",
                                            tint = SkyReply,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Surface(
                                onClick = viewModel::openColorPicker,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, accent.border),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = Icons.Filled.Palette,
                                        contentDescription = "لون ومظهر التطبيق",
                                        tint = accent.bright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = { viewModel.setNavTab(NavTab.GAME) },
                                shape = CircleShape,
                                color = if (state.navTab == NavTab.GAME) {
                                    if (accent.isUltraDark) accent.border.copy(alpha = 0.45f) else accent.primary.copy(alpha = 0.14f)
                                } else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = if (state.navTab == NavTab.GAME) Icons.Filled.SportsEsports else Icons.Outlined.SportsEsports,
                                        contentDescription = "لعبة الأخبار",
                                        tint = if (state.navTab == NavTab.GAME) accent.bright else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = { viewModel.setNavTab(NavTab.BOOKMARKS) },
                                shape = CircleShape,
                                color = if (state.navTab == NavTab.BOOKMARKS) {
                                    if (accent.isUltraDark) accent.border.copy(alpha = 0.45f) else accent.primary.copy(alpha = 0.14f)
                                } else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = if (state.navTab == NavTab.BOOKMARKS) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = "المحفوظات",
                                        tint = if (state.navTab == NavTab.BOOKMARKS) accent.bright else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = viewModel::toggleTheme,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = if (state.isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                        contentDescription = "تبديل المظهر",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (state.currentProfile != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .border(1.5.dp, accent.border, CircleShape)
                                        .padding(2.dp)
                                        .clickable {
                                            viewModel.openAuthorProfile(state.currentProfile.uid)
                                        }
                                ) {
                                    UserAvatar(
                                        avatarUrl = state.currentProfile.avatarUrl,
                                        displayName = state.currentProfile.displayName,
                                        sizeDp = 30
                                    )
                                }
                            } else {
                                Button(
                                    onClick = viewModel::openAuthDialog,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent.primary,
                                        contentColor = accent.onPrimary
                                    ),
                                    border = if (accent.isUltraDark) BorderStroke(1.dp, accent.border) else null,
                                    shape = RoundedCornerShape(appearance.buttonRadiusDp.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text(
                                        text = "دخول",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                }
            }
        },
        floatingActionButton = {
            if (state.navTab != NavTab.PROFILE && state.navTab != NavTab.GAME && !(state.navTab == NavTab.COMMUNITIES && activeCommunity == null)) {
                val fabShape = RoundedCornerShape(appearance.cardRadiusDp.dp)
                FloatingActionButton(
                    onClick = {
                        viewModel.openCompose(
                            clipMode = state.navTab == NavTab.CLIPS,
                            communityId = activeCommunity?.communityId.orEmpty()
                        )
                    },
                    containerColor = accent.primary,
                    contentColor = accent.onPrimary,
                    shape = fabShape,
                    modifier = Modifier
                        .size(52.dp)
                        .then(
                            if (accent.isUltraDark) Modifier.border(1.dp, accent.border, fabShape)
                            else Modifier
                        )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "نشر خبر أو لقطة",
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        },
        bottomBar = {
            val navContainerColor = when (state.bottomNavStyle) {
                BottomNavStyle.GLASS -> MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                BottomNavStyle.SOLID -> MaterialTheme.colorScheme.surface
                BottomNavStyle.ACCENT -> accent.primary.copy(alpha = 0.96f)
            }
            val navContainerBorder = when (state.bottomNavStyle) {
                BottomNavStyle.ACCENT -> accent.border
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.background.copy(alpha = 0.88f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(appearance.cardRadiusDp.dp),
                    color = navContainerColor,
                    border = BorderStroke(1.dp, navContainerBorder),
                    shadowElevation = 12.dp,
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(62.dp)
                            .padding(horizontal = 6.dp)
                    ) {
                        val items = buildList {
                            add(Triple(NavTab.HOME, Icons.Filled.Home, Icons.Outlined.Home))
                            add(Triple(NavTab.EXPLORE, Icons.Filled.Explore, Icons.Outlined.Explore))
                            add(Triple(NavTab.COMMUNITIES, Icons.Filled.Groups, Icons.Outlined.Groups))
                            if (!state.showBottomBookmarks) {
                                add(Triple(NavTab.CLIPS, Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary))
                            }
                            add(Triple(NavTab.GAME, Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports))
                            if (state.showBottomBookmarks) {
                                add(Triple(NavTab.BOOKMARKS, Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder))
                            }
                            add(Triple(NavTab.PROFILE, Icons.Filled.Person, Icons.Outlined.PersonOutline))
                        }
                        items.forEach { (tab, filledIcon, outlinedIcon) ->
                            val selected = state.navTab == tab
                            val tint = when {
                                state.bottomNavStyle == BottomNavStyle.ACCENT ->
                                    if (selected) accent.onPrimary else accent.onPrimary.copy(alpha = 0.72f)
                                selected -> accent.bright
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val activeItemBg = when {
                                !selected -> Color.Transparent
                                state.bottomNavStyle == BottomNavStyle.ACCENT -> accent.onPrimary.copy(alpha = 0.16f)
                                accent.isUltraDark -> accent.border.copy(alpha = 0.45f)
                                else -> accent.primary.copy(alpha = 0.14f)
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(appearance.buttonRadiusDp.dp))
                                    .background(activeItemBg)
                                    .clickable { viewModel.setNavTab(tab) }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (selected) filledIcon else outlinedIcon,
                                        contentDescription = tab.label,
                                        tint = tint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = tab.label,
                                        fontSize = if (items.size >= 6) 9.sp else 10.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = tint,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.bannerMessage != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .background(accent.primary.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                        .border(1.dp, accent.primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = state.bannerMessage,
                        color = accent.bright,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = viewModel::clearBanner, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "إغلاق التنبيه",
                            tint = accent.bright,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (state.navTab == NavTab.PROFILE && viewedProfile != null) {
                ProfileScreen(
                    viewedProfile = viewedProfile,
                    currentProfile = state.currentProfile,
                    currentUserEmail = state.currentUserEmail,
                    isAdmin = state.isAdmin,
                    isFollowing = state.interactions.followingIds.contains(viewedProfile.uid),
                    uploadingAvatar = state.uploadingAvatar,
                    boostingFollowers = state.boostingFollowers,
                    posts = state.posts,
                    interactions = state.interactions,
                    onBack = { viewModel.setNavTab(NavTab.HOME) },
                    onToggleFollow = viewModel::toggleFollow,
                    onUpdateProfile = viewModel::updateProfile,
                    onUploadAvatar = viewModel::uploadAvatar,
                    onBoostFollowers = viewModel::boostFollowers,
                    onSetExactFollowers = viewModel::setExactFollowers,
                    onToggleVerifyUser = viewModel::toggleVerifyUser,
                    onOpenColorPicker = viewModel::openColorPicker,
                    onSendAdminVerification = viewModel::sendAdminEmailVerificationLink,
                    onRefreshAdminStatus = viewModel::refreshAdminVerificationStatus,
                    onSwitchToGoogle = { viewModel.signInWithGoogleSmart(activityContext) },
                    onSignOut = viewModel::signOut,
                    onLike = viewModel::toggleLike,
                    onRepost = viewModel::toggleRepost,
                    onBookmark = viewModel::toggleBookmark,
                    onOpenComments = viewModel::openComments,
                    onSelectAuthor = viewModel::openAuthorProfile,
                    onSelectHashtag = viewModel::openHashtag,
                    onDelete = viewModel::deletePost,
                    onTogglePin = viewModel::togglePin,
                    onSelectCommunity = viewModel::openCommunity
                )
            } else if (state.navTab == NavTab.COMMUNITIES) {
                if (activeCommunity != null) {
                    CommunityDetailScreen(
                        community = activeCommunity,
                        posts = state.posts,
                        communityPrivatePosts = state.communityPrivatePosts,
                        communityPostsLoading = state.communityPostsLoading,
                        joined = state.interactions.joinedCommunityIds.contains(activeCommunity.communityId),
                        currentProfile = state.currentProfile,
                        isAdmin = state.isAdmin,
                        profiles = state.profiles,
                        updatingCommunity = state.updatingCommunity,
                        updatingAccess = state.updatingCommunityAccess,
                        uploadingCommunityImage = state.uploadingCommunityImage,
                        interactions = state.interactions,
                        onBack = viewModel::closeCommunity,
                        onToggleJoin = viewModel::toggleJoinCommunity,
                        onComposeInCommunity = { commId ->
                            viewModel.openCompose(clipMode = false, communityId = commId)
                        },
                        onUpdateCommunity = viewModel::updateCommunity,
                        onUpdateCommunityAccess = viewModel::updateCommunityAccess,
                        onUploadCommunityImage = viewModel::uploadCommunityImage,
                        onLike = viewModel::toggleLike,
                        onRepost = viewModel::toggleRepost,
                        onBookmark = viewModel::toggleBookmark,
                        onOpenComments = viewModel::openComments,
                        onSelectAuthor = viewModel::openAuthorProfile,
                        onSelectHashtag = viewModel::openHashtag,
                        onDelete = viewModel::deletePost,
                        onTogglePin = viewModel::togglePin
                    )
                } else {
                    CommunitiesScreen(
                        communities = state.communities,
                        loading = state.communitiesLoading,
                        seeding = state.seedingCommunities,
                        creating = state.creatingCommunity,
                        updatingCommunity = state.updatingCommunity,
                        updatingAccess = state.updatingCommunityAccess,
                        uploadingCommunityImage = state.uploadingCommunityImage,
                        joinedCommunityIds = state.interactions.joinedCommunityIds,
                        currentProfile = state.currentProfile,
                        isAdmin = state.isAdmin,
                        profiles = state.profiles,
                        onOpenCommunity = viewModel::openCommunity,
                        onToggleJoin = viewModel::toggleJoinCommunity,
                        onCreateCommunity = viewModel::createCommunity,
                        onUpdateCommunity = viewModel::updateCommunity,
                        onUpdateCommunityAccess = viewModel::updateCommunityAccess,
                        onUploadCommunityImage = viewModel::uploadCommunityImage,
                        onSeedStarters = viewModel::seedStarterCommunities,
                        onRequireAuth = viewModel::openAuthDialog
                    )
                }
            } else if (state.navTab == NavTab.GAME) {
                WrestlingQuizScreen(
                    progressByLevel = state.quizProgress,
                    onAnswerRecorded = viewModel::recordQuizAnswer,
                    onResetLevel = viewModel::resetQuizLevel
                )
            } else {
                when (state.navTab) {
                    NavTab.HOME -> {
                        FeedUnderlineTabs(
                            selected = state.feedTab,
                            onSelect = viewModel::setFeedTab
                        )
                        PromotionFilterBar(
                            selected = state.selectedPromotion,
                            onSelect = viewModel::setPromotion
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    }

                    NavTab.EXPLORE -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            OutlinedTextField(
                                value = state.searchQuery,
                                onValueChange = viewModel::setSearchQuery,
                                placeholder = {
                                    Text(
                                        text = "ابحث عن مصارع، عرض، مجتمع، أو هاشتاج...",
                                        fontSize = 13.sp
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                trailingIcon = {
                                    if (state.searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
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
                        }
                        PromotionFilterBar(
                            selected = state.selectedPromotion,
                            onSelect = viewModel::setPromotion
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    }

                    NavTab.CLIPS -> {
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
                                    imageVector = Icons.Filled.VideoLibrary,
                                    contentDescription = null,
                                    tint = accent.bright,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "لقطات الحلبة والملخصات",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "${filteredPosts.size} لقطة منشورة",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Button(
                                onClick = { viewModel.openCompose(clipMode = true) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent.primary,
                                    contentColor = accent.onPrimary
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("تنزيل لقطة", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    }

                    NavTab.BOOKMARKS -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = "المحفوظات والمفضلة",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${filteredPosts.size} عناصر محفوظة",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    }

                    NavTab.COMMUNITIES, NavTab.PROFILE, NavTab.GAME -> Unit
                }

                when {
                    state.postsLoading -> {
                        LazyColumn(
                            contentPadding = PaddingValues(vertical = 10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(3) {
                                FeedSkeletonCard()
                            }
                        }
                    }

                    state.navTab == NavTab.BOOKMARKS && state.currentProfile == null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "سجّل دخولك لحفظ أخبار ولقطات المصارعة والعودة إليها لاحقاً.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = viewModel::openAuthDialog,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent.primary,
                                        contentColor = accent.onPrimary
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("تسجيل الدخول", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(top = 6.dp, bottom = 88.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (state.navTab == NavTab.HOME) {
                                item(key = "arena_hero_banner") {
                                    ArenaHeroSpotlightCard(
                                        postsCount = state.posts.size,
                                        onCompose = { viewModel.openCompose(false) }
                                    )
                                }
                                item(key = "inline_composer") {
                                    InlineQuickComposerCard(
                                        profile = state.currentProfile,
                                        onOpenCompose = { clip -> viewModel.openCompose(clip) }
                                    )
                                }
                            }

                            if (state.navTab == NavTab.EXPLORE && state.searchQuery.isBlank()) {
                                item(key = "explore_trending_accounts") {
                                    ExploreTrendingAndAccountsSection(
                                        posts = state.posts,
                                        profiles = state.profiles,
                                        currentUid = state.currentProfile?.uid,
                                        followingIds = state.interactions.followingIds,
                                        onSelectHashtag = viewModel::openHashtag,
                                        onSelectProfile = viewModel::openAuthorProfile,
                                        onToggleFollow = viewModel::toggleFollow
                                    )
                                }
                            }

                            if (filteredPosts.isEmpty()) {
                                item(key = "empty_feed") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = if (state.posts.isEmpty()) {
                                                    "لا توجد مشاركات بعد — كن أول من يطلق تغطية الحلبة!"
                                                } else {
                                                    "لا توجد مشاركات مطابقة للفلتر الحالي."
                                                },
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (state.posts.isEmpty()) {
                                                Spacer(Modifier.height(12.dp))
                                                if (state.currentProfile != null) {
                                                    Button(
                                                        onClick = viewModel::publishStarterPack,
                                                        enabled = !state.seedingStarter,
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = accent.primary,
                                                            contentColor = accent.onPrimary
                                                        ),
                                                        shape = RoundedCornerShape(10.dp)
                                                    ) {
                                                        Text(
                                                            if (state.seedingStarter) "جاري النشر..." else "نشر أخبار افتتاحية للحلبة",
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                } else {
                                                    TextButton(onClick = viewModel::openAuthDialog) {
                                                        Text("سجّل دخولك للنشر", color = accent.bright)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                items(filteredPosts, key = { it.postId }) { post ->
                                    PostCard(
                                        post = post,
                                        currentUid = state.currentProfile?.uid,
                                        isAdmin = state.isAdmin,
                                        isLiked = state.interactions.likedIds.contains(post.postId),
                                        isReposted = state.interactions.repostedIds.contains(post.postId),
                                        isBookmarked = state.interactions.bookmarkedIds.contains(post.postId),
                                        onLike = viewModel::toggleLike,
                                        onRepost = viewModel::toggleRepost,
                                        onBookmark = viewModel::toggleBookmark,
                                        onOpenComments = viewModel::openComments,
                                        onSelectAuthor = viewModel::openAuthorProfile,
                                        onSelectHashtag = viewModel::openHashtag,
                                        onDelete = viewModel::deletePost,
                                        onTogglePin = viewModel::togglePin,
                                        onSelectCommunity = viewModel::openCommunity
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showComposeSheet) {
        ComposePostSheet(
            initialClipMode = state.composeClipMode,
            initialCommunityId = state.composeCommunityId,
            communities = state.communities,
            uploadingMedia = state.uploadingMedia,
            publishingPost = state.publishingPost,
            onDismiss = viewModel::closeCompose,
            onUploadUri = viewModel::uploadClip,
            onPublish = viewModel::publishPost
        )
    }

    val activeCommentPost = state.activeCommentPost
    if (activeCommentPost != null) {
        CommentsBottomSheet(
            post = activeCommentPost,
            comments = state.comments,
            loading = state.commentsLoading,
            currentProfile = state.currentProfile,
            isAdmin = state.isAdmin,
            onDismiss = viewModel::closeComments,
            onSendComment = viewModel::addComment,
            onDeleteComment = viewModel::deleteComment
        )
    }

    if (state.showAuthDialog) {
        AuthPromptDialog(
            loading = state.authLoading,
            authStep = state.authStep,
            authError = state.authError,
            authNotice = state.authNotice,
            pendingVerificationEmail = state.pendingVerificationEmail,
            appSha1 = state.appSha1,
            appSha256 = state.appSha256,
            onDismiss = viewModel::closeAuthDialog,
            onEmailSignIn = viewModel::signInWithEmail,
            onEmailSignUp = viewModel::signUpWithEmail,
            onForgotPassword = viewModel::sendPasswordReset,
            onVerifyEmailContinue = viewModel::verifyEmailAndContinue,
            onResendVerification = viewModel::resendVerificationEmail,
            onCancelVerification = viewModel::cancelPendingVerification,
            onGoogleSignIn = {
                viewModel.signInWithGoogleSmart(activityContext)
            }
        )
    }

    if (state.showColorPickerDialog) {
        AppColorPickerDialog(
            currentColorArgb = state.accentColorArgb,
            currentFontStyle = state.appFontStyle,
            currentShapeStyle = state.appShapeStyle,
            currentBottomNavStyle = state.bottomNavStyle,
            currentShowBottomBookmarks = state.showBottomBookmarks,
            onDismiss = viewModel::closeColorPicker,
            onApplyAppearance = viewModel::applyAppearance,
            onResetAppearance = viewModel::resetAppearance
        )
    }

    if (state.showAiNewsroomDialog && state.isAdmin) {
        AiNewsroomDialog(
            communities = state.communities,
            generating = state.generatingAiNews,
            onDismiss = viewModel::closeAiNewsroom,
            onGenerateAndPublish = viewModel::generateAndPublishAiNews
        )
    }
}

@Composable
private fun FeedUnderlineTabs(
    selected: FeedFilterTab,
    onSelect: (FeedFilterTab) -> Unit
) {
    val accent = MaterialTheme.appAccent
    val appearance = MaterialTheme.appAppearance
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(appearance.cardRadiusDp.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)),
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(4.dp)
            ) {
                FeedFilterTab.entries.forEach { tab ->
                    val active = selected == tab
                    Surface(
                        onClick = { onSelect(tab) },
                        shape = RoundedCornerShape(appearance.buttonRadiusDp.dp),
                        color = if (active) accent.primary else Color.Transparent,
                        border = if (active && accent.isUltraDark) BorderStroke(1.dp, accent.border) else null,
                        tonalElevation = 0.dp
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (active) accent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PromotionFilterBar(
    selected: PromotionFilter,
    onSelect: (PromotionFilter) -> Unit
) {
    val accent = MaterialTheme.appAccent
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 2.dp)
    ) {
        PromotionFilter.entries.forEach { promo ->
            val active = selected == promo
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelect(promo) }
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(
                    text = promo.label,
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                    color = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (active) accent.bright else Color.Transparent)
                )
            }
        }
    }
}

@Composable
private fun ArenaHeroSpotlightCard(
    postsCount: Int,
    onCompose: () -> Unit
) {
    val accent = MaterialTheme.appAccent
    val appearance = MaterialTheme.appAppearance
    Surface(
        shape = RoundedCornerShape(appearance.cardRadiusDp.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .height(126.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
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
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xEE090A0F),
                                Color(0xC8090A0F),
                                accent.primary.copy(alpha = 0.34f)
                            )
                        )
                    )
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "حلبة الأخبار المباشرة",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "أخبار WWE · AEW · NXT · لقطات الجماهير (${postsCount})",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(10.dp))
                Surface(
                    onClick = onCompose,
                    shape = RoundedCornerShape(appearance.buttonRadiusDp.dp),
                    color = accent.primary,
                    border = if (accent.isUltraDark) BorderStroke(1.dp, accent.border) else null
                ) {
                    Text(
                        text = "نشر خبر",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent.onPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedSkeletonCard() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
            Spacer(Modifier.width(12.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.5f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                )
            }
        }
    }
}

@Composable
private fun InlineQuickComposerCard(
    profile: PublicProfile?,
    onOpenCompose: (clipMode: Boolean) -> Unit
) {
    val accent = MaterialTheme.appAccent
    val appearance = MaterialTheme.appAppearance
    Surface(
        shape = RoundedCornerShape(appearance.cardRadiusDp.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .clickable { onOpenCompose(false) }
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            UserAvatar(
                avatarUrl = profile?.avatarUrl.orEmpty(),
                displayName = profile?.displayName ?: "W",
                sizeDp = 42
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (profile != null) {
                        "شارك خبراً عاجلاً، نتيجة عرض، أو انشر لقطة مصارعة..."
                    } else {
                        "سجل دخولك للمشاركة ونشر أخبار ولقطات المصارعة..."
                    },
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenCompose(true) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Upload,
                                contentDescription = null,
                                tint = accent.bright,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "رفع لقطة / صورة",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenCompose(true) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Link,
                                contentDescription = null,
                                tint = ChampionshipGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "رابط فيديو",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Surface(
                        onClick = { onOpenCompose(false) },
                        shape = RoundedCornerShape(appearance.buttonRadiusDp.dp),
                        color = accent.primary,
                        border = if (accent.isUltraDark) BorderStroke(1.dp, accent.border) else null
                    ) {
                        Text(
                            text = "نشر",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent.onPrimary,
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreTrendingAndAccountsSection(
    posts: List<Post>,
    profiles: List<PublicProfile>,
    currentUid: String?,
    followingIds: Set<String>,
    onSelectHashtag: (String) -> Unit,
    onSelectProfile: (String) -> Unit,
    onToggleFollow: (String) -> Unit
) {
    val accent = MaterialTheme.appAccent
    val trendingTags = remember(posts) {
        val counts = linkedMapOf<String, Int>()
        val tagRegex = Regex("#[a-zA-Z0-9_\\u0600-\\u06FF]+")
        for (post in posts) {
            tagRegex.findAll(post.content).forEach { m ->
                counts[m.value] = (counts[m.value] ?: 0) + 1
            }
        }
        listOf("#WWE", "#AEW", "#Raw", "#SmackDown", "#WrestleMania", "#NXT").forEach { base ->
            if (!counts.containsKey(base)) counts[base] = 0
        }
        counts.entries.sortedByDescending { it.value }.take(5)
    }

    val suggestedAccounts = remember(profiles, currentUid) {
        profiles.filter { it.uid != currentUid }.take(4)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = accent.bright,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "الترند في عالم المصارعة",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    trendingTags.forEachIndexed { idx, (tag, count) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectHashtag(tag) }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                text = tag,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$count مشاركات",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (idx < trendingTags.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        }
                    }
                }
            }

            if (suggestedAccounts.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = "حسابات تستحق المتابعة",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        suggestedAccounts.forEach { acc ->
                            val following = followingIds.contains(acc.uid)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSelectProfile(acc.uid) }
                                ) {
                                    UserAvatar(
                                        avatarUrl = acc.avatarUrl,
                                        displayName = acc.displayName,
                                        sizeDp = 38
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = acc.displayName,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (acc.isVerified) {
                                                Spacer(Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Filled.Verified,
                                                    contentDescription = null,
                                                    tint = ChampionshipGold,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "@${acc.handle}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { onToggleFollow(acc.uid) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (following) Color.Transparent else accent.primary,
                                    border = if (following) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null
                                ) {
                                    Text(
                                        text = if (following) "يتابع" else "متابعة",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (following) MaterialTheme.colorScheme.onSurface else accent.onPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    }
}
