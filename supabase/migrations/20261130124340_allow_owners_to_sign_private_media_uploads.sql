drop policy if exists "Owners and permitted viewers can read community media" on storage.objects;
create policy "Owners and permitted viewers can read community media"
on storage.objects for select
to authenticated
using (
  bucket_id = 'community-media'
  and (
    (storage.foldername(name))[1] = (select auth.uid())::text
    or exists (
      select 1
      from public.media_posts p
      where p.storage_path = storage.objects.name
         or (p.media_urls @> jsonb_build_array(storage.objects.name))
    )
    or exists (
      select 1
      from public.direct_messages m
      where position(storage.objects.name in m.body) > 0
    )
  )
);
