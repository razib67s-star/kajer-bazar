-- Private profiles' active stories are visible only to their owner.
drop policy if exists "Signed-in users view active stories" on public.media_stories;

create policy "Signed-in users view active stories"
on public.media_stories
for select
to authenticated
using (
  expires_at > now()
  and (
    user_id = (select auth.uid())
    or exists (
      select 1
      from public.profiles pr
      where pr.id = media_stories.user_id
        and pr.profile_visibility = 'public'
    )
  )
);
