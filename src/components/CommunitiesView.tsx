import React, { useMemo, useRef, useState } from 'react';
import {
  ArrowRight,
  Camera,
  Check,
  Edit3,
  Feather,
  ImagePlus,
  Loader2,
  Lock,
  Plus,
  Search,
  ShieldCheck,
  Sparkles,
  Trash2,
  UserCheck,
  UserPlus,
  Users,
  X,
} from 'lucide-react';
import { Avatar } from './Avatar';
import { PostCard } from './PostCard';
import {
  ACCENT_COLOR_PRESETS,
  COMMUNITY_CARD_LABELS,
  COMMUNITY_FONT_LABELS,
  formatCountAr,
  MAX_AVATAR_URL,
  MAX_COMMUNITY_ALLOWED_USERS,
  MAX_COMMUNITY_DESC,
  MAX_COMMUNITY_NAME,
  PROMOTIONS,
  type Community,
  type CommunityCardStyle,
  type CommunityFontStyle,
  type Post,
  type Promotion,
  type PublicProfile,
} from '../types/wrestling';
import {
  compressImageFileToDataUri,
  createCommunity,
  sanitizeHexColor,
  updateCommunity,
  updateCommunityAccess,
} from '../lib/wrestlingService';

interface CommunitiesViewProps {
  communities: Community[];
  joinedCommunityIds: Set<string>;
  selectedCommunityId: string | null;
  posts: Post[];
  communityPrivatePosts: Post[];
  profiles: PublicProfile[];
  currentProfile: PublicProfile | null;
  isAdmin: boolean;
  likedIds: Set<string>;
  repostedIds: Set<string>;
  bookmarkedIds: Set<string>;
  onSelectCommunity: (communityId: string | null) => void;
  onToggleJoin: (community: Community) => void;
  onCommunityCreated: (community: Community) => void;
  onCommunityUpdated: (community: Community) => void;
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

function getFontClass(fontStyle?: CommunityFontStyle): string {
  switch (fontStyle) {
    case 'display':
      return 'comm-font-display';
    case 'classic':
      return 'comm-font-classic';
    case 'mono':
      return 'comm-font-mono';
    default:
      return 'comm-font-default';
  }
}

function getCardContainerClasses(cardStyle?: CommunityCardStyle): string {
  switch (cardStyle) {
    case 'sharp':
      return 'rounded-none border-2 border-zinc-300 dark:border-zinc-700 bg-white dark:bg-[#12141A]';
    case 'banner':
      return 'rounded-2xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-[#12141A] overflow-hidden shadow-sm';
    case 'glass':
      return 'rounded-3xl border border-zinc-200/70 dark:border-zinc-700/60 bg-white/75 dark:bg-zinc-900/65 backdrop-blur-md';
    default:
      return 'rounded-2xl border border-zinc-200 dark:border-zinc-800/80 bg-white dark:bg-[#12141A]/75';
  }
}

function CommunityEmblem({
  avatarUrl,
  color,
  label,
  size = 'md',
  cardStyle = 'rounded',
}: {
  avatarUrl?: string;
  color: string;
  label: string;
  size?: 'md' | 'lg';
  cardStyle?: CommunityCardStyle;
}) {
  const safeColor = sanitizeHexColor(color, '#DC2626');
  const dims = size === 'lg' ? 'w-14 h-14' : 'w-12 h-12';
  const radiusClass = cardStyle === 'sharp' ? 'rounded-md' : 'rounded-2xl';
  const shortLabel = label.trim().slice(0, 3).toUpperCase() || 'W';

  if (avatarUrl) {
    return (
      <img
        src={avatarUrl}
        alt={label}
        referrerPolicy="no-referrer"
        className={`${dims} ${radiusClass} object-cover border border-zinc-300 dark:border-zinc-700 shrink-0 bg-zinc-900`}
      />
    );
  }

  return (
    <svg viewBox="0 0 48 48" className={`${dims} shrink-0`} aria-hidden="true">
      <rect width="48" height="48" rx={cardStyle === 'sharp' ? '6' : '14'} fill={safeColor} />
      <rect
        x="2"
        y="2"
        width="44"
        height="44"
        rx={cardStyle === 'sharp' ? '4' : '12'}
        fill="none"
        stroke="#FFFFFF"
        strokeOpacity="0.25"
        strokeWidth="1.5"
      />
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
  communityPrivatePosts,
  profiles,
  currentProfile,
  isAdmin,
  likedIds,
  repostedIds,
  bookmarkedIds,
  onSelectCommunity,
  onToggleJoin,
  onCommunityCreated,
  onCommunityUpdated,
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

  const [formModalOpen, setFormModalOpen] = useState(false);
  const [editingCommunity, setEditingCommunity] = useState<Community | null>(null);
  const [seeding, setSeeding] = useState(false);

  const [formName, setFormName] = useState('');
  const [formDesc, setFormDesc] = useState('');
  const [formPromo, setFormPromo] = useState<Promotion>('WWE');
  const [formAccent, setFormAccent] = useState('#DC2626');
  const [formAvatarUrl, setFormAvatarUrl] = useState('');
  const [formBannerUrl, setFormBannerUrl] = useState('');
  const [formFontStyle, setFormFontStyle] = useState<CommunityFontStyle>('default');
  const [formCardStyle, setFormCardStyle] = useState<CommunityCardStyle>('rounded');
  const [formVisibility, setFormVisibility] = useState<'private' | 'public'>('private');
  const [formUploading, setFormUploading] = useState(false);
  const [formSaving, setFormSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const [accessModalOpen, setAccessModalOpen] = useState(false);
  const [accessSearch, setAccessSearch] = useState('');
  const [manualUidInput, setManualUidInput] = useState('');
  const [accessSaving, setAccessSaving] = useState(false);
  const [accessError, setAccessError] = useState<string | null>(null);

  const avatarInputRef = useRef<HTMLInputElement | null>(null);
  const bannerInputRef = useRef<HTMLInputElement | null>(null);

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
    const merged = new Map<string, Post>();
    for (const p of posts) {
      if (p.communityId === selectedCommunity.communityId) {
        merged.set(p.postId, p);
      }
    }
    for (const p of communityPrivatePosts) {
      if (p.communityId === selectedCommunity.communityId) {
        merged.set(p.postId, p);
      }
    }
    return Array.from(merged.values()).sort((a, b) => a.postId.localeCompare(b.postId));
  }, [posts, communityPrivatePosts, selectedCommunity]);

  const openCreateModal = () => {
    if (!currentProfile) {
      onRequireAuth();
      return;
    }
    if (!isAdmin) return;
    setEditingCommunity(null);
    setFormName('');
    setFormDesc('');
    setFormPromo('WWE');
    setFormAccent('#DC2626');
    setFormAvatarUrl('');
    setFormBannerUrl('');
    setFormFontStyle('default');
    setFormCardStyle('rounded');
    setFormVisibility('private');
    setFormError(null);
    setFormModalOpen(true);
  };

  const openEditModal = (community: Community) => {
    if (!isAdmin) return;
    setEditingCommunity(community);
    setFormName(community.name);
    setFormDesc(community.description);
    setFormPromo(community.promotion);
    setFormAccent(community.accentColor || '#DC2626');
    setFormAvatarUrl(community.avatarUrl || '');
    setFormBannerUrl(community.bannerUrl || '');
    setFormFontStyle(community.fontStyle || 'default');
    setFormCardStyle(community.cardStyle || 'rounded');
    setFormVisibility(community.visibility || 'private');
    setFormError(null);
    setFormModalOpen(true);
  };

  const handleImagePick = async (
    e: React.ChangeEvent<HTMLInputElement>,
    target: 'avatar' | 'banner'
  ) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setFormError(null);
    setFormUploading(true);
    try {
      const dataUri = await compressImageFileToDataUri(
        file,
        target === 'banner' ? 640 : 320,
        40000
      );
      if (target === 'avatar') setFormAvatarUrl(dataUri);
      else setFormBannerUrl(dataUri);
    } catch (err) {
      setFormError(err instanceof Error ? err.message : 'تعذر ضغط الصورة المختارة.');
    } finally {
      setFormUploading(false);
      if (target === 'avatar' && avatarInputRef.current) avatarInputRef.current.value = '';
      if (target === 'banner' && bannerInputRef.current) bannerInputRef.current.value = '';
    }
  };

