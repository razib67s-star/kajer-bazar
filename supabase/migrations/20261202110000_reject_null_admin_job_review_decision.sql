-- Require an explicit Admin decision when reviewing a job.
-- Preserve the existing Admin authorization and pending-review transition.
create or replace function public.admin_review_job(p_job_id uuid, p_approve boolean)
returns void
language plpgsql
security definer
set search_path to ''
as $function$
begin
  if not public.is_current_user_admin() then
    raise exception 'admin_required' using errcode = '42501';
  end if;

  if p_approve is null then
    raise exception 'job_review_decision_required' using errcode = '22023';
  end if;

  update public.jobs
  set status = case
    when p_approve then 'published'::public.job_status
    else 'closed'::public.job_status
  end
  where id = p_job_id and status = 'pending_review';

  if not found then
    raise exception 'job_not_pending_review';
  end if;
end;
$function$;

revoke execute on function public.admin_review_job(uuid, boolean) from public, anon;
grant execute on function public.admin_review_job(uuid, boolean) to authenticated;
