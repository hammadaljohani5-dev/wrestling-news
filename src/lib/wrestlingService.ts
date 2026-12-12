import type { User } from 'firebase/auth';
import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  increment,
  limit,
  onSnapshot,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  writeBatch,
} from 'firebase/firestore';
import { ADMIN_EMAIL, db, handleFirestoreError, OperationType } from './firebase';
import {
  HANDLE_REGEX,
  MAX_AVATAR_URL,
  MAX_BIO,
  MAX_CLIP_URL,
  MAX_COMMENT_CONTENT,
  MAX_COMMUNITY_DESC,
  MAX_COMMUNITY_NAME,
  MAX_DISPLAY_NAME,
  MAX_HANDLE,
  MAX_MEDIA_POSTER_URL,
  MAX_POST_CONTENT,
  type ClipType,
  type Comment,
  type Community,
  type FavoritePromotion,
  type Post,
  type PostCategory,
  type Promotion,
  type PublicProfile,
} from '../types/wrestling';

export function generateReverseId(): string {
  const rev = String(9999999999999 - Date.now()).padStart(13, '0');
  const rand = Math.random().toString(36).slice(2, 8);
  return `${rev}_${rand}`;
}

export function sanitizeHandle(raw: string, fallbackUid: string): string {
  const cleaned = raw
    .replace(/[^a-zA-Z0-9_]/g, '_')
    .replace(/_+/g, '_')
    .replace(/^_+|_+$/g, '');
  if (cleaned.length >= 2 && HANDLE_REGEX.test(cleaned)) {
    return cleaned.slice(0, MAX_HANDLE);
  }
  return `wrestler_${fallbackUid.slice(0, 6)}`.slice(0, MAX_HANDLE);
}

export function sanitizeHexColor(raw: string, fallback = '#DC2626'): string {
  const trimmed = raw.trim().toUpperCase();
  return /^#[0-9A-F]{6}$/.test(trimmed) ? trimmed : fallback;
}

export function sanitizeAvatarUrl(raw?: string | null): string {
  const trimmed = (raw || '').trim();
  if (!trimmed) return '';
  const allowed =
    trimmed.startsWith('https://') ||
    trimmed.startsWith('http://') ||
    trimmed.startsWith('data:image/') ||
    trimmed.startsWith('/uploads/') ||
    trimmed.startsWith('/src/assets/');
  if (!allowed || trimmed.length > MAX_AVATAR_URL) {
    return '';
  }
  return trimmed;
}

export function applyAccentTheme(hexColor: string): string {
  const validHex = sanitizeHexColor(hexColor, '#DC2626');
  const r = parseInt(validHex.slice(1, 3), 16);
  const g = parseInt(validHex.slice(3, 5), 16);
  const b = parseInt(validHex.slice(5, 7), 16);

  const hoverR = Math.max(0, Math.round(r * 0.84));
  const hoverG = Math.max(0, Math.round(g * 0.84));
  const hoverB = Math.max(0, Math.round(b * 0.84));
  const hoverHex = `#${hoverR.toString(16).padStart(2, '0')}${hoverG.toString(16).padStart(2, '0')}${hoverB.toString(16).padStart(2, '0')}`;

  const luminance = (0.299 * r + 0.587 * g + 0.114 * b) / 255;
  const onAccent = luminance > 0.62 ? '#0A0B0E' : '#FFFFFF';

  if (typeof document !== 'undefined') {
    const root = document.documentElement.style;
    root.setProperty('--app-accent', validHex);
    root.setProperty('--app-accent-hover', hoverHex);
    root.setProperty('--app-accent-soft', `rgba(${r}, ${g}, ${b}, 0.14)`);
    root.setProperty('--app-accent-on', onAccent);
  }
  return validHex;
}

