import React, { useRef, useState } from 'react';
import {
  ArrowRight,
  BadgeCheck,
  Bot,
  Camera,
  CheckCircle2,
  Edit3,
  Loader2,
  LogOut,
  Palette,
  Save,
  ShieldCheck,
  Trash2,
  UserCheck,
  UserPlus,
  Users,
  X,
} from 'lucide-react';
import { Avatar } from './Avatar';
import { PostCard } from './PostCard';
import {
  formatCountAr,
  MAX_AVATAR_URL,
  MAX_BIO,
  MAX_DISPLAY_NAME,
  MAX_HANDLE,
  type FavoritePromotion,
  type Post,
  type PublicProfile,
} from '../types/wrestling';
import { ADMIN_EMAIL, sendCurrentUserVerification } from '../lib/firebase';
import {
  compressImageFileToDataUri,
  toggleUserVerified,
  updatePublicProfile,
  updateUserFollowersCount,
} from '../lib/wrestlingService';

interface ProfileViewProps {
  viewedProfile: PublicProfile;
  currentProfile: PublicProfile | null;
  currentUserEmail?: string | null;
  emailVerified?: boolean;
  isAdmin: boolean;
  isFollowing: boolean;
  posts: Post[];
  likedIds: Set<string>;
  repostedIds: Set<string>;
  bookmarkedIds: Set<string>;
  onBack: () => void;
  onProfileUpdated: (updated: PublicProfile) => void;
  onToggleFollow: (targetUid: string) => void;
  onOpenColorPicker?: () => void;
  onSignOut?: () => void;
  onRefreshAdminVerification?: () => Promise<void>;
  onLike: (post: Post) => void;
  onRepost: (post: Post) => void;
  onBookmark: (post: Post) => void;
  onOpenComments: (post: Post) => void;
  onSelectAuthor: (authorId: string) => void;
  onSelectHashtag: (tag: string) => void;
  onSelectCommunity?: (communityId: string) => void;
  onDelete: (post: Post) => void;
  onTogglePin: (post: Post) => void;
}

const FAV_PROMOTIONS: FavoritePromotion[] = ['WWE', 'AEW', 'NXT', 'NJPW', 'TNA', 'ALL'];

