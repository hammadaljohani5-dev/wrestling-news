package studio.ai.wrestling_new

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import studio.ai.wrestling_new.data.FeedFilterTab
import studio.ai.wrestling_new.data.NavTab
import studio.ai.wrestling_new.data.PromotionFilter
import studio.ai.wrestling_new.data.PublicProfile
import studio.ai.wrestling_new.ui.WrestlingUiState
import studio.ai.wrestling_new.ui.WrestlingViewModel
import studio.ai.wrestling_new.ui.components.AuthPromptDialog
import studio.ai.wrestling_new.ui.components.CommentsBottomSheet
import studio.ai.wrestling_new.ui.components.ComposePostSheet
import studio.ai.wrestling_new.ui.components.PostCard
import studio.ai.wrestling_new.ui.components.ProfileScreen
import studio.ai.wrestling_new.ui.components.UserAvatar
import studio.ai.wrestling_new.ui.theme.CrimsonAccent
import studio.ai.wrestling_new.ui.theme.WrestlingNewsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: WrestlingViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WrestlingNewsTheme(darkTheme = state.isDarkTheme) {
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

    val filteredPosts = remember(
        state.posts,
        state.selectedPromotion,
        state.searchQuery,
        state.navTab,
        state.feedTab,
        state.interactions.followingIds,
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
                    it.promotion.lowercase().contains(q)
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
                    bio = "عضو في مجتمع Wrestling News",
                    avatarUrl = post.authorAvatar,
                    favoritePromotion = "WWE",
                    isVerified = post.authorVerified,
                    postsCount = state.posts.count { it.authorId == targetUid }.toLong()
                )
            }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { viewModel.setNavTab(NavTab.HOME) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(CrimsonAccent, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SportsMma,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Wrestling News",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = viewModel::toggleTheme) {
                                Icon(
                                    imageVector = if (state.isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                    contentDescription = "تبديل المظهر",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (state.currentProfile != null) {
                                UserAvatar(
                                    avatarUrl = state.currentProfile.avatarUrl,
                                    displayName = state.currentProfile.displayName,
                                    sizeDp = 34,
                                    modifier = Modifier.clickable {
                                        viewModel.openAuthorProfile(state.currentProfile.uid)
                                    }
                                )
                            } else {
                                Button(
                                    onClick = viewModel::openAuthDialog,
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("دخول", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                }
            }
        },
        floatingActionButton = {
            if (state.navTab != NavTab.PROFILE) {
                FloatingActionButton(
                    onClick = { viewModel.openCompose(clipMode = state.navTab == NavTab.CLIPS) },
                    containerColor = CrimsonAccent,
                    contentColor = Color.White,
                    shape = CircleShape
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "نشر خبر أو لقطة")
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                val items = listOf(
                    NavTab.HOME to Icons.Filled.Home,
                    NavTab.EXPLORE to Icons.Filled.Explore,
                    NavTab.CLIPS to Icons.Filled.VideoLibrary,
                    NavTab.BOOKMARKS to Icons.Filled.Bookmark,
                    NavTab.PROFILE to Icons.Filled.Person
                )
                items.forEach { (tab, icon) ->
                    val selected = state.navTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { viewModel.setNavTab(tab) },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CrimsonAccent,
                            selectedTextColor = CrimsonAccent,
                            indicatorColor = CrimsonAccent.copy(alpha = 0.14f)
                        )
                    )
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
                        .background(CrimsonAccent.copy(alpha = 0.14f))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = state.bannerMessage,
                        color = CrimsonAccent,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = viewModel::clearBanner, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "إغلاق التنبيه",
                            tint = CrimsonAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (state.navTab == NavTab.PROFILE && viewedProfile != null) {
                ProfileScreen(
                    viewedProfile = viewedProfile,
                    currentProfile = state.currentProfile,
                    isAdmin = state.isAdmin,
                    isFollowing = state.interactions.followingIds.contains(viewedProfile.uid),
                    posts = state.posts,
                    interactions = state.interactions,
                    onBack = { viewModel.setNavTab(NavTab.HOME) },
                    onToggleFollow = viewModel::toggleFollow,
                    onUpdateProfile = viewModel::updateProfile,
                    onSignOut = viewModel::signOut,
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
                if (state.navTab == NavTab.HOME) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        FeedFilterTab.entries.forEach { tab ->
                            FilterChip(
                                selected = state.feedTab == tab,
                                onClick = { viewModel.setFeedTab(tab) },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonAccent,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 8.dp)
                    ) {
                        PromotionFilter.entries.forEach { promo ->
                            FilterChip(
                                selected = state.selectedPromotion == promo,
                                onClick = { viewModel.setPromotion(promo) },
                                label = { Text(promo.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                } else if (state.navTab == NavTab.EXPLORE) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = viewModel::setSearchQuery,
                            placeholder = { Text("ابحث عن مصارع، عرض، أو هاشتاج...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (state.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                        Icon(Icons.Filled.Close, contentDescription = "مسح")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                }

                when {
                    state.postsLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = CrimsonAccent)
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "جاري تحميل أخبار الحلبة...",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = viewModel::openAuthDialog,
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
                                ) {
                                    Text("تسجيل الدخول")
                                }
                            }
                        }
                    }

                    filteredPosts.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (state.posts.isEmpty()) {
                                        "لا توجد منشورات بعد — كن أول من ينشر في الحلبة!"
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
                                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
                                        ) {
                                            Text(if (state.seedingStarter) "جاري النشر..." else "نشر أخبار افتتاحية للحلبة")
                                        }
                                    } else {
                                        TextButton(onClick = viewModel::openAuthDialog) {
                                            Text("سجّل دخولك للنشر")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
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
                                    onTogglePin = viewModel::togglePin
                                )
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
            authError = state.authError,
            appSha1 = state.appSha1,
            onDismiss = viewModel::closeAuthDialog,
            onGoogleSignIn = { viewModel.signInWithGoogle(activityContext) }
        )
    }
}
