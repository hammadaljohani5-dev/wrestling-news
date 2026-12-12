import React, { useEffect, useState } from 'react';
import { Loader2, Send, Trash2, X } from 'lucide-react';
import { Avatar } from './Avatar';
import { MediaPlayer } from './MediaPlayer';
import {
  MAX_COMMENT_CONTENT,
  type Comment,
  type Post,
  type PublicProfile,
} from '../types/wrestling';
import {
  addPostComment,
  deletePostComment,
  fetchPostComments,
  formatRelativeTimeAr,
} from '../lib/wrestlingService';

interface CommentsDrawerProps {
  post: Post | null;
  profile: PublicProfile | null;
  isAdmin?: boolean;
  onClose: () => void;
  onRequireAuth: () => void;
}

export function CommentsDrawer({
  post,
  profile,
  isAdmin = false,
  onClose,
  onRequireAuth,
}: CommentsDrawerProps) {
  const [comments, setComments] = useState<Comment[]>([]);
  const [loading, setLoading] = useState(false);
  const [replyText, setReplyText] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useEffect(() => {
    if (!post) return;
    let active = true;
    setLoading(true);
    setErrorMsg(null);
    fetchPostComments(post.postId)
      .then((list) => {
        if (active) setComments(list);
      })
      .catch((err) => {
        if (active) setErrorMsg(err instanceof Error ? err.message : 'تعذر تحميل التعليقات.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [post?.postId]);

  if (!post) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!profile) {
      onRequireAuth();
      return;
    }
    if (!replyText.trim()) return;
    setSubmitting(true);
    setErrorMsg(null);
    try {
      const created = await addPostComment(post.postId, profile, replyText);
      setComments((prev) => [created, ...prev]);
      setReplyText('');
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'تعذر إضافة التعليق.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeleteComment = async (commentId: string) => {
    try {
      await deletePostComment(post.postId, commentId);
      setComments((prev) => prev.filter((c) => c.commentId !== commentId));
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'تعذر حذف التعليق.');
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 bg-black/70 backdrop-blur-sm flex items-end sm:items-center justify-center p-0 sm:p-4"
      onClick={onClose}
    >
      <div
        className="w-full sm:max-w-xl max-h-[90vh] rounded-t-2xl sm:rounded-2xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-[#12141A] flex flex-col overflow-hidden"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between px-5 py-3.5 border-b border-zinc-200 dark:border-zinc-800">
          <h3 className="text-base font-bold text-zinc-900 dark:text-zinc-100">
            الردود والنقاش
          </h3>
          <button
            type="button"
            onClick={onClose}
            aria-label="إغلاق"
            className="min-w-[40px] min-h-[40px] rounded-lg hover:bg-zinc-100 dark:hover:bg-zinc-800 flex items-center justify-center text-zinc-500 cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="flex-1 overflow-y-auto p-5 space-y-5">
          {/* Original Post Context */}
          <div className="pb-4 border-b border-zinc-200 dark:border-zinc-800">
            <div className="flex items-center gap-2.5 mb-2">
              <Avatar src={post.authorAvatar} name={post.authorName} size="sm" />
              <div className="flex items-center gap-1.5 text-sm">
                <span className="font-bold text-zinc-900 dark:text-zinc-100">
                  {post.authorName}
                </span>
                <span className="text-xs text-zinc-500 font-mono-tabular" dir="ltr">
                  @{post.authorHandle}
                </span>
                <span className="text-zinc-500">·</span>
                <span className="text-xs font-display font-bold text-[var(--app-accent)]">
                  {post.promotion}
                </span>
              </div>
            </div>
            <p className="text-sm leading-relaxed text-zinc-800 dark:text-zinc-200 whitespace-pre-wrap">
              {post.content}
            </p>
            <MediaPlayer
              clipUrl={post.clipUrl}
              clipType={post.clipType}
              posterUrl={post.mediaPosterUrl}
              compact
            />
          </div>

          {/* Reply Form */}
          <form onSubmit={handleSubmit} className="flex gap-2.5 items-start">
            <Avatar src={profile?.avatarUrl} name={profile?.displayName || 'W'} size="sm" />
            <div className="flex-1 space-y-2">
              <textarea
                value={replyText}
                onChange={(e) => setReplyText(e.target.value.slice(0, MAX_COMMENT_CONTENT))}
                onFocus={() => {
                  if (!profile) onRequireAuth();
                }}
                placeholder={profile ? 'أضف تعليقك أو تحليلك...' : 'سجل دخولك لإضافة تعليق...'}
                rows={2}
                className="w-full rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900/70 px-3.5 py-2.5 text-sm text-zinc-900 dark:text-zinc-100 placeholder:text-zinc-500 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent)] resize-none"
              />
              <div className="flex items-center justify-between">
                <span className="text-xs text-zinc-500 font-mono-tabular">
                  {MAX_COMMENT_CONTENT - replyText.length}
                </span>
                <button
                  type="submit"
                  disabled={submitting || (!replyText.trim() && Boolean(profile))}
                  className="inline-flex items-center gap-1.5 min-h-[38px] px-4 py-1.5 rounded-lg bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] disabled:opacity-50 text-[var(--app-accent-on)] text-xs font-bold transition-colors cursor-pointer"
                >
                  {submitting ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Send className="w-3.5 h-3.5" />}
                  <span>رد</span>
                </button>
              </div>
            </div>
          </form>

          {errorMsg && (
            <p className="text-xs text-red-500 font-medium" role="alert">
              {errorMsg}
            </p>
          )}

          {/* Comments List */}
          {loading ? (
            <div className="py-8 flex justify-center">
              <Loader2 className="w-6 h-6 animate-spin text-[var(--app-accent)]" />
            </div>
          ) : comments.length === 0 ? (
            <p className="py-6 text-center text-sm text-zinc-500">
              لا توجد ردود حتى الآن. كن أول من يعلق على هذا الحدث.
            </p>
          ) : (
            <div className="space-y-4">
              {comments.map((comment) => {
                const canDelete = Boolean(
                  profile && (comment.authorId === profile.uid || isAdmin)
                );
                return (
                  <div
                    key={comment.commentId}
                    className="flex gap-3 pt-3 border-t border-zinc-100 dark:border-zinc-800/70"
                  >
                    <Avatar src={comment.authorAvatar} name={comment.authorName} size="sm" />
                    <div className="flex-1 min-w-0">
                      <div className="flex items-center justify-between gap-2">
                        <div className="flex items-center gap-1.5 text-xs">
                          <span className="font-bold text-zinc-900 dark:text-zinc-100">
                            {comment.authorName}
                          </span>
                          <span className="text-zinc-500 font-mono-tabular" dir="ltr">
                            @{comment.authorHandle}
                          </span>
                          <span className="text-zinc-500">·</span>
                          <span className="text-zinc-500">
                            {formatRelativeTimeAr(comment.createdAt)}
                          </span>
                        </div>
                        {canDelete && (
                          <button
                            type="button"
                            onClick={() => handleDeleteComment(comment.commentId)}
                            aria-label="حذف التعليق"
                            className="p-1.5 text-zinc-400 hover:text-red-500 rounded-md cursor-pointer"
                          >
                            <Trash2 className="w-3.5 h-3.5" />
                          </button>
                        )}
                      </div>
                      <p className="mt-1 text-sm text-zinc-800 dark:text-zinc-200 whitespace-pre-wrap break-words">
                        {comment.content}
                      </p>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