export function ProfileView({
  viewedProfile,
  currentProfile,
  currentUserEmail,
  emailVerified = false,
  isAdmin,
  isFollowing,
  posts,
  likedIds,
  repostedIds,
  bookmarkedIds,
  onBack,
  onProfileUpdated,
  onToggleFollow,
  onOpenColorPicker,
  onSignOut,
  onRefreshAdminVerification,
  onLike,
  onRepost,
  onBookmark,
  onOpenComments,
  onSelectAuthor,
  onSelectHashtag,
  onSelectCommunity,
  onDelete,
  onTogglePin,
}: ProfileViewProps) {
  const isOwnProfile = Boolean(currentProfile && currentProfile.uid === viewedProfile.uid);
  const [subTab, setSubTab] = useState<'posts' | 'clips' | 'bookmarks'>('posts');
  const [editing, setEditing] = useState(false);
  const [displayName, setDisplayName] = useState(viewedProfile.displayName);
  const [handle, setHandle] = useState(viewedProfile.handle);
  const [bio, setBio] = useState(viewedProfile.bio);
  const [avatarUrlDraft, setAvatarUrlDraft] = useState(viewedProfile.avatarUrl);
  const [favoritePromotion, setFavoritePromotion] = useState<FavoritePromotion>(
    viewedProfile.favoritePromotion || 'WWE'
  );
  const [saving, setSaving] = useState(false);
  const [avatarUploading, setAvatarUploading] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [statusMsg, setStatusMsg] = useState<string | null>(null);

  const [customFollowersInput, setCustomFollowersInput] = useState('');
  const [adminBusy, setAdminBusy] = useState(false);
  const [verifyBusy, setVerifyBusy] = useState(false);

  const directAvatarInputRef = useRef<HTMLInputElement | null>(null);
  const modalAvatarInputRef = useRef<HTMLInputElement | null>(null);

  const userPosts = posts.filter((p) => p.authorId === viewedProfile.uid);
  const bookmarkedPosts = posts.filter((p) => bookmarkedIds.has(p.postId));
  const visiblePosts =
    subTab === 'clips'
      ? userPosts.filter((p) => p.clipType !== 'none' && Boolean(p.clipUrl))
      : subTab === 'bookmarks'
        ? bookmarkedPosts
        : userPosts;

  const showAdminVerifyHelper =
    !isAdmin &&
    isOwnProfile &&
    Boolean(currentUserEmail) &&
    currentUserEmail?.toLowerCase() === ADMIN_EMAIL.toLowerCase() &&
    !emailVerified;

  const openEdit = () => {
    setDisplayName(viewedProfile.displayName);
    setHandle(viewedProfile.handle);
    setBio(viewedProfile.bio);
    setAvatarUrlDraft(viewedProfile.avatarUrl);
    setFavoritePromotion(viewedProfile.favoritePromotion || 'WWE');
    setErrorMsg(null);
    setEditing(true);
  };

  const handleDirectAvatarFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file || !isOwnProfile) return;
    setErrorMsg(null);
    setStatusMsg(null);
    setAvatarUploading(true);
    try {
      const dataUri = await compressImageFileToDataUri(file, 320, 40000);
      const updated = await updatePublicProfile(viewedProfile.uid, {
        displayName: viewedProfile.displayName,
        handle: viewedProfile.handle,
        bio: viewedProfile.bio,
        favoritePromotion: viewedProfile.favoritePromotion || 'WWE',
        avatarUrl: dataUri,
      });
      onProfileUpdated(updated);
      setStatusMsg('تم تحديث صورة الملف الشخصي بنجاح.');
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'تعذر رفع صورة الملف الشخصي.');
    } finally {
      setAvatarUploading(false);
      if (directAvatarInputRef.current) directAvatarInputRef.current.value = '';
    }
  };

  const handleModalAvatarFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setErrorMsg(null);
    setAvatarUploading(true);
    try {
      const dataUri = await compressImageFileToDataUri(file, 320, 40000);
      setAvatarUrlDraft(dataUri);
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'تعذر ضغط الصورة.');
    } finally {
      setAvatarUploading(false);
      if (modalAvatarInputRef.current) modalAvatarInputRef.current.value = '';
    }
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!isOwnProfile) return;
    setSaving(true);
    setErrorMsg(null);
    try {
      const updated = await updatePublicProfile(viewedProfile.uid, {
        displayName,
        handle,
        bio,
        favoritePromotion,
        avatarUrl: avatarUrlDraft,
      });
      onProfileUpdated(updated);
      setEditing(false);
      setStatusMsg('تم حفظ تعديلات الملف الشخصي.');
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'تعذر تحديث الملف الشخصي.');
    } finally {
      setSaving(false);
    }
  };

  const handleFollowersUpdate = async (nextCount: number) => {
    if (!isAdmin) return;
    setAdminBusy(true);
    setErrorMsg(null);
    setStatusMsg(null);
    try {
      const updated = await updateUserFollowersCount(viewedProfile.uid, Math.max(0, nextCount));
      onProfileUpdated(updated);
      setStatusMsg(`تم تحديث عدد المتابعين إلى ${formatCountAr(updated.followersCount)}.`);
      setCustomFollowersInput('');
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'تعذر تعديل عدد المتابعين.');
    } finally {
      setAdminBusy(false);
    }
  };

  const handleToggleVerified = async () => {
    if (!isAdmin) return;
    setAdminBusy(true);
    setErrorMsg(null);
    setStatusMsg(null);
    try {
      const updated = await toggleUserVerified(viewedProfile.uid, !viewedProfile.isVerified);
      onProfileUpdated(updated);
      setStatusMsg(updated.isVerified ? 'تم تفعيل شارة التوثيق الذهبية.' : 'تم إلغاء شارة التوثيق.');
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'تعذر تعديل حالة التوثيق.');
    } finally {
      setAdminBusy(false);
    }
  };

  const handleSendAdminVerification = async () => {
    setVerifyBusy(true);
    setErrorMsg(null);
    setStatusMsg(null);
    try {
      await sendCurrentUserVerification();
      setStatusMsg('تم إرسال رابط التفعيل إلى بريدك الإلكتروني. افتحه ثم اضغط "تحقق الآن".');
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'تعذر إرسال رابط التفعيل.');
    } finally {
      setVerifyBusy(false);
    }
  };

  return (
    <div>
      {/* Sticky Top Header */}
      <div className="sticky top-[52px] md:top-0 z-20 flex items-center justify-between gap-3 px-4 py-3 bg-white/90 dark:bg-[#0A0B0E]/90 backdrop-blur-md border-b border-zinc-200 dark:border-zinc-800/80">
        <div className="flex items-center gap-3 min-w-0">
          <button
            type="button"
            onClick={onBack}
            aria-label="العودة للتغذية"
            className="min-w-[40px] min-h-[40px] rounded-lg hover:bg-zinc-100 dark:hover:bg-zinc-800 flex items-center justify-center text-zinc-700 dark:text-zinc-200 cursor-pointer"
          >
            <ArrowRight className="w-5 h-5" />
          </button>
          <div className="min-w-0">
            <h2 className="text-base font-bold text-zinc-900 dark:text-zinc-100 truncate">
              {viewedProfile.displayName}
            </h2>
            <p className="text-xs text-zinc-500 font-mono-tabular">
              {formatCountAr(userPosts.length)} مشاركة
            </p>
          </div>
        </div>

        {isOwnProfile && onSignOut && (
          <button
            type="button"
            onClick={onSignOut}
            className="md:hidden inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg text-xs font-semibold text-zinc-500 hover:text-red-500 hover:bg-zinc-100 dark:hover:bg-zinc-800 cursor-pointer"
          >
            <LogOut className="w-4 h-4" />
            <span>خروج</span>
          </button>
        )}
      </div>

      {/* Arena Banner */}
      <div className="relative h-40 sm:h-48 bg-zinc-900 overflow-hidden">
        <img
          src="/src/assets/images/arena_hero_banner_1796821502724.jpg"
          alt="حلبة المصارعة"
          referrerPolicy="no-referrer"
          className="w-full h-full object-cover"
        />
        <div className="absolute inset-0 bg-gradient-to-t from-black/75 via-black/25 to-transparent" />
      </div>

      {/* Profile Header Details */}
      <div className="px-4 sm:px-5 pb-4 border-b border-zinc-200 dark:border-zinc-800/80">
        <div className="flex items-end justify-between -mt-10 relative z-10 mb-3 gap-2">
          <div className="relative p-1 rounded-full bg-white dark:bg-[#0A0B0E]">
            <Avatar src={viewedProfile.avatarUrl} name={viewedProfile.displayName} size="xl" />
            {isOwnProfile && (
              <>
                <input
                  ref={directAvatarInputRef}
                  type="file"
                  accept="image/jpeg,image/png,image/webp"
                  onChange={handleDirectAvatarFile}
                  className="hidden"
                />
                <button
                  type="button"
                  disabled={avatarUploading}
                  onClick={() => directAvatarInputRef.current?.click()}
                  title="تغيير صورة الملف الشخصي"
                  aria-label="تغيير صورة الملف الشخصي"
                  className="absolute bottom-0 left-0 w-8 h-8 rounded-full bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] border-2 border-white dark:border-[#0A0B0E] flex items-center justify-center shadow cursor-pointer disabled:opacity-60"
                >
                  {avatarUploading ? (
                    <Loader2 className="w-3.5 h-3.5 animate-spin" />
                  ) : (
                    <Camera className="w-3.5 h-3.5" />
                  )}
                </button>
              </>
            )}
          </div>

          <div className="flex flex-wrap items-center gap-2">
            {isOwnProfile && onOpenColorPicker && (
              <button
                type="button"
                onClick={onOpenColorPicker}
                className="inline-flex items-center gap-1.5 min-h-[38px] px-3 py-1.5 rounded-lg border border-zinc-300 dark:border-zinc-700 bg-white dark:bg-zinc-900 hover:bg-zinc-100 dark:hover:bg-zinc-800 text-xs font-bold text-zinc-900 dark:text-zinc-100 transition-colors cursor-pointer"
              >
                <Palette className="w-3.5 h-3.5 text-[var(--app-accent-ink)]" />
                <span>المظهر والألوان</span>
              </button>
            )}

            {isOwnProfile ? (
              <button
                type="button"
                onClick={openEdit}
                className="inline-flex items-center gap-1.5 min-h-[38px] px-4 py-1.5 rounded-lg border border-zinc-300 dark:border-zinc-700 bg-white dark:bg-zinc-900 hover:bg-zinc-100 dark:hover:bg-zinc-800 text-xs font-bold text-zinc-900 dark:text-zinc-100 transition-colors cursor-pointer"
              >
                <Edit3 className="w-3.5 h-3.5" />
                <span>تعديل الملف</span>
              </button>
            ) : (
              <button
                type="button"
                onClick={() => onToggleFollow(viewedProfile.uid)}
                className={`inline-flex items-center gap-1.5 min-h-[38px] px-4 py-1.5 app-btn-shape text-xs font-bold transition-colors cursor-pointer ${
                  isFollowing
                    ? 'border border-zinc-300 dark:border-zinc-700 text-zinc-900 dark:text-zinc-100 hover:border-red-500 hover:text-red-500'
                    : 'border border-[var(--app-accent-border)] bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)]'
                }`}
              >
                {isFollowing ? <UserCheck className="w-4 h-4" /> : <UserPlus className="w-4 h-4" />}
                <span>{isFollowing ? 'تتابعه' : 'متابعة'}</span>
              </button>
            )}
          </div>
        </div>

        <div className="space-y-1.5">
          <div className="flex items-center gap-1.5 flex-wrap">
            <h1 className="text-xl font-bold text-zinc-900 dark:text-zinc-100">
              {viewedProfile.displayName}
            </h1>
            {viewedProfile.isVerified && <BadgeCheck className="w-5 h-5 text-amber-500" />}
            {viewedProfile.isAiBot && (
              <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md bg-sky-500/15 text-sky-400 text-[11px] font-bold">
                <Bot className="w-3.5 h-3.5" />
                <span>حساب ذكاء اصطناعي</span>
              </span>
            )}
          </div>
          <div className="flex flex-wrap items-center gap-2 text-xs text-zinc-500">
            <span className="font-mono-tabular" dir="ltr">
              @{viewedProfile.handle}
            </span>
            <span aria-hidden="true">·</span>
            <span>
              الاتحاد المفضل:{' '}
              <strong className="font-display text-[var(--app-accent-ink)]">
                {viewedProfile.favoritePromotion === 'ALL' ? 'الكل' : viewedProfile.favoritePromotion}
              </strong>
            </span>
          </div>
          {viewedProfile.bio && (
            <p className="text-sm text-zinc-700 dark:text-zinc-300 leading-relaxed pt-1">
              {viewedProfile.bio}
            </p>
          )}

          <div className="flex items-center gap-5 pt-2 text-xs">
            <span>
              <strong className="font-mono-tabular text-zinc-900 dark:text-zinc-100">
                {formatCountAr(viewedProfile.followingCount)}
              </strong>{' '}
              <span className="text-zinc-500">يتابع</span>
            </span>
            <span>
              <strong className="font-mono-tabular text-zinc-900 dark:text-zinc-100">
                {formatCountAr(viewedProfile.followersCount)}
              </strong>{' '}
              <span className="text-zinc-500">متابع</span>
            </span>
            <span>
              <strong className="font-mono-tabular text-zinc-900 dark:text-zinc-100">
                {formatCountAr(userPosts.length)}
              </strong>{' '}
              <span className="text-zinc-500">مشاركة</span>
            </span>
          </div>
        </div>

        {statusMsg && (
          <div className="mt-3 px-3 py-2 rounded-lg bg-emerald-500/10 border border-emerald-500/30 text-emerald-500 text-xs font-semibold flex items-center gap-2">
            <CheckCircle2 className="w-4 h-4 shrink-0" />
            <span>{statusMsg}</span>
          </div>
        )}

        {errorMsg && !editing && (
          <div className="mt-3 px-3 py-2 rounded-lg bg-red-500/10 border border-red-500/30 text-red-500 text-xs font-semibold">
            {errorMsg}
          </div>
        )}

        {/* Admin Email Verification Helper */}
        {showAdminVerifyHelper && (
          <div className="mt-4 p-4 rounded-xl border border-amber-500/30 bg-amber-500/10 space-y-2.5">
            <div className="flex items-center gap-2 text-amber-500 font-bold text-xs">
              <ShieldCheck className="w-4 h-4 shrink-0" />
              <span>تفعيل صلاحيات المشرف</span>
            </div>
            <p className="text-xs text-zinc-600 dark:text-zinc-300 leading-relaxed">
              حسابك مسجل ببريد المشرف، لكن يجب تأكيد البريد الإلكتروني أولاً لتفعيل صلاحيات زيادة المتابعين والتوثيق.
            </p>
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                disabled={verifyBusy}
                onClick={handleSendAdminVerification}
                className="px-3 py-1.5 rounded-lg bg-amber-500 hover:bg-amber-600 text-black text-xs font-bold cursor-pointer disabled:opacity-50"
              >
                {verifyBusy ? 'جاري الإرسال...' : 'إرسال رابط التفعيل'}
              </button>
              {onRefreshAdminVerification && (
                <button
                  type="button"
                  onClick={onRefreshAdminVerification}
                  className="px-3 py-1.5 rounded-lg border border-amber-500/40 text-amber-500 hover:bg-amber-500/10 text-xs font-bold cursor-pointer"
                >
                  تحقق الآن
                </button>
              )}
            </div>
          </div>
        )}

        {/* Admin Follower Boost & Verification Controls */}
        {isAdmin && (
          <div className="mt-4 p-4 rounded-xl border border-amber-500/30 bg-amber-500/5 space-y-3">
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-2 text-amber-500 font-bold text-xs">
                <ShieldCheck className="w-4 h-4 shrink-0" />
                <span>لوحة صلاحيات الإدارة (المشرف)</span>
              </div>
              <span className="text-[11px] text-zinc-500 font-mono-tabular">
                الحالي: {viewedProfile.followersCount.toLocaleString('en-US')} متابع
              </span>
            </div>

            <div className="flex flex-wrap gap-1.5">
              {[
                { label: '+100', delta: 100 },
                { label: '+500', delta: 500 },
                { label: '+1K', delta: 1000 },
                { label: '+10K', delta: 10000 },
                { label: '-100', delta: -100 },
              ].map((btn) => (
                <button
                  key={btn.label}
                  type="button"
                  disabled={adminBusy}
                  onClick={() => handleFollowersUpdate(viewedProfile.followersCount + btn.delta)}
                  className="px-3 py-1.5 rounded-lg bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] disabled:opacity-50 text-[var(--app-accent-on)] text-xs font-mono-tabular font-bold cursor-pointer"
                >
                  {btn.label}
                </button>
              ))}
            </div>

            <div className="flex flex-wrap items-center gap-2">
              <div className="flex items-center gap-1.5 flex-1 min-w-[180px]">
                <Users className="w-4 h-4 text-zinc-400 shrink-0" />
                <input
                  type="number"
                  min={0}
                  dir="ltr"
                  value={customFollowersInput}
                  onChange={(e) => setCustomFollowersInput(e.target.value.replace(/[^0-9]/g, ''))}
                  placeholder="عدد متابعين مخصص..."
                  className="flex-1 h-9 px-3 rounded-lg border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-900 text-xs font-mono-tabular text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent)]"
                />
                <button
                  type="button"
                  disabled={adminBusy || !customFollowersInput}
                  onClick={() => handleFollowersUpdate(Number(customFollowersInput))}
                  className="h-9 px-3 rounded-lg bg-zinc-900 dark:bg-zinc-100 text-white dark:text-zinc-900 text-xs font-bold disabled:opacity-40 cursor-pointer"
                >
                  تعيين
                </button>
              </div>

              <button
                type="button"
                disabled={adminBusy}
                onClick={handleToggleVerified}
                className={`inline-flex items-center gap-1.5 h-9 px-3 rounded-lg text-xs font-bold border transition-colors cursor-pointer disabled:opacity-50 ${
                  viewedProfile.isVerified
                    ? 'border-amber-500 bg-amber-500/15 text-amber-500'
                    : 'border-zinc-300 dark:border-zinc-700 text-zinc-700 dark:text-zinc-300 hover:border-amber-500 hover:text-amber-500'
                }`}
              >
                <BadgeCheck className="w-4 h-4" />
                <span>{viewedProfile.isVerified ? 'إلغاء التوثيق' : 'تفعيل التوثيق'}</span>
              </button>
            </div>
          </div>
        )}
      </div>

      {/* Sub-Tabs */}
      <div className={`grid ${isOwnProfile ? 'grid-cols-3' : 'grid-cols-2'} border-b border-zinc-200 dark:border-zinc-800/80`}>
        <button
          type="button"
          onClick={() => setSubTab('posts')}
          className={`min-h-[44px] text-xs sm:text-sm font-semibold border-b-2 transition-colors cursor-pointer ${
            subTab === 'posts'
              ? 'border-[var(--app-accent)] text-zinc-900 dark:text-zinc-100'
              : 'border-transparent text-zinc-500 hover:text-zinc-800 dark:hover:text-zinc-300'
          }`}
        >
          المنشورات
        </button>
        <button
          type="button"
          onClick={() => setSubTab('clips')}
          className={`min-h-[44px] text-xs sm:text-sm font-semibold border-b-2 transition-colors cursor-pointer ${
            subTab === 'clips'
              ? 'border-[var(--app-accent)] text-zinc-900 dark:text-zinc-100'
              : 'border-transparent text-zinc-500 hover:text-zinc-800 dark:hover:text-zinc-300'
          }`}
        >
          اللقطات والوسائط
        </button>
        {isOwnProfile && (
          <button
            type="button"
            onClick={() => setSubTab('bookmarks')}
            className={`min-h-[44px] text-xs sm:text-sm font-semibold border-b-2 transition-colors cursor-pointer ${
              subTab === 'bookmarks'
                ? 'border-[var(--app-accent)] text-zinc-900 dark:text-zinc-100'
                : 'border-transparent text-zinc-500 hover:text-zinc-800 dark:hover:text-zinc-300'
            }`}
          >
            المحفوظات ({formatCountAr(bookmarkedPosts.length)})
          </button>
        )}
      </div>

      {/* Posts List */}
      {visiblePosts.length === 0 ? (
        <div className="py-12 px-4 text-center text-sm text-zinc-500">
          {subTab === 'bookmarks'
            ? 'لم تقم بحفظ أي مشاركة في المفضلة حتى الآن.'
            : `لا توجد ${subTab === 'clips' ? 'لقطات' : 'منشورات'} في هذا الحساب حتى الآن.`}
        </div>
      ) : (
        visiblePosts.map((post) => (
          <PostCard
            key={post.postId}
            post={post}
            currentUid={currentProfile?.uid}
            isAdmin={isAdmin}
            isLiked={likedIds.has(post.postId)}
            isReposted={repostedIds.has(post.postId)}
            isBookmarked={bookmarkedIds.has(post.postId)}
            onLike={onLike}
            onRepost={onRepost}
            onBookmark={onBookmark}
            onOpenComments={onOpenComments}
            onSelectAuthor={onSelectAuthor}
            onSelectHashtag={onSelectHashtag}
            onSelectCommunity={onSelectCommunity}
            onDelete={onDelete}
            onTogglePin={onTogglePin}
          />
        ))
      )}

      {/* Edit Profile Modal */}
      {editing && (
        <div
          className="fixed inset-0 z-50 bg-black/70 backdrop-blur-sm flex items-center justify-center p-4"
          onClick={() => setEditing(false)}
        >
          <form
            onSubmit={handleSave}
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-md max-h-[90vh] overflow-y-auto rounded-2xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-[#12141A] p-5 space-y-4"
          >
            <div className="flex items-center justify-between">
              <h3 className="text-base font-bold text-zinc-900 dark:text-zinc-100">
                تعديل الملف الشخصي
              </h3>
              <button
                type="button"
                onClick={() => setEditing(false)}
                aria-label="إغلاق"
                className="p-1.5 rounded-lg text-zinc-500 hover:bg-zinc-100 dark:hover:bg-zinc-800 cursor-pointer"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {/* Avatar Photo Picker Section */}
            <div className="p-3.5 rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900/60 space-y-3">
              <div className="flex items-center gap-3">
                <Avatar src={avatarUrlDraft} name={displayName || viewedProfile.displayName} size="lg" />
                <div className="flex flex-wrap gap-2">
                  <input
                    ref={modalAvatarInputRef}
                    type="file"
                    accept="image/jpeg,image/png,image/webp"
                    onChange={handleModalAvatarFile}
                    className="hidden"
                  />
                  <button
                    type="button"
                    disabled={avatarUploading}
                    onClick={() => modalAvatarInputRef.current?.click()}
                    className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] text-xs font-bold cursor-pointer disabled:opacity-50"
                  >
                    {avatarUploading ? (
                      <Loader2 className="w-3.5 h-3.5 animate-spin" />
                    ) : (
                      <Camera className="w-3.5 h-3.5" />
                    )}
                    <span>اختيار صورة من الجهاز</span>
                  </button>
                  {avatarUrlDraft && (
                    <button
                      type="button"
                      onClick={() => setAvatarUrlDraft('')}
                      className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-zinc-300 dark:border-zinc-700 text-xs font-semibold text-zinc-600 dark:text-zinc-300 hover:text-red-500 cursor-pointer"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                      <span>حذف</span>
                    </button>
                  )}
                </div>
              </div>

              <div>
                <label className="block text-[11px] font-semibold text-zinc-500 mb-1">
                  أو الصق رابط صورة مباشر (اختياري)
                </label>
                <input
                  type="url"
                  dir="ltr"
                  maxLength={MAX_AVATAR_URL}
                  value={avatarUrlDraft.startsWith('data:') ? '' : avatarUrlDraft}
                  onChange={(e) => setAvatarUrlDraft(e.target.value)}
                  placeholder={
                    avatarUrlDraft.startsWith('data:')
                      ? 'تم تحميل صورة مضغوطة من جهازك ✓'
                      : 'https://example.com/avatar.jpg'
                  }
                  className="w-full rounded-lg border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-950 px-3 py-2 text-xs text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent)]"
                />
              </div>
            </div>

            <div className="space-y-3">
              <div>
                <label className="block text-xs font-semibold text-zinc-500 mb-1">
                  الاسم الظاهر
                </label>
                <input
                  type="text"
                  required
                  maxLength={MAX_DISPLAY_NAME}
                  value={displayName}
                  onChange={(e) => setDisplayName(e.target.value)}
                  className="w-full rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 px-3.5 py-2.5 text-sm text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent)]"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-zinc-500 mb-1">
                  اسم المستخدم (إنجليزي وأرقام فقط)
                </label>
                <input
                  type="text"
                  required
                  dir="ltr"
                  maxLength={MAX_HANDLE}
                  value={handle}
                  onChange={(e) => setHandle(e.target.value.replace(/[^a-zA-Z0-9_]/g, ''))}
                  className="w-full rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 px-3.5 py-2.5 text-sm font-mono-tabular text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent)]"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-zinc-500 mb-1">
                  النبذة التعريفية
                </label>
                <textarea
                  rows={3}
                  maxLength={MAX_BIO}
                  value={bio}
                  onChange={(e) => setBio(e.target.value)}
                  className="w-full rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 px-3.5 py-2.5 text-sm text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent)] resize-none"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-zinc-500 mb-1">
                  الاتحاد المفضل
                </label>
                <select
                  value={favoritePromotion}
                  onChange={(e) => setFavoritePromotion(e.target.value as FavoritePromotion)}
                  className="w-full rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 px-3.5 py-2.5 text-sm text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent)]"
                >
                  {FAV_PROMOTIONS.map((p) => (
                    <option key={p} value={p}>
                      {p === 'ALL' ? 'جميع الاتحادات' : p}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            {errorMsg && (
              <p className="text-xs text-red-500 font-medium" role="alert">
                {errorMsg}
              </p>
            )}

            <div className="flex justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setEditing(false)}
                className="px-4 py-2 rounded-lg text-xs font-semibold text-zinc-600 dark:text-zinc-300 hover:bg-zinc-100 dark:hover:bg-zinc-800 cursor-pointer"
              >
                إلغاء
              </button>
              <button
                type="submit"
                disabled={saving || avatarUploading}
                className="inline-flex items-center gap-1.5 px-5 py-2 rounded-lg bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] disabled:opacity-50 text-[var(--app-accent-on)] text-xs font-bold cursor-pointer"
              >
                {saving ? <Loader2 className="w-4 h-4 animate-spin" /> : <Save className="w-4 h-4" />}
                <span>حفظ التعديلات</span>
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
