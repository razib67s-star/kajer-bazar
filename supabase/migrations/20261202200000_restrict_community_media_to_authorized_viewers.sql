-- Restrict private community-media reads to the actual content owner/viewer.
-- media_posts and media_stories subqueries are additionally filtered by their own RLS policies.
drop policy if exists "Owners and permitted viewers can read community media" on storage.objects;

create policy "Owners and permitted viewers can read community media"
on storage.objects
for select
to authenticated
using (
  bucket_id = 'community-media'
  and (
    -- Owners may sign their own newly uploaded files before publishing a row.
    (storage.foldername(name))[1] = (select auth.uid())::text
    -- Post and story access follows the corresponding table's RLS visibility rules.
    or exists (
      select 1
      from public.media_posts p
      where p.storage_path = storage.objects.name
         or p.media_urls @> jsonb_build_array(storage.objects.name)
    )
    or exists (
      select 1
      from public.media_stories s
      where s.storage_path = storage.objects.name
        and s.expires_at > now()
    )
    -- Chat attachments are readable only by the sender or receiver of that message.
    or exists (
      select 1
      from public.direct_messages m
      where position(storage.objects.name in m.body) > 0
        and (
          m.sender_id = (select auth.uid())
          or m.receiver_id = (select auth.uid())
        )
    )
  )
);
