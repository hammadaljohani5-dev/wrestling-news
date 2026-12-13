import React, { useState } from 'react';
import {
  BadgeCheck,
  Bookmark,
  Bot,
  Check,
  Heart,
  MessageCircle,
  Pin,
  Repeat2,
  Share2,
  Trash2,
  Users,
} from 'lucide-react';
import { Avatar } from './Avatar';
import { MediaPlayer } from './MediaPlayer';
import { CATEGORY_LABELS, formatCountAr, type Post } from '../types/wrestling';
import { formatRelativeTimeAr } from '../lib/wrestlingService';

interface PostCardProps {
  post: Post;
  currentUid?: string | null;
  isAdmin?: boolean;
  isLiked: boolean;
  isReposted: boolean;
  isBookmarked: boolean;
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

export function PostCard({
  post,
  currentUid,
  isAdmin = false,
  isLiked,
  isReposted,
  isBookmarked,
  onLike,
  onRepost,
  onBookmark,
  onOpenComments,
  onSelectAuthor,
  onSelectHashtag,
  onSelectCommunity,
  onDelete,
  onTogglePin,
}: PostCardProps) {
  const [copied, setCopied] = useState(false);
  const canDelete = Boolean(currentUid && (post.authorId === currentUid || isAdmin));

  const handleShare = async (e: React.MouseEvent) => {
    e.stopPropagation();
    const shareUrl = `${window.location.origin}/?post=${encodeURIComponent(post.postId)}`;
    try {
      await navigator.clipboard.writeText(shareUrl);
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    } catch {
      setCopied(false);
    }
  };

  // Render content with clickable hashtags
  const renderRichContent = (text: string) => {
    const parts = text.split(/(#[a-zA-Z0-9_\u0600-\u06FF]+)/g);
    return parts.map((part, idx) => {
      if (part.startsWith('#') && part.length > 1) {
        return (
          <button
            key={`${idx}-${part}`}
            type="button"
            onClick={(e) => {
              e.stopPropagation();
              onSelectHashtag(part);
            }}
            className="text-[var(--app-accent-ink)] hover:underline font-medium cursor-pointer"
          >
            {part}
          </button>
        );
      }
      return <React.Fragment key={idx}>{part}</React.Fragment>;
    });
  };

  return (
    <article className="border-b border-zinc-200 dark:border-zinc-800/80 px-4 py-4 sm:px-5 hover:bg-zinc-50/70 dark:hover:bg-[#12141A]/50 transition-colors">
      {post.isPinned && (
        <div className="flex items-center gap-1.5 text-xs font-semibold text-amber-500 mb-2 pr-12">
          <Pin className="w-3.5 h-3.5" />
          <span>خبر مثبت من الإدارة</span>
        </div>
      )}

      {post.communityId && post.communityName && (
        <div className="mb-2 pr-12">
          <button
            type="button"
            onClick={(e) => {
              e.stopPropagation();
              if (onSelectCommunity && post.communityId) {
                onSelectCommunity(post.communityId);
              }
            }}
            className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-md bg-[var(--app-accent-soft)] text-[var(--app-accent-ink)] text-[11px] font-bold hover:opacity-85 cursor-pointer"
          >
            <Users className="w-3 h-3" />
            <span>{post.communityName}</span>
          </button>
        </div>
      )}

      <div className="flex gap-3">
        <button
          type="button"
          onClick={() => onSelectAuthor(post.authorId)}
          className="shrink-0 self-start cursor-pointer rounded-full focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--app-accent-border)]"
          aria-label={`عرض ملف ${post.authorName}`}
        >
          <Avatar src={post.authorAvatar} name={post.authorName} size="md" />
        </button>

        <div className="flex-1 min-w-0">
          {/* Header Metadata — Clean Unboxed Inline Text with · Separators */}
          <div className="flex items-start justify-between gap-2">
            <div className="flex flex-wrap items-center gap-x-1.5 gap-y-0.5 text-sm min-w-0">
              <button
                type="button"
                onClick={() => onSelectAuthor(post.authorId)}
                className="font-bold text-zinc-900 dark:text-zinc-100 hover:underline inline-flex items-center gap-1 truncate max-w-[180px] cursor-pointer"
              >
                <span className="truncate">{post.authorName}</span>
                {post.authorVerified && (
                  <BadgeCheck className="w-4 h-4 text-amber-500 shrink-0" />
                )}
              </button>
              {post.authorIsAi && (
                <span className="inline-flex items-center gap-0.5 px-1.5 py-0.5 rounded bg-sky-500/15 text-sky-400 text-[10px] font-bold">
                  <Bot className="w-3 h-3" />
                  <span>AI</span>
                </span>
              )}
              <span className="text-xs text-zinc-500 font-mono-tabular truncate" dir="ltr">
                @{post.authorHandle}
              </span>
              <span className="text-zinc-400 dark:text-zinc-600" aria-hidden="true">·</span>
              <span className="text-xs font-display font-bold tracking-wide text-[var(--app-accent-ink)]">
                {post.promotion}
              </span>
              <span className="text-zinc-400 dark:text-zinc-600" aria-hidden="true">·</span>
              <span className="text-xs text-zinc-500 dark:text-zinc-400">
                {CATEGORY_LABELS[post.category] || 'خبر'}
              </span>
              <span className="text-zinc-400 dark:text-zinc-600" aria-hidden="true">·</span>
              <time className="text-xs text-zinc-500 whitespace-nowrap">
                {formatRelativeTimeAr(post.createdAt)}
              </time>
            </div>

            <div className="flex items-center gap-1 shrink-0">
              {isAdmin && (
                <button
                  type="button"
                  onClick={() => onTogglePin(post)}
                  title={post.isPinned ? 'إلغاء التثبيت' : 'تثبيت الخبر'}
                  className={`min-w-[36px] min-h-[36px] rounded-lg flex items-center justify-center transition-colors cursor-pointer ${
                    post.isPinned
                      ? 'text-amber-500 bg-amber-500/10'
                      : 'text-zinc-400 hover:text-amber-500 hover:bg-zinc-100 dark:hover:bg-zinc-800'
                  }`}
                >
                  <Pin className="w-4 h-4" />
                </button>
              )}
              {canDelete && (
                <button
                  type="button"
                  onClick={() => onDelete(post)}
                  title="حذف المشاركة"
                  aria-label="حذف المشاركة"
                  className="min-w-[36px] min-h-[36px] rounded-lg text-zinc-400 hover:text-red-500 hover:bg-red-500/10 flex items-center justify-center transition-colors cursor-pointer"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              )}
            </div>
          </div>

          {/* Post Prose */}
          <p className="mt-1.5 text-[15px] leading-[1.65] text-zinc-800 dark:text-zinc-200 whitespace-pre-wrap break-words">
            {renderRichContent(post.content)}
          </p>

          {/* Clip / Media */}
          <MediaPlayer
            clipUrl={post.clipUrl}
            clipType={post.clipType}
            posterUrl={post.mediaPosterUrl}
            title={`${post.promotion} — ${post.authorName}`}
          />

          {/* Interactive Actions Bar (44px+ Touch Targets) */}
          <div className="mt-3 flex items-center justify-between max-w-md -mr-2">
            <button
              type="button"
              onClick={() => onOpenComments(post)}
              className="group inline-flex items-center gap-1.5 min-h-[44px] px-2.5 rounded-lg text-xs text-zinc-500 hover:text-sky-500 hover:bg-sky-500/10 transition-colors cursor-pointer"
              aria-label="التعليقات"
            >
              <MessageCircle className="w-[18px] h-[18px]" />
              <span className="font-mono-tabular">{formatCountAr(post.commentsCount)}</span>
            </button>

            <button
              type="button"
              onClick={() => onRepost(post)}
              className={`inline-flex items-center gap-1.5 min-h-[44px] px-2.5 rounded-lg text-xs transition-colors cursor-pointer ${
                isReposted
                  ? 'text-emerald-500 font-semibold'
                  : 'text-zinc-500 hover:text-emerald-500 hover:bg-emerald-500/10'
              }`}
              aria-label="إعادة نشر"
            >
              <Repeat2 className="w-[18px] h-[18px]" />
              <span className="font-mono-tabular">{formatCountAr(post.repostsCount)}</span>
            </button>

            <button
              type="button"
              onClick={() => onLike(post)}
              className={`inline-flex items-center gap-1.5 min-h-[44px] px-2.5 rounded-lg text-xs transition-colors cursor-pointer ${
                isLiked
                  ? 'text-[var(--app-accent-ink)] font-semibold'
                  : 'text-zinc-500 hover:text-[var(--app-accent-ink)] hover:bg-[var(--app-accent-soft)]'
              }`}
              aria-label="إعجاب"
            >
              <Heart className={`w-[18px] h-[18px] ${isLiked ? 'fill-[var(--app-accent-ink)]' : ''}`} />
              <span className="font-mono-tabular">{formatCountAr(post.likesCount)}</span>
            </button>

            <button
              type="button"
              onClick={() => onBookmark(post)}
              className={`inline-flex items-center justify-center min-w-[44px] min-h-[44px] rounded-lg transition-colors cursor-pointer ${
                isBookmarked
                  ? 'text-amber-500'
                  : 'text-zinc-500 hover:text-amber-500 hover:bg-amber-500/10'
              }`}
              aria-label="حفظ في المفضلة"
            >
              <Bookmark className={`w-[18px] h-[18px] ${isBookmarked ? 'fill-amber-500' : ''}`} />
            </button>

            <button
              type="button"
              onClick={handleShare}
              className="inline-flex items-center gap-1 min-w-[44px] min-h-[44px] px-2 rounded-lg text-xs text-zinc-500 hover:text-zinc-900 dark:hover:text-zinc-200 hover:bg-zinc-100 dark:hover:bg-zinc-800 transition-colors cursor-pointer"
              aria-label="مشاركة الرابط"
            >
              {copied ? <Check className="w-4 h-4 text-emerald-500" /> : <Share2 className="w-[18px] h-[18px]" />}
            </button>
          </div>
        </div>
      </div>
    </article>
  );
}
