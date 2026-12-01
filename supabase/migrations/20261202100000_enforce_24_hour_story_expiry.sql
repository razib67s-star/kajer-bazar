-- Enforce the intended 24-hour maximum story lifetime at the database boundary.
-- The app omits expires_at on insert and relies on the table default; this policy
-- prevents clients from creating stories with longer-than-24-hour visibility.
drop policy if exists "Users publish their own stories" on public.media_stories;
create policy "Users publish their own stories"
on public.media_stories for insert to authenticated
with check (
  (select auth.uid()) = user_id
  and expires_at > now()
  and expires_at <= now() + interval '24 hours'
);
