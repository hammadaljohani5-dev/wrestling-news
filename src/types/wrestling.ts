import type { Timestamp } from 'firebase/firestore';

export type Promotion = 'WWE' | 'AEW' | 'NXT' | 'NJPW' | 'TNA' | 'عام';
export type FavoritePromotion = 'WWE' | 'AEW' | 'NXT' | 'NJPW' | 'TNA' | 'ALL';
export type PostCategory = 'breaking' | 'clip' | 'analysis' | 'rumor';
export type ClipType = 'none' | 'uploaded' | 'youtube' | 'direct_video' | 'image';

export type NavTab = 'home' | 'explore' | 'clips' | 'bookmarks' | 'profile';
export type FeedFilterTab = 'latest' | 'following' | 'clips' | 'breaking' | 'top';

export const MAX_DISPLAY_NAME = 60;
export const MAX_HANDLE = 32;
export const MAX_BIO = 240;
export const MAX_POST_CONTENT = 600;
export const MAX_COMMENT_CONTENT = 300;
export const MAX_CLIP_URL = 500;
export const HANDLE_REGEX = /^[a-zA-Z0-9_]+$/;
export const ID_REGEX = /^[a-zA-Z0-9_\-]+$/;

export const PROMOTIONS: Promotion[] = ['WWE', 'AEW', 'NXT', 'NJPW', 'TNA', 'عام'];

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
