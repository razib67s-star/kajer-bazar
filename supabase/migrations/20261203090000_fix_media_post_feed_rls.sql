-- Fix feed visibility without exposing profile rows through the Data API.
-- SECURITY DEFINER is limited to this boolean authorization check; callers cannot
-- retrieve profile data and the function always evaluates the current auth.uid().
create or replace function private.can_view_media_post(
  p_author_id uuid,
  p_visibility text
)
returns boolean
language sql
stable
security definer
set search_path = ''
as $function$
  select
    auth.uid() is not null
    and exists (
      select 1
      from public.profiles pr
      where pr.id = p_author_id
        and pr.account_status = 'active'
        and pr.profile_visibility = 'public'
        and (
          p_visibility = 'public'
          or (
            p_visibility = 'followers'
            and exists (
              select 1
              from public.profile_follows f
              where f.follower_id = (select auth.uid())
                and f.followed_id = p_author_id
            )
          )
        )
    );
$function$;

revoke all on function private.can_view_media_post(uuid, text) from public, anon;
grant usage on schema private to authenticated;
grant execute on function private.can_view_media_post(uuid, text) to authenticated;

drop policy if exists "Visible community posts" on public.media_posts;
create policy "Visible community posts"
on public.media_posts
for select
to authenticated
using (
  user_id = (select auth.uid())
  or private.can_view_media_post(user_id, visibility)
);
