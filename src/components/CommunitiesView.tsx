import React, { useMemo, useState } from 'react';
import {
  ArrowRight,
  Check,
  Feather,
  Loader2,
  Plus,
  Search,
  Sparkles,
  Users,
  X,
} from 'lucide-react';
import { PostCard } from './PostCard';
import {
  ACCENT_COLOR_PRESETS,
  formatCountAr,
  MAX_COMMUNITY_DESC,
  MAX_COMMUNITY_NAME,
  PROMOTIONS,
  type Community,
  type Post,
  type Promotion,
  type PublicProfile,
} from '../types/wrestling';
import { createCommunity, sanitizeHexColor } from '../lib/wrestlingService';

interface CommunitiesViewProps {
  communities: Community[];
  joinedCommunityIds: Set<string>;
  selectedCommunityId: string | null;
  posts: Post[];
  currentProfile: PublicProfile | null;
  isAdmin: boolean;
  likedIds: Set<string>;
  repostedIds: Set<string>;
  bookmarkedIds: Set<string>;
  onSelectCommunity: (communityId: string | null) => void;
  onToggleJoin: (community: Community) => void;
  onCommunityCreated: (community: Community) => void;
  onSeedCommunities: () => Promise<void>;
  onComposeInCommunity: (community: Community) => void;
  onLike: (post: Post) => void;
  onRepost: (post: Post) => void;
  onBookmark: (post: Post) => void;
  onOpenComments: (post: Post) => void;
  onSelectAuthor: (authorId: string) => void;
  onSelectHashtag: (tag: string) => void;
  onDelete: (post: Post) => void;
  onTogglePin: (post: Post) => void;
  onRequireAuth: () => void;
}

function CommunityEmblem({
  color,
  label,
  size = 'md',
}: {
  color: string;
  label: string;
  size?: 'md' | 'lg';
}) {
  const safeColor = sanitizeHexColor(color, '#DC2626');
  const dims = size === 'lg' ? 'w-14 h-14' : 'w-11 h-11';
  const shortLabel = label.trim().slice(0, 3).toUpperCase() || 'W';
  return (
    <svg viewBox="0 0 48 48" className={`${dims} shrink-0`} aria-hidden="true">
      <rect width="48" height="48" rx="14" fill={safeColor} />
      <rect x="2" y="2" width="44" height="44" rx="12" fill="none" stroke="#FFFFFF" strokeOpacity="0.22" strokeWidth="1.5" />
      <text
        x="24"
        y="29"
        textAnchor="middle"
        fill="#FFFFFF"
        fontSize={shortLabel.length >= 3 ? '12' : '15'}
        fontWeight="800"
        fontFamily="Barlow Condensed, IBM Plex Sans Arabic, sans-serif"
      >
        {shortLabel}
      </text>
    </svg>
  );
}