export async function compressImageFileToDataUri(
  file: File,
  maxDimension = 320,
  maxChars = 40000
): Promise<string> {
  const bitmap = await createImageBitmap(file);
  try {
    const scale = Math.min(1, maxDimension / Math.max(bitmap.width, bitmap.height));
    let width = Math.max(1, Math.round(bitmap.width * scale));
    let height = Math.max(1, Math.round(bitmap.height * scale));

    const canvas = document.createElement('canvas');
    const ctx = canvas.getContext('2d');
    if (!ctx) {
      throw new Error('تعذر معالجة الصورة على هذا المتصفح.');
    }

    for (let attempt = 0; attempt < 3; attempt++) {
      canvas.width = width;
      canvas.height = height;
      ctx.clearRect(0, 0, width, height);
      ctx.drawImage(bitmap, 0, 0, width, height);

      for (const quality of [0.85, 0.72, 0.58, 0.45, 0.34]) {
        const dataUrl = canvas.toDataURL('image/jpeg', quality);
        if (dataUrl.length <= maxChars) {
          return dataUrl;
        }
      }
      width = Math.max(96, Math.round(width * 0.72));
      height = Math.max(96, Math.round(height * 0.72));
    }
    throw new Error('حجم الصورة كبير جداً بعد الضغط. جرب صورة أصغر.');
  } finally {
    bitmap.close();
  }
}

