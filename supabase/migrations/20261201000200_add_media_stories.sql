-- Stories expire from the active feed after 24 hours.
create table if not exists public.media_stories (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  storage_path text not null,
  media_type text not null check (media_type in ('image','video')),
  caption text not null default '',
  author_name text not null default 'ব্যবহারকারী',
  author_avatar_url text not null default '',
  created_at timestamptz not null default now(),
  expires_at timestamptz not null default (now() + interval '24 hours')
);

alter table public.media_stories enable row level security;
revoke all on table public.media_stories from anon, authenticated;
grant select, insert, delete on table public.media_stories to authenticated;

drop policy if exists "Signed-in users view active stories" on public.media_stories;
create policy "Signed-in users view active stories"
on public.media_stories for select to authenticated
using (expires_at > now());

drop policy if exists "Users publish their own stories" on public.media_stories;
create policy "Users publish their own stories"
on public.media_stories for insert to authenticated
with check ((select auth.uid()) = user_id and expires_at <= now() + interval '25 hours' and expires_at > now());

drop policy if exists "Users delete their own stories" on public.media_stories;
create policy "Users delete their own stories"
on public.media_stories for delete to authenticated
using ((select auth.uid()) = user_id);

create index if not exists media_stories_active_idx
on public.media_stories(expires_at desc, created_at desc);

drop policy if exists "Signed-in users can read active story media" on storage.objects;
create policy "Signed-in users can read active story media"
on storage.objects for select to authenticated
using (
  bucket_id = 'community-media'
  and exists (
    select 1 from public.media_stories s
    where s.storage_path = objects.name
      and s.expires_at > now()
  )
);