export function CommunitiesView({
  communities,
  joinedCommunityIds,
  selectedCommunityId,
  posts,
  currentProfile,
  isAdmin,
  likedIds,
  repostedIds,
  bookmarkedIds,
  onSelectCommunity,
  onToggleJoin,
  onCommunityCreated,
  onSeedCommunities,
  onComposeInCommunity,
  onLike,
  onRepost,
  onBookmark,
  onOpenComments,
  onSelectAuthor,
  onSelectHashtag,
  onDelete,
  onTogglePin,
  onRequireAuth,
}: CommunitiesViewProps) {
  const [searchText, setSearchText] = useState('');
  const [filterMode, setFilterMode] = useState<'ALL' | 'JOINED' | Promotion>('ALL');
  const [createOpen, setCreateOpen] = useState(false);
  const [seeding, setSeeding] = useState(false);

  const [newName, setNewName] = useState('');
  const [newDesc, setNewDesc] = useState('');
  const [newPromo, setNewPromo] = useState<Promotion>('WWE');
  const [newAccent, setNewAccent] = useState('#DC2626');
  const [creating, setCreating] = useState(false);
  const [createError, setCreateError] = useState<string | null>(null);

  const selectedCommunity = useMemo(
    () => communities.find((c) => c.communityId === selectedCommunityId) || null,
    [communities, selectedCommunityId]
  );

  const filteredCommunities = useMemo(() => {
    const q = searchText.trim().toLowerCase();
    return communities.filter((c) => {
      if (filterMode === 'JOINED' && !joinedCommunityIds.has(c.communityId)) return false;
      if (filterMode !== 'ALL' && filterMode !== 'JOINED' && c.promotion !== filterMode) return false;
      if (q) {
        return (
          c.name.toLowerCase().includes(q) ||
          c.description.toLowerCase().includes(q) ||
          c.promotion.toLowerCase().includes(q)
        );
      }
      return true;
    });
  }, [communities, filterMode, joinedCommunityIds, searchText]);

  const communityPosts = useMemo(() => {
    if (!selectedCommunity) return [];
    return posts.filter((p) => p.communityId === selectedCommunity.communityId);
  }, [posts, selectedCommunity]);

  const handleOpenCreate = () => {
    if (!currentProfile) {
      onRequireAuth();
      return;
    }
    setCreateError(null);
    setCreateOpen(true);
  };

  const handleCreateSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!currentProfile) {
      onRequireAuth();
      return;
    }
    setCreateError(null);
    setCreating(true);
    try {
      const created = await createCommunity({
        profile: currentProfile,
        name: newName,
        description: newDesc,
        promotion: newPromo,
        accentColor: newAccent,
      });
      onCommunityCreated(created);
      setNewName('');
      setNewDesc('');
      setNewPromo('WWE');
      setNewAccent('#DC2626');
      setCreateOpen(false);
      onSelectCommunity(created.communityId);
    } catch (err) {
      setCreateError(err instanceof Error ? err.message : 'تعذر إنشاء المجتمع.');
    } finally {
      setCreating(false);
    }
  };

  const handleSeed = async () => {
    if (!currentProfile) {
      onRequireAuth();
      return;
    }
    setSeeding(true);
    try {
      await onSeedCommunities();
    } finally {
      setSeeding(false);
    }
  };

  if (selectedCommunity) {
    const isJoined = joinedCommunityIds.has(selectedCommunity.communityId);
    return (
      <div>
        <div className="sticky top-[52px] md:top-0 z-20 flex items-center justify-between gap-3 px-4 py-3 bg-white/90 dark:bg-[#0A0B0E]/90 backdrop-blur-md border-b border-zinc-200 dark:border-zinc-800/80">
          <div className="flex items-center gap-3 min-w-0">
            <button
              type="button"
              onClick={() => onSelectCommunity(null)}
              aria-label="العودة للمجتمعات"
              className="min-w-[40px] min-h-[40px] rounded-lg hover:bg-zinc-100 dark:hover:bg-zinc-800 flex items-center justify-center text-zinc-700 dark:text-zinc-200 cursor-pointer shrink-0"
            >
              <ArrowRight className="w-5 h-5" />
            </button>
            <div className="min-w-0">
              <h2 className="text-base font-bold text-zinc-900 dark:text-zinc-100 truncate">
                {selectedCommunity.name}
              </h2>
              <p className="text-xs text-zinc-500 font-mono-tabular">
                {formatCountAr(selectedCommunity.membersCount)} عضو · {formatCountAr(selectedCommunity.postsCount)} مشاركة
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={() => {
              if (!currentProfile) {
                onRequireAuth();
                return;
              }
              onComposeInCommunity(selectedCommunity);
            }}
            className="inline-flex items-center gap-1.5 min-h-[38px] px-3.5 rounded-lg bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] text-xs font-bold whitespace-nowrap shrink-0 cursor-pointer"
          >
            <Feather className="w-3.5 h-3.5" />
            <span>نشر بالمجتمع</span>
          </button>
        </div>

        {/* Community Banner Header */}
        <div className="p-5 border-b border-zinc-200 dark:border-zinc-800/80 bg-zinc-50/70 dark:bg-[#12141A]/70 space-y-3">
          <div className="flex items-start justify-between gap-3">
            <div className="flex items-center gap-3 min-w-0">
              <CommunityEmblem
                color={selectedCommunity.accentColor}
                label={selectedCommunity.promotion}
                size="lg"
              />
              <div className="min-w-0">
                <h1 className="text-lg font-extrabold text-zinc-900 dark:text-zinc-100 truncate">
                  {selectedCommunity.name}
                </h1>
                <div className="flex flex-wrap items-center gap-2 text-xs text-zinc-500 mt-0.5">
                  <span className="font-display font-bold text-[var(--app-accent)]">
                    {selectedCommunity.promotion}
                  </span>
                  <span aria-hidden="true">·</span>
                  <span>بواسطة {selectedCommunity.creatorName}</span>
                </div>
              </div>
            </div>

            <button
              type="button"
              onClick={() => {
                if (!currentProfile) {
                  onRequireAuth();
                  return;
                }
                onToggleJoin(selectedCommunity);
              }}
              className={`min-h-[38px] px-4 rounded-lg text-xs font-bold whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                isJoined
                  ? 'border border-zinc-300 dark:border-zinc-700 text-zinc-800 dark:text-zinc-200 hover:border-red-500 hover:text-red-500'
                  : 'bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)]'
              }`}
            >
              {isJoined ? 'منضم ✓' : 'انضمام'}
            </button>
          </div>

          {selectedCommunity.description && (
            <p className="text-sm text-zinc-700 dark:text-zinc-300 leading-relaxed">
              {selectedCommunity.description}
            </p>
          )}
        </div>

        {/* Community Feed */}
        {communityPosts.length === 0 ? (
          <div className="py-16 px-6 text-center space-y-3">
            <Users className="w-8 h-8 text-[var(--app-accent)] mx-auto" />
            <p className="text-sm text-zinc-500">
              لا توجد مشاركات في هذا المجتمع بعد. كن أول من يفتح النقاش!
            </p>
            <button
              type="button"
              onClick={() => {
                if (!currentProfile) {
                  onRequireAuth();
                  return;
                }
                onComposeInCommunity(selectedCommunity);
              }}
              className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] text-xs font-bold cursor-pointer"
            >
              <Plus className="w-4 h-4" />
              <span>أضف أول مشاركة</span>
            </button>
          </div>
        ) : (
          communityPosts.map((post) => (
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
              onSelectCommunity={(cid) => onSelectCommunity(cid)}
              onDelete={onDelete}
              onTogglePin={onTogglePin}
            />
          ))
        )}
      </div>
    );
  }

  return (
    <div>
      {/* Communities Sticky Header */}
      <div className="sticky top-[52px] md:top-0 z-20 bg-white/90 dark:bg-[#0A0B0E]/90 backdrop-blur-md border-b border-zinc-200 dark:border-zinc-800/80 px-4 py-3.5 space-y-3">
        <div className="flex items-center justify-between gap-3">
          <div className="flex items-center gap-2.5 min-w-0">
            <Users className="w-5 h-5 text-[var(--app-accent)] shrink-0" />
            <div>
              <h2 className="text-base font-bold text-zinc-900 dark:text-zinc-100">
                مجتمعات المصارعة
              </h2>
              <p className="text-xs text-zinc-500">
                انضم لنقاشات الاتحادات والنجوم على طريقة X
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={handleOpenCreate}
            className="inline-flex items-center gap-1.5 min-h-[38px] px-3.5 rounded-lg bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] text-xs font-bold whitespace-nowrap shrink-0 cursor-pointer"
          >
            <Plus className="w-4 h-4" />
            <span>مجتمع جديد</span>
          </button>
        </div>

        {/* Search */}
        <div className="relative">
          <Search className="w-4 h-4 text-zinc-400 absolute right-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
          <input
            type="search"
            value={searchText}
            onChange={(e) => setSearchText(e.target.value)}
            placeholder="ابحث عن مجتمع WWE أو AEW أو نقاش..."
            className="w-full h-10 pr-10 pl-8 rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-[#12141A] text-sm text-zinc-900 dark:text-zinc-100 placeholder:text-zinc-500 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent)]"
          />
          {searchText && (
            <button
              type="button"
              onClick={() => setSearchText('')}
              aria-label="مسح البحث"
              className="absolute left-2.5 top-1/2 -translate-y-1/2 p-1 text-zinc-400 hover:text-zinc-200 cursor-pointer"
            >
              <X className="w-4 h-4" />
            </button>
          )}
        </div>

        {/* Filter Chips */}
        <div className="flex items-center gap-1.5 overflow-x-auto">
          {(
            [
              ['ALL', 'الكل'],
              ['JOINED', 'منضم إليها'],
              ['WWE', 'WWE'],
              ['AEW', 'AEW'],
              ['NXT', 'NXT'],
              ['NJPW', 'NJPW'],
              ['TNA', 'TNA'],
              ['عام', 'عام'],
            ] as Array<['ALL' | 'JOINED' | Promotion, string]>
          ).map(([key, label]) => (
            <button
              key={key}
              type="button"
              onClick={() => setFilterMode(key)}
              className={`px-3 py-1 rounded-lg text-xs font-bold transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                filterMode === key
                  ? 'bg-[var(--app-accent)] text-[var(--app-accent-on)]'
                  : 'bg-zinc-100 dark:bg-zinc-900 text-zinc-600 dark:text-zinc-400 hover:text-zinc-900 dark:hover:text-zinc-200'
              }`}
            >
              {label}
            </button>
          ))}
        </div>
      </div>

      {/* Communities List */}
      {filteredCommunities.length === 0 ? (
        <div className="py-16 px-6 text-center space-y-4">
          <div className="w-14 h-14 rounded-2xl bg-[var(--app-accent-soft)] text-[var(--app-accent)] flex items-center justify-center mx-auto">
            <Users className="w-7 h-7" />
          </div>
          <div className="space-y-1">
            <h3 className="text-base font-bold text-zinc-900 dark:text-zinc-100">
              {communities.length === 0 ? 'لا توجد مجتمعات منشورة بعد' : 'لا توجد مجتمعات مطابقة'}
            </h3>
            <p className="text-sm text-zinc-500 max-w-sm mx-auto">
              {communities.length === 0
                ? 'أنشئ أول مجتمع مصارعة أو قم بتفعيل المجتمعات الافتراضية فوراً.'
                : 'جرب تغيير البحث أو الفلتر لعرض المجتمعات الأخرى.'}
            </p>
          </div>
          {communities.length === 0 && (
            <div className="flex flex-wrap items-center justify-center gap-2.5">
              <button
                type="button"
                disabled={seeding}
                onClick={handleSeed}
                className="inline-flex items-center gap-2 px-4 py-2.5 rounded-lg bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] disabled:opacity-50 text-[var(--app-accent-on)] text-xs font-bold cursor-pointer"
              >
                {seeding ? <Loader2 className="w-4 h-4 animate-spin" /> : <Sparkles className="w-4 h-4" />}
                <span>إنشاء مجتمعات المصارعة الافتراضية</span>
              </button>
              <button
                type="button"
                onClick={handleOpenCreate}
                className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-lg border border-zinc-300 dark:border-zinc-700 text-xs font-bold hover:bg-zinc-100 dark:hover:bg-zinc-900 cursor-pointer"
              >
                <Plus className="w-4 h-4" />
                <span>إنشاء مجتمع مخصص</span>
              </button>
            </div>
          )}
        </div>
      ) : (
        <div className="divide-y divide-zinc-200 dark:divide-zinc-800/80">
          {filteredCommunities.map((community) => {
            const isJoined = joinedCommunityIds.has(community.communityId);
            return (
              <div
                key={community.communityId}
                onClick={() => onSelectCommunity(community.communityId)}
                className="p-4 sm:p-5 hover:bg-zinc-50/70 dark:hover:bg-[#12141A]/60 transition-colors cursor-pointer flex items-start gap-3.5"
              >
                <CommunityEmblem color={community.accentColor} label={community.promotion} />

                <div className="flex-1 min-w-0 space-y-1.5">
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0">
                      <h3 className="text-sm sm:text-base font-bold text-zinc-900 dark:text-zinc-100 truncate">
                        {community.name}
                      </h3>
                      <div className="flex flex-wrap items-center gap-2 text-xs text-zinc-500">
                        <span className="font-display font-bold text-[var(--app-accent)]">
                          {community.promotion}
                        </span>
                        <span aria-hidden="true">·</span>
                        <span className="font-mono-tabular">
                          {formatCountAr(community.membersCount)} عضو
                        </span>
                        <span aria-hidden="true">·</span>
                        <span className="font-mono-tabular">
                          {formatCountAr(community.postsCount)} مشاركة
                        </span>
                      </div>
                    </div>

                    <button
                      type="button"
                      onClick={(e) => {
                        e.stopPropagation();
                        if (!currentProfile) {
                          onRequireAuth();
                          return;
                        }
                        onToggleJoin(community);
                      }}
                      className={`min-h-[34px] px-3.5 rounded-lg text-xs font-bold whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                        isJoined
                          ? 'border border-zinc-300 dark:border-zinc-700 text-zinc-700 dark:text-zinc-300 hover:border-red-500 hover:text-red-500'
                          : 'bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)]'
                      }`}
                    >
                      {isJoined ? 'منضم ✓' : 'انضمام'}
                    </button>
                  </div>

                  {community.description && (
                    <p className="text-xs sm:text-sm text-zinc-600 dark:text-zinc-400 line-clamp-2 leading-relaxed">
                      {community.description}
                    </p>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Create Community Modal */}
      {createOpen && (
        <div
          className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4"
          onClick={() => setCreateOpen(false)}
        >
          <form
            onSubmit={handleCreateSubmit}
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-md rounded-2xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-[#12141A] p-5 space-y-4"
          >
            <div className="flex items-center justify-between">
              <h3 className="text-base font-bold text-zinc-900 dark:text-zinc-100">
                إنشاء مجتمع مصارعة جديد
              </h3>
              <button
                type="button"
                onClick={() => setCreateOpen(false)}
                aria-label="إغلاق"
                className="p-1.5 rounded-lg text-zinc-500 hover:bg-zinc-100 dark:hover:bg-zinc-800 cursor-pointer"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="space-y-3">
              <div>
                <label className="block text-xs font-semibold text-zinc-500 mb-1">
                  اسم المجتمع
                </label>
                <input
                  type="text"
                  required
                  maxLength={MAX_COMMUNITY_NAME}
                  value={newName}
                  onChange={(e) => setNewName(e.target.value)}
                  placeholder="مثال: عشاق SmackDown واللقطات"
                  className="w-full rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 px-3.5 py-2.5 text-sm text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent)]"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-zinc-500 mb-1">
                  وصف المجتمع
                </label>
                <textarea
                  rows={3}
                  maxLength={MAX_COMMUNITY_DESC}
                  value={newDesc}
                  onChange={(e) => setNewDesc(e.target.value)}
                  placeholder="نبذة عن مواضيع النقاش والقوانين داخل المجتمع..."
                  className="w-full rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 px-3.5 py-2.5 text-sm text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent)] resize-none"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-zinc-500 mb-1">
                  الاتحاد المرتبط
                </label>
                <select
                  value={newPromo}
                  onChange={(e) => setNewPromo(e.target.value as Promotion)}
                  className="w-full rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 px-3.5 py-2.5 text-sm text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent)]"
                >
                  {PROMOTIONS.map((p) => (
                    <option key={p} value={p}>
                      {p}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block text-xs font-semibold text-zinc-500 mb-1.5">
                  لون شعار المجتمع
                </label>
                <div className="flex flex-wrap items-center gap-2">
                  {ACCENT_COLOR_PRESETS.map((preset) => {
                    const selected = newAccent.toUpperCase() === preset.hex.toUpperCase();
                    return (
                      <button
                        key={preset.hex}
                        type="button"
                        onClick={() => setNewAccent(preset.hex)}
                        title={preset.name}
                        aria-label={preset.name}
                        className={`relative w-9 h-9 rounded-full flex items-center justify-center transition-transform cursor-pointer ${
                          selected ? 'ring-2 ring-offset-2 ring-zinc-900 dark:ring-white scale-105' : ''
                        }`}
                      >
                        <svg viewBox="0 0 36 36" className="w-9 h-9">
                          <circle cx="18" cy="18" r="17" fill={preset.hex} />
                        </svg>
                        {selected && <Check className="w-4 h-4 text-white absolute" />}
                      </button>
                    );
                  })}
                </div>
              </div>
            </div>

            {createError && (
              <p className="text-xs text-red-500 font-medium" role="alert">
                {createError}
              </p>
            )}

            <div className="flex justify-end gap-2 pt-1">
              <button
                type="button"
                onClick={() => setCreateOpen(false)}
                className="px-4 py-2 rounded-lg text-xs font-semibold text-zinc-600 dark:text-zinc-300 hover:bg-zinc-100 dark:hover:bg-zinc-800 cursor-pointer"
              >
                إلغاء
              </button>
              <button
                type="submit"
                disabled={creating || !newName.trim()}
                className="inline-flex items-center gap-1.5 px-5 py-2 rounded-lg bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] disabled:opacity-50 text-[var(--app-accent-on)] text-xs font-bold cursor-pointer"
              >
                {creating ? <Loader2 className="w-4 h-4 animate-spin" /> : <Plus className="w-4 h-4" />}
                <span>إنشاء المجتمع</span>
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
