import { initializeApp } from 'firebase/app';
import {
  createUserWithEmailAndPassword,
  getAuth,
  GoogleAuthProvider,
  sendEmailVerification,
  sendPasswordResetEmail,
  signInWithEmailAndPassword,
  signInWithPopup,
  signOut,
  updateProfile,
} from 'firebase/auth';
import {
  doc,
  getDocFromServer,
  getFirestore,
} from 'firebase/firestore';
import firebaseConfig from '../../firebase-applet-config.json';

const app = initializeApp(firebaseConfig);
export const db = getFirestore(app, firebaseConfig.firestoreDatabaseId);
export const auth = getAuth(app);
export const googleProvider = new GoogleAuthProvider();
googleProvider.setCustomParameters({ prompt: 'select_account' });

export const ADMIN_EMAIL = 'hammadaljohani5@gmail.com';

export enum OperationType {
  CREATE = 'create',
  UPDATE = 'update',
  DELETE = 'delete',
  LIST = 'list',
  GET = 'get',
  WRITE = 'write',
}

export interface FirestoreErrorInfo {
  error: string;
  operationType: OperationType;
  path: string | null;
  authInfo: {
    userId?: string | null;
    email?: string | null;
    emailVerified?: boolean | null;
    isAnonymous?: boolean | null;
    tenantId?: string | null;
    providerInfo?: {
      providerId?: string | null;
      email?: string | null;
    }[];
  };
}

export function handleFirestoreError(
  error: unknown,
  operationType: OperationType,
  path: string | null
): never {
  const errInfo: FirestoreErrorInfo = {
    error: error instanceof Error ? error.message : String(error),
    authInfo: {
      userId: auth.currentUser?.uid,
      email: auth.currentUser?.email,
      emailVerified: auth.currentUser?.emailVerified,
      isAnonymous: auth.currentUser?.isAnonymous,
      tenantId: auth.currentUser?.tenantId,
      providerInfo:
        auth.currentUser?.providerData?.map((provider) => ({
          providerId: provider.providerId,
          email: provider.email,
        })) || [],
    },
    operationType,
    path,
  };
  console.error('Firestore Error: ', JSON.stringify(errInfo));
  throw new Error(JSON.stringify(errInfo));
}

async function verifyFirebaseConfigViaRest(): Promise<boolean> {
  if (typeof fetch === 'undefined') return true;
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 4500);
  try {
    const url = `https://firestore.googleapis.com/v1/projects/${encodeURIComponent(
      firebaseConfig.projectId
    )}/databases/${encodeURIComponent(
      firebaseConfig.firestoreDatabaseId
    )}/documents/test/connection?key=${encodeURIComponent(firebaseConfig.apiKey)}`;
    const res = await fetch(url, { method: 'GET', signal: controller.signal });
    if (res.status === 200 || res.status === 403) {
      return true;
    }
    if (res.status === 400) {
      return false;
    }
    if (res.status === 404) {
      const body = await res.text().catch(() => '');
      if (body.includes('does not exist') || body.includes('NOT_FOUND')) {
        const lower = body.toLowerCase();
        return !lower.includes('database') && !lower.includes('project');
      }
    }
    return true;
  } catch {
    return true;
  } finally {
    clearTimeout(timer);
  }
}

async function testConnection() {
  if (typeof navigator !== 'undefined' && navigator.onLine === false) return;
  try {
    await getDocFromServer(doc(db, 'test', 'connection'));
  } catch (error) {
    if (error instanceof Error && error.message.includes('the client is offline')) {
      const configValid = await verifyFirebaseConfigViaRest();
      if (!configValid) {
        console.error('Please check your Firebase configuration.');
      }
    }
  }
}

function scheduleConnectionTest() {
  if (typeof window === 'undefined' || typeof document === 'undefined') {
    void testConnection();
    return;
  }
  const run = () => {
    window.setTimeout(() => {
      void testConnection();
    }, 800);
  };
  if (document.readyState === 'complete') {
    run();
  } else {
    window.addEventListener('load', run, { once: true });
  }
}

scheduleConnectionTest();

export async function signInWithGoogle() {
  return signInWithPopup(auth, googleProvider);
}

export async function signInWithEmail(email: string, password: string) {
  return signInWithEmailAndPassword(auth, email.trim(), password);
}

export async function registerWithEmail(displayName: string, email: string, password: string) {
  const cred = await createUserWithEmailAndPassword(auth, email.trim(), password);
  if (displayName.trim()) {
    await updateProfile(cred.user, { displayName: displayName.trim().slice(0, 60) });
  }
  try {
    await sendEmailVerification(cred.user);
  } catch {
    // Verification email send is best-effort
  }
  return cred;
}

export async function sendPasswordReset(email: string) {
  return sendPasswordResetEmail(auth, email.trim());
}

export async function sendCurrentUserVerification() {
  if (!auth.currentUser) throw new Error('يرجى تسجيل الدخول أولاً.');
  return sendEmailVerification(auth.currentUser);
}

export async function reloadCurrentUser() {
  if (!auth.currentUser) return null;
  await auth.currentUser.reload();
  return auth.currentUser;
}

export async function signOutUser() {
  return signOut(auth);
}

export function getFirebaseAuthErrorAr(error: unknown): string {
  const msg = error instanceof Error ? error.message : String(error);
  if (msg.includes('auth/invalid-credential') || msg.includes('auth/wrong-password')) {
    return 'البريد الإلكتروني أو كلمة المرور غير صحيحة.';
  }
  if (msg.includes('auth/user-not-found')) {
    return 'لا يوجد حساب مسجل بهذا البريد الإلكتروني.';
  }
  if (msg.includes('auth/email-already-in-use')) {
    return 'هذا البريد الإلكتروني مسجل مسبقاً. اختر تسجيل الدخول.';
  }
  if (msg.includes('auth/weak-password')) {
    return 'كلمة المرور ضعيفة جداً (يجب أن تكون 6 أحرف على الأقل).';
  }
  if (msg.includes('auth/invalid-email')) {
    return 'صيغة البريد الإلكتروني غير صحيحة.';
  }
  if (msg.includes('auth/too-many-requests')) {
    return 'محاولات متكررة كثيرة. انتظر قليلاً ثم أعد المحاولة.';
  }
  if (msg.includes('auth/network-request-failed')) {
    return 'تعذر الاتصال بالشبكة. تحقق من الإنترنت وأعد المحاولة.';
  }
  if (msg.includes('auth/popup-closed-by-user')) {
    return 'تم إلغاء نافذة تسجيل الدخول.';
  }
  if (msg.includes('auth/operation-not-allowed')) {
    return 'طريقة تسجيل الدخول هذه غير مفعلة في إعدادات المشروع.';
  }
  return msg || 'تعذر إتمام عملية تسجيل الدخول.';
}
