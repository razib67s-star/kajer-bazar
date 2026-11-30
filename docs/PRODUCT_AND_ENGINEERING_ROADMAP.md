# Kajer Bazar — Product and Engineering Roadmap

## Product direction
Kajer Bazar is a Bangladesh-first social network and work marketplace. It should offer familiar social features while keeping its own name, visual identity, Bengali-first experience, and legal-work focus. This is an original implementation; it must not copy Facebook branding, proprietary assets, or private source code.

## Engineering principles
- Ship in small, reviewable phases; each phase must compile and pass automated checks before moving on.
- Keep authentication mandatory for the private app experience.
- Use Supabase Auth, Postgres, Realtime, and private Storage with row-level security (RLS).
- Never place Supabase service-role secrets in the Android app. The client may use only the publishable/anon key.
- Enforce authorization in database policies and server-side functions, not only in UI code.
- Support Bengali and English using the app language setting.
- Request Android permissions only when the user invokes the related feature.
- Provide loading, empty, error, retry, and offline states for every network-backed screen.
- Add accessibility labels, content descriptions, and scalable text.
- Treat user-generated content as untrusted; provide reporting, blocking, moderation, and rate limits before public launch.

## Feature inventory

### Identity and account
- Welcome, sign-in, sign-up, email/OTP verification, password recovery, session restore, sign-out.
- Worker, employer, and admin roles; admin privileges must be assigned server-side and never trusted from editable profile metadata.
- Profile photo, cover photo, bio, location, skills, work history, portfolio, privacy settings, account export and deletion.

### Social graph and publishing
- Follow/unfollow, follower/following lists, block/mute.
- Text, single image, image album, video, and link posts.
- Drafts, audience controls (public, followers, only me), edit, delete, pin, save/bookmark.
- Reactions, comments, replies, mentions, share/repost, report.
- Feed pagination, ranking, filters, and profile timelines.
- Story and short-video surfaces as later phases.

### Communication
- One-to-one and group conversations, message requests, text/media messages, read state, typing/presence, push notifications, block/report.

### Work marketplace
- Worker discovery, job creation, search/filter, applications, employer/worker workflow, ratings, verification, dispute/report flows.
- Bangladesh location and currency presentation; legal work only.
- Payments and commission remain disabled until separately approved and securely integrated.

### Community and commerce
- Pages, groups, page roles, product listings, seller profiles, saved items, product enquiries.
- Live/video capabilities only after storage, moderation, bandwidth, and safety controls are ready.

### Platform and operations
- Push notifications, privacy/security settings, help/support, admin moderation dashboard, audit trail, analytics, abuse prevention, backups and observability.

## Delivery phases

### Phase 1 — Foundation and release safety
- Stabilize current Android build and CI.
- Document app architecture, navigation map, data ownership, and API contracts.
- Add shared result/error handling and test coverage around core repositories.
- Audit current Supabase schema, RLS, storage policies, and authentication gate.

### Phase 2 — Social publishing foundation
- Finish composer: text/photo albums/video, preview, caption, audience, draft, edit/delete.
- Add post details, reactions, comments/replies, saves, and reporting.
- Add paginated home feed and profile timeline with correct audience enforcement.

### Phase 3 — Profiles and social graph
- Complete Facebook-style worker/employer profile layout, edit profile, follows, followers/following, block/mute.

### Phase 4 — Messaging and notifications
- Realtime conversations and secure message access.
- Device token registration and push notification preferences.

### Phase 5 — Jobs marketplace
- Worker discovery, job posting, applications, lifecycle, reviews and verification.

### Phase 6 — Pages, groups, stories and video
- Community pages/groups, story and short-video feed, moderation workflows.

### Phase 7 — Commerce and admin
- Product listings, seller tools, support, admin moderation and audit.
- Payments only after legal, security, provider, and user approval.

### Phase 8 — Production readiness
- Privacy policy, terms, data deletion/export, accessibility, performance, security review, device testing, staged rollout.

## Phase 1 acceptance criteria
- The current branch builds successfully.
- APK signature/package verification and emulator launch pass.
- Existing user data and migrations are preserved.
- No service-role key or privileged secret is embedded in the APK.
- Each newly added feature has an explicit database policy and tests before release.
- No feature is marked complete solely because its screen exists.
