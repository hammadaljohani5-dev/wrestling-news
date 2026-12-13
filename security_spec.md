# Security Specification — Wrestling News

## 1. Data Invariants
1. **PII Isolation**: Private user emails and account roles are stored strictly in `/users/{userId}` and are readable only by the owning user or an admin. Public displays read exclusively from `/publicProfiles/{userId}`.
2. **Self-Role Escalation Prevention**: Users can register `/users/{userId}` only with `role == 'member'` and cannot modify `role` on update. Admin access is granted via `/admins/{uid}` or verified bootstrap email (`hammadaljohani5@gmail.com` with `email_verified == true`).
3. **Author Identity Integrity**: Posts (`/posts/{postId}`), comments (`/posts/{postId}/comments/{commentId}`), communities (`/communities/{communityId}`), and interactions (`/users/{userId}/likedPosts`, `repostedPosts`, `bookmarks`, `joinedCommunities`, `/follows/{followId}`) must strictly bind `authorId` / `creatorId` / `userId` / `followerId` to `request.auth.uid` on create (except admin publishing AI reporter posts/profiles) and keep it immutable on update.
4. **Atomic Interaction & Community Counts**: Incrementing or decrementing `likesCount`, `repostsCount`, `commentsCount` on `/posts/{postId}`, `followersCount` on `/publicProfiles/{userId}`, and `membersCount` on `/communities/{communityId}` is strictly coupled with `existsAfter` / `getAfter` atomic batch checks against the corresponding interaction document. Admins can manage `followersCount` and `isVerified` on `/publicProfiles/{userId}`.
5. **No Orphaned Subcollections**: Comments, likes, reposts, bookmarks, and community memberships require the parent `/posts/{postId}` or `/communities/{communityId}` document to exist (or be created atomically in the same batch for community owners).
6. **Temporal Integrity & Field Whitelisting**: All `createdAt` and `updatedAt` timestamps must match `request.time`; `create` payloads enforce `keys().hasAll(...)` and `keys().hasOnly(...)`; `update` actions enforce `affectedKeys().hasOnly(...)`.
7. **Admin-Only Private Communities**: Only verified admins (`isAdmin()`) may create communities (`/communities/{communityId}`). Private communities (`visibility == 'private'`) and their community posts (`visibility == 'community'`) are readable only by admins or users explicitly listed in `allowedUserIds` (bounded `<= 100`).

## 2. The "Dirty Dozen" Adversarial Payloads
1. **Shadow Field Injection on Post Create**: Post payload with extra `isVerifiedAdmin: true` ghost key -> MUST FAIL (`hasOnly` rejects).
2. **Role Self-Escalation on User Create**: `/users/{uid}` payload with `role: 'admin'` -> MUST FAIL (`role == 'member'` enforced).
3. **Role Mutation on User Update**: `/users/{uid}` update changing `role` from `'member'` to `'admin'` -> MUST FAIL (`affectedKeys` & immutability).
4. **Author Spoofing on Post Create**: Post payload with `authorId: 'victim_uid'` while signed in as `attacker_uid` -> MUST FAIL (`authorId == request.auth.uid`).
5. **Unverified Admin Email Bootstrap Spoof**: Attempting admin actions with unverified `hammadaljohani5@gmail.com` (`request.auth.token.email_verified == false`) -> MUST FAIL (`isAdmin` requires `email_verified == true`).
6. **PII Blanket Read**: Non-owner reading `/users/other_uid` -> MUST FAIL (owner or admin only).
7. **ID Poisoning**: Document path with 200-char or special-char ID (`../admin`) -> MUST FAIL (`isValidId` regex & size <= 128).
8. **Payload Size Exhaustion**: Post `content` with 10,000 characters -> MUST FAIL (`content.size() <= 600`).
9. **Client Timestamp Forgery**: Post create with backdated `createdAt` != `request.time` -> MUST FAIL (`createdAt == request.time`).
10. **Desynchronized Counter Inflation**: Updating `posts/{postId}.likesCount` by `+10` or without creating `users/{uid}/likedPosts/{postId}` in the same batch -> MUST FAIL (`likesCount == existing + 1` and `existsAfter` check).
11. **Orphaned Comment Write**: Creating a comment under `/posts/nonexistent_id/comments/c1` -> MUST FAIL (`exists(parent post)` check).
12. **Follow & Community Spoofing**: Creating `/follows/other_target` with `followerId != request.auth.uid` or inflating `communities/{id}.membersCount` without creating `joinedCommunities` -> MUST FAIL.
13. **Non-Admin Community Creation & Unauthorized Private Read**: Non-admin attempting to create `/communities/{id}` or read a `'private'` community where their UID is not in `allowedUserIds` -> MUST FAIL.

