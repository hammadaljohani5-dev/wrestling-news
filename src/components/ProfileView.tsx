import React, { useState } from 'react';
import { ArrowRight, BadgeCheck, Edit3, Loader2, Save, UserCheck, UserPlus, X } from 'lucide-react';
import { Avatar } from './Avatar';
import { PostCard } from './PostCard';
import {
  MAX_BIO,
  MAX_DISPLAY_NAME,
  MAX_HANDLE,
  type FavoritePromotion,
  type Post,
  type PublicProfile,
} from '../types/wrestling';
import { updatePublicProfile } from '../lib/wrestlingService';

interface ProfileViewProps {
  viewedProfile: PublicProfile;
  currentProfile: PublicProfile | null;
  isAdmin: boolean;
  isFollowing: boolean;
  posts: Post[];
  likedIds: Set<string>;
  repostedIds: Set<string>;
  bookmarkedIds: Set<string>;
  onBack: () => void;
  onProfileUpdated: (updated: PublicProfile) => void;
  onToggleFollow: (targetUid: string) => void;
  onLike: (post: Post) => void;
  onRepost: (post: Post) => void;
  onBookmark: (post: Post) => void;
  onOpenComments: (post: Post) => void;
  onSelectAuthor: (authorId: string) => void;
  onSelectHashtag: (tag: string) => void;
  onDelete: (post: Post) => void;
  onTogglePin: (post: Post) => void;
}

const FAV_PROMOTIONS: FavoritePromotion[] = ['WWE', 'AEW', 'NXT', 'NJPW', 'TNA', 'ALL'];

