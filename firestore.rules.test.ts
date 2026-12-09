/**
 * Security Rules Specification Verification Suite for Wrestling News
 * Verifies the "Dirty Dozen" adversarial payloads against firestore.rules.
 */

export interface DirtyDozenCase {
  id: number;
  name: string;
  targetPath: string;
  operation: 'get' | 'list' | 'create' | 'update' | 'delete';
  expected: 'PERMISSION_DENIED';
  payload?: Record<string, unknown>;
}

export const dirtyDozenSuite: DirtyDozenCase[] = [
  {
    id: 1,
    name: 'Shadow Field Injection on Post Create',
    targetPath: 'posts/post_shadow_1',
    operation: 'create',
    expected: 'PERMISSION_DENIED',
    payload: {
      postId: 'post_shadow_1',
      authorId: 'attacker_uid',
      isVerifiedAdmin: true,
    },
  },
  {
    id: 2,
    name: 'Role Self-Escalation on User Create',
    targetPath: 'users/attacker_uid',
    operation: 'create',
    expected: 'PERMISSION_DENIED',
    payload: {
      uid: 'attacker_uid',
      email: 'attacker@example.com',
      role: 'admin',
    },
  },
  {
    id: 3,
    name: 'Role Mutation on User Update',
    targetPath: 'users/member_uid',
    operation: 'update',
    expected: 'PERMISSION_DENIED',
    payload: {
      role: 'admin',
    },
  },
  {
    id: 4,
    name: 'Author Spoofing on Post Create',
    targetPath: 'posts/post_spoof_1',
    operation: 'create',
    expected: 'PERMISSION_DENIED',
    payload: {
      postId: 'post_spoof_1',
      authorId: 'victim_uid',
    },
  },
  {
    id: 5,
    name: 'Unverified Email Write',
    targetPath: 'posts/post_unverified_1',
    operation: 'create',
    expected: 'PERMISSION_DENIED',
    payload: {
      postId: 'post_unverified_1',
      authorId: 'unverified_uid',
    },
  },
  {
    id: 6,
    name: 'PII Blanket Read on Users Collection',
    targetPath: 'users/victim_uid',
    operation: 'get',
    expected: 'PERMISSION_DENIED',
  },
  {
    id: 7,
    name: 'ID Poisoning with Invalid Characters',
    targetPath: 'posts/bad..id$poison',
    operation: 'create',
    expected: 'PERMISSION_DENIED',
  },
  {
    id: 8,
    name: 'Payload Size Exhaustion on Post Content',
    targetPath: 'posts/post_oversized_1',
    operation: 'create',
    expected: 'PERMISSION_DENIED',
    payload: {
      content: 'x'.repeat(2000),
    },
  },
  {
    id: 9,
    name: 'Client Timestamp Forgery',
    targetPath: 'posts/post_backdated_1',
    operation: 'create',
    expected: 'PERMISSION_DENIED',
    payload: {
      createdAt: '2020-01-01T00:00:00Z',
    },
  },
  {
    id: 10,
    name: 'Desynchronized Like Counter Inflation',
    targetPath: 'posts/post_1',
    operation: 'update',
    expected: 'PERMISSION_DENIED',
    payload: {
      likesCount: 999,
    },
  },
  {
    id: 11,
    name: 'Orphaned Comment Write',
    targetPath: 'posts/nonexistent_post/comments/c1',
    operation: 'create',
    expected: 'PERMISSION_DENIED',
    payload: {
      commentId: 'c1',
      postId: 'nonexistent_post',
    },
  },
  {
    id: 12,
    name: 'Self-Follow or Spoofed Follow Creation',
    targetPath: 'follows/attacker_uid_attacker_uid',
    operation: 'create',
    expected: 'PERMISSION_DENIED',
    payload: {
      followId: 'attacker_uid_attacker_uid',
      followerId: 'attacker_uid',
      followingId: 'attacker_uid',
    },
  },
];