export function parseVideoLink(rawUrl: string): {
  valid: boolean;
  clipType: ClipType;
  normalizedUrl: string;
} {
  const trimmed = rawUrl.trim();
  if (!trimmed) {
    return { valid: true, clipType: 'none', normalizedUrl: '' };
  }
  if (trimmed.length > MAX_CLIP_URL) {
    return { valid: false, clipType: 'none', normalizedUrl: '' };
  }

  if (
    trimmed.startsWith('data:image/jpeg;base64,') ||
    trimmed.startsWith('data:image/png;base64,') ||
    trimmed.startsWith('data:image/webp;base64,')
  ) {
    return { valid: true, clipType: 'image', normalizedUrl: trimmed };
  }

  const isSafeProtocol =
    trimmed.startsWith('https://') ||
    trimmed.startsWith('http://') ||
    trimmed.startsWith('/uploads/') ||
    trimmed.startsWith('/src/assets/');

  if (!isSafeProtocol) {
    return { valid: false, clipType: 'none', normalizedUrl: '' };
  }

  // Check YouTube watch / shorts / youtu.be
  try {
    if (trimmed.startsWith('http')) {
      const parsed = new URL(trimmed);
      const host = parsed.hostname.replace(/^www\./, '').toLowerCase();
      if (host === 'youtube.com' || host === 'm.youtube.com') {
        const vParam = parsed.searchParams.get('v');
        if (vParam) {
          return {
            valid: true,
            clipType: 'youtube',
            normalizedUrl: `https://www.youtube.com/embed/${vParam}?rel=0`,
          };
        }
        const shortsMatch = parsed.pathname.match(/^\/shorts\/([a-zA-Z0-9_-]+)/);
        if (shortsMatch?.[1]) {
          return {
            valid: true,
            clipType: 'youtube',
            normalizedUrl: `https://www.youtube.com/embed/${shortsMatch[1]}?rel=0`,
          };
        }
        const embedMatch = parsed.pathname.match(/^\/embed\/([a-zA-Z0-9_-]+)/);
        if (embedMatch?.[1]) {
          return {
            valid: true,
            clipType: 'youtube',
            normalizedUrl: `https://www.youtube.com/embed/${embedMatch[1]}?rel=0`,
          };
        }
      }
      if (host === 'youtu.be') {
        const id = parsed.pathname.replace(/^\//, '').split('/')[0];
        if (id) {
          return {
            valid: true,
            clipType: 'youtube',
            normalizedUrl: `https://www.youtube.com/embed/${id}?rel=0`,
          };
        }
      }
    }
  } catch {
    return { valid: false, clipType: 'none', normalizedUrl: '' };
  }

  const lower = trimmed.toLowerCase().split('?')[0];
  if (lower.endsWith('.jpg') || lower.endsWith('.jpeg') || lower.endsWith('.png') || lower.endsWith('.webp')) {
    return { valid: true, clipType: 'image', normalizedUrl: trimmed };
  }
  if (trimmed.startsWith('/uploads/')) {
    return { valid: true, clipType: 'uploaded', normalizedUrl: trimmed };
  }
  return { valid: true, clipType: 'direct_video', normalizedUrl: trimmed };
}

export async function ensureUserAccount(user: User): Promise<{
  profile: PublicProfile;
  isAdmin: boolean;
}> {
  const uid = user.uid;
  const userPath = `users/${uid}`;
  const profilePath = `publicProfiles/${uid}`;
  const isBootstrapAdmin =
    Boolean(user.emailVerified) &&
    user.email?.toLowerCase() === ADMIN_EMAIL.toLowerCase();

  let isAdmin = isBootstrapAdmin;
  if (!isAdmin) {
    try {
      const adminSnap = await getDoc(doc(db, 'admins', uid));
      if (adminSnap.exists()) isAdmin = true;
    } catch {
      // Not an admin
    }
  }

  try {
    const userRef = doc(db, 'users', uid);
    const userSnap = await getDoc(userRef);
    if (!userSnap.exists()) {
      await setDoc(userRef, {
        uid,
        email: (user.email || `${uid}@wrestling.local`).slice(0, 254),
        role: 'member',
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    }
  } catch (error) {
    handleFirestoreError(error, OperationType.WRITE, userPath);
  }

  try {
    const profileRef = doc(db, 'publicProfiles', uid);
    const profileSnap = await getDoc(profileRef);
    if (profileSnap.exists()) {
      return { profile: profileSnap.data() as PublicProfile, isAdmin };
    }

    const baseHandle = user.email?.split('@')[0] || user.displayName || 'wrestler';
    const handle = sanitizeHandle(baseHandle, uid);
    const displayName = (user.displayName || handle || 'مشجع مصارعة')
      .trim()
      .slice(0, MAX_DISPLAY_NAME);
    const avatarUrl = sanitizeAvatarUrl(user.photoURL);

    await setDoc(profileRef, {
      uid,
      displayName,
      handle,
      bio: 'متابع لأخبار المصارعة الحرة واللقطات الحصرية',
      avatarUrl,
      favoritePromotion: 'WWE',
      isVerified: false,
      isPublic: true,
      followersCount: 0,
      followingCount: 0,
      postsCount: 0,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });

    const createdSnap = await getDoc(profileRef);
    return {
      profile: createdSnap.data() as PublicProfile,
      isAdmin,
    };
  } catch (error) {
    handleFirestoreError(error, OperationType.WRITE, profilePath);
  }
}

export function subscribePublicPosts(
  onData: (posts: Post[]) => void,
  onError?: (err: Error) => void
): () => void {
  const path = 'posts';
  const q = query(
    collection(db, path),
    where('visibility', '==', 'public'),
    limit(60)
  );

  return onSnapshot(
    q,
    (snapshot) => {
      const list = snapshot.docs.map((d) => d.data() as Post);
      list.sort((a, b) => {
        if (a.isPinned !== b.isPinned) return a.isPinned ? -1 : 1;
        return a.postId.localeCompare(b.postId);
      });
      onData(list);
    },
    (error) => {
      try {
        handleFirestoreError(error, OperationType.LIST, path);
      } catch (err) {
        if (onError && err instanceof Error) onError(err);
      }
    }
  );
}

export function subscribeCommunities(
  onData: (communities: Community[]) => void,
  onError?: (err: Error) => void
): () => void {
  const path = 'communities';
  const q = query(
    collection(db, path),
    where('visibility', '==', 'public'),
    limit(40)
  );

  return onSnapshot(
    q,
    (snapshot) => {
      const list = snapshot.docs.map((d) => d.data() as Community);
      list.sort((a, b) => {
        if (b.membersCount !== a.membersCount) return b.membersCount - a.membersCount;
        return a.communityId.localeCompare(b.communityId);
      });
      onData(list);
    },
    (error) => {
      try {
        handleFirestoreError(error, OperationType.LIST, path);
      } catch (err) {
        if (onError && err instanceof Error) onError(err);
      }
    }
  );
}

export async function fetchPublicProfiles(limitCount = 30): Promise<PublicProfile[]> {
  const path = 'publicProfiles';
  try {
    const q = query(
      collection(db, path),
      where('isPublic', '==', true),
      limit(limitCount)
    );
    const snap = await getDocs(q);
    return snap.docs.map((d) => d.data() as PublicProfile);
  } catch (error) {
    handleFirestoreError(error, OperationType.LIST, path);
  }
}

export async function fetchPublicProfile(uid: string): Promise<PublicProfile | null> {
  const path = `publicProfiles/${uid}`;
  try {
    const snap = await getDoc(doc(db, 'publicProfiles', uid));
    return snap.exists() ? (snap.data() as PublicProfile) : null;
  } catch (error) {
    handleFirestoreError(error, OperationType.GET, path);
  }
}

export async function fetchUserInteractions(userId: string): Promise<{
  likedIds: Set<string>;
  repostedIds: Set<string>;
  bookmarkedIds: Set<string>;
  followingIds: Set<string>;
  joinedCommunityIds: Set<string>;
}> {
  try {
    const [likesSnap, repostsSnap, bookmarksSnap, followsSnap, communitiesSnap] = await Promise.all([
      getDocs(query(collection(db, 'users', userId, 'likedPosts'), where('userId', '==', userId), limit(100))),
      getDocs(query(collection(db, 'users', userId, 'repostedPosts'), where('userId', '==', userId), limit(100))),
      getDocs(query(collection(db, 'users', userId, 'bookmarks'), where('userId', '==', userId), limit(100))),
      getDocs(query(collection(db, 'follows'), where('followerId', '==', userId), limit(100))),
      getDocs(query(collection(db, 'users', userId, 'joinedCommunities'), where('userId', '==', userId), limit(100))),
    ]);

    return {
      likedIds: new Set(likesSnap.docs.map((d) => d.id)),
      repostedIds: new Set(repostsSnap.docs.map((d) => d.id)),
      bookmarkedIds: new Set(bookmarksSnap.docs.map((d) => d.id)),
      followingIds: new Set(followsSnap.docs.map((d) => String(d.data().followingId))),
      joinedCommunityIds: new Set(communitiesSnap.docs.map((d) => d.id)),
    };
  } catch (error) {
    handleFirestoreError(error, OperationType.LIST, `users/${userId}/interactions`);
  }
}

export async function createWrestlingPost(params: {
  profile: PublicProfile;
  content: string;
  promotion: Promotion;
  category: PostCategory;
  clipUrl: string;
  clipType: ClipType;
  mediaPosterUrl?: string;
  communityId?: string;
  communityName?: string;
}): Promise<string> {
  const {
    profile,
    content,
    promotion,
    category,
    clipUrl,
    clipType,
    mediaPosterUrl = '',
    communityId = '',
    communityName = '',
  } = params;
  const trimmedContent = content.trim().slice(0, MAX_POST_CONTENT);
  if (!trimmedContent) {
    throw new Error('لا يمكن نشر مشاركة فارغة.');
  }

  const postId = generateReverseId();
  const batch = writeBatch(db);
  const cleanCommunityId = communityId.trim();
  const cleanCommunityName = communityName.trim().slice(0, MAX_COMMUNITY_NAME);

  const postPayload: Record<string, unknown> = {
    postId,
    authorId: profile.uid,
    authorName: profile.displayName.slice(0, MAX_DISPLAY_NAME),
    authorHandle: sanitizeHandle(profile.handle, profile.uid),
    authorAvatar: sanitizeAvatarUrl(profile.avatarUrl),
    authorVerified: Boolean(profile.isVerified),
    content: trimmedContent,
    promotion,
    category,
    clipUrl: clipUrl.trim().slice(0, MAX_CLIP_URL),
    clipType,
    mediaPosterUrl: mediaPosterUrl.trim().slice(0, MAX_MEDIA_POSTER_URL),
    visibility: 'public',
    likesCount: 0,
    repostsCount: 0,
    commentsCount: 0,
    isPinned: false,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };

  if (cleanCommunityId) {
    postPayload.communityId = cleanCommunityId;
    postPayload.communityName = cleanCommunityName;
    batch.update(doc(db, 'communities', cleanCommunityId), {
      postsCount: increment(1),
      updatedAt: serverTimestamp(),
    });
  }

  batch.set(doc(db, 'posts', postId), postPayload);

  batch.update(doc(db, 'publicProfiles', profile.uid), {
    postsCount: increment(1),
    updatedAt: serverTimestamp(),
  });

  try {
    await batch.commit();
    return postId;
  } catch (error) {
    handleFirestoreError(error, OperationType.CREATE, `posts/${postId}`);
  }
}

export async function deleteWrestlingPost(post: Post, currentUid: string): Promise<void> {
  const path = `posts/${post.postId}`;
  try {
    const batch = writeBatch(db);
    batch.delete(doc(db, 'posts', post.postId));
    if (post.authorId === currentUid) {
      batch.update(doc(db, 'publicProfiles', currentUid), {
        postsCount: increment(-1),
        updatedAt: serverTimestamp(),
      });
    }
    if (post.communityId) {
      try {
        const commSnap = await getDoc(doc(db, 'communities', post.communityId));
        if (commSnap.exists() && ((commSnap.data()?.postsCount as number) || 0) > 0) {
          batch.update(doc(db, 'communities', post.communityId), {
            postsCount: increment(-1),
            updatedAt: serverTimestamp(),
          });
        }
      } catch {
        // Non-blocking community counter sync on delete
      }
    }
    await batch.commit();
  } catch (error) {
    handleFirestoreError(error, OperationType.DELETE, path);
  }
}

export async function togglePinPost(post: Post): Promise<void> {
  const path = `posts/${post.postId}`;
  try {
    await updateDoc(doc(db, 'posts', post.postId), {
      isPinned: !post.isPinned,
      updatedAt: serverTimestamp(),
    });
  } catch (error) {
    handleFirestoreError(error, OperationType.UPDATE, path);
  }
}

export async function toggleLikePost(
  postId: string,
  userId: string,
  currentlyLiked: boolean
): Promise<void> {
  const path = `posts/${postId}`;
  const batch = writeBatch(db);
  const likeRef = doc(db, 'users', userId, 'likedPosts', postId);
  const postRef = doc(db, 'posts', postId);

  if (currentlyLiked) {
    batch.delete(likeRef);
    batch.update(postRef, {
      likesCount: increment(-1),
      updatedAt: serverTimestamp(),
    });
  } else {
    batch.set(likeRef, {
      userId,
      postId,
      createdAt: serverTimestamp(),
    });
    batch.update(postRef, {
      likesCount: increment(1),
      updatedAt: serverTimestamp(),
    });
  }

  try {
    await batch.commit();
  } catch (error) {
    handleFirestoreError(error, OperationType.WRITE, path);
  }
}

export async function toggleRepostPost(
  postId: string,
  userId: string,
  currentlyReposted: boolean
): Promise<void> {
  const path = `posts/${postId}`;
  const batch = writeBatch(db);
  const repostRef = doc(db, 'users', userId, 'repostedPosts', postId);
  const postRef = doc(db, 'posts', postId);

  if (currentlyReposted) {
    batch.delete(repostRef);
    batch.update(postRef, {
      repostsCount: increment(-1),
      updatedAt: serverTimestamp(),
    });
  } else {
    batch.set(repostRef, {
      userId,
      postId,
      createdAt: serverTimestamp(),
    });
    batch.update(postRef, {
      repostsCount: increment(1),
      updatedAt: serverTimestamp(),
    });
  }

  try {
    await batch.commit();
  } catch (error) {
    handleFirestoreError(error, OperationType.WRITE, path);
  }
}

export async function toggleBookmarkPost(
  postId: string,
  userId: string,
  currentlyBookmarked: boolean
): Promise<void> {
  const path = `users/${userId}/bookmarks/${postId}`;
  const ref = doc(db, 'users', userId, 'bookmarks', postId);
  try {
    if (currentlyBookmarked) {
      await deleteDoc(ref);
    } else {
      await setDoc(ref, {
        userId,
        postId,
        createdAt: serverTimestamp(),
      });
    }
  } catch (error) {
    handleFirestoreError(error, OperationType.WRITE, path);
  }
}

export async function fetchPostComments(postId: string): Promise<Comment[]> {
  const path = `posts/${postId}/comments`;
  try {
    const q = query(
      collection(db, 'posts', postId, 'comments'),
      where('postId', '==', postId),
      limit(50)
    );
    const snap = await getDocs(q);
    const items = snap.docs.map((d) => d.data() as Comment);
    items.sort((a, b) => b.commentId.localeCompare(a.commentId));
    return items;
  } catch (error) {
    handleFirestoreError(error, OperationType.LIST, path);
  }
}

export async function addPostComment(
  postId: string,
  profile: PublicProfile,
  content: string
): Promise<Comment> {
  const trimmed = content.trim().slice(0, MAX_COMMENT_CONTENT);
  if (!trimmed) {
    throw new Error('لا يمكن إرسال تعليق فارغ.');
  }
  const commentId = generateReverseId();
  const path = `posts/${postId}/comments/${commentId}`;
  const batch = writeBatch(db);

  const commentPayload = {
    commentId,
    postId,
    authorId: profile.uid,
    authorName: profile.displayName.slice(0, MAX_DISPLAY_NAME),
    authorHandle: sanitizeHandle(profile.handle, profile.uid),
    authorAvatar: sanitizeAvatarUrl(profile.avatarUrl),
    content: trimmed,
    createdAt: serverTimestamp(),
  };

  batch.set(doc(db, 'posts', postId, 'comments', commentId), commentPayload);
  batch.update(doc(db, 'posts', postId), {
    commentsCount: increment(1),
    updatedAt: serverTimestamp(),
  });

  try {
    await batch.commit();
    return {
      ...commentPayload,
      createdAt: new Date(),
    };
  } catch (error) {
    handleFirestoreError(error, OperationType.CREATE, path);
  }
}

export async function deletePostComment(postId: string, commentId: string): Promise<void> {
  const path = `posts/${postId}/comments/${commentId}`;
  const batch = writeBatch(db);
  batch.delete(doc(db, 'posts', postId, 'comments', commentId));
  batch.update(doc(db, 'posts', postId), {
    commentsCount: increment(-1),
    updatedAt: serverTimestamp(),
  });

  try {
    await batch.commit();
  } catch (error) {
    handleFirestoreError(error, OperationType.DELETE, path);
  }
}

export async function updatePublicProfile(
  uid: string,
  updates: {
    displayName: string;
    handle: string;
    bio: string;
    favoritePromotion: FavoritePromotion;
    avatarUrl: string;
  }
): Promise<PublicProfile> {
  const path = `publicProfiles/${uid}`;
  const payload = {
    displayName: updates.displayName.trim().slice(0, MAX_DISPLAY_NAME) || 'مشجع مصارعة',
    handle: sanitizeHandle(updates.handle, uid),
    bio: updates.bio.trim().slice(0, MAX_BIO),
    favoritePromotion: updates.favoritePromotion,
    avatarUrl: sanitizeAvatarUrl(updates.avatarUrl),
    updatedAt: serverTimestamp(),
  };

  try {
    await updateDoc(doc(db, 'publicProfiles', uid), payload);
    const snap = await getDoc(doc(db, 'publicProfiles', uid));
    return snap.data() as PublicProfile;
  } catch (error) {
    handleFirestoreError(error, OperationType.UPDATE, path);
  }
}

export async function updateUserFollowersCount(
  targetUid: string,
  nextFollowersCount: number
): Promise<PublicProfile> {
  const path = `publicProfiles/${targetUid}`;
  const safeCount = Math.max(0, Math.floor(nextFollowersCount));
  try {
    await updateDoc(doc(db, 'publicProfiles', targetUid), {
      followersCount: safeCount,
      updatedAt: serverTimestamp(),
    });
    const snap = await getDoc(doc(db, 'publicProfiles', targetUid));
    return snap.data() as PublicProfile;
  } catch (error) {
    handleFirestoreError(error, OperationType.UPDATE, path);
  }
}

export async function toggleUserVerified(
  targetUid: string,
  nextVerified: boolean
): Promise<PublicProfile> {
  const path = `publicProfiles/${targetUid}`;
  try {
    await updateDoc(doc(db, 'publicProfiles', targetUid), {
      isVerified: nextVerified,
      updatedAt: serverTimestamp(),
    });
    const snap = await getDoc(doc(db, 'publicProfiles', targetUid));
    return snap.data() as PublicProfile;
  } catch (error) {
    handleFirestoreError(error, OperationType.UPDATE, path);
  }
}

export async function createCommunity(params: {
  profile: PublicProfile;
  name: string;
  description: string;
  promotion: Promotion;
  accentColor?: string;
  bannerUrl?: string;
}): Promise<Community> {
  const name = params.name.trim().slice(0, MAX_COMMUNITY_NAME);
  if (!name) {
    throw new Error('يرجى كتابة اسم المجتمع.');
  }
  const description = params.description.trim().slice(0, MAX_COMMUNITY_DESC);
  const accentColor = sanitizeHexColor(params.accentColor || '#DC2626');
  const bannerUrl = sanitizeAvatarUrl(params.bannerUrl);
  const communityId = generateReverseId();
  const path = `communities/${communityId}`;

  const batch = writeBatch(db);
  const communityPayload = {
    communityId,
    name,
    description,
    promotion: params.promotion,
    accentColor,
    bannerUrl,
    creatorId: params.profile.uid,
    creatorName: params.profile.displayName.slice(0, MAX_DISPLAY_NAME) || 'مشجع مصارعة',
    visibility: 'public' as const,
    membersCount: 1,
    postsCount: 0,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };

  batch.set(doc(db, 'communities', communityId), communityPayload);
  batch.set(doc(db, 'users', params.profile.uid, 'joinedCommunities', communityId), {
    userId: params.profile.uid,
    communityId,
    role: 'owner',
    createdAt: serverTimestamp(),
  });

  try {
    await batch.commit();
    return {
      ...communityPayload,
      createdAt: new Date(),
      updatedAt: new Date(),
    };
  } catch (error) {
    handleFirestoreError(error, OperationType.CREATE, path);
  }
}

export async function toggleJoinCommunity(
  communityId: string,
  userId: string,
  currentlyJoined: boolean
): Promise<void> {
  const path = `communities/${communityId}`;
  const batch = writeBatch(db);
  const membershipRef = doc(db, 'users', userId, 'joinedCommunities', communityId);
  const communityRef = doc(db, 'communities', communityId);

  if (currentlyJoined) {
    batch.delete(membershipRef);
    batch.update(communityRef, {
      membersCount: increment(-1),
      updatedAt: serverTimestamp(),
    });
  } else {
    batch.set(membershipRef, {
      userId,
      communityId,
      role: 'member',
      createdAt: serverTimestamp(),
    });
    batch.update(communityRef, {
      membersCount: increment(1),
      updatedAt: serverTimestamp(),
    });
  }

  try {
    await batch.commit();
  } catch (error) {
    handleFirestoreError(error, OperationType.WRITE, path);
  }
}

export async function publishStarterCommunities(profile: PublicProfile): Promise<void> {
  const starters: Array<{
    name: string;
    description: string;
    promotion: Promotion;
    accentColor: string;
  }> = [
    {
      name: 'ملوك الحلبة WWE',
      description: 'نقاشات عروض Raw و SmackDown وتوقعات المهرجانات الكبرى مثل WrestleMania و Royal Rumble.',
      promotion: 'WWE',
      accentColor: '#DC2626',
    },
    {
      name: 'مجلس AEW و Dynamite',
      description: 'تحليلات مباريات النخبة، أخبار التعاقدات، وتغطية أسبوعية لعروض Dynamite و Collision.',
      promotion: 'AEW',
      accentColor: '#D97706',
    },
    {
      name: 'نجوم المستقبل NXT',
      description: 'متابعة المواهب الصاعدة في NXT وتقييم النزالات القتالية الأسبوعية.',
      promotion: 'NXT',
      accentColor: '#2563EB',
    },
    {
      name: 'أرشيف اللقطات والضربات القاضية',
      description: 'شارك أقوى اللقطات الكلاسيكية والحركات الجوية التي أشعلت الجماهير.',
      promotion: 'عام',
      accentColor: '#9333EA',
    },
  ];

  for (const item of starters) {
    await createCommunity({
      profile,
      name: item.name,
      description: item.description,
      promotion: item.promotion,
      accentColor: item.accentColor,
    });
  }
}

export async function toggleFollowUser(
  followerId: string,
  targetUid: string,
  currentlyFollowing: boolean
): Promise<void> {
  if (followerId === targetUid) return;
  const followId = `${followerId}_${targetUid}`;
  const path = `follows/${followId}`;
  const batch = writeBatch(db);

  if (currentlyFollowing) {
    batch.delete(doc(db, 'follows', followId));
    batch.update(doc(db, 'publicProfiles', targetUid), {
      followersCount: increment(-1),
      updatedAt: serverTimestamp(),
    });
    batch.update(doc(db, 'publicProfiles', followerId), {
      followingCount: increment(-1),
      updatedAt: serverTimestamp(),
    });
  } else {
    batch.set(doc(db, 'follows', followId), {
      followId,
      followerId,
      followingId: targetUid,
      createdAt: serverTimestamp(),
    });
    batch.update(doc(db, 'publicProfiles', targetUid), {
      followersCount: increment(1),
      updatedAt: serverTimestamp(),
    });
    batch.update(doc(db, 'publicProfiles', followerId), {
      followingCount: increment(1),
      updatedAt: serverTimestamp(),
    });
  }

  try {
    await batch.commit();
  } catch (error) {
    handleFirestoreError(error, OperationType.WRITE, path);
  }
}

export async function uploadMediaClip(file: File): Promise<{
  url: string;
  mediaKind: 'video' | 'image';
}> {
  if (file.type.startsWith('image/')) {
    try {
      const formData = new FormData();
      formData.append('clip', file);
      const response = await fetch('/api/upload-clip', {
        method: 'POST',
        body: formData,
      });
      if (response.ok) {
        const data = await response.json();
        return {
          url: data.url,
          mediaKind: data.mediaKind,
        };
      }
    } catch {
      // Fallback to compressed data URI stored safely in Firestore
    }
    const compressed = await compressImageFileToDataUri(file, 960, 150000);
    return {
      url: compressed,
      mediaKind: 'image',
    };
  }

  const formData = new FormData();
  formData.append('clip', file);

  const response = await fetch('/api/upload-clip', {
    method: 'POST',
    body: formData,
  });

  const data = await response.json();
  if (!response.ok) {
    throw new Error(data.error || 'فشل رفع اللقطة.');
  }
  return {
    url: data.url,
    mediaKind: data.mediaKind,
  };
}

export async function publishStarterWrestlingPack(profile: PublicProfile): Promise<void> {
  const starterPosts: Array<{
    content: string;
    promotion: Promotion;
    category: PostCategory;
    clipUrl: string;
    clipType: ClipType;
  }> = [
    {
      content:
        'عاجل 🔥 تغطية خاصة لأجواء العروض الأسبوعية: توتر متصاعد في الحلبة قبل المواجهة الكبرى على لقب العالم للوزن الثقيل! من تتوقعون أن يخرج منتصراً؟ #WWE #Raw #WrestleMania',
      promotion: 'WWE',
      category: 'breaking',
      clipUrl: '/src/assets/images/clip_thumb_championship_1796821504276.jpg',
      clipType: 'image',
    },
    {
      content:
        'لقطة الليلة المذهلة من أعلى الحبال! تنفيذ هوائي متقن أشعل مدرجات القاعة بالكامل وسط هتافات الجماهير 🎥💥 #WWE #SmackDown #HighFlyer',
      promotion: 'WWE',
      category: 'clip',
      clipUrl: '/src/assets/images/clip_thumb_slam_1796821504120.jpg',
      clipType: 'image',
    },
    {
      content:
        'تحليل فني: مستوى المنافسة في عرض Dynamite هذا الأسبوع يرفع سقف التحدي في قسم الفرق والنزالات الفردية. أداء بدني مذهل من النجوم الصاعدين! #AEW #Dynamite',
      promotion: 'AEW',
      category: 'analysis',
      clipUrl: '/src/assets/images/arena_hero_banner_1796821502724.jpg',
      clipType: 'image',
    },
  ];

  for (const item of starterPosts) {
    await createWrestlingPost({
      profile,
      content: item.content,
      promotion: item.promotion,
      category: item.category,
      clipUrl: item.clipUrl,
      clipType: item.clipType,
    });
  }
}

export function formatRelativeTimeAr(value: unknown): string {
  let date: Date | null = null;
  if (value instanceof Date) {
    date = value;
  } else if (value && typeof value === 'object' && 'toDate' in value && typeof (value as { toDate: () => Date }).toDate === 'function') {
    date = (value as { toDate: () => Date }).toDate();
  }
  if (!date) return 'الآن';

  const diffSec = Math.max(0, Math.floor((Date.now() - date.getTime()) / 1000));
  if (diffSec < 60) return 'الآن';
  const diffMin = Math.floor(diffSec / 60);
  if (diffMin < 60) return `منذ ${diffMin} د`;
  const diffHr = Math.floor(diffMin / 60);
  if (diffHr < 24) return `منذ ${diffHr} س`;
  const diffDays = Math.floor(diffHr / 24);
  if (diffDays < 7) return `منذ ${diffDays} ي`;
  return date.toLocaleDateString('ar-SA', { month: 'short', day: 'numeric' });
}
