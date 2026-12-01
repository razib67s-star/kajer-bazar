-- Keep likes and comments subject to both post audience and profile visibility.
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
        or exists (
          select 1
          from public.profiles pr
          where pr.id = p.user_id
            and pr.profile_visibility = 'public'
            and (
              p.visibility = 'public'
              or (
                p.visibility = 'followers'
                and exists (
                  select 1 from public.profile_follows f
                  where f.follower_id = (select auth.uid())
                    and f.followed_id = p.user_id
                )
              )
            )
        )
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
        or exists (
          select 1
          from public.profiles pr
          where pr.id = p.user_id
            and pr.profile_visibility = 'public'
            and (
              p.visibility = 'public'
              or (
                p.visibility = 'followers'
                and exists (
                  select 1 from public.profile_follows f
                  where f.follower_id = (select auth.uid())
                    and f.followed_id = p.user_id
                )
              )
            )
        )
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
        or exists (
          select 1
          from public.profiles pr
          where pr.id = p.user_id
            and pr.profile_visibility = 'public'
            and (
              p.visibility = 'public'
              or (
                p.visibility = 'followers'
                and exists (
                  select 1 from public.profile_follows f
                  where f.follower_id = (select auth.uid())
                    and f.followed_id = p.user_id
                )
              )
            )
        )
      )
  )
);
