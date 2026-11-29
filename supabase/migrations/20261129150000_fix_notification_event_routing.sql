-- Correct job-alert notification kind and route application status changes to the right person.
create or replace function private.notify_job_alert_matches()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public
as $$
begin
  if new.status::text <> 'published' then
    return new;
  end if;
  if tg_op = 'UPDATE' and old.status::text = 'published' then
    return new;
  end if;

  insert into public.notifications (recipient_id, actor_id, kind, title, body, target_type, target_id)
  select a.user_id, new.employer_id, 'job_alert', 'নতুন কাজের খবর',
         left(new.title || ' — ' || new.district, 180), 'job', new.id
  from public.job_alerts a
  where a.active = true
    and a.user_id <> new.employer_id
    and (a.category is null or a.category = '' or lower(a.category) = lower(new.category))
    and (a.district is null or a.district = '' or lower(a.district) = lower(new.district))
    and (a.upazila is null or a.upazila = '' or lower(a.upazila) = lower(coalesce(new.upazila, '')))
    and (a.keyword is null or a.keyword = '' or
         position(lower(a.keyword) in lower(new.title || ' ' || new.description)) > 0);
  return new;
end;
$$;

create or replace function private.notify_application_event()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public
as $$
declare
  job_owner uuid;
  job_title text;
begin
  select employer_id, title into job_owner, job_title
  from public.jobs where id = new.job_id;

  if job_owner is null then
    return new;
  end if;

  if tg_op = 'INSERT' then
    if job_owner <> new.worker_id then
      insert into public.notifications (recipient_id, actor_id, kind, title, body, target_type, target_id)
      values (job_owner, new.worker_id, 'application', 'নতুন কাজের আবেদন',
        left(coalesce(job_title, 'আপনার কাজ') || ' — নতুন আবেদন জমা হয়েছে।', 180),
        'application', new.id);
    end if;
  elsif old.status::text is distinct from new.status::text then
    if new.status::text = 'withdrawn' then
      insert into public.notifications (recipient_id, actor_id, kind, title, body, target_type, target_id)
      values (job_owner, new.worker_id, 'application', 'আবেদন প্রত্যাহার',
        left(coalesce(job_title, 'আপনার কাজ') || ' — কর্মী আবেদনটি প্রত্যাহার করেছেন।', 180),
        'application', new.id);
    elsif new.status::text in ('selected', 'rejected') then
      insert into public.notifications (recipient_id, actor_id, kind, title, body, target_type, target_id)
      values (new.worker_id, job_owner, 'application', 'আবেদনের অবস্থা পরিবর্তন',
        left(coalesce(job_title, 'আপনার আবেদন') || ' — অবস্থা: ' || new.status::text, 180),
        'application', new.id);
    end if;
  end if;
  return new;
end;
$$;
