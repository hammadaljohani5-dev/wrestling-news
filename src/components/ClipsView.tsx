import React from 'react';
import { Clapperboard, Plus } from 'lucide-react';
import { PostCard } from './PostCard';
import type { Post } from '../types/wrestling';

interface ClipsViewProps {
  posts: Post[];
  currentUid?: string | null;
  isAdmin: boolean;
  likedIds: Set<string>;
  repostedIds: Set<string>;
  bookmarkedIds: Set<string>;
  onOpenComposeClip: () => void;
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

export function ClipsView({
  posts,
  currentUid,
  isAdmin,
  likedIds,
  repostedIds,
  bookmarkedIds,
  onOpenComposeClip,
  onLike,
  onRepost,
  onBookmark,
  onOpenComments,
  onSelectAuthor,
  onSelectHashtag,
  onSelectCommunity,
  onDelete,
  onTogglePin,
}: ClipsViewProps) {
  const clipPosts = posts.filter((p) => p.clipType !== 'none' && Boolean(p.clipUrl));

  return (
    <div>
      <div className="sticky top-[52px] md:top-0 z-20 flex items-center justify-between gap-4 px-4 sm:px-5 py-3.5 bg-white/90 dark:bg-[#0A0B0E]/90 backdrop-blur-md border-b border-zinc-200 dark:border-zinc-800/80">
        <div className="flex items-center gap-2.5 min-w-0">
          <Clapperboard className="w-5 h-5 text-[var(--app-accent)] shrink-0" />
          <div className="min-w-0">
            <h2 className="text-base font-bold text-zinc-900 dark:text-zinc-100 truncate">
              لقطات الحلبة والملخصات
            </h2>
            <p className="text-xs text-zinc-500 font-mono-tabular">
              {clipPosts.length} لقطة منشورة
            </p>
          </div>
        </div>
        <button
          type="button"
          onClick={onOpenComposeClip}
          className="inline-flex items-center gap-1.5 min-h-[40px] px-4 py-2 rounded-lg bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] text-xs font-bold whitespace-nowrap shrink-0 cursor-pointer"
        >
          <Plus className="w-4 h-4" />
          <span>تنزيل لقطة</span>
        </button>
      </div>

      {clipPosts.length === 0 ? (
        <div className="py-16 px-6 text-center space-y-4">
          <div className="w-14 h-14 rounded-2xl bg-[var(--app-accent-soft)] text-[var(--app-accent)] flex items-center justify-center mx-auto">
            <Clapperboard className="w-7 h-7" />
          </div>
          <div className="space-y-1">
            <h3 className="text-base font-bold text-zinc-900 dark:text-zinc-100">
              لا توجد لقطات منشورة بعد
            </h3>
            <p className="text-sm text-zinc-500 max-w-sm mx-auto">
              ارفع لقطة مصارعة مباشرة من جهازك أو أضف رابط فيديو يوتيوب لتظهر هنا فوراً.
            </p>
          </div>
          <button
            type="button"
            onClick={onOpenComposeClip}
            className="inline-flex items-center gap-2 px-5 py-2.5 rounded-lg bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] text-xs font-bold cursor-pointer"
          >
            <Plus className="w-4 h-4" />
            <span>نشر أول لقطة</span>
          </button>
        </div>
      ) : (
        clipPosts.map((post) => (
          <PostCard
            key={post.postId}
            post={post}
            currentUid={currentUid}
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
    </div>
  );
}