export function ProfileView({
  viewedProfile,
  currentProfile,
  isAdmin,
  isFollowing,
  posts,
  likedIds,
  repostedIds,
  bookmarkedIds,
  onBack,
  onProfileUpdated,
  onToggleFollow,
  onLike,
  onRepost,
  onBookmark,
  onOpenComments,
  onSelectAuthor,
  onSelectHashtag,
  onDelete,
  onTogglePin,
}: ProfileViewProps) {
  const isOwnProfile = Boolean(currentProfile && currentProfile.uid === viewedProfile.uid);
  const [subTab, setSubTab] = useState<'posts' | 'clips'>('posts');
  const [editing, setEditing] = useState(false);
  const [displayName, setDisplayName] = useState(viewedProfile.displayName);
  const [handle, setHandle] = useState(viewedProfile.handle);
  const [bio, setBio] = useState(viewedProfile.bio);
  const [favoritePromotion, setFavoritePromotion] = useState<FavoritePromotion>(
    viewedProfile.favoritePromotion || 'WWE'
  );
  const [saving, setSaving] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const userPosts = posts.filter((p) => p.authorId === viewedProfile.uid);
  const visiblePosts =
    subTab === 'clips'
      ? userPosts.filter((p) => p.clipType !== 'none' && Boolean(p.clipUrl))
      : userPosts;

  const openEdit = () => {
    setDisplayName(viewedProfile.displayName);
    setHandle(viewedProfile.handle);
    setBio(viewedProfile.bio);
    setFavoritePromotion(viewedProfile.favoritePromotion || 'WWE');
    setErrorMsg(null);
    setEditing(true);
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
        avatarUrl: viewedProfile.avatarUrl,
      });
      onProfileUpdated(updated);
      setEditing(false);
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'تعذر تحديث الملف الشخصي.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div>
      {/* Sticky Top Header */}
      <div className="sticky top-0 z-20 flex items-center gap-3 px-4 py-3 bg-white/90 dark:bg-[#0A0B0E]/90 backdrop-blur-md border-b border-zinc-200 dark:border-zinc-800/80">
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
            {userPosts.length} مشاركة
          </p>
        </div>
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
        <div className="flex items-end justify-between -mt-10 relative z-10 mb-3">
          <div className="p-1 rounded-full bg-white dark:bg-[#0A0B0E]">
            <Avatar src={viewedProfile.avatarUrl} name={viewedProfile.displayName} size="xl" />
          </div>

          {isOwnProfile ? (
            <button
              type="button"
              onClick={openEdit}
              className="inline-flex items-center gap-1.5 min-h-[40px] px-4 py-2 rounded-lg border border-zinc-300 dark:border-zinc-700 bg-white dark:bg-zinc-900 hover:bg-zinc-100 dark:hover:bg-zinc-800 text-xs font-bold text-zinc-900 dark:text-zinc-100 transition-colors cursor-pointer"
            >
              <Edit3 className="w-3.5 h-3.5" />
              <span>تعديل الملف</span>
            </button>
          ) : (
            <button
              type="button"
              onClick={() => onToggleFollow(viewedProfile.uid)}
              className={`inline-flex items-center gap-1.5 min-h-[40px] px-4 py-2 rounded-lg text-xs font-bold transition-colors cursor-pointer ${
                isFollowing
                  ? 'border border-zinc-300 dark:border-zinc-700 text-zinc-900 dark:text-zinc-100 hover:border-red-500 hover:text-red-500'
                  : 'bg-red-600 hover:bg-red-700 text-white'
              }`}
            >
              {isFollowing ? <UserCheck className="w-4 h-4" /> : <UserPlus className="w-4 h-4" />}
              <span>{isFollowing ? 'تتابعه' : 'متابعة'}</span>
            </button>
          )}
        </div>

        <div className="space-y-1.5">
          <div className="flex items-center gap-1.5">
            <h1 className="text-xl font-bold text-zinc-900 dark:text-zinc-100">
              {viewedProfile.displayName}
            </h1>
            {viewedProfile.isVerified && <BadgeCheck className="w-5 h-5 text-amber-500" />}
          </div>
          <div className="flex flex-wrap items-center gap-2 text-xs text-zinc-500">
            <span className="font-mono-tabular" dir="ltr">
              @{viewedProfile.handle}
            </span>
            <span aria-hidden="true">·</span>
            <span>
              الاتحاد المفضل:{' '}
              <strong className="font-display text-red-500">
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
                {viewedProfile.followingCount}
              </strong>{' '}
              <span className="text-zinc-500">يتابع</span>
            </span>
            <span>
              <strong className="font-mono-tabular text-zinc-900 dark:text-zinc-100">
                {viewedProfile.followersCount}
              </strong>{' '}
              <span className="text-zinc-500">متابع</span>
            </span>
            <span>
              <strong className="font-mono-tabular text-zinc-900 dark:text-zinc-100">
                {userPosts.length}
              </strong>{' '}
              <span className="text-zinc-500">مشاركة</span>
            </span>
          </div>
        </div>
      </div>

      {/* Sub-Tabs */}
      <div className="grid grid-cols-2 border-b border-zinc-200 dark:border-zinc-800/80">
        <button
          type="button"
          onClick={() => setSubTab('posts')}
          className={`min-h-[44px] text-sm font-semibold border-b-2 transition-colors cursor-pointer ${
            subTab === 'posts'
              ? 'border-red-600 text-zinc-900 dark:text-zinc-100'
              : 'border-transparent text-zinc-500 hover:text-zinc-800 dark:hover:text-zinc-300'
          }`}
        >
          المنشورات
        </button>
        <button
          type="button"
          onClick={() => setSubTab('clips')}
          className={`min-h-[44px] text-sm font-semibold border-b-2 transition-colors cursor-pointer ${
            subTab === 'clips'
              ? 'border-red-600 text-zinc-900 dark:text-zinc-100'
              : 'border-transparent text-zinc-500 hover:text-zinc-800 dark:hover:text-zinc-300'
          }`}
        >
          اللقطات والوسائط
        </button>
      </div>

      {/* Posts List */}
      {visiblePosts.length === 0 ? (
        <div className="py-12 px-4 text-center text-sm text-zinc-500">
          لا توجد {subTab === 'clips' ? 'لقطات' : 'منشورات'} في هذا الحساب حتى الآن.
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
            className="w-full max-w-md rounded-2xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-[#12141A] p-5 space-y-4"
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
                  className="w-full rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 px-3.5 py-2.5 text-sm text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-red-600"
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
                  className="w-full rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 px-3.5 py-2.5 text-sm font-mono-tabular text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-red-600"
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
                  className="w-full rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 px-3.5 py-2.5 text-sm text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-red-600 resize-none"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-zinc-500 mb-1">
                  الاتحاد المفضل
                </label>
                <select
                  value={favoritePromotion}
                  onChange={(e) => setFavoritePromotion(e.target.value as FavoritePromotion)}
                  className="w-full rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 px-3.5 py-2.5 text-sm text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-red-600"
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
                disabled={saving}
                className="inline-flex items-center gap-1.5 px-5 py-2 rounded-lg bg-red-600 hover:bg-red-700 disabled:opacity-50 text-white text-xs font-bold cursor-pointer"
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
