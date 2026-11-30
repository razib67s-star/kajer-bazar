create or replace function public.get_worker_verification_status(p_profile_id uuid)
returns boolean
language plpgsql
stable
security definer
set search_path = ''
as $function$
declare
  v_verified boolean;
begin
  if auth.uid() is null then
    raise exception 'authentication_required' using errcode = '28000';
  end if;
  select p.is_verified into v_verified
  from public.profiles p
  where p.id = p_profile_id
    and (p.id = auth.uid() or p.account_status = 'active');
  return coalesce(v_verified, false);
end;
$function$;
revoke all on function public.get_worker_verification_status(uuid) from public, anon;
grant execute on function public.get_worker_verification_status(uuid) to authenticated;
