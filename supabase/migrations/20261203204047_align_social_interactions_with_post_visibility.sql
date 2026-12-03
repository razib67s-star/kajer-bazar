-- Keep likes and comments consistent with the exact visibility rule used by the news feed.
-- The shared private helper avoids duplicated profile/follower subqueries under RLS.

drop policy if exists "Users can read comments on visible posts" on public.media_post_comments;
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
        or private.can_view_media_post(p.user_id, p.visibility)
      )
  )
);

drop policy if exists "Users can comment on visible posts as themselves" on public.media_post_comments;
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
        or private.can_view_media_post(p.user_id, p.visibility)
      )
  )
);

drop policy if exists "Users can like posts once" on public.media_post_likes;
create policy "Users can like posts once"
on public.media_post_likes
for insert
to authenticated
with check (
  user_id = (select auth.uid())
  and exists (
    select 1
    from public.media_posts p
    where p.id = media_post_likes.post_id
      and (
        p.user_id = (select auth.uid())
        or private.can_view_media_post(p.user_id, p.visibility)
      )
  )
);
