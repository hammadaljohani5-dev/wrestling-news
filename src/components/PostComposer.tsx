import React, { useEffect, useRef, useState } from 'react';
import { Film, Link2, Loader2, Send, Upload, Users, X } from 'lucide-react';
import { Avatar } from './Avatar';
import { MediaPlayer } from './MediaPlayer';
import {
  CATEGORY_LABELS,
  MAX_POST_CONTENT,
  PROMOTIONS,
  type ClipType,
  type Community,
  type PostCategory,
  type Promotion,
  type PublicProfile,
} from '../types/wrestling';
import { createWrestlingPost, parseVideoLink, uploadMediaClip } from '../lib/wrestlingService';

interface PostComposerProps {
  profile: PublicProfile | null;
  communities?: Community[];
  defaultCommunityId?: string;
  onRequireAuth: () => void;
  onPostCreated?: () => void;
  compact?: boolean;
  initialClipMode?: boolean;
}

export function PostComposer({
  profile,
  communities = [],
  defaultCommunityId = '',
  onRequireAuth,
  onPostCreated,
  compact = false,
  initialClipMode = false,
}: PostComposerProps) {
  const [content, setContent] = useState('');
  const [promotion, setPromotion] = useState<Promotion>('WWE');
  const [category, setCategory] = useState<PostCategory>(initialClipMode ? 'clip' : 'breaking');
  const [selectedCommunityId, setSelectedCommunityId] = useState<string>(defaultCommunityId);
  const [clipUrl, setClipUrl] = useState('');
  const [clipType, setClipType] = useState<ClipType>('none');
  const [showLinkInput, setShowLinkInput] = useState(false);
  const [linkDraft, setLinkDraft] = useState('');
  const [uploading, setUploading] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const fileInputRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    setSelectedCommunityId(defaultCommunityId);
  }, [defaultCommunityId]);

  const handleFileChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (!profile) {
      onRequireAuth();
      return;
    }

    setErrorMsg(null);
    setUploading(true);
    try {
      const result = await uploadMediaClip(file);
      setClipUrl(result.url);
      setClipType(result.mediaKind === 'image' ? 'image' : 'uploaded');
      if (result.mediaKind === 'video') {
        setCategory('clip');
      }
      setShowLinkInput(false);
      setLinkDraft('');
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'تعذر رفع اللقطة.');
    } finally {
      setUploading(false);
      if (fileInputRef.current) fileInputRef.current.value = '';
    }
  };

  const handleApplyLink = () => {
    setErrorMsg(null);
    const parsed = parseVideoLink(linkDraft);
    if (!parsed.valid || parsed.clipType === 'none') {
      setErrorMsg('يرجى إدخال رابط يوتيوب أو رابط فيديو/صورة مباشر صحيح.');
      return;
    }
    setClipUrl(parsed.normalizedUrl);
    setClipType(parsed.clipType);
    if (parsed.clipType === 'youtube' || parsed.clipType === 'direct_video') {
      setCategory('clip');
    }
    setShowLinkInput(false);
  };

  const clearMedia = () => {
    setClipUrl('');
    setClipType('none');
    setLinkDraft('');
    setShowLinkInput(false);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!profile) {
      onRequireAuth();
      return;
    }
    if (!content.trim()) {
      setErrorMsg('اكتب الخبر أو وصف اللقطة أولاً.');
      return;
    }

    const targetCommunity = communities.find((c) => c.communityId === selectedCommunityId);

    setErrorMsg(null);
    setSubmitting(true);
    try {
      await createWrestlingPost({
        profile,
        content,
        promotion,
        category,
        clipUrl,
        clipType,
        communityId: targetCommunity?.communityId || '',
        communityName: targetCommunity?.name || '',
        communityVisibility: targetCommunity?.visibility || 'public',
        communityAllowedUserIds: targetCommunity?.allowedUserIds || [],
      });
      setContent('');
      clearMedia();
      setCategory('breaking');
      if (onPostCreated) onPostCreated();
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'تعذر نشر المشاركة.');
    } finally {
      setSubmitting(false);
    }
  };

  const remaining = MAX_POST_CONTENT - content.length;

  return (
    <form
      onSubmit={handleSubmit}
      className={`${compact ? 'p-4' : 'p-4 sm:p-5 border-b border-zinc-200 dark:border-zinc-800/80'} bg-white dark:bg-[#12141A]/60`}
    >
      <div className="flex gap-3">
        <Avatar
          src={profile?.avatarUrl}
          name={profile?.displayName || 'W'}
          size="md"
        />

        <div className="flex-1 min-w-0 space-y-3">
          <textarea
            value={content}
            onChange={(e) => setContent(e.target.value.slice(0, MAX_POST_CONTENT))}
            onFocus={() => {
              if (!profile) onRequireAuth();
            }}
            placeholder={
              profile
                ? 'شارك خبراً عاجلاً، نتيجة عرض، أو انشر لقطة مصارعة مثيرة... (#WWE #AEW)'
                : 'سجل دخولك للمشاركة ونشر أخبار ولقطات المصارعة...'
            }
            rows={compact ? 4 : 3}
            className="w-full bg-transparent text-zinc-900 dark:text-zinc-100 placeholder:text-zinc-500 text-base leading-relaxed resize-none focus:outline-none"
          />

          {/* Promotion, Category & Community Controls */}
          <div className="flex flex-wrap items-center gap-2 pt-1">
            <label className="sr-only" htmlFor="composer-promotion">
              الاتحاد
            </label>
            <select
              id="composer-promotion"
              value={promotion}
              onChange={(e) => setPromotion(e.target.value as Promotion)}
              className="h-9 px-3 rounded-lg border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 text-xs font-semibold text-zinc-800 dark:text-zinc-200 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent)] cursor-pointer"
            >
              {PROMOTIONS.map((p) => (
                <option key={p} value={p}>
                  {p}
                </option>
              ))}
            </select>

            <label className="sr-only" htmlFor="composer-category">
              التصنيف
            </label>
            <select
              id="composer-category"
              value={category}
              onChange={(e) => setCategory(e.target.value as PostCategory)}
              className="h-9 px-3 rounded-lg border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 text-xs font-semibold text-zinc-800 dark:text-zinc-200 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent)] cursor-pointer"
            >
              {(Object.keys(CATEGORY_LABELS) as PostCategory[]).map((cat) => (
                <option key={cat} value={cat}>
                  {CATEGORY_LABELS[cat]}
                </option>
              ))}
            </select>

            {communities.length > 0 && (
              <div className="inline-flex items-center gap-1.5 h-9 px-2.5 rounded-lg border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900">
                <Users className="w-3.5 h-3.5 text-[var(--app-accent)] shrink-0" />
                <select
                  aria-label="المجتمع"
                  value={selectedCommunityId}
                  onChange={(e) => setSelectedCommunityId(e.target.value)}
                  className="bg-transparent text-xs font-semibold text-zinc-800 dark:text-zinc-200 focus:outline-none cursor-pointer max-w-[150px]"
                >
                  <option value="">النشر للعامة</option>
                  {communities.map((comm) => (
                    <option key={comm.communityId} value={comm.communityId}>
                      {comm.name}
                    </option>
                  ))}
                </select>
              </div>
            )}
          </div>

          {/* Optional YouTube / Direct Video URL Input */}
          {showLinkInput && (
            <div className="flex items-center gap-2 p-2.5 rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900/70">
              <input
                type="url"
                value={linkDraft}
                onChange={(e) => setLinkDraft(e.target.value)}
                placeholder="الصق رابط فيديو YouTube أو رابط MP4 مباشر..."
                dir="ltr"
                className="flex-1 bg-transparent text-xs text-zinc-900 dark:text-zinc-100 placeholder:text-zinc-500 focus:outline-none"
              />
              <button
                type="button"
                onClick={handleApplyLink}
                className="px-3 py-1.5 rounded-lg bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] text-xs font-semibold whitespace-nowrap shrink-0 cursor-pointer"
              >
                إرفاق
              </button>
              <button
                type="button"
                onClick={() => setShowLinkInput(false)}
                aria-label="إغلاق حقل الرابط"
                className="p-1.5 text-zinc-500 hover:text-zinc-300 cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
          )}

          {/* Media Preview */}
          {clipUrl && clipType !== 'none' && (
            <div className="relative">
              <MediaPlayer clipUrl={clipUrl} clipType={clipType} title="معاينة اللقطة" compact />
              <button
                type="button"
                onClick={clearMedia}
                aria-label="إزالة المرفق"
                className="absolute top-3 right-3 min-w-[36px] min-h-[36px] rounded-lg bg-black/75 hover:bg-black text-white flex items-center justify-center transition-colors cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
          )}

          {errorMsg && (
            <p className="text-xs font-medium text-red-500" role="alert">
              {errorMsg}
            </p>
          )}

          {/* Action Toolbar */}
          <div className="flex items-center justify-between gap-3 pt-2 border-t border-zinc-100 dark:border-zinc-800/70">
            <div className="flex items-center gap-1">
              <input
                ref={fileInputRef}
                type="file"
                accept="video/mp4,video/webm,video/quicktime,image/jpeg,image/png,image/webp"
                onChange={handleFileChange}
                className="hidden"
              />
              <button
                type="button"
                disabled={uploading}
                onClick={() => {
                  if (!profile) {
                    onRequireAuth();
                    return;
                  }
                  fileInputRef.current?.click();
                }}
                className="inline-flex items-center gap-1.5 min-h-[40px] px-3 rounded-lg text-xs font-semibold text-zinc-700 dark:text-zinc-300 hover:bg-zinc-100 dark:hover:bg-zinc-800/80 transition-colors whitespace-nowrap shrink-0 cursor-pointer disabled:opacity-50"
              >
                {uploading ? (
                  <Loader2 className="w-4 h-4 animate-spin text-[var(--app-accent)]" />
                ) : (
                  <Upload className="w-4 h-4 text-[var(--app-accent)]" />
                )}
                <span>{uploading ? 'جاري الرفع...' : 'رفع لقطة / صورة'}</span>
              </button>

              <button
                type="button"
                onClick={() => {
                  if (!profile) {
                    onRequireAuth();
                    return;
                  }
                  setShowLinkInput((v) => !v);
                }}
                className="inline-flex items-center gap-1.5 min-h-[40px] px-3 rounded-lg text-xs font-semibold text-zinc-700 dark:text-zinc-300 hover:bg-zinc-100 dark:hover:bg-zinc-800/80 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
              >
                <Link2 className="w-4 h-4 text-amber-500" />
                <span>رابط فيديو</span>
              </button>
            </div>

            <div className="flex items-center gap-3 shrink-0">
              <span
                className={`text-xs font-mono-tabular ${
                  remaining < 50 ? 'text-amber-500 font-semibold' : 'text-zinc-500'
                }`}
              >
                {remaining}
              </span>
              <button
                type="submit"
                disabled={submitting || uploading || (!content.trim() && Boolean(profile))}
                className="inline-flex items-center gap-2 min-h-[40px] px-5 py-2 rounded-lg bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] disabled:opacity-50 text-[var(--app-accent-on)] text-xs font-bold transition-colors whitespace-nowrap shrink-0 cursor-pointer"
              >
                {submitting ? (
                  <Loader2 className="w-4 h-4 animate-spin" />
                ) : clipType !== 'none' ? (
                  <Film className="w-4 h-4" />
                ) : (
                  <Send className="w-4 h-4" />
                )}
                <span>{submitting ? 'جاري النشر...' : 'نشر'}</span>
              </button>
            </div>
          </div>
        </div>
      </div>
    </form>
  );
}
