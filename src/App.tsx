import React, { useEffect, useMemo, useState } from 'react';
import { onAuthStateChanged } from 'firebase/auth';
import {
  Bookmark,
  Clapperboard,
  Compass,
  Eye,
  EyeOff,
  Feather,
  Flame,
  Home,
  Loader2,
  LogIn,
  LogOut,
  Mail,
  Moon,
  Palette,
  Search,
  Sparkles,
  Sun,
  User as UserIcon,
  Users,
  X,
} from 'lucide-react';
import { ErrorBoundary } from './components/ErrorBoundary';
import { BrandMark } from './components/BrandMark';
import { Avatar } from './components/Avatar';
import { PostComposer } from './components/PostComposer';
import { PostCard } from './components/PostCard';
import { CommentsDrawer } from './components/CommentsDrawer';
import { ProfileView } from './components/ProfileView';
import { ClipsView } from './components/ClipsView';
import { RightSidebar } from './components/RightSidebar';
import { ComposeModal } from './components/ComposeModal';
import { CommunitiesView } from './components/CommunitiesView';
import { ColorPickerModal } from './components/ColorPickerModal';
import { OfflineIndicator, PWAInstallButton } from './components/PWAInstallButton';
import {
  auth,
  getFirebaseAuthErrorAr,
  registerWithEmail,
  reloadCurrentUser,
  sendPasswordReset,
  signInWithEmail,
  signInWithGoogle,
  signOutUser,
} from './lib/firebase';
import {
  applyAccentTheme,
  deleteWrestlingPost,
  ensureUserAccount,
  fetchPublicProfile,
  fetchPublicProfiles,
  fetchUserInteractions,
  publishStarterCommunities,
  publishStarterWrestlingPack,
  subscribeCommunities,
  subscribePublicPosts,
  toggleBookmarkPost,
  toggleFollowUser,
  toggleJoinCommunity,
  toggleLikePost,
  togglePinPost,
  toggleRepostPost,
} from './lib/wrestlingService';
import {
  formatCountAr,
  type Community,
  type FeedFilterTab,
  type NavTab,
  type Post,
  type Promotion,
  type PublicProfile,
} from './types/wrestling';

