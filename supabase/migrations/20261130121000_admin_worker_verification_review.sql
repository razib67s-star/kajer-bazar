-- Admin-only worker verification queue and review actions.
alter table public.profiles
  add column if not exists is_verified boolean not null default false;

create index if not exists worker_verification_requests_pending_created_idx
  on public.worker_verification_requests (created_at asc)
  where status = 'pending';

create or replace function public.admin_list_worker_verification_requests()
returns table (
  id uuid,
  worker_id uuid,
  worker_name text,
  district text,
  upazila text,
  work_type text,
  skills text,
  experience text,
  details text,
  status text,
  created_at timestamptz
)
language plpgsql
stable
security definer
set search_path = ''
as $function$
begin
  if auth.uid() is null or not public.is_current_user_admin() then
    raise exception 'শুধু অ্যাডমিন কর্মী যাচাইকরণের আবেদন দেখতে পারবেন'
      using errcode = '42501';
  end if;

  return query
    select r.id, r.worker_id, p.full_name, p.district, p.upazila,
           p.work_type, p.skills, p.experience, r.details, r.status, r.created_at
    from public.worker_verification_requests r
    join public.profiles p on p.id = r.worker_id
    where r.status = 'pending'
    order by r.created_at asc
    limit 200;
end;
$function$;

create or replace function public.admin_review_worker_verification(
  p_request_id uuid,
  p_approve boolean,
  p_reviewer_note text default ''
)
returns void
language plpgsql
security definer
set search_path = ''
as $function$
declare
  v_worker_id uuid;
begin
  if auth.uid() is null or not public.is_current_user_admin() then
    raise exception 'শুধু অ্যাডমিন কর্মী যাচাইকরণের সিদ্ধান্ত দিতে পারবেন'
      using errcode = '42501';
  end if;

  if p_request_id is null then
    raise exception 'যাচাইকরণ আবেদনের আইডি প্রয়োজন';
  end if;

  if char_length(coalesce(p_reviewer_note, '')) > 1000 then
    raise exception 'অ্যাডমিন নোট ১০০০ অক্ষরের বেশি হতে পারবে না';
  end if;

  select r.worker_id into v_worker_id
  from public.worker_verification_requests r
  where r.id = p_request_id and r.status = 'pending'
  for update;

  if v_worker_id is null then
    raise exception 'আবেদনটি পাওয়া যায়নি অথবা আগে সিদ্ধান্ত দেওয়া হয়েছে';
  end if;

  update public.worker_verification_requests
  set status = case when p_approve then 'approved' else 'rejected' end,
      reviewed_by = auth.uid(),
      reviewed_at = now(),
      reviewer_note = nullif(trim(coalesce(p_reviewer_note, '')), '')
  where id = p_request_id;

  update public.profiles
  set is_verified = p_approve,
      updated_at = now()
  where id = v_worker_id and role = 'worker';
end;
$function$;

revoke all on function public.admin_list_worker_verification_requests() from public, anon;
revoke all on function public.admin_review_worker_verification(uuid, boolean, text) from public, anon;
grant execute on function public.admin_list_worker_verification_requests() to authenticated;
grant execute on function public.admin_review_worker_verification(uuid, boolean, text) to authenticated;