  const handleFormSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!currentProfile) {
      onRequireAuth();
      return;
    }
    if (!isAdmin) return;

    setFormError(null);
    setFormSaving(true);
    try {
      if (editingCommunity) {
        const updated = await updateCommunity(editingCommunity.communityId, {
          name: formName,
          description: formDesc,
          promotion: formPromo,
          accentColor: formAccent,
          avatarUrl: formAvatarUrl,
          bannerUrl: formBannerUrl,
          fontStyle: formFontStyle,
          cardStyle: formCardStyle,
          visibility: formVisibility,
        });
        onCommunityUpdated(updated);
        setFormModalOpen(false);
      } else {
        const created = await createCommunity({
          profile: currentProfile,
          name: formName,
          description: formDesc,
          promotion: formPromo,
          accentColor: formAccent,
          avatarUrl: formAvatarUrl,
          bannerUrl: formBannerUrl,
          fontStyle: formFontStyle,
          cardStyle: formCardStyle,
          visibility: formVisibility,
        });
        onCommunityCreated(created);
        setFormModalOpen(false);
        onSelectCommunity(created.communityId);
      }
    } catch (err) {
      setFormError(err instanceof Error ? err.message : 'تعذر حفظ بيانات المجتمع.');
    } finally {
      setFormSaving(false);
    }
  };

  const handleSeed = async () => {
    if (!currentProfile || !isAdmin) return;
    setSeeding(true);
    try {
      await onSeedCommunities();
    } finally {
      setSeeding(false);
    }
  };

  const handleToggleUserAccess = async (targetUid: string) => {
    if (!selectedCommunity || !isAdmin) return;
    const cleanUid = targetUid.trim();
    if (!cleanUid) return;

    setAccessError(null);
    setAccessSaving(true);
    try {
      const currentAllowed = selectedCommunity.allowedUserIds || [selectedCommunity.creatorId];
      const hasAccess = currentAllowed.includes(cleanUid);
      if (hasAccess && cleanUid === selectedCommunity.creatorId) {
        setAccessError('لا يمكن سحب صلاحية منشئ المجتمع.');
        setAccessSaving(false);
        return;
      }
      const nextAllowed = hasAccess
        ? currentAllowed.filter((id) => id !== cleanUid)
        : [...currentAllowed, cleanUid];

      if (nextAllowed.length > MAX_COMMUNITY_ALLOWED_USERS) {
        setAccessError(`الحد الأقصى للمصرح لهم هو ${MAX_COMMUNITY_ALLOWED_USERS} عضو.`);
        setAccessSaving(false);
        return;
      }

      const updated = await updateCommunityAccess(selectedCommunity.communityId, nextAllowed);
      onCommunityUpdated(updated);
      setManualUidInput('');
    } catch (err) {
      setAccessError(err instanceof Error ? err.message : 'تعذر تحديث صلاحيات الوصول.');
    } finally {
      setAccessSaving(false);
    }
  };

  const filteredAccessProfiles = useMemo(() => {
    const q = accessSearch.trim().toLowerCase();
    return profiles
      .filter((p) => !p.isAiBot)
      .filter((p) => {
        if (!q) return true;
        return (
          p.displayName.toLowerCase().includes(q) ||
          p.handle.toLowerCase().includes(q) ||
          p.uid.toLowerCase().includes(q)
        );
      });
  }, [profiles, accessSearch]);

  const formModal = formModalOpen && isAdmin && (
    <div
      className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4"
      onClick={() => setFormModalOpen(false)}
    >
      <form
        onSubmit={handleFormSubmit}
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-lg max-h-[90vh] overflow-y-auto rounded-2xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-[#12141A] p-5 space-y-4"
      >
        <div className="flex items-center justify-between">
          <h3 className="text-base font-bold text-zinc-900 dark:text-zinc-100">
            {editingCommunity ? 'تعديل شكل وصلاحية المجتمع' : 'إنشاء مجتمع مصارعة جديد'}
          </h3>
          <button
            type="button"
            onClick={() => setFormModalOpen(false)}
            aria-label="إغلاق"
            className="p-1.5 rounded-lg text-zinc-500 hover:bg-zinc-100 dark:hover:bg-zinc-800 cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="space-y-3">
          {/* Community Avatar & Banner Upload */}
          <div className="p-3.5 rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900/60 space-y-3">
            <div className="flex items-center justify-between gap-3">
              <div className="flex items-center gap-3">
                <CommunityEmblem
                  avatarUrl={formAvatarUrl}
                  color={formAccent}
                  label={formPromo}
                  size="lg"
                  cardStyle={formCardStyle}
                />
                <div className="space-y-1">
                  <span className="block text-xs font-bold text-zinc-800 dark:text-zinc-200">
                    صورة أيقونة المجتمع
                  </span>
                  <div className="flex flex-wrap gap-1.5">
                    <input
                      ref={avatarInputRef}
                      type="file"
                      accept="image/jpeg,image/png,image/webp"
                      onChange={(e) => handleImagePick(e, 'avatar')}
                      className="hidden"
                    />
                    <button
                      type="button"
                      disabled={formUploading}
                      onClick={() => avatarInputRef.current?.click()}
                      className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg bg-[var(--app-accent)] text-[var(--app-accent-on)] text-[11px] font-bold cursor-pointer disabled:opacity-50"
                    >
                      <Camera className="w-3.5 h-3.5" />
                      <span>اختيار صورة</span>
                    </button>
                    {formAvatarUrl && (
                      <button
                        type="button"
                        onClick={() => setFormAvatarUrl('')}
                        className="px-2 py-1.5 rounded-lg border border-zinc-300 dark:border-zinc-700 text-[11px] font-semibold text-zinc-500 hover:text-red-500 cursor-pointer"
                      >
                        حذف
                      </button>
                    )}
                  </div>
                </div>
              </div>
            </div>

            <div className="space-y-1.5 pt-1 border-t border-zinc-200/70 dark:border-zinc-800">
              <div className="flex items-center justify-between gap-2">
                <span className="text-xs font-bold text-zinc-800 dark:text-zinc-200">
                  صورة غلاف المجتمع (البانر)
                </span>
                <div className="flex items-center gap-1.5">
                  <input
                    ref={bannerInputRef}
                    type="file"
                    accept="image/jpeg,image/png,image/webp"
                    onChange={(e) => handleImagePick(e, 'banner')}
                    className="hidden"
                  />
                  <button
                    type="button"
                    disabled={formUploading}
                    onClick={() => bannerInputRef.current?.click()}
                    className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-zinc-300 dark:border-zinc-700 text-[11px] font-bold hover:bg-zinc-100 dark:hover:bg-zinc-800 cursor-pointer"
                  >
                    <ImagePlus className="w-3.5 h-3.5 text-[var(--app-accent-ink)]" />
                    <span>رفع غلاف</span>
                  </button>
                  {formBannerUrl && (
                    <button
                      type="button"
                      onClick={() => setFormBannerUrl('')}
                      className="p-1.5 rounded-lg text-zinc-400 hover:text-red-500 cursor-pointer"
                      aria-label="حذف الغلاف"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  )}
                </div>
              </div>
              {formBannerUrl && (
                <img
                  src={formBannerUrl}
                  alt="معاينة الغلاف"
                  className="w-full h-24 object-cover rounded-lg border border-zinc-200 dark:border-zinc-800"
                />
              )}
              <input
                type="url"
                dir="ltr"
                maxLength={MAX_AVATAR_URL}
                value={formBannerUrl.startsWith('data:') ? '' : formBannerUrl}
                onChange={(e) => setFormBannerUrl(e.target.value)}
                placeholder={
                  formBannerUrl.startsWith('data:')
                    ? 'تم تحميل صورة الغلاف من جهازك ✓'
                    : 'أو الصق رابط صورة الغلاف (اختياري)...'
                }
                className="w-full rounded-lg border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-950 px-3 py-1.5 text-xs text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent-border)]"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-zinc-500 mb-1">اسم المجتمع</label>
            <input
              type="text"
              required
              maxLength={MAX_COMMUNITY_NAME}
              value={formName}
              onChange={(e) => setFormName(e.target.value)}
              placeholder="مثال: مجلس نخبة المصارعة الخاص"
              className="w-full rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 px-3.5 py-2.5 text-sm text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent-border)]"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-zinc-500 mb-1">وصف المجتمع</label>
            <textarea
              rows={2}
              maxLength={MAX_COMMUNITY_DESC}
              value={formDesc}
              onChange={(e) => setFormDesc(e.target.value)}
              placeholder="نبذة عن مواضيع النقاش والقوانين داخل المجتمع..."
              className="w-full rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 px-3.5 py-2.5 text-sm text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent-border)] resize-none"
            />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-zinc-500 mb-1">الاتحاد</label>
              <select
                value={formPromo}
                onChange={(e) => setFormPromo(e.target.value as Promotion)}
                className="w-full rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 px-3 py-2 text-xs font-bold text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent-border)]"
              >
                {PROMOTIONS.map((p) => (
                  <option key={p} value={p}>
                    {p}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-xs font-semibold text-zinc-500 mb-1">الخصوصية</label>
              <select
                value={formVisibility}
                onChange={(e) => setFormVisibility(e.target.value as 'private' | 'public')}
                className="w-full rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 px-3 py-2 text-xs font-bold text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent-border)]"
              >
                <option value="private">خاص (للمصرح لهم فقط)</option>
                <option value="public">عام (يظهر للجميع)</option>
              </select>
            </div>
          </div>

          {/* Community Font Style */}
          <div>
            <label className="block text-xs font-semibold text-zinc-500 mb-1.5">خط المجتمع</label>
            <div className="grid grid-cols-2 gap-2">
              {(Object.keys(COMMUNITY_FONT_LABELS) as CommunityFontStyle[]).map((fk) => (
                <button
                  key={fk}
                  type="button"
                  onClick={() => setFormFontStyle(fk)}
                  className={`px-3 py-2 rounded-xl border text-xs font-bold transition-colors cursor-pointer ${getFontClass(fk)} ${
                    formFontStyle === fk
                      ? 'border-[var(--app-accent-border)] bg-[var(--app-accent-soft)] text-[var(--app-accent-ink)]'
                      : 'border-zinc-200 dark:border-zinc-800 text-zinc-600 dark:text-zinc-400'
                  }`}
                >
                  {COMMUNITY_FONT_LABELS[fk]}
                </button>
              ))}
            </div>
          </div>

          {/* Community Card Style */}
          <div>
            <label className="block text-xs font-semibold text-zinc-500 mb-1.5">شكل بطاقة المجتمع</label>
            <div className="grid grid-cols-2 gap-2">
              {(Object.keys(COMMUNITY_CARD_LABELS) as CommunityCardStyle[]).map((ck) => (
                <button
                  key={ck}
                  type="button"
                  onClick={() => setFormCardStyle(ck)}
                  className={`px-3 py-2 rounded-xl border text-xs font-bold transition-colors cursor-pointer ${
                    formCardStyle === ck
                      ? 'border-[var(--app-accent-border)] bg-[var(--app-accent-soft)] text-[var(--app-accent-ink)]'
                      : 'border-zinc-200 dark:border-zinc-800 text-zinc-600 dark:text-zinc-400'
                  }`}
                >
                  {COMMUNITY_CARD_LABELS[ck]}
                </button>
              ))}
            </div>
          </div>

          {/* Color Swatches */}
          <div>
            <label className="block text-xs font-semibold text-zinc-500 mb-1.5">لون شعار المجتمع</label>
            <div className="flex flex-wrap items-center gap-2">
              {ACCENT_COLOR_PRESETS.map((preset) => {
                const selected = formAccent.toUpperCase() === preset.hex.toUpperCase();
                const isBlack = preset.hex.toUpperCase() === '#000000';
                return (
                  <button
                    key={preset.hex}
                    type="button"
                    onClick={() => setFormAccent(preset.hex)}
                    title={preset.name}
                    aria-label={preset.name}
                    className={`relative w-9 h-9 rounded-full flex items-center justify-center transition-transform cursor-pointer ${
                      selected ? 'ring-2 ring-offset-2 ring-zinc-900 dark:ring-white scale-105' : ''
                    }`}
                  >
                    <svg viewBox="0 0 36 36" className="w-9 h-9">
                      <circle
                        cx="18"
                        cy="18"
                        r="16.5"
                        fill={preset.hex}
                        stroke={isBlack ? '#52525B' : 'transparent'}
                        strokeWidth={isBlack ? '1.5' : '0'}
                      />
                    </svg>
                    {selected && <Check className="w-4 h-4 text-white absolute" />}
                  </button>
                );
              })}
            </div>
          </div>
        </div>

        {formError && (
          <p className="text-xs text-red-500 font-medium" role="alert">
            {formError}
          </p>
        )}

        <div className="flex justify-end gap-2 pt-1">
          <button
            type="button"
            onClick={() => setFormModalOpen(false)}
            className="px-4 py-2 rounded-lg text-xs font-semibold text-zinc-600 dark:text-zinc-300 hover:bg-zinc-100 dark:hover:bg-zinc-800 cursor-pointer"
          >
            إلغاء
          </button>
          <button
            type="submit"
            disabled={formSaving || formUploading || !formName.trim()}
            className="inline-flex items-center gap-1.5 px-5 py-2 app-btn-shape border border-[var(--app-accent-border)] bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] disabled:opacity-50 text-[var(--app-accent-on)] text-xs font-bold cursor-pointer"
          >
            {formSaving ? <Loader2 className="w-4 h-4 animate-spin" /> : <Check className="w-4 h-4" />}
            <span>{editingCommunity ? 'حفظ التعديلات' : 'إنشاء المجتمع'}</span>
          </button>
        </div>
      </form>
    </div>
  );

  if (selectedCommunity) {
    const isJoined = joinedCommunityIds.has(selectedCommunity.communityId);
    const fontClass = getFontClass(selectedCommunity.fontStyle);
    const allowedList = selectedCommunity.allowedUserIds || [selectedCommunity.creatorId];

    return (
      <div>
        <div className="sticky top-[52px] md:top-0 z-20 flex items-center justify-between gap-2 px-4 py-3 bg-white/90 dark:bg-[#0A0B0E]/90 backdrop-blur-md border-b border-zinc-200 dark:border-zinc-800/80">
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
              <div className="flex items-center gap-1.5">
                <h2 className={`text-base font-bold text-zinc-900 dark:text-zinc-100 truncate ${fontClass}`}>
                  {selectedCommunity.name}
                </h2>
                {selectedCommunity.visibility === 'private' && (
                  <Lock className="w-3.5 h-3.5 text-amber-500 shrink-0" />
                )}
              </div>
              <p className="text-xs text-zinc-500 font-mono-tabular">
                {formatCountAr(selectedCommunity.membersCount)} عضو · {formatCountAr(selectedCommunity.postsCount)} مشاركة
              </p>
            </div>
          </div>

          <div className="flex items-center gap-1.5 shrink-0">
            {isAdmin && (
              <>
                <button
                  type="button"
                  onClick={() => openEditModal(selectedCommunity)}
                  title="تعديل شكل وصورة المجتمع"
                  className="inline-flex items-center gap-1 min-h-[38px] px-2.5 rounded-lg border border-zinc-300 dark:border-zinc-700 text-xs font-bold text-zinc-700 dark:text-zinc-200 hover:bg-zinc-100 dark:hover:bg-zinc-800 cursor-pointer"
                >
                  <Edit3 className="w-3.5 h-3.5" />
                  <span className="hidden sm:inline">تعديل</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setAccessError(null);
                    setAccessModalOpen(true);
                  }}
                  title="منح صلاحية الوصول للمجتمع"
                  className="inline-flex items-center gap-1 min-h-[38px] px-2.5 rounded-lg border border-amber-500/40 bg-amber-500/10 text-amber-500 text-xs font-bold hover:bg-amber-500/20 cursor-pointer"
                >
                  <ShieldCheck className="w-3.5 h-3.5" />
                  <span>الصلاحيات ({allowedList.length})</span>
                </button>
              </>
            )}

            <button
              type="button"
              onClick={() => {
                if (!currentProfile) {
                  onRequireAuth();
                  return;
                }
                onComposeInCommunity(selectedCommunity);
              }}
              className="inline-flex items-center gap-1.5 min-h-[38px] px-3.5 app-btn-shape border border-[var(--app-accent-border)] bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] text-xs font-bold whitespace-nowrap shrink-0 cursor-pointer"
            >
              <Feather className="w-3.5 h-3.5" />
              <span>نشر بالمجتمع</span>
            </button>
          </div>
        </div>

        {/* Community Banner & Styled Header */}
        <div className={`border-b border-zinc-200 dark:border-zinc-800/80 bg-zinc-50/70 dark:bg-[#12141A]/70 ${fontClass}`}>
          {selectedCommunity.bannerUrl && (
            <div className="relative h-36 sm:h-44 overflow-hidden bg-zinc-900">
              <img
                src={selectedCommunity.bannerUrl}
                alt={selectedCommunity.name}
                referrerPolicy="no-referrer"
                className="w-full h-full object-cover"
              />
              <div className="absolute inset-0 bg-gradient-to-t from-black/75 via-black/20 to-transparent" />
            </div>
          )}

          <div className="p-5 space-y-3">
            <div className="flex items-start justify-between gap-3">
              <div className="flex items-center gap-3 min-w-0">
                <CommunityEmblem
                  avatarUrl={selectedCommunity.avatarUrl}
                  color={selectedCommunity.accentColor}
                  label={selectedCommunity.promotion}
                  size="lg"
                  cardStyle={selectedCommunity.cardStyle}
                />
                <div className="min-w-0">
                  <div className="flex items-center gap-2">
                    <h1 className="text-lg font-extrabold text-zinc-900 dark:text-zinc-100 truncate">
                      {selectedCommunity.name}
                    </h1>
                    {selectedCommunity.visibility === 'private' && (
                      <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md bg-amber-500/15 text-amber-500 text-[10px] font-bold shrink-0">
                        <Lock className="w-3 h-3" />
                        <span>خاص</span>
                      </span>
                    )}
                  </div>
                  <div className="flex flex-wrap items-center gap-2 text-xs text-zinc-500 mt-0.5">
                    <span className="font-display font-bold text-[var(--app-accent-ink)]">
                      {selectedCommunity.promotion}
                    </span>
                    <span aria-hidden="true">·</span>
                    <span>بواسطة {selectedCommunity.creatorName}</span>
                    {selectedCommunity.cardStyle && (
                      <>
                        <span aria-hidden="true">·</span>
                        <span>{COMMUNITY_CARD_LABELS[selectedCommunity.cardStyle]}</span>
                      </>
                    )}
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
                className={`min-h-[38px] px-4 app-btn-shape text-xs font-bold whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                  isJoined
                    ? 'border border-zinc-300 dark:border-zinc-700 text-zinc-800 dark:text-zinc-200 hover:border-red-500 hover:text-red-500'
                    : 'border border-[var(--app-accent-border)] bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)]'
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
        </div>

        {/* Community Feed */}
        {communityPosts.length === 0 ? (
          <div className="py-16 px-6 text-center space-y-3">
            <Users className="w-8 h-8 text-[var(--app-accent-ink)] mx-auto" />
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
              className="inline-flex items-center gap-1.5 px-4 py-2 app-btn-shape border border-[var(--app-accent-border)] bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] text-xs font-bold cursor-pointer"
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

        {/* Admin Access Management Modal */}
        {accessModalOpen && isAdmin && (
          <div
            className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4"
            onClick={() => setAccessModalOpen(false)}
          >
            <div
              onClick={(e) => e.stopPropagation()}
              className="w-full max-w-md max-h-[88vh] flex flex-col rounded-2xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-[#12141A] overflow-hidden"
            >
              <div className="flex items-center justify-between px-5 py-4 border-b border-zinc-200 dark:border-zinc-800">
                <div className="flex items-center gap-2">
                  <ShieldCheck className="w-5 h-5 text-amber-500" />
                  <div>
                    <h3 className="text-sm font-bold text-zinc-900 dark:text-zinc-100">
                      منح صلاحية مشاهدة المجتمع
                    </h3>
                    <p className="text-[11px] text-zinc-500 font-mono-tabular">
                      {allowedList.length} / {MAX_COMMUNITY_ALLOWED_USERS} مصرح لهم
                    </p>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => setAccessModalOpen(false)}
                  aria-label="إغلاق"
                  className="p-1.5 rounded-lg text-zinc-500 hover:bg-zinc-100 dark:hover:bg-zinc-800 cursor-pointer"
                >
                  <X className="w-5 h-5" />
                </button>
              </div>

              <div className="p-4 space-y-3 border-b border-zinc-200 dark:border-zinc-800">
                <div className="relative">
                  <Search className="w-4 h-4 text-zinc-400 absolute right-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                  <input
                    type="search"
                    value={accessSearch}
                    onChange={(e) => setAccessSearch(e.target.value)}
                    placeholder="ابحث بالاسم أو @handle..."
                    className="w-full h-9 pr-9 pl-3 rounded-lg border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 text-xs text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent-border)]"
                  />
                </div>

                <div className="flex items-center gap-2">
                  <input
                    type="text"
                    dir="ltr"
                    value={manualUidInput}
                    onChange={(e) => setManualUidInput(e.target.value)}
                    placeholder="أو الصق UID المستخدم مباشرة..."
                    className="flex-1 h-9 px-3 rounded-lg border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900 text-xs font-mono-tabular text-zinc-900 dark:text-zinc-100 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent-border)]"
                  />
                  <button
                    type="button"
                    disabled={accessSaving || !manualUidInput.trim()}
                    onClick={() => handleToggleUserAccess(manualUidInput)}
                    className="h-9 px-3 rounded-lg bg-[var(--app-accent)] text-[var(--app-accent-on)] text-xs font-bold disabled:opacity-50 cursor-pointer shrink-0"
                  >
                    منح
                  </button>
                </div>

                {accessError && (
                  <p className="text-xs text-red-500 font-medium" role="alert">
                    {accessError}
                  </p>
                )}
              </div>

              <div className="flex-1 overflow-y-auto divide-y divide-zinc-100 dark:divide-zinc-800/70">
                {filteredAccessProfiles.length === 0 ? (
                  <p className="py-10 text-center text-xs text-zinc-500">
                    لا توجد حسابات مطابقة للبحث.
                  </p>
                ) : (
                  filteredAccessProfiles.map((member) => {
                    const isAllowed = allowedList.includes(member.uid);
                    const isOwner = member.uid === selectedCommunity.creatorId;
                    return (
                      <div
                        key={member.uid}
                        className="px-4 py-3 flex items-center justify-between gap-2"
                      >
                        <div className="flex items-center gap-2.5 min-w-0">
                          <Avatar src={member.avatarUrl} name={member.displayName} size="sm" />
                          <div className="min-w-0">
                            <p className="text-xs font-bold text-zinc-900 dark:text-zinc-100 truncate">
                              {member.displayName}
                            </p>
                            <p className="text-[11px] text-zinc-500 font-mono-tabular truncate" dir="ltr">
                              @{member.handle}
                            </p>
                          </div>
                        </div>

                        {isOwner ? (
                          <span className="px-2.5 py-1 rounded-lg bg-amber-500/15 text-amber-500 text-[11px] font-bold">
                            المشرف المنشئ
                          </span>
                        ) : (
                          <button
                            type="button"
                            disabled={accessSaving}
                            onClick={() => handleToggleUserAccess(member.uid)}
                            className={`inline-flex items-center gap-1 px-3 py-1.5 rounded-lg text-[11px] font-bold transition-colors cursor-pointer shrink-0 ${
                              isAllowed
                                ? 'bg-emerald-500/15 text-emerald-500 border border-emerald-500/30 hover:bg-red-500/10 hover:text-red-500 hover:border-red-500/30'
                                : 'bg-zinc-100 dark:bg-zinc-800 text-zinc-700 dark:text-zinc-200 hover:bg-[var(--app-accent)] hover:text-[var(--app-accent-on)]'
                            }`}
                          >
                            {isAllowed ? (
                              <>
                                <UserCheck className="w-3.5 h-3.5" />
                                <span>مصرح له ✓</span>
                              </>
                            ) : (
                              <>
                                <UserPlus className="w-3.5 h-3.5" />
                                <span>منح صلاحية</span>
                              </>
                            )}
                          </button>
                        )}
                      </div>
                    );
                  })
                )}
              </div>
            </div>
          </div>
        )}

        {formModal}
      </div>
    );
  }

  return (
    <div>
      {/* Communities Sticky Header */}
      <div className="sticky top-[52px] md:top-0 z-20 bg-white/90 dark:bg-[#0A0B0E]/90 backdrop-blur-md border-b border-zinc-200 dark:border-zinc-800/80 px-4 py-3.5 space-y-3">
        <div className="flex items-center justify-between gap-3">
          <div className="flex items-center gap-2.5 min-w-0">
            <Users className="w-5 h-5 text-[var(--app-accent-ink)] shrink-0" />
            <div>
              <h2 className="text-base font-bold text-zinc-900 dark:text-zinc-100">
                مجتمعات المصارعة
              </h2>
              <p className="text-xs text-zinc-500">
                {isAdmin
                  ? 'إدارة المجتمعات الخاصة وتخصيص صورها وخطوطها ومنح صلاحيات الوصول'
                  : 'المجتمعات الخاصة المصرح لك بالدخول إليها من الإدارة'}
              </p>
            </div>
          </div>
          {isAdmin && (
            <button
              type="button"
              onClick={openCreateModal}
              className="inline-flex items-center gap-1.5 min-h-[38px] px-3.5 app-btn-shape border border-[var(--app-accent-border)] bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] text-xs font-bold whitespace-nowrap shrink-0 cursor-pointer"
            >
              <Plus className="w-4 h-4" />
              <span>مجتمع جديد</span>
            </button>
          )}
        </div>

        {/* Search */}
        <div className="relative">
          <Search className="w-4 h-4 text-zinc-400 absolute right-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
          <input
            type="search"
            value={searchText}
            onChange={(e) => setSearchText(e.target.value)}
            placeholder="ابحث عن مجتمع WWE أو AEW أو نقاش..."
            className="w-full h-10 pr-10 pl-8 rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-[#12141A] text-sm text-zinc-900 dark:text-zinc-100 placeholder:text-zinc-500 focus:outline-none focus:ring-2 focus:ring-[var(--app-accent-border)]"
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
              className={`px-3 py-1 app-btn-shape text-xs font-bold transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                filterMode === key
                  ? 'border border-[var(--app-accent-border)] bg-[var(--app-accent)] text-[var(--app-accent-on)]'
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
          <div className="w-14 h-14 rounded-2xl bg-[var(--app-accent-soft)] text-[var(--app-accent-ink)] flex items-center justify-center mx-auto">
            {isAdmin ? <Users className="w-7 h-7" /> : <Lock className="w-7 h-7" />}
          </div>
          <div className="space-y-1">
            <h3 className="text-base font-bold text-zinc-900 dark:text-zinc-100">
              {communities.length === 0
                ? isAdmin
                  ? 'لا توجد مجتمعات منشورة بعد'
                  : 'المجتمعات خاصة بالإدارة'
                : 'لا توجد مجتمعات مطابقة'}
            </h3>
            <p className="text-sm text-zinc-500 max-w-sm mx-auto">
              {communities.length === 0
                ? isAdmin
                  ? 'أنشئ أول مجتمع خاص بصورة وخط وشكل مخصص، ثم امنح الأعضاء صلاحية مشاهدته.'
                  : currentProfile
                    ? 'تظهر المجتمعات هنا فقط للأعضاء الذين تمنحهم الإدارة صلاحية الوصول.'
                    : 'سجل دخولك لكي تتمكن الإدارة من منح حسابك صلاحية مشاهدة المجتمعات الخاصة.'
                : 'جرب تغيير البحث أو الفلتر لعرض المجتمعات الأخرى.'}
            </p>
          </div>
          {communities.length === 0 && isAdmin && (
            <div className="flex flex-wrap items-center justify-center gap-2.5">
              <button
                type="button"
                disabled={seeding}
                onClick={handleSeed}
                className="inline-flex items-center gap-2 px-4 py-2.5 app-btn-shape border border-[var(--app-accent-border)] bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] disabled:opacity-50 text-[var(--app-accent-on)] text-xs font-bold cursor-pointer"
              >
                {seeding ? <Loader2 className="w-4 h-4 animate-spin" /> : <Sparkles className="w-4 h-4" />}
                <span>إنشاء مجتمعات خاصة افتراضية</span>
              </button>
              <button
                type="button"
                onClick={openCreateModal}
                className="inline-flex items-center gap-1.5 px-4 py-2.5 app-btn-shape border border-zinc-300 dark:border-zinc-700 text-xs font-bold hover:bg-zinc-100 dark:hover:bg-zinc-900 cursor-pointer"
              >
                <Plus className="w-4 h-4" />
                <span>إنشاء مجتمع مخصص</span>
              </button>
            </div>
          )}
          {!currentProfile && (
            <button
              type="button"
              onClick={onRequireAuth}
              className="px-5 py-2.5 app-btn-shape border border-[var(--app-accent-border)] bg-[var(--app-accent)] text-[var(--app-accent-on)] text-xs font-bold cursor-pointer"
            >
              تسجيل الدخول
            </button>
          )}
        </div>
      ) : (
        <div className="p-3 sm:p-4 space-y-3">
          {filteredCommunities.map((community) => {
            const isJoined = joinedCommunityIds.has(community.communityId);
            const fontClass = getFontClass(community.fontStyle);
            const cardClasses = getCardContainerClasses(community.cardStyle);
            const isBannerStyle = community.cardStyle === 'banner' || Boolean(community.bannerUrl);

            return (
              <div
                key={community.communityId}
                onClick={() => onSelectCommunity(community.communityId)}
                className={`${cardClasses} ${fontClass} hover:border-[var(--app-accent-border)] transition-colors cursor-pointer overflow-hidden`}
              >
                {isBannerStyle && community.bannerUrl && (
                  <div className="relative h-28 bg-zinc-900 overflow-hidden">
                    <img
                      src={community.bannerUrl}
                      alt={community.name}
                      referrerPolicy="no-referrer"
                      className="w-full h-full object-cover"
                    />
                    <div className="absolute inset-0 bg-gradient-to-t from-black/75 via-black/15 to-transparent" />
                  </div>
                )}

                <div className="p-4 flex items-start gap-3.5">
                  <CommunityEmblem
                    avatarUrl={community.avatarUrl}
                    color={community.accentColor}
                    label={community.promotion}
                    cardStyle={community.cardStyle}
                  />

                  <div className="flex-1 min-w-0 space-y-1.5">
                    <div className="flex items-start justify-between gap-2">
                      <div className="min-w-0">
                        <div className="flex items-center gap-1.5">
                          <h3 className="text-sm sm:text-base font-bold text-zinc-900 dark:text-zinc-100 truncate">
                            {community.name}
                          </h3>
                          {community.visibility === 'private' && (
                            <Lock className="w-3.5 h-3.5 text-amber-500 shrink-0" />
                          )}
                        </div>
                        <div className="flex flex-wrap items-center gap-2 text-xs text-zinc-500">
                          <span className="font-display font-bold text-[var(--app-accent-ink)]">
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

                      <div className="flex items-center gap-1.5 shrink-0">
                        {isAdmin && (
                          <button
                            type="button"
                            onClick={(e) => {
                              e.stopPropagation();
                              openEditModal(community);
                            }}
                            aria-label="تعديل المجتمع"
                            className="min-w-[34px] min-h-[34px] rounded-lg border border-zinc-200 dark:border-zinc-700 flex items-center justify-center text-zinc-500 hover:text-[var(--app-accent-ink)] cursor-pointer"
                          >
                            <Edit3 className="w-3.5 h-3.5" />
                          </button>
                        )}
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
                          className={`min-h-[34px] px-3.5 app-btn-shape text-xs font-bold whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                            isJoined
                              ? 'border border-zinc-300 dark:border-zinc-700 text-zinc-700 dark:text-zinc-300 hover:border-red-500 hover:text-red-500'
                              : 'border border-[var(--app-accent-border)] bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)]'
                          }`}
                        >
                          {isJoined ? 'منضم ✓' : 'انضمام'}
                        </button>
                      </div>
                    </div>

                    {community.description && (
                      <p className="text-xs sm:text-sm text-zinc-600 dark:text-zinc-400 line-clamp-2 leading-relaxed">
                        {community.description}
                      </p>
                    )}
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {formModal}
    </div>
  );
}
