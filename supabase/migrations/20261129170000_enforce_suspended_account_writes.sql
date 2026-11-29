-- Enforce admin suspension at the database write boundary, not only in the UI.
create or replace function public.reject_suspended_user_writes()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_status text;
  v_role text;
begin
  if v_uid is null then
    if tg_op = 'DELETE' then return old; else return new; end if;
  end if;

  select p.account_status, p.role::text
    into v_status, v_role
    from public.profiles p
   where p.id = v_uid;

  if v_role = 'admin' then
    if tg_op = 'DELETE' then return old; else return new; end if;
  end if;

  if v_status is distinct from 'active' then
    raise exception 'account_suspended'
      using errcode = '42501';
  end if;

  if tg_op = 'DELETE' then return old; else return new; end if;
end;
$$;

revoke all on function public.reject_suspended_user_writes() from public, anon, authenticated;

do $$
declare
  t text;
  tables_to_guard text[] := array[
    'applications','community_page_followers','community_page_posts','community_pages',
    'completion_requests','content_reports','device_push_tokens','direct_messages',
    'employer_requests','job_alerts','job_reviews','jobs','marketplace_products',
    'media_post_comments','media_post_likes','media_posts','notifications',
    'profile_follows','saved_jobs','saved_workers','support_tickets','user_follows',
    'worker_verification_requests'
  ];
begin
  foreach t in array tables_to_guard loop
    execute format('drop trigger if exists reject_suspended_writes on public.%I', t);
    execute format(
      'create trigger reject_suspended_writes before insert or update or delete on public.%I for each row execute function public.reject_suspended_user_writes()',
      t
    );
  end loop;
end;
$$;
