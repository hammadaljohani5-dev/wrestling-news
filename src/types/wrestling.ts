import type { Timestamp } from 'firebase/firestore';

export type Promotion = 'WWE' | 'AEW' | 'NXT' | 'NJPW' | 'TNA' | 'عام';
export type FavoritePromotion = 'WWE' | 'AEW' | 'NXT' | 'NJPW' | 'TNA' | 'ALL';
export type PostCategory = 'breaking' | 'clip' | 'analysis' | 'rumor';
export type ClipType = 'none' | 'uploaded' | 'youtube' | 'direct_video' | 'image';

export type NavTab = 'home' | 'explore' | 'communities' | 'clips' | 'game' | 'bookmarks' | 'profile';
export type FeedFilterTab = 'latest' | 'following' | 'clips' | 'breaking' | 'top';

export type AppFontStyle = 'default' | 'display' | 'classic' | 'mono';
export type AppShapeStyle = 'rounded' | 'sharp' | 'pill';
export type BottomNavStyle = 'glass' | 'solid' | 'accent';
export type CommunityFontStyle = 'default' | 'display' | 'classic' | 'mono';
export type CommunityCardStyle = 'rounded' | 'sharp' | 'banner' | 'glass';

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
export const MAX_COMMUNITY_ALLOWED_USERS = 100;
export const HANDLE_REGEX = /^[a-zA-Z0-9_]+$/;
export const ID_REGEX = /^[a-zA-Z0-9_\-]+$/;

export const PROMOTIONS: Promotion[] = ['WWE', 'AEW', 'NXT', 'NJPW', 'TNA', 'عام'];

export const ACCENT_COLOR_PRESETS: Array<{ name: string; hex: string }> = [
  { name: 'أسود ملكي', hex: '#000000' },
  { name: 'أحمر الحلبة', hex: '#DC2626' },
  { name: 'أزرق سماكداون', hex: '#2563EB' },
  { name: 'أخضر البطولة', hex: '#059669' },
  { name: 'ذهبي اللقب', hex: '#D97706' },
  { name: 'بنفسجي ملكي', hex: '#9333EA' },
  { name: 'وردي نيون', hex: '#DB2777' },
  { name: 'سماوي كهربائي', hex: '#0891B2' },
  { name: 'برتقالي ناري', hex: '#EA580C' },
];

export const APP_FONT_LABELS: Record<AppFontStyle, string> = {
  default: 'عصري متوازن',
  display: 'رياضي بارز',
  classic: 'كلاسيكي صحفي',
  mono: 'تقني رقمي',
};

export const APP_SHAPE_LABELS: Record<AppShapeStyle, string> = {
  rounded: 'ناعم قياسي',
  sharp: 'حواف حادة',
  pill: 'دائري ناعم',
};

export const BOTTOM_NAV_STYLE_LABELS: Record<BottomNavStyle, string> = {
  glass: 'زجاجي شفاف',
  solid: 'داكن/صلب',
  accent: 'بلون التطبيق',
};

export const COMMUNITY_FONT_LABELS: Record<CommunityFontStyle, string> = {
  default: 'خط قياسي',
  display: 'خط عريض بارز',
  classic: 'خط كلاسيكي فاخر',
  mono: 'خط رقمي تقني',
};

export const COMMUNITY_CARD_LABELS: Record<CommunityCardStyle, string> = {
  rounded: 'بطاقة ناعمة',
  sharp: 'إطار حاد',
  banner: 'غلاف سينمائي',
  glass: 'بطاقة زجاجية',
};

export const CATEGORY_LABELS: Record<PostCategory, string> = {
  breaking: 'خبر عاجل',
  clip: 'لقطة مميزة',
  analysis: 'نقاش وتحليل',
  rumor: 'إشاعة وتقارير',
};

export interface AiReporterPersona {
  uid: string;
  displayName: string;
  handle: string;
  bio: string;
  favoritePromotion: FavoritePromotion;
  avatarUrl: string;
}

export const AI_REPORTER_PERSONAS: AiReporterPersona[] = [
  {
    uid: 'ai_ring_insider',
    displayName: 'مراسل الحلبة AI',
    handle: 'ai_ring_insider',
    bio: 'حساب ذكاء اصطناعي ينشر الأخبار العاجلة والكواليس من عروض WWE والمهرجانات الكبرى.',
    favoritePromotion: 'WWE',
    avatarUrl: '/src/assets/images/clip_thumb_championship_1796821504276.jpg',
  },
  {
    uid: 'ai_elite_pulse',
    displayName: 'نبض النخبة AI',
    handle: 'ai_elite_pulse',
    bio: 'حساب ذكاء اصطناعي متخصص في أخبار AEW و NJPW والتعاقدات ونزالات النخبة.',
    favoritePromotion: 'AEW',
    avatarUrl: '/src/assets/images/arena_hero_banner_1796821502724.jpg',
  },
  {
    uid: 'ai_saudi_arena',
    displayName: 'ملعب السعودية AI',
    handle: 'ai_saudi_arena',
    bio: 'حساب ذكاء اصطناعي لتغطية عروض المصارعة في المملكة العربية السعودية وموسم الرياض.',
    favoritePromotion: 'WWE',
    avatarUrl: '/src/assets/images/promo_feature_graphic_1796828142436.jpg',
  },
  {
    uid: 'ai_tactics_lab',
    displayName: 'محلل النزالات AI',
    handle: 'ai_tactics_lab',
    bio: 'حساب ذكاء اصطناعي للتحليل الفني وتوقعات الألقاب ومتابعة مواهب NXT و TNA.',
    favoritePromotion: 'NXT',
    avatarUrl: '/src/assets/images/clip_thumb_slam_1796821504120.jpg',
  },
];

export interface PublicProfile {
  uid: string;
  displayName: string;
  handle: string;
  bio: string;
  avatarUrl: string;
  favoritePromotion: FavoritePromotion;
  isVerified: boolean;
  isPublic: boolean;
  isAiBot?: boolean;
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
  avatarUrl?: string;
  bannerUrl: string;
  fontStyle?: CommunityFontStyle;
  cardStyle?: CommunityCardStyle;
  creatorId: string;
  creatorName: string;
  visibility: 'private' | 'public';
  allowedUserIds?: string[];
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
  authorIsAi?: boolean;
  content: string;
  promotion: Promotion;
  category: PostCategory;
  clipUrl: string;
  clipType: ClipType;
  mediaPosterUrl: string;
  communityId?: string;
  communityName?: string;
  visibility: 'public' | 'community';
  allowedUserIds?: string[];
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