function WrestlingNewsApp() {
  const [authReady, setAuthReady] = useState(false);
  const [currentProfile, setCurrentProfile] = useState<PublicProfile | null>(null);
  const [currentUserEmail, setCurrentUserEmail] = useState<string | null>(null);
  const [emailVerified, setEmailVerified] = useState(false);
  const [isAdmin, setIsAdmin] = useState(false);

  const [authLoading, setAuthLoading] = useState(false);
  const [authModalOpen, setAuthModalOpen] = useState(false);
  const [authMode, setAuthMode] = useState<'login' | 'register'>('login');
  const [authName, setAuthName] = useState('');
  const [authEmail, setAuthEmail] = useState('');
  const [authPassword, setAuthPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [authModalError, setAuthModalError] = useState<string | null>(null);
  const [authModalInfo, setAuthModalInfo] = useState<string | null>(null);

  const [posts, setPosts] = useState<Post[]>([]);
  const [postsLoading, setPostsLoading] = useState(true);
  const [profiles, setProfiles] = useState<PublicProfile[]>([]);
  const [communities, setCommunities] = useState<Community[]>([]);

  const [likedIds, setLikedIds] = useState<Set<string>>(new Set());
  const [repostedIds, setRepostedIds] = useState<Set<string>>(new Set());
  const [bookmarkedIds, setBookmarkedIds] = useState<Set<string>>(new Set());
  const [followingIds, setFollowingIds] = useState<Set<string>>(new Set());
  const [joinedCommunityIds, setJoinedCommunityIds] = useState<Set<string>>(new Set());

  const [navTab, setNavTab] = useState<NavTab>('home');
  const [feedTab, setFeedTab] = useState<FeedFilterTab>('latest');
  const [selectedPromotion, setSelectedPromotion] = useState<Promotion | 'ALL'>('ALL');
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedCommunityId, setSelectedCommunityId] = useState<string | null>(null);

  const [viewedProfileId, setViewedProfileId] = useState<string | null>(null);
  const [activeCommentPostId, setActiveCommentPostId] = useState<string | null>(null);
  const [composeModal, setComposeModal] = useState<{
    open: boolean;
    clipMode: boolean;
    communityId?: string;
  }>({
    open: false,
    clipMode: false,
  });
  const [seedingStarter, setSeedingStarter] = useState(false);
  const [bannerError, setBannerError] = useState<string | null>(null);

  const [isDark, setIsDark] = useState<boolean>(() => {
    const saved = localStorage.getItem('wn_theme');
    return saved ? saved === 'dark' : true;
  });

  const [accentColor, setAccentColor] = useState<string>(() =>
    applyAccentTheme(localStorage.getItem('wn_accent_color') || '#DC2626')
  );
  const [colorPickerOpen, setColorPickerOpen] = useState(false);

  useEffect(() => {
    document.documentElement.classList.toggle('dark', isDark);
    localStorage.setItem('wn_theme', isDark ? 'dark' : 'light');
  }, [isDark]);

  useEffect(() => {
    const valid = applyAccentTheme(accentColor);
    localStorage.setItem('wn_accent_color', valid);
  }, [accentColor]);

  // Subscribe to Firebase Auth state
  useEffect(() => {
    const unsubscribe = onAuthStateChanged(auth, async (user) => {
      if (user) {
        setCurrentUserEmail(user.email);
        setEmailVerified(Boolean(user.emailVerified));
        try {
          const [{ profile, isAdmin: adminFlag }, interactions] = await Promise.all([
            ensureUserAccount(user),
            fetchUserInteractions(user.uid),
          ]);
          setCurrentProfile(profile);
          setIsAdmin(adminFlag);
          setLikedIds(interactions.likedIds);
          setRepostedIds(interactions.repostedIds);
          setBookmarkedIds(interactions.bookmarkedIds);
          setFollowingIds(interactions.followingIds);
          setJoinedCommunityIds(interactions.joinedCommunityIds);
        } catch (err) {
          setBannerError(err instanceof Error ? err.message : 'تعذر تحميل بيانات الحساب.');
        }
      } else {
        setCurrentUserEmail(null);
        setEmailVerified(false);
        setCurrentProfile(null);
        setIsAdmin(false);
        setLikedIds(new Set());
        setRepostedIds(new Set());
        setBookmarkedIds(new Set());
        setFollowingIds(new Set());
        setJoinedCommunityIds(new Set());
      }
      setAuthReady(true);
    });
    return unsubscribe;
  }, []);

  // Subscribe to public wrestling feed, communities & load profiles directory
  useEffect(() => {
    if (!authReady) return;
    setPostsLoading(true);
    const unsubscribePosts = subscribePublicPosts(
      (list) => {
        setPosts(list);
        setPostsLoading(false);
      },
      (err) => {
        setBannerError(err.message);
        setPostsLoading(false);
      }
    );

    const unsubscribeCommunities = subscribeCommunities(
      (list) => {
        setCommunities(list);
      },
      () => {
        // Non-blocking communities listener
      }
    );

    fetchPublicProfiles(30)
      .then((list) => setProfiles(list))
      .catch(() => {
        // Non-blocking directory load
      });

    return () => {
      unsubscribePosts();
      unsubscribeCommunities();
    };
  }, [authReady, currentProfile?.uid]);

  // Ensure viewed author profile is fetched fresh when opened
  useEffect(() => {
    if (navTab !== 'profile' || !viewedProfileId) return;
    if (currentProfile?.uid === viewedProfileId) return;
    fetchPublicProfile(viewedProfileId)
      .then((fetched) => {
        if (!fetched) return;
        setProfiles((prev) => {
          const exists = prev.some((p) => p.uid === fetched.uid);
          return exists ? prev.map((p) => (p.uid === fetched.uid ? fetched : p)) : [fetched, ...prev];
        });
      })
      .catch(() => {
        // Non-blocking
      });
  }, [navTab, viewedProfileId, currentProfile?.uid]);

  const handleRefreshAdminVerification = async () => {
    try {
      const reloaded = await reloadCurrentUser();
      if (!reloaded) return;
      setEmailVerified(Boolean(reloaded.emailVerified));
      const { profile, isAdmin: adminFlag } = await ensureUserAccount(reloaded);
      setCurrentProfile(profile);
      setIsAdmin(adminFlag);
    } catch (err) {
      setBannerError(err instanceof Error ? err.message : 'تعذر تحديث حالة التحقق.');
    }
  };

  const handleGoogleSignIn = async () => {
    setAuthLoading(true);
    setAuthModalError(null);
    setAuthModalInfo(null);
    try {
      await signInWithGoogle();
      setAuthModalOpen(false);
    } catch (err) {
      setAuthModalError(getFirebaseAuthErrorAr(err));
    } finally {
      setAuthLoading(false);
    }
  };

  const handleEmailAuthSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setAuthModalError(null);
    setAuthModalInfo(null);
    if (!authEmail.trim() || !authPassword) {
      setAuthModalError('يرجى إدخال البريد الإلكتروني وكلمة المرور.');
      return;
    }
    if (authMode === 'register' && authPassword.length < 6) {
      setAuthModalError('كلمة المرور يجب أن تتكون من 6 أحرف على الأقل.');
      return;
    }

    setAuthLoading(true);
    try {
      if (authMode === 'login') {
        await signInWithEmail(authEmail, authPassword);
      } else {
        await registerWithEmail(authName, authEmail, authPassword);
      }
      setAuthModalOpen(false);
      setAuthPassword('');
    } catch (err) {
      setAuthModalError(getFirebaseAuthErrorAr(err));
    } finally {
      setAuthLoading(false);
    }
  };

  const handleForgotPassword = async () => {
    setAuthModalError(null);
    setAuthModalInfo(null);
    if (!authEmail.trim()) {
      setAuthModalError('اكتب بريدك الإلكتروني أولاً ثم اضغط استعادة كلمة المرور.');
      return;
    }
    setAuthLoading(true);
    try {
      await sendPasswordReset(authEmail);
      setAuthModalInfo('تم إرسال رابط إعادة تعيين كلمة المرور إلى بريدك الإلكتروني.');
    } catch (err) {
      setAuthModalError(getFirebaseAuthErrorAr(err));
    } finally {
      setAuthLoading(false);
    }
  };

  const handleSignOut = async () => {
    await signOutUser();
    if (navTab === 'bookmarks' || (navTab === 'profile' && viewedProfileId === currentProfile?.uid)) {
      setNavTab('home');
    }
  };

  const requireAuth = () => {
    setAuthModalError(null);
    setAuthModalInfo(null);
    setAuthModalOpen(true);
  };

  const handleLike = async (post: Post) => {
    if (!currentProfile) {
      requireAuth();
      return;
    }
    const currentlyLiked = likedIds.has(post.postId);
    const next = new Set(likedIds);
    if (currentlyLiked) next.delete(post.postId);
    else next.add(post.postId);
    setLikedIds(next);

    try {
      await toggleLikePost(post.postId, currentProfile.uid, currentlyLiked);
    } catch (err) {
      setLikedIds(likedIds);
      setBannerError(err instanceof Error ? err.message : 'تعذر تحديث الإعجاب.');
    }
  };

  const handleRepost = async (post: Post) => {
    if (!currentProfile) {
      requireAuth();
      return;
    }
    const currentlyReposted = repostedIds.has(post.postId);
    const next = new Set(repostedIds);
    if (currentlyReposted) next.delete(post.postId);
    else next.add(post.postId);
    setRepostedIds(next);

    try {
      await toggleRepostPost(post.postId, currentProfile.uid, currentlyReposted);
    } catch (err) {
      setRepostedIds(repostedIds);
      setBannerError(err instanceof Error ? err.message : 'تعذر تحديث إعادة النشر.');
    }
  };

  const handleBookmark = async (post: Post) => {
    if (!currentProfile) {
      requireAuth();
      return;
    }
    const currentlyBookmarked = bookmarkedIds.has(post.postId);
    const next = new Set(bookmarkedIds);
    if (currentlyBookmarked) next.delete(post.postId);
    else next.add(post.postId);
    setBookmarkedIds(next);

    try {
      await toggleBookmarkPost(post.postId, currentProfile.uid, currentlyBookmarked);
    } catch (err) {
      setBookmarkedIds(bookmarkedIds);
      setBannerError(err instanceof Error ? err.message : 'تعذر تحديث المفضلة.');
    }
  };

  const handleDeletePost = async (post: Post) => {
    if (!currentProfile) return;
    try {
      await deleteWrestlingPost(post, currentProfile.uid);
    } catch (err) {
      setBannerError(err instanceof Error ? err.message : 'تعذر حذف المنشور.');
    }
  };

  const handleTogglePin = async (post: Post) => {
    if (!isAdmin) return;
    try {
      await togglePinPost(post);
    } catch (err) {
      setBannerError(err instanceof Error ? err.message : 'تعذر تغيير حالة التثبيت.');
    }
  };

  const handleToggleFollow = async (targetUid: string) => {
    if (!currentProfile) {
      requireAuth();
      return;
    }
    if (targetUid === currentProfile.uid) return;
    const currentlyFollowing = followingIds.has(targetUid);
    const delta = currentlyFollowing ? -1 : 1;
    const next = new Set(followingIds);
    if (currentlyFollowing) next.delete(targetUid);
    else next.add(targetUid);
    setFollowingIds(next);

    setCurrentProfile((prev) =>
      prev ? { ...prev, followingCount: Math.max(0, prev.followingCount + delta) } : prev
    );
    setProfiles((prev) =>
      prev.map((p) => {
        if (p.uid === targetUid) return { ...p, followersCount: Math.max(0, p.followersCount + delta) };
        if (p.uid === currentProfile.uid) return { ...p, followingCount: Math.max(0, p.followingCount + delta) };
        return p;
      })
    );

    try {
      await toggleFollowUser(currentProfile.uid, targetUid, currentlyFollowing);
      const refreshed = await fetchPublicProfiles(30);
      setProfiles(refreshed);
      const mine = refreshed.find((p) => p.uid === currentProfile.uid);
      if (mine) setCurrentProfile(mine);
    } catch (err) {
      setFollowingIds(followingIds);
      setBannerError(err instanceof Error ? err.message : 'تعذر تحديث المتابعة.');
    }
  };

  const handleToggleJoinCommunity = async (community: Community) => {
    if (!currentProfile) {
      requireAuth();
      return;
    }
    const currentlyJoined = joinedCommunityIds.has(community.communityId);
    const next = new Set(joinedCommunityIds);
    if (currentlyJoined) next.delete(community.communityId);
    else next.add(community.communityId);
    setJoinedCommunityIds(next);

    try {
      await toggleJoinCommunity(community.communityId, currentProfile.uid, currentlyJoined);
    } catch (err) {
      setJoinedCommunityIds(joinedCommunityIds);
      setBannerError(err instanceof Error ? err.message : 'تعذر تحديث الانضمام للمجتمع.');
    }
  };

  const handleSeedStarter = async () => {
    if (!currentProfile) {
      requireAuth();
      return;
    }
    setSeedingStarter(true);
    setBannerError(null);
    try {
      await publishStarterWrestlingPack(currentProfile);
    } catch (err) {
      setBannerError(err instanceof Error ? err.message : 'تعذر نشر الأخبار الافتتاحية.');
    } finally {
      setSeedingStarter(false);
    }
  };

  const handleSeedCommunities = async () => {
    if (!currentProfile) {
      requireAuth();
      return;
    }
    setBannerError(null);
    try {
      await publishStarterCommunities(currentProfile);
      const interactions = await fetchUserInteractions(currentProfile.uid);
      setJoinedCommunityIds(interactions.joinedCommunityIds);
    } catch (err) {
      setBannerError(err instanceof Error ? err.message : 'تعذر إنشاء المجتمعات الافتراضية.');
    }
  };

  const handleSelectAuthor = (authorId: string) => {
    setViewedProfileId(authorId);
    setNavTab('profile');
  };

  const handleSelectHashtag = (tag: string) => {
    setSearchQuery(tag);
    setNavTab('explore');
  };

  const handleSelectCommunity = (communityId: string) => {
    setSelectedCommunityId(communityId);
    setNavTab('communities');
  };

  const handleProfileUpdated = (updated: PublicProfile) => {
    if (currentProfile && updated.uid === currentProfile.uid) {
      setCurrentProfile(updated);
    }
    setProfiles((prev) => {
      const exists = prev.some((p) => p.uid === updated.uid);
      return exists ? prev.map((p) => (p.uid === updated.uid ? updated : p)) : [updated, ...prev];
    });
  };

  const filteredPosts = useMemo(() => {
    let list = posts;
    if (selectedPromotion !== 'ALL') {
      list = list.filter((p) => p.promotion === selectedPromotion);
    }

    const q = searchQuery.trim().toLowerCase();
    if (q) {
      list = list.filter(
        (p) =>
          p.content.toLowerCase().includes(q) ||
          p.authorName.toLowerCase().includes(q) ||
          p.authorHandle.toLowerCase().includes(q) ||
          p.promotion.toLowerCase().includes(q) ||
          (p.communityName || '').toLowerCase().includes(q)
      );
    }

    if (navTab === 'home') {
      if (feedTab === 'following') {
        list = list.filter((p) => followingIds.has(p.authorId) || p.authorId === currentProfile?.uid);
      } else if (feedTab === 'clips') {
        list = list.filter((p) => p.clipType !== 'none' && Boolean(p.clipUrl));
      } else if (feedTab === 'breaking') {
        list = list.filter((p) => p.category === 'breaking');
      } else if (feedTab === 'top') {
        list = [...list].sort(
          (a, b) =>
            b.likesCount + b.repostsCount * 2 + b.commentsCount -
            (a.likesCount + a.repostsCount * 2 + a.commentsCount)
        );
      }
    }

    return list;
  }, [posts, selectedPromotion, searchQuery, navTab, feedTab, followingIds, currentProfile?.uid]);

  const bookmarkedPosts = useMemo(
    () => posts.filter((p) => bookmarkedIds.has(p.postId)),
    [posts, bookmarkedIds]
  );

  const activeCommentPost = useMemo(
    () => posts.find((p) => p.postId === activeCommentPostId) || null,
    [posts, activeCommentPostId]
  );

  const viewedProfile: PublicProfile | null = useMemo(() => {
    if (navTab !== 'profile') return null;
    const targetUid = viewedProfileId || currentProfile?.uid;
    if (!targetUid) return null;
    if (currentProfile && targetUid === currentProfile.uid) return currentProfile;
    const found = profiles.find((p) => p.uid === targetUid);
    if (found) return found;
    const fromPost = posts.find((p) => p.authorId === targetUid);
    if (fromPost) {
      return {
        uid: fromPost.authorId,
        displayName: fromPost.authorName,
        handle: fromPost.authorHandle,
        bio: 'عضو في مجتمع Wrestling News',
        avatarUrl: fromPost.authorAvatar,
        favoritePromotion: 'WWE',
        isVerified: fromPost.authorVerified,
        isPublic: true,
        followersCount: 0,
        followingCount: 0,
        postsCount: posts.filter((p) => p.authorId === targetUid).length,
      };
    }
    return null;
  }, [navTab, viewedProfileId, currentProfile, profiles, posts]);

  const desktopNavItems: Array<{ id: NavTab; label: string; icon: React.ComponentType<{ className?: string }> }> = [
    { id: 'home', label: 'الرئيسية', icon: Home },
    { id: 'explore', label: 'استكشف', icon: Compass },
    { id: 'communities', label: 'المجتمعات', icon: Users },
    { id: 'clips', label: 'اللقطات', icon: Clapperboard },
    { id: 'bookmarks', label: 'المحفوظات', icon: Bookmark },
    { id: 'profile', label: 'ملفي', icon: UserIcon },
  ];

  const mobileNavItems: Array<{ id: NavTab; label: string; icon: React.ComponentType<{ className?: string }> }> = [
    { id: 'home', label: 'الرئيسية', icon: Home },
    { id: 'explore', label: 'استكشف', icon: Compass },
    { id: 'communities', label: 'المجتمعات', icon: Users },
    { id: 'clips', label: 'اللقطات', icon: Clapperboard },
    { id: 'profile', label: 'ملفي', icon: UserIcon },
  ];

  return (
    <div
      dir="rtl"
      className="min-h-screen bg-zinc-50 dark:bg-[#0A0B0E] text-zinc-900 dark:text-zinc-100 transition-colors"
    >
      {/* Mobile Top Header (Compact <= 52px) */}
      <header className="md:hidden sticky top-0 z-30 h-[52px] px-3 flex items-center justify-between bg-white/90 dark:bg-[#0A0B0E]/90 backdrop-blur-md border-b border-zinc-200 dark:border-zinc-800/80">
        <button
          type="button"
          onClick={() => {
            setSelectedCommunityId(null);
            setNavTab('home');
          }}
          className="flex items-center gap-2 whitespace-nowrap shrink-0 cursor-pointer"
        >
          <BrandMark className="w-7 h-7" />
          <span className="font-display text-lg font-extrabold tracking-tight">
            Wrestling News
          </span>
        </button>

        <div className="flex items-center gap-1.5 shrink-0">
          <PWAInstallButton compact />
          <button
            type="button"
            onClick={() => setColorPickerOpen(true)}
            aria-label="لون التطبيق"
            className="min-w-[36px] min-h-[36px] rounded-lg flex items-center justify-center text-[var(--app-accent)] hover:bg-zinc-100 dark:hover:bg-zinc-800 cursor-pointer"
          >
            <Palette className="w-4 h-4" />
          </button>
          <button
            type="button"
            onClick={() => setIsDark((d) => !d)}
            aria-label="تبديل المظهر"
            className="min-w-[36px] min-h-[36px] rounded-lg flex items-center justify-center text-zinc-600 dark:text-zinc-300 hover:bg-zinc-100 dark:hover:bg-zinc-800 cursor-pointer"
          >
            {isDark ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
          </button>
          {currentProfile ? (
            <button
              type="button"
              onClick={() => {
                setViewedProfileId(currentProfile.uid);
                setNavTab('profile');
              }}
              className="cursor-pointer"
              aria-label="الملف الشخصي"
            >
              <Avatar src={currentProfile.avatarUrl} name={currentProfile.displayName} size="sm" />
            </button>
          ) : (
            <button
              type="button"
              onClick={requireAuth}
              className="px-3 py-1.5 rounded-lg bg-[var(--app-accent)] text-[var(--app-accent-on)] text-xs font-bold whitespace-nowrap shrink-0 cursor-pointer"
            >
              دخول
            </button>
          )}
        </div>
      </header>

      {/* Main 3-Column Twitter Layout */}
      <div className="max-w-7xl mx-auto flex justify-center">
        {/* Desktop Start Sidebar */}
        <aside className="hidden md:flex flex-col justify-between w-20 xl:w-64 shrink-0 sticky top-0 h-screen py-4 px-2 xl:px-4">
          <div className="space-y-4">
            {/* Brand Wordmark */}
            <button
              type="button"
              onClick={() => {
                setSelectedCommunityId(null);
                setNavTab('home');
              }}
              className="flex items-center gap-3 px-2.5 py-2 rounded-xl hover:bg-zinc-100 dark:hover:bg-zinc-900 transition-colors w-full cursor-pointer"
            >
              <BrandMark className="w-9 h-9 shrink-0" />
              <span className="hidden xl:inline font-display text-xl font-extrabold tracking-tight whitespace-nowrap shrink-0">
                Wrestling News
              </span>
            </button>

            {/* Primary Nav */}
            <nav className="space-y-1">
              {desktopNavItems.map((item) => {
                const Icon = item.icon;
                const active = navTab === item.id;
                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => {
                      if (item.id === 'profile') {
                        if (!currentProfile) {
                          requireAuth();
                          return;
                        }
                        setViewedProfileId(currentProfile.uid);
                      }
                      if (item.id !== 'communities') {
                        setSelectedCommunityId(null);
                      }
                      setNavTab(item.id);
                    }}
                    className={`w-full flex items-center justify-center xl:justify-start gap-3.5 min-h-[46px] px-3 rounded-xl text-[15px] transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                      active
                        ? 'font-bold text-zinc-900 dark:text-white bg-zinc-200/70 dark:bg-zinc-800/80'
                        : 'font-medium text-zinc-600 dark:text-zinc-400 hover:bg-zinc-100 dark:hover:bg-zinc-900 hover:text-zinc-900 dark:hover:text-zinc-100'
                    }`}
                  >
                    <Icon className={`w-5 h-5 shrink-0 ${active ? 'text-[var(--app-accent)]' : ''}`} />
                    <span className="hidden xl:inline">{item.label}</span>
                  </button>
                );
              })}
            </nav>

            {/* Primary Compose CTA */}
            <button
              type="button"
              onClick={() => {
                if (!currentProfile) {
                  requireAuth();
                  return;
                }
                setComposeModal({
                  open: true,
                  clipMode: false,
                  communityId: navTab === 'communities' ? selectedCommunityId || undefined : undefined,
                });
              }}
              className="w-full min-h-[46px] px-4 rounded-xl bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] font-bold text-sm flex items-center justify-center gap-2 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
            >
              <Feather className="w-5 h-5 shrink-0" />
              <span className="hidden xl:inline">نشر خبر أو لقطة</span>
            </button>
          </div>

          {/* Bottom Controls: Install, Accent Color, Theme + Auth */}
          <div className="space-y-2">
            <PWAInstallButton />
            <button
              type="button"
              onClick={() => setColorPickerOpen(true)}
              className="w-full flex items-center justify-center xl:justify-start gap-3 min-h-[42px] px-3 rounded-xl text-xs font-semibold text-zinc-600 dark:text-zinc-400 hover:bg-zinc-100 dark:hover:bg-zinc-900 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
            >
              <Palette className="w-4 h-4 text-[var(--app-accent)] shrink-0" />
              <span className="hidden xl:inline">تخصيص لون التطبيق</span>
            </button>
            <button
              type="button"
              onClick={() => setIsDark((d) => !d)}
              className="w-full flex items-center justify-center xl:justify-start gap-3 min-h-[42px] px-3 rounded-xl text-xs font-semibold text-zinc-600 dark:text-zinc-400 hover:bg-zinc-100 dark:hover:bg-zinc-900 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
            >
              {isDark ? <Sun className="w-4 h-4 shrink-0" /> : <Moon className="w-4 h-4 shrink-0" />}
              <span className="hidden xl:inline">
                {isDark ? 'المظهر الفاتح' : 'المظهر الداكن'}
              </span>
            </button>

            {currentProfile ? (
              <div className="flex items-center justify-between gap-2 p-2 rounded-xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-[#12141A]">
                <button
                  type="button"
                  onClick={() => {
                    setViewedProfileId(currentProfile.uid);
                    setNavTab('profile');
                  }}
                  className="flex items-center gap-2.5 min-w-0 text-right cursor-pointer"
                >
                  <Avatar
                    src={currentProfile.avatarUrl}
                    name={currentProfile.displayName}
                    size="sm"
                  />
                  <div className="hidden xl:block min-w-0">
                    <p className="text-xs font-bold truncate">{currentProfile.displayName}</p>
                    <p className="text-[11px] text-zinc-500 font-mono-tabular truncate" dir="ltr">
                      @{currentProfile.handle}
                    </p>
                  </div>
                </button>
                <button
                  type="button"
                  onClick={handleSignOut}
                  title="تسجيل الخروج"
                  aria-label="تسجيل الخروج"
                  className="hidden xl:flex min-w-[34px] min-h-[34px] rounded-lg items-center justify-center text-zinc-400 hover:text-red-500 hover:bg-zinc-100 dark:hover:bg-zinc-800 cursor-pointer"
                >
                  <LogOut className="w-4 h-4" />
                </button>
              </div>
            ) : (
              <button
                type="button"
                onClick={requireAuth}
                className="w-full min-h-[42px] px-3 rounded-xl border border-zinc-300 dark:border-zinc-700 hover:bg-zinc-100 dark:hover:bg-zinc-900 text-xs font-bold flex items-center justify-center gap-2 whitespace-nowrap shrink-0 cursor-pointer"
              >
                <LogIn className="w-4 h-4 text-[var(--app-accent)] shrink-0" />
                <span className="hidden xl:inline">تسجيل الدخول</span>
              </button>
            )}
          </div>
        </aside>

        {/* Center Main Column */}
        <main className="flex-1 min-w-0 max-w-[640px] border-x border-zinc-200 dark:border-zinc-800/80 min-h-screen pb-24 md:pb-10">
          {bannerError && (
            <div
              role="alert"
              className="mx-4 mt-3 px-4 py-2.5 rounded-xl border border-red-500/30 bg-red-500/10 text-red-500 text-xs font-medium flex items-center justify-between gap-2"
            >
              <span className="break-words">{bannerError}</span>
              <button
                type="button"
                onClick={() => setBannerError(null)}
                aria-label="إغلاق التنبيه"
                className="p-1 hover:bg-red-500/10 rounded cursor-pointer shrink-0"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
          )}

          {/* HOME FEED */}
          {navTab === 'home' && (
            <>
              <div className="sticky top-[52px] md:top-0 z-20 bg-white/90 dark:bg-[#0A0B0E]/90 backdrop-blur-md border-b border-zinc-200 dark:border-zinc-800/80">
                <div className="flex items-center overflow-x-auto no-scrollbar">
                  {(
                    [
                      ['latest', 'الأحدث'],
                      ['clips', 'لقطات الفيديو'],
                      ['breaking', 'عاجل'],
                      ['following', 'تتابعهم'],
                      ['top', 'الأكثر تفاعلاً'],
                    ] as Array<[FeedFilterTab, string]>
                  ).map(([id, label]) => (
                    <button
                      key={id}
                      type="button"
                      onClick={() => setFeedTab(id)}
                      className={`flex-1 min-w-[84px] min-h-[46px] px-3 text-xs sm:text-sm font-semibold border-b-2 transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                        feedTab === id
                          ? 'border-[var(--app-accent)] text-zinc-900 dark:text-white'
                          : 'border-transparent text-zinc-500 hover:text-zinc-800 dark:hover:text-zinc-300'
                      }`}
                    >
                      {label}
                    </button>
                  ))}
                </div>

                {/* Promotion Filter Bar */}
                <div className="flex items-center gap-1.5 px-4 py-2 overflow-x-auto border-t border-zinc-100 dark:border-zinc-800/60">
                  {(['ALL', 'WWE', 'AEW', 'NXT', 'NJPW', 'TNA', 'عام'] as Array<Promotion | 'ALL'>).map(
                    (promo) => (
                      <button
                        key={promo}
                        type="button"
                        onClick={() => setSelectedPromotion(promo)}
                        className={`px-3 py-1 rounded-lg text-xs font-display font-bold transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                          selectedPromotion === promo
                            ? 'bg-[var(--app-accent)] text-[var(--app-accent-on)]'
                            : 'bg-zinc-100 dark:bg-zinc-900 text-zinc-600 dark:text-zinc-400 hover:text-zinc-900 dark:hover:text-zinc-200'
                        }`}
                      >
                        {promo === 'ALL' ? 'الكل' : promo}
                      </button>
                    )
                  )}
                </div>
              </div>

              <PostComposer
                profile={currentProfile}
                communities={communities}
                onRequireAuth={requireAuth}
              />

              {postsLoading ? (
                <div className="py-16 flex flex-col items-center gap-3 text-zinc-500">
                  <Loader2 className="w-7 h-7 animate-spin text-[var(--app-accent)]" />
                  <span className="text-sm">جاري تحميل أخبار الحلبة...</span>
                </div>
              ) : filteredPosts.length === 0 ? (
                <div className="py-14 px-6 text-center space-y-4">
                  <div className="w-14 h-14 rounded-2xl bg-[var(--app-accent-soft)] text-[var(--app-accent)] flex items-center justify-center mx-auto">
                    <Flame className="w-7 h-7" />
                  </div>
                  <div className="space-y-1">
                    <h3 className="text-base font-bold text-zinc-900 dark:text-zinc-100">
                      لا توجد مشاركات مطابقة حالياً
                    </h3>
                    <p className="text-sm text-zinc-500 max-w-sm mx-auto">
                      {posts.length === 0
                        ? 'كن أول من يطلق تغطية أخبار المصارعة واللقطات هنا.'
                        : 'جرب تغيير فلتر الاتحاد أو التبويب لعرض المزيد من الأخبار.'}
                    </p>
                  </div>
                  {posts.length === 0 && (
                    <div className="flex flex-wrap items-center justify-center gap-2.5 pt-2">
                      {currentProfile ? (
                        <button
                          type="button"
                          disabled={seedingStarter}
                          onClick={handleSeedStarter}
                          className="inline-flex items-center gap-2 px-5 py-2.5 rounded-lg bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] disabled:opacity-50 text-[var(--app-accent-on)] text-xs font-bold cursor-pointer"
                        >
                          {seedingStarter ? (
                            <Loader2 className="w-4 h-4 animate-spin" />
                          ) : (
                            <Sparkles className="w-4 h-4" />
                          )}
                          <span>نشر أخبار افتتاحية للحلبة</span>
                        </button>
                      ) : (
                        <button
                          type="button"
                          onClick={requireAuth}
                          className="inline-flex items-center gap-2 px-5 py-2.5 rounded-lg bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] text-xs font-bold cursor-pointer"
                        >
                          <LogIn className="w-4 h-4" />
                          <span>سجل دخولك للنشر</span>
                        </button>
                      )}
                    </div>
                  )}
                </div>
              ) : (
                filteredPosts.map((post) => (
                  <PostCard
                    key={post.postId}
                    post={post}
                    currentUid={currentProfile?.uid}
                    isAdmin={isAdmin}
                    isLiked={likedIds.has(post.postId)}
                    isReposted={repostedIds.has(post.postId)}
                    isBookmarked={bookmarkedIds.has(post.postId)}
                    onLike={handleLike}
                    onRepost={handleRepost}
                    onBookmark={handleBookmark}
                    onOpenComments={(p) => setActiveCommentPostId(p.postId)}
                    onSelectAuthor={handleSelectAuthor}
                    onSelectHashtag={handleSelectHashtag}
                    onSelectCommunity={handleSelectCommunity}
                    onDelete={handleDeletePost}
                    onTogglePin={handleTogglePin}
                  />
                ))
              )}
            </>
          )}

          {/* EXPLORE & SEARCH */}
          {navTab === 'explore' && (
            <div>
              <div className="sticky top-[52px] md:top-0 z-20 p-4 bg-white/90 dark:bg-[#0A0B0E]/90 backdrop-blur-md border-b border-zinc-200 dark:border-zinc-800/80 space-y-3">
                <div className="relative">
                  <Search className="w-4 h-4 text-zinc-400 absolute right-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
                  <input
                    type="search"
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                    placeholder="ابحث عن مصارع، عرض، أو هاشتاج..."
                    className="w-full h-11 pr-10 pl-9 rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-[#12141A] text-sm text-zinc-900 dark:text-zinc-100 placeholder:text-zinc-500 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent)]"
                  />
                  {searchQuery && (
                    <button
                      type="button"
                      onClick={() => setSearchQuery('')}
                      aria-label="مسح البحث"
                      className="absolute left-2.5 top-1/2 -translate-y-1/2 p-1 text-zinc-400 hover:text-zinc-200 cursor-pointer"
                    >
                      <X className="w-4 h-4" />
                    </button>
                  )}
                </div>

                <div className="flex items-center gap-1.5 overflow-x-auto">
                  {(['ALL', 'WWE', 'AEW', 'NXT', 'NJPW', 'TNA'] as Array<Promotion | 'ALL'>).map(
                    (promo) => (
                      <button
                        key={promo}
                        type="button"
                        onClick={() => setSelectedPromotion(promo)}
                        className={`px-3 py-1 rounded-lg text-xs font-display font-bold transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                          selectedPromotion === promo
                            ? 'bg-[var(--app-accent)] text-[var(--app-accent-on)]'
                            : 'bg-zinc-100 dark:bg-zinc-900 text-zinc-600 dark:text-zinc-400'
                        }`}
                      >
                        {promo === 'ALL' ? 'جميع الاتحادات' : promo}
                      </button>
                    )
                  )}
                </div>
              </div>

              {filteredPosts.length === 0 ? (
                <div className="py-16 px-6 text-center text-sm text-zinc-500">
                  لا توجد نتائج مطابقة لبحثك &quot;{searchQuery}&quot;.
                </div>
              ) : (
                filteredPosts.map((post) => (
                  <PostCard
                    key={post.postId}
                    post={post}
                    currentUid={currentProfile?.uid}
                    isAdmin={isAdmin}
                    isLiked={likedIds.has(post.postId)}
                    isReposted={repostedIds.has(post.postId)}
                    isBookmarked={bookmarkedIds.has(post.postId)}
                    onLike={handleLike}
                    onRepost={handleRepost}
                    onBookmark={handleBookmark}
                    onOpenComments={(p) => setActiveCommentPostId(p.postId)}
                    onSelectAuthor={handleSelectAuthor}
                    onSelectHashtag={handleSelectHashtag}
                    onSelectCommunity={handleSelectCommunity}
                    onDelete={handleDeletePost}
                    onTogglePin={handleTogglePin}
                  />
                ))
              )}
            </div>
          )}

          {/* COMMUNITIES VIEW */}
          {navTab === 'communities' && (
            <CommunitiesView
              communities={communities}
              joinedCommunityIds={joinedCommunityIds}
              selectedCommunityId={selectedCommunityId}
              posts={posts}
              currentProfile={currentProfile}
              isAdmin={isAdmin}
              likedIds={likedIds}
              repostedIds={repostedIds}
              bookmarkedIds={bookmarkedIds}
              onSelectCommunity={setSelectedCommunityId}
              onToggleJoin={handleToggleJoinCommunity}
              onCommunityCreated={(created) => {
                setCommunities((prev) =>
                  prev.some((c) => c.communityId === created.communityId) ? prev : [created, ...prev]
                );
                setJoinedCommunityIds((prev) => new Set(prev).add(created.communityId));
              }}
              onSeedCommunities={handleSeedCommunities}
              onComposeInCommunity={(community) =>
                setComposeModal({
                  open: true,
                  clipMode: false,
                  communityId: community.communityId,
                })
              }
              onLike={handleLike}
              onRepost={handleRepost}
              onBookmark={handleBookmark}
              onOpenComments={(p) => setActiveCommentPostId(p.postId)}
              onSelectAuthor={handleSelectAuthor}
              onSelectHashtag={handleSelectHashtag}
              onDelete={handleDeletePost}
              onTogglePin={handleTogglePin}
              onRequireAuth={requireAuth}
            />
          )}

          {/* CLIPS VIEW */}
          {navTab === 'clips' && (
            <ClipsView
              posts={posts}
              currentUid={currentProfile?.uid}
              isAdmin={isAdmin}
              likedIds={likedIds}
              repostedIds={repostedIds}
              bookmarkedIds={bookmarkedIds}
              onOpenComposeClip={() => {
                if (!currentProfile) {
                  requireAuth();
                  return;
                }
                setComposeModal({ open: true, clipMode: true });
              }}
              onLike={handleLike}
              onRepost={handleRepost}
              onBookmark={handleBookmark}
              onOpenComments={(p) => setActiveCommentPostId(p.postId)}
              onSelectAuthor={handleSelectAuthor}
              onSelectHashtag={handleSelectHashtag}
              onSelectCommunity={handleSelectCommunity}
              onDelete={handleDeletePost}
              onTogglePin={handleTogglePin}
            />
          )}

          {/* BOOKMARKS VIEW */}
          {navTab === 'bookmarks' && (
            <div>
              <div className="sticky top-[52px] md:top-0 z-20 px-4 sm:px-5 py-3.5 bg-white/90 dark:bg-[#0A0B0E]/90 backdrop-blur-md border-b border-zinc-200 dark:border-zinc-800/80">
                <h2 className="text-base font-bold text-zinc-900 dark:text-zinc-100">
                  المحفوظات والمفضلة
                </h2>
                <p className="text-xs text-zinc-500 font-mono-tabular">
                  {formatCountAr(bookmarkedPosts.length)} عناصر محفوظة
                </p>
              </div>

              {!currentProfile ? (
                <div className="py-16 px-6 text-center space-y-3">
                  <p className="text-sm text-zinc-500">
                    سجل دخولك لحفظ أخبار ولقطات المصارعة والعودة إليها لاحقاً.
                  </p>
                  <button
                    type="button"
                    onClick={requireAuth}
                    className="px-5 py-2.5 rounded-lg bg-[var(--app-accent)] text-[var(--app-accent-on)] text-xs font-bold cursor-pointer"
                  >
                    تسجيل الدخول
                  </button>
                </div>
              ) : bookmarkedPosts.length === 0 ? (
                <div className="py-16 px-6 text-center text-sm text-zinc-500">
                  لم تقم بحفظ أي مشاركة أو لقطة حتى الآن.
                </div>
              ) : (
                bookmarkedPosts.map((post) => (
                  <PostCard
                    key={post.postId}
                    post={post}
                    currentUid={currentProfile?.uid}
                    isAdmin={isAdmin}
                    isLiked={likedIds.has(post.postId)}
                    isReposted={repostedIds.has(post.postId)}
                    isBookmarked={bookmarkedIds.has(post.postId)}
                    onLike={handleLike}
                    onRepost={handleRepost}
                    onBookmark={handleBookmark}
                    onOpenComments={(p) => setActiveCommentPostId(p.postId)}
                    onSelectAuthor={handleSelectAuthor}
                    onSelectHashtag={handleSelectHashtag}
                    onSelectCommunity={handleSelectCommunity}
                    onDelete={handleDeletePost}
                    onTogglePin={handleTogglePin}
                  />
                ))
              )}
            </div>
          )}

          {/* PROFILE VIEW */}
          {navTab === 'profile' && viewedProfile && (
            <ProfileView
              viewedProfile={viewedProfile}
              currentProfile={currentProfile}
              currentUserEmail={currentUserEmail}
              emailVerified={emailVerified}
              isAdmin={isAdmin}
              isFollowing={followingIds.has(viewedProfile.uid)}
              posts={posts}
              likedIds={likedIds}
              repostedIds={repostedIds}
              bookmarkedIds={bookmarkedIds}
              onBack={() => setNavTab('home')}
              onProfileUpdated={handleProfileUpdated}
              onToggleFollow={handleToggleFollow}
              onOpenColorPicker={() => setColorPickerOpen(true)}
              onSignOut={handleSignOut}
              onRefreshAdminVerification={handleRefreshAdminVerification}
              onLike={handleLike}
              onRepost={handleRepost}
              onBookmark={handleBookmark}
              onOpenComments={(p) => setActiveCommentPostId(p.postId)}
              onSelectAuthor={handleSelectAuthor}
              onSelectHashtag={handleSelectHashtag}
              onSelectCommunity={handleSelectCommunity}
              onDelete={handleDeletePost}
              onTogglePin={handleTogglePin}
            />
          )}
        </main>

        {/* Desktop End Sidebar (Search, Trends, Accounts) */}
        <RightSidebar
          searchQuery={searchQuery}
          onSearchChange={(val) => {
            setSearchQuery(val);
            if (val.trim() && navTab !== 'explore' && navTab !== 'home') {
              setNavTab('explore');
            }
          }}
          posts={posts}
          profiles={profiles}
          currentUid={currentProfile?.uid}
          followingIds={followingIds}
          onSelectPromotion={(promo) => {
            setSelectedPromotion(promo);
            setNavTab('home');
          }}
          onSelectHashtag={handleSelectHashtag}
          onSelectProfile={handleSelectAuthor}
          onToggleFollow={handleToggleFollow}
        />
      </div>

      {/* Mobile Floating Compose Button */}
      <button
        type="button"
        onClick={() => {
          if (!currentProfile) {
            requireAuth();
            return;
          }
          setComposeModal({
            open: true,
            clipMode: navTab === 'clips',
            communityId: navTab === 'communities' ? selectedCommunityId || undefined : undefined,
          });
        }}
        aria-label="نشر خبر أو لقطة"
        className="md:hidden fixed bottom-[72px] left-4 z-30 w-12 h-12 rounded-full bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] shadow-lg flex items-center justify-center cursor-pointer"
      >
        <Feather className="w-5 h-5" />
      </button>

      {/* Mobile Fixed Bottom Nav (5 items: Home, Explore, Communities, Clips, Profile) */}
      <nav className="md:hidden fixed bottom-0 left-0 right-0 z-30 h-14 bg-white/95 dark:bg-[#0A0B0E]/95 backdrop-blur-md border-t border-zinc-200 dark:border-zinc-800 grid grid-cols-5 items-center">
        {mobileNavItems.map((item) => {
          const Icon = item.icon;
          const active = navTab === item.id;
          return (
            <button
              key={item.id}
              type="button"
              onClick={() => {
                if (item.id === 'profile') {
                  if (!currentProfile) {
                    requireAuth();
                    return;
                  }
                  setViewedProfileId(currentProfile.uid);
                }
                if (item.id !== 'communities') {
                  setSelectedCommunityId(null);
                }
                setNavTab(item.id);
              }}
              className={`h-full flex flex-col items-center justify-center gap-0.5 cursor-pointer ${
                active ? 'text-[var(--app-accent)] font-bold' : 'text-zinc-500'
              }`}
            >
              <Icon className="w-5 h-5" />
              <span className="text-[10px] whitespace-nowrap">{item.label}</span>
            </button>
          );
        })}
      </nav>

      {/* Compose Modal */}
      <ComposeModal
        open={composeModal.open}
        initialClipMode={composeModal.clipMode}
        profile={currentProfile}
        communities={communities}
        defaultCommunityId={composeModal.communityId || ''}
        onClose={() => setComposeModal({ open: false, clipMode: false })}
        onRequireAuth={requireAuth}
      />

      {/* Comments Drawer */}
      <CommentsDrawer
        post={activeCommentPost}
        profile={currentProfile}
        isAdmin={isAdmin}
        onClose={() => setActiveCommentPostId(null)}
        onRequireAuth={requireAuth}
      />

      {/* Accent Color Picker Modal */}
      <ColorPickerModal
        open={colorPickerOpen}
        currentColor={accentColor}
        onClose={() => setColorPickerOpen(false)}
        onSelectColor={(hex) => setAccentColor(hex)}
      />

      {/* Sign In / Register Modal (Email & Password + Google) */}
      {authModalOpen && (
        <div
          className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4"
          onClick={() => setAuthModalOpen(false)}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-sm rounded-2xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-[#12141A] p-6 space-y-4 text-center"
          >
            <div className="flex justify-end">
              <button
                type="button"
                onClick={() => setAuthModalOpen(false)}
                aria-label="إغلاق"
                className="p-1.5 rounded-lg text-zinc-400 hover:bg-zinc-100 dark:hover:bg-zinc-800 cursor-pointer"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <BrandMark className="w-12 h-12 mx-auto" />
            <div className="space-y-1">
              <h3 className="font-display text-2xl font-extrabold tracking-tight">
                Wrestling News
              </h3>
              <p className="text-xs text-zinc-500 dark:text-zinc-400">
                سجّل دخولك لنشر الأخبار، رفع اللقطات، والمشاركة في المجتمعات.
              </p>
            </div>

            {/* Login / Register Toggle */}
            <div className="grid grid-cols-2 p-1 rounded-xl bg-zinc-100 dark:bg-zinc-900">
              <button
                type="button"
                onClick={() => {
                  setAuthMode('login');
                  setAuthModalError(null);
                  setAuthModalInfo(null);
                }}
                className={`py-2 rounded-lg text-xs font-bold transition-colors cursor-pointer ${
                  authMode === 'login'
                    ? 'bg-[var(--app-accent)] text-[var(--app-accent-on)]'
                    : 'text-zinc-600 dark:text-zinc-400'
                }`}
              >
                تسجيل الدخول
              </button>
              <button
                type="button"
                onClick={() => {
                  setAuthMode('register');
                  setAuthModalError(null);
                  setAuthModalInfo(null);
                }}
                className={`py-2 rounded-lg text-xs font-bold transition-colors cursor-pointer ${
                  authMode === 'register'
                    ? 'bg-[var(--app-accent)] text-[var(--app-accent-on)]'
                    : 'text-zinc-600 dark:text-zinc-400'
                }`}
              >
                حساب جديد
              </button>
            </div>

            <form onSubmit={handleEmailAuthSubmit} className="space-y-2.5 text-right">
              {authMode === 'register' && (
                <input
                  type="text"
                  value={authName}
                  onChange={(e) => setAuthName(e.target.value)}
                  placeholder="الاسم الظاهر"
                  maxLength={60}
                  className="w-full h-10 px-3 rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 text-sm text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent)]"
                />
              )}

              <div className="relative">
                <Mail className="w-4 h-4 text-zinc-400 absolute right-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                <input
                  type="email"
                  required
                  dir="ltr"
                  value={authEmail}
                  onChange={(e) => setAuthEmail(e.target.value)}
                  placeholder="name@example.com"
                  className="w-full h-10 pr-9 pl-3 rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 text-sm text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent)]"
                />
              </div>

              <div className="relative">
                <input
                  type={showPassword ? 'text' : 'password'}
                  required
                  dir="ltr"
                  value={authPassword}
                  onChange={(e) => setAuthPassword(e.target.value)}
                  placeholder="كلمة المرور"
                  className="w-full h-10 px-3 pl-9 rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 text-sm text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent)]"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword((v) => !v)}
                  aria-label={showPassword ? 'إخفاء كلمة المرور' : 'إظهار كلمة المرور'}
                  className="absolute left-2.5 top-1/2 -translate-y-1/2 text-zinc-400 hover:text-zinc-200 cursor-pointer"
                >
                  {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                </button>
              </div>

              {authMode === 'login' && (
                <div className="flex justify-end">
                  <button
                    type="button"
                    onClick={handleForgotPassword}
                    className="text-[11px] font-semibold text-[var(--app-accent)] hover:underline cursor-pointer"
                  >
                    نسيت كلمة المرور؟
                  </button>
                </div>
              )}

              <button
                type="submit"
                disabled={authLoading}
                className="w-full min-h-[42px] px-4 rounded-xl bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] disabled:opacity-50 text-[var(--app-accent-on)] text-xs font-bold flex items-center justify-center gap-2 transition-colors cursor-pointer"
              >
                {authLoading ? <Loader2 className="w-4 h-4 animate-spin" /> : <LogIn className="w-4 h-4" />}
                <span>
                  {authMode === 'login' ? 'تسجيل الدخول بالبريد' : 'إنشاء حساب بالبريد'}
                </span>
              </button>
            </form>

            <div className="flex items-center gap-2 text-xs text-zinc-500">
              <div className="flex-1 h-px bg-zinc-200 dark:bg-zinc-800" />
              <span>أو</span>
              <div className="flex-1 h-px bg-zinc-200 dark:bg-zinc-800" />
            </div>

            <button
              type="button"
              disabled={authLoading}
              onClick={handleGoogleSignIn}
              className="w-full min-h-[42px] px-4 rounded-xl border border-zinc-300 dark:border-zinc-700 bg-white dark:bg-zinc-900 hover:bg-zinc-50 dark:hover:bg-zinc-800 disabled:opacity-50 text-zinc-900 dark:text-zinc-100 text-xs font-bold flex items-center justify-center gap-2 transition-colors cursor-pointer"
            >
              <LogIn className="w-4 h-4 text-[var(--app-accent)]" />
              <span>المتابعة عبر حساب Google</span>
            </button>

            {authModalError && (
              <p className="text-xs text-red-500 font-medium break-words" role="alert">
                {authModalError}
              </p>
            )}
            {authModalInfo && (
              <p className="text-xs text-emerald-500 font-medium break-words">
                {authModalInfo}
              </p>
            )}
          </div>
        </div>
      )}

      <OfflineIndicator />
    </div>
  );
}

export default function App() {
  return (
    <ErrorBoundary>
      <WrestlingNewsApp />
    </ErrorBoundary>
  );
}
