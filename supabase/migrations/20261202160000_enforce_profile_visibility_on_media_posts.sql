-- A private profile must not leak its public-looking posts into other users' feeds.
-- The profile owner always retains access to their own posts.
drop policy if exists "Visible community posts" on public.media_posts;

create policy "Visible community posts"
on public.media_posts
for select
to authenticated
using (
  user_id = (select auth.uid())
  or exists (
    select 1
    from public.profiles pr
    where pr.id = media_posts.user_id
      and pr.profile_visibility = 'public'
      and (
        media_posts.visibility = 'public'
        or (
          media_posts.visibility = 'followers'
          and exists (
            select 1
            from public.profile_follows f
            where f.follower_id = (select auth.uid())
              and f.followed_id = media_posts.user_id
          )
        )
      )
  )
);
