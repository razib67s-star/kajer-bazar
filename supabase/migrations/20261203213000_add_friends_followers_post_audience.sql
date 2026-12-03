-- Add a combined Friends / Followers audience for community posts.
-- Friends are mutual follows; followers of the author are included too.
create or replace function private.can_view_media_post(p_author_id uuid, p_visibility text)
returns boolean language sql stable security definer set search_path = ''
as $function$
  select auth.uid() is not null and exists (
    select 1 from public.profiles pr
    where pr.id = p_author_id
      and pr.account_status = 'active'
      and pr.profile_visibility = 'public'
      and (
        p_visibility = 'public'
        or (
          p_visibility in ('followers', 'friends_followers')
          and exists (
            select 1 from public.profile_follows f
            where f.follower_id = (select auth.uid())
              and f.followed_id = p_author_id
          )
        )
        or (
          p_visibility = 'friends_followers'
          and exists (
            select 1 from public.profile_follows f
            where f.follower_id = p_author_id
              and f.followed_id = (select auth.uid())
          )
        )
      )
  );
$function$;

create or replace function public.update_my_media_post(p_post_id uuid, p_caption text, p_visibility text)
returns void language plpgsql set search_path = ''
as $function$
begin
  if p_caption is null or char_length(btrim(p_caption)) > 500 then
    raise exception 'পোস্টের লেখা সর্বোচ্চ ৫০০ অক্ষরের হতে পারবে।';
  end if;
  if p_visibility not in ('public','followers','friends_followers','only_me') then
    raise exception 'পোস্টের গোপনীয়তার ধরন সঠিক নয়।';
  end if;
  update public.media_posts
     set caption = btrim(p_caption), visibility = p_visibility
   where id = p_post_id and user_id = (select auth.uid());
  if not found then
    raise exception 'পোস্টটি পাওয়া যায়নি অথবা এটি আপনার পোস্ট নয়।';
  end if;
end;
$function$;
