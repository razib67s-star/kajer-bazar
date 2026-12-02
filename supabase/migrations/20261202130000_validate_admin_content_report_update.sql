-- Validate report identifiers and status values before Admin report updates.
-- Preserve existing Admin-only access and supported status transitions.
create or replace function public.admin_update_content_report(p_report_id uuid, p_status text)
returns void
language plpgsql
security definer
set search_path to ''
as $function$
begin
  if auth.uid() is null or not public.is_current_user_admin() then
    raise exception 'admin_required' using errcode = '42501';
  end if;

  if p_status is null or p_status not in ('in_review','resolved','dismissed') then
    raise exception 'invalid_report_status' using errcode = '22023';
  end if;

  if p_report_id is null then
    raise exception 'report_id_required' using errcode = '22023';
  end if;

  update public.content_reports
  set status = p_status,
      reviewed_by = auth.uid(),
      reviewed_at = now()
  where id = p_report_id;

  if not found then
    raise exception 'report_not_found';
  end if;
end;
$function$;

revoke execute on function public.admin_update_content_report(uuid, text) from public, anon;
grant execute on function public.admin_update_content_report(uuid, text) to authenticated;
