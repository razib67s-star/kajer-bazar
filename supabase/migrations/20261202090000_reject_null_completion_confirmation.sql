create or replace function public.respond_job_completion(p_request_id uuid, p_confirm boolean)
returns void
language plpgsql
security definer
set search_path = ''
as $function$
declare
  v_job uuid;
begin
  if auth.uid() is null then
    raise exception 'authentication_required' using errcode = '28000';
  end if;

  if p_confirm is null then
    raise exception 'completion_confirmation_required' using errcode = '22023';
  end if;

  select c.job_id into v_job
  from public.completion_requests c
  where c.id = p_request_id
    and c.employer_id = auth.uid()
    and c.review_status = 'awaiting_employer'
  for update;

  if v_job is null then
    raise exception 'completion_request_not_available' using errcode = '42501';
  end if;

  if p_confirm then
    update public.completion_requests
    set employer_confirmed_at = now(), review_status = 'completed'
    where id = p_request_id;

    update public.jobs
    set status = 'completed'
    where id = v_job and status = 'in_progress';
  else
    update public.completion_requests
    set disputed_at = now(), review_status = 'dispute_review'
    where id = p_request_id;

    update public.jobs
    set status = 'disputed'
    where id = v_job and status = 'in_progress';
  end if;
end;
$function$;

revoke all on function public.respond_job_completion(uuid, boolean) from public, anon;
grant execute on function public.respond_job_completion(uuid, boolean) to authenticated;
