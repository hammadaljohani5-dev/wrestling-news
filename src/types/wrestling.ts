import type { Timestamp } from 'firebase/firestore';

export type Promotion = 'WWE' | 'AEW' | 'NXT' | 'NJPW' | 'TNA' | 'عام';
export type FavoritePromotion = 'WWE' | 'AEW' | 'NXT' | 'NJPW' | 'TNA' | 'ALL';
export type PostCategory = 'breaking' | 'clip' | 'analysis' | 'rumor';
export type ClipType = 'none' | 'uploaded' | 'youtube' | 'direct_video' | 'image';

export type NavTab = 'home' | 'explore' | 'communities' | 'clips' | 'bookmarks' | 'profile';
export type FeedFilterTab = 'latest' | 'following' | 'clips' | 'breaking' | 'top';

export const MAX_DISPLAY_NAME = 60;
export const MAX_HANDLE = 32;
export const MAX_BIO = 240;
export const MAX_POST_CONTENT = 600;
export const MAX_COMMENT_CONTENT = 300;
export const MAX_AVATAR_URL = 45000;
export const MAX_CLIP_URL = 180000;
export const MAX_MEDIA_POSTER_URL = 500;
export const MAX_COMMUNITY_NAME = 60;
export const MAX_COMMUNITY_DESC = 240;
export const HANDLE_REGEX = /^[a-zA-Z0-9_]+$/;
export const ID_REGEX = /^[a-zA-Z0-9_\-]+$/;

export const PROMOTIONS: Promotion[] = ['WWE', 'AEW', 'NXT', 'NJPW', 'TNA', 'عام'];

export const ACCENT_COLOR_PRESETS: Array<{ name: string; hex: string }> = [
  { name: 'أحمر الحلبة', hex: '#DC2626' },
  { name: 'أزرق سماكداون', hex: '#2563EB' },
  { name: 'أخضر البطولة', hex: '#059669' },
  { name: 'ذهبي اللقب', hex: '#D97706' },
  { name: 'بنفسجي ملكي', hex: '#9333EA' },
  { name: 'وردي نيون', hex: '#DB2777' },
  { name: 'سماوي كهربائي', hex: '#0891B2' },
  { name: 'برتقالي ناري', hex: '#EA580C' },
];

export const CATEGORY_LABELS: Record<PostCategory, string> = {
  breaking: 'خبر عاجل',
  clip: 'لقطة مميزة',
  analysis: 'نقاش وتحليل',
  rumor: 'إشاعة وتقارير',
};

export interface PublicProfile {
  uid: string;
  displayName: string;
  handle: string;
  bio: string;
  avatarUrl: string;
  favoritePromotion: FavoritePromotion;
  isVerified: boolean;
  isPublic: boolean;
  followersCount: number;
  followingCount: number;
  postsCount: number;
  createdAt?: Timestamp | Date | null;
  updatedAt?: Timestamp | Date | null;
}

export interface Community {
  communityId: string;
  name: string;
  description: string;
  promotion: Promotion;
  accentColor: string;
  bannerUrl: string;
  creatorId: string;
  creatorName: string;
  visibility: 'public';
  membersCount: number;
  postsCount: number;
  createdAt?: Timestamp | Date | null;
  updatedAt?: Timestamp | Date | null;
}

export interface Post {
  postId: string;
  authorId: string;
  authorName: string;
  authorHandle: string;
  authorAvatar: string;
  authorVerified: boolean;
  content: string;
  promotion: Promotion;
  category: PostCategory;
  clipUrl: string;
  clipType: ClipType;
  mediaPosterUrl: string;
  communityId?: string;
  communityName?: string;
  visibility: 'public';
  likesCount: number;
  repostsCount: number;
  commentsCount: number;
  isPinned: boolean;
  createdAt?: Timestamp | Date | null;
  updatedAt?: Timestamp | Date | null;
}

export interface Comment {
  commentId: string;
  postId: string;
  authorId: string;
  authorName: string;
  authorHandle: string;
  authorAvatar: string;
  content: string;
  createdAt?: Timestamp | Date | null;
}

export function formatCountAr(count: number): string {
  const safe = Math.max(0, Math.floor(count || 0));
  if (safe >= 1_000_000) {
    return `${(safe / 1_000_000).toFixed(safe % 1_000_000 === 0 ? 0 : 1)}M`;
  }
  if (safe >= 1_000) {
    return `${(safe / 1_000).toFixed(safe % 1_000 === 0 ? 0 : 1)}K`;
  }
  return String(safe);
}
