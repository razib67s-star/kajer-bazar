-- Notify job owners/workers about applications, and users about reviews/follows.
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
    insert into public.notifications (recipient_id, actor_id, kind, title, body, target_type, target_id)
    values (new.worker_id, job_owner, 'application', 'আবেদনের অবস্থা পরিবর্তন',
      left(coalesce(job_title, 'আপনার আবেদন') || ' — অবস্থা: ' || new.status::text, 180),
      'application', new.id);
  end if;
  return new;
end;
$$;

create or replace function private.notify_job_review_insert()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public
as $$
begin
  if new.reviewer_id <> new.reviewee_id then
    insert into public.notifications (recipient_id, actor_id, kind, title, body, target_type, target_id)
    values (new.reviewee_id, new.reviewer_id, 'review', 'আপনি নতুন রিভিউ পেয়েছেন',
      left('আপনাকে ' || new.rating::text || '/৫ স্টার দেওয়া হয়েছে। ' || coalesce(new.review_text, ''), 180),
      'review', new.id);
  end if;
  return new;
end;
$$;

create or replace function private.notify_profile_follow_insert()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public
as $$
begin
  if new.follower_id <> new.followed_id then
    insert into public.notifications (recipient_id, actor_id, kind, title, body, target_type, target_id)
    values (new.followed_id, new.follower_id, 'follow', 'নতুন ফলোয়ার',
      'কেউ আপনার প্রোফাইল ফলো করেছেন।', 'profile', new.follower_id);
  end if;
  return new;
end;
$$;

create or replace function private.notify_user_follow_insert()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public
as $$
begin
  if new.follower_id <> new.following_id then
    insert into public.notifications (recipient_id, actor_id, kind, title, body, target_type, target_id)
    values (new.following_id, new.follower_id, 'follow', 'নতুন ফলোয়ার',
      'কেউ আপনার প্রোফাইল ফলো করেছেন।', 'profile', new.follower_id);
  end if;
  return new;
end;
$$;

revoke all on function private.notify_application_event() from public, anon, authenticated;
revoke all on function private.notify_job_review_insert() from public, anon, authenticated;
revoke all on function private.notify_profile_follow_insert() from public, anon, authenticated;
revoke all on function private.notify_user_follow_insert() from public, anon, authenticated;

drop trigger if exists applications_create_notifications on public.applications;
create trigger applications_create_notifications
after insert or update of status on public.applications
for each row execute function private.notify_application_event();

drop trigger if exists job_reviews_create_notification on public.job_reviews;
create trigger job_reviews_create_notification
after insert on public.job_reviews
for each row execute function private.notify_job_review_insert();

drop trigger if exists profile_follows_create_notification on public.profile_follows;
create trigger profile_follows_create_notification
after insert on public.profile_follows
for each row execute function private.notify_profile_follow_insert();

drop trigger if exists user_follows_create_notification on public.user_follows;
create trigger user_follows_create_notification
after insert on public.user_follows
for each row execute function private.notify_user_follow_insert();
