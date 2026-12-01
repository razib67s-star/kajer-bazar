-- Adds the missing covering index reported by Supabase Performance Advisor.
-- Safe and repeatable: does not modify rows or existing policies.
create index if not exists media_stories_user_id_idx
  on public.media_stories (user_id);
