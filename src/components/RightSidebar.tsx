import React, { useMemo } from 'react';
import { BadgeCheck, Bot, Flame, Search, Sparkles, UserCheck, UserPlus, X } from 'lucide-react';
import { Avatar } from './Avatar';
import type { Post, Promotion, PublicProfile } from '../types/wrestling';

interface RightSidebarProps {
  searchQuery: string;
  onSearchChange: (value: string) => void;
  posts: Post[];
  profiles: PublicProfile[];
  currentUid?: string | null;
  isAdmin?: boolean;
  followingIds: Set<string>;
  onSelectPromotion: (promo: Promotion | 'ALL') => void;
  onSelectHashtag: (tag: string) => void;
  onSelectProfile: (uid: string) => void;
  onToggleFollow: (targetUid: string) => void;
  onOpenAiNewsroom?: () => void;
}

export function RightSidebar({
  searchQuery,
  onSearchChange,
  posts,
  profiles,
  currentUid,
  isAdmin = false,
  followingIds,
  onSelectPromotion,
  onSelectHashtag,
  onSelectProfile,
  onToggleFollow,
  onOpenAiNewsroom,
}: RightSidebarProps) {
  // Compute real trending hashtags from active posts + standard wrestling tags
  const trendingTags = useMemo(() => {
    const counts = new Map<string, number>();
    for (const post of posts) {
      const matches = post.content.match(/#[a-zA-Z0-9_\u0600-\u06FF]+/g);
      if (matches) {
        for (const tag of matches) {
          counts.set(tag, (counts.get(tag) || 0) + 1);
        }
      }
    }
    const baseTags = ['#WWE', '#AEW', '#Raw', '#SmackDown', '#WrestleMania', '#NXT'];
    for (const tag of baseTags) {
      if (!counts.has(tag)) counts.set(tag, 0);
    }
    return Array.from(counts.entries())
      .sort((a, b) => b[1] - a[1])
      .slice(0, 6);
  }, [posts]);

  const promoCounts = useMemo(() => {
    const map: Record<string, number> = { WWE: 0, AEW: 0, NXT: 0, NJPW: 0, TNA: 0 };
    for (const post of posts) {
      if (post.promotion in map) {
        map[post.promotion] += 1;
      }
    }
    return map;
  }, [posts]);

  const suggestedAccounts = profiles
    .filter((p) => p.uid !== currentUid)
    .slice(0, 5);

  return (
    <aside className="hidden lg:block w-[320px] xl:w-[350px] shrink-0 py-4 pr-6 space-y-5 sticky top-0 h-screen overflow-y-auto">
      {/* Live Search */}
      <div className="relative">
        <Search className="w-4 h-4 text-zinc-400 absolute right-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
        <input
          type="search"
          value={searchQuery}
          onChange={(e) => onSearchChange(e.target.value)}
          placeholder="ابحث عن مصارع، عرض، أو هاشتاج..."
          className="w-full h-11 pr-10 pl-9 rounded-xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-[#12141A] text-sm text-zinc-900 dark:text-zinc-100 placeholder:text-zinc-500 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent)]"
        />
        {searchQuery && (
          <button
            type="button"
            onClick={() => onSearchChange('')}
            aria-label="مسح البحث"
            className="absolute left-2.5 top-1/2 -translate-y-1/2 p-1 text-zinc-400 hover:text-zinc-200 cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        )}
      </div>

      {/* Admin AI Reporters Card */}
      {isAdmin && onOpenAiNewsroom && (
        <section className="app-card-shape border border-sky-500/30 bg-sky-500/5 p-4 space-y-2.5">
          <div className="flex items-center gap-2 text-sky-400">
            <Bot className="w-4 h-4 shrink-0" />
            <h3 className="text-sm font-bold">مراسلو الذكاء الاصطناعي</h3>
          </div>
          <p className="text-xs text-zinc-500 dark:text-zinc-400 leading-relaxed">
            انشر أخبار وتحليلات المصارعة تلقائياً عبر حسابات الذكاء الاصطناعي الأربعة.
          </p>
          <button
            type="button"
            onClick={onOpenAiNewsroom}
            className="w-full min-h-[38px] px-3 app-btn-shape border border-[var(--app-accent-border)] bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] text-xs font-bold flex items-center justify-center gap-1.5 cursor-pointer"
          >
            <Sparkles className="w-3.5 h-3.5" />
            <span>نشر أخبار الذكاء الاصطناعي</span>
          </button>
        </section>
      )}

      {/* Promotions Activity Card */}
      <section className="app-card-shape border border-zinc-200 dark:border-zinc-800/80 bg-white dark:bg-[#12141A] p-4 space-y-3">
        <div className="flex items-center gap-2">
          <Flame className="w-4 h-4 text-[var(--app-accent-ink)]" />
          <h3 className="text-sm font-bold text-zinc-900 dark:text-zinc-100">
            الترند في عالم المصارعة
          </h3>
        </div>

        <div className="divide-y divide-zinc-100 dark:divide-zinc-800/70">
          {trendingTags.map(([tag, count]) => (
            <button
              key={tag}
              type="button"
              onClick={() => onSelectHashtag(tag)}
              className="w-full py-2.5 flex items-center justify-between text-right hover:bg-zinc-50 dark:hover:bg-zinc-900/50 -mx-2 px-2 rounded-lg transition-colors cursor-pointer"
            >
              <span className="text-sm font-semibold text-zinc-800 dark:text-zinc-200 font-display tracking-wide" dir="ltr">
                {tag}
              </span>
              <span className="text-xs text-zinc-500 font-mono-tabular">
                {count} {count === 1 ? 'مشاركة' : 'مشاركات'}
              </span>
            </button>
          ))}
        </div>

        <div className="pt-2 border-t border-zinc-100 dark:border-zinc-800/70 flex flex-wrap gap-1.5">
          {(['WWE', 'AEW', 'NXT', 'NJPW', 'TNA'] as Promotion[]).map((promo) => (
            <button
              key={promo}
              type="button"
              onClick={() => onSelectPromotion(promo)}
              className="px-2.5 py-1.5 rounded-lg bg-zinc-100 dark:bg-zinc-900 hover:bg-[var(--app-accent)] hover:text-[var(--app-accent-on)] text-xs font-display font-bold text-zinc-700 dark:text-zinc-300 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
            >
              {promo} · <span className="font-mono-tabular">{promoCounts[promo]}</span>
            </button>
          ))}
        </div>
      </section>

      {/* Who to Follow */}
      <section className="rounded-2xl border border-zinc-200 dark:border-zinc-800/80 bg-white dark:bg-[#12141A] p-4 space-y-3">
        <h3 className="text-sm font-bold text-zinc-900 dark:text-zinc-100">
          حسابات تستحق المتابعة
        </h3>

        {suggestedAccounts.length === 0 ? (
          <p className="text-xs text-zinc-500 py-2">
            ستظهر حسابات عشاق المصارعة ومحللي العروض هنا عند انضمامهم.
          </p>
        ) : (
          <div className="space-y-3">
            {suggestedAccounts.map((acc) => {
              const following = followingIds.has(acc.uid);
              return (
                <div key={acc.uid} className="flex items-center justify-between gap-2.5">
                  <button
                    type="button"
                    onClick={() => onSelectProfile(acc.uid)}
                    className="flex items-center gap-2.5 min-w-0 text-right cursor-pointer group"
                  >
                    <Avatar src={acc.avatarUrl} name={acc.displayName} size="md" />
                    <div className="min-w-0">
                      <div className="flex items-center gap-1">
                        <span className="text-sm font-bold text-zinc-900 dark:text-zinc-100 group-hover:underline truncate">
                          {acc.displayName}
                        </span>
                        {acc.isVerified && <BadgeCheck className="w-3.5 h-3.5 text-amber-500 shrink-0" />}
                        {acc.isAiBot && (
                          <span className="px-1 py-0.5 rounded bg-sky-500/15 text-sky-400 text-[9px] font-bold shrink-0">
                            AI
                          </span>
                        )}
                      </div>
                      <span className="block text-xs text-zinc-500 font-mono-tabular truncate" dir="ltr">
                        @{acc.handle}
                      </span>
                    </div>
                  </button>

                  <button
                    type="button"
                    onClick={() => onToggleFollow(acc.uid)}
                    className={`inline-flex items-center gap-1 min-h-[36px] px-3 rounded-lg text-xs font-bold whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                      following
                        ? 'border border-zinc-300 dark:border-zinc-700 text-zinc-700 dark:text-zinc-300 hover:border-red-500 hover:text-red-500'
                        : 'bg-zinc-900 dark:bg-white text-white dark:text-zinc-900 hover:opacity-90'
                    }`}
                  >
                    {following ? <UserCheck className="w-3.5 h-3.5" /> : <UserPlus className="w-3.5 h-3.5" />}
                    <span>{following ? 'يتابع' : 'متابعة'}</span>
                  </button>
                </div>
              );
            })}
          </div>
        )}
      </section>
    </aside>
  );
}
