-- Keep comment visibility and creation aligned with the parent post's audience.
-- Public posts: any signed-in user.
-- Followers posts: the post owner and their followers.
-- Only Me posts: the post owner only.

drop policy if exists "Everyone can read post comments" on public.media_post_comments;
create policy "Users can read comments on visible posts"
on public.media_post_comments
for select
to authenticated
using (
  exists (
    select 1
    from public.media_posts p
    where p.id = media_post_comments.post_id
      and (
        p.user_id = (select auth.uid())
        or p.visibility = 'public'
        or (
          p.visibility = 'followers'
          and exists (
            select 1
            from public.profile_follows f
            where f.follower_id = (select auth.uid())
              and f.followed_id = p.user_id
          )
        )
      )
  )
);

drop policy if exists "Users can comment as themselves" on public.media_post_comments;
create policy "Users can comment on visible posts as themselves"
on public.media_post_comments
for insert
to authenticated
with check (
  user_id = (select auth.uid())
  and exists (
    select 1
    from public.media_posts p
    where p.id = media_post_comments.post_id
      and (
        p.user_id = (select auth.uid())
        or p.visibility = 'public'
        or (
          p.visibility = 'followers'
          and exists (
            select 1
            from public.profile_follows f
            where f.follower_id = (select auth.uid())
              and f.followed_id = p.user_id
          )
        )
      )
  )
);
