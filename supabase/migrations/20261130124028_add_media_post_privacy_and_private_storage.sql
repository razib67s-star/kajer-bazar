alter table public.media_posts
  add column if not exists visibility text not null default 'public';

alter table public.media_posts
  drop constraint if exists media_posts_visibility_check;
alter table public.media_posts
  add constraint media_posts_visibility_check
  check (visibility in ('public','followers','only_me'));

create index if not exists media_posts_user_visibility_created_idx
  on public.media_posts (user_id, visibility, created_at desc);

drop policy if exists "Published media is visible to everyone" on public.media_posts;
drop policy if exists "Visible community posts" on public.media_posts;
create policy "Visible community posts"
on public.media_posts for select
to authenticated
using (
  visibility = 'public'
  or user_id = (select auth.uid())
  or (
    visibility = 'followers'
    and exists (
      select 1
      from public.profile_follows f
      where f.follower_id = (select auth.uid())
        and f.followed_id = media_posts.user_id
    )
  )
);

revoke select on public.media_posts from anon;
grant select on public.media_posts to authenticated;

create or replace function public.update_my_media_post(
  p_post_id uuid,
  p_caption text,
  p_visibility text
)
returns void
language plpgsql
set search_path = ''
as $function$
begin
  if p_caption is null or char_length(btrim(p_caption)) > 500 then
    raise exception 'পোস্টের লেখা সর্বোচ্চ ৫০০ অক্ষরের হতে পারবে।';
  end if;
  if p_visibility not in ('public','followers','only_me') then
    raise exception 'পোস্টের গোপনীয়তার ধরন সঠিক নয়।';
  end if;
  update public.media_posts
     set caption = btrim(p_caption),
         visibility = p_visibility
   where id = p_post_id
     and user_id = (select auth.uid());
  if not found then
    raise exception 'পোস্টটি পাওয়া যায়নি অথবা এটি আপনার পোস্ট নয়।';
  end if;
end;
$function$;

revoke all on function public.update_my_media_post(uuid,text,text) from public, anon;
grant execute on function public.update_my_media_post(uuid,text,text) to authenticated;

update storage.buckets
set public = false
where id = 'community-media';

drop policy if exists "Community media is publicly readable" on storage.objects;
drop policy if exists "Owners and permitted viewers can read community media" on storage.objects;
create policy "Owners and permitted viewers can read community media"
on storage.objects for select
to authenticated
using (
  bucket_id = 'community-media'
  and exists (
    select 1
    from public.media_posts p
    where p.storage_path = storage.objects.name
       or (p.media_urls @> jsonb_build_array(storage.objects.name))
  )
);
