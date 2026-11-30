-- Allow each authenticated user to edit only their own community media post caption.
drop policy if exists "Users can update their own media" on public.media_posts;
create policy "Users can update their own media"
on public.media_posts for update to authenticated
using ((select auth.uid()) = user_id)
with check ((select auth.uid()) = user_id);

grant update (caption) on public.media_posts to authenticated;

-- SECURITY INVOKER keeps this RPC subject to the caller's RLS policies.
create or replace function public.update_my_media_post(p_post_id uuid, p_caption text)
returns void
language plpgsql
security invoker
set search_path = ''
as $$
begin
  if p_caption is null or char_length(btrim(p_caption)) > 500 then
    raise exception 'পোস্টের লেখা সর্বোচ্চ ৫০০ অক্ষরের হতে পারবে।';
  end if;
  update public.media_posts
     set caption = btrim(p_caption)
   where id = p_post_id
     and user_id = (select auth.uid());
  if not found then
    raise exception 'পোস্টটি পাওয়া যায়নি অথবা এটি আপনার পোস্ট নয়।';
  end if;
end;
$$;

revoke all on function public.update_my_media_post(uuid, text) from public, anon;
grant execute on function public.update_my_media_post(uuid, text) to authenticated;
