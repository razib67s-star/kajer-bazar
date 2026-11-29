-- Admin report queue and status actions.
create or replace function public.admin_list_content_reports()
returns table (
  id uuid, reporter_id uuid, reporter_name text, target_type text, target_id uuid,
  reason text, details text, status text, created_at timestamptz
)
language plpgsql security definer set search_path = ''
as $$
begin
  if auth.uid() is null or not public.is_current_user_admin() then
    raise exception 'admin_required' using errcode = '42501';
  end if;
  return query
    select r.id, r.reporter_id, coalesce(p.full_name,''), r.target_type, r.target_id,
           r.reason, r.details, r.status, r.created_at
    from public.content_reports r
    left join public.profiles p on p.id = r.reporter_id
    order by case when r.status = 'open' then 0 when r.status = 'in_review' then 1 else 2 end, r.created_at desc
    limit 300;
end;
$$;

create or replace function public.admin_update_content_report(p_report_id uuid, p_status text)
returns void
language plpgsql security definer set search_path = ''
as $$
begin
  if auth.uid() is null or not public.is_current_user_admin() then
    raise exception 'admin_required' using errcode = '42501';
  end if;
  if p_status not in ('in_review','resolved','dismissed') then
    raise exception 'invalid_report_status';
  end if;
  update public.content_reports
     set status = p_status, reviewed_by = auth.uid(), reviewed_at = now()
   where id = p_report_id;
  if not found then raise exception 'report_not_found'; end if;
end;
$$;
revoke all on function public.admin_list_content_reports() from public, anon;
revoke all on function public.admin_update_content_report(uuid,text) from public, anon;
grant execute on function public.admin_list_content_reports() to authenticated;
grant execute on function public.admin_update_content_report(uuid,text) to authenticated;