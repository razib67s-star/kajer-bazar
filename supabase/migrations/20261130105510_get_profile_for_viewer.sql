-- Allow signed-in users to open active profiles while hiding private contact and address fields.
create or replace function public.get_profile_for_viewer(p_profile_id uuid)
returns table (
  full_name text,
  role text,
  district text,
  upazila text,
  phone text,
  contact_phone text,
  current_address text,
  permanent_address text,
  work_type text,
  skills text,
  avatar_url text,
  cover_url text,
  organization_name text,
  organization_type text,
  organization_details text,
  contact_person text,
  experience text,
  availability text,
  expected_wage text,
  portfolio text
)
language plpgsql
stable
security definer
set search_path to ''
as $function$
declare
  v_is_owner boolean;
begin
  if auth.uid() is null then
    raise exception 'authentication_required' using errcode = '28000';
  end if;

  v_is_owner := auth.uid() = p_profile_id;

  return query
    select
      p.full_name,
      p.role::text,
      p.district,
      p.upazila,
      case when v_is_owner then p.phone else null end,
      case when v_is_owner then p.contact_phone else null end,
      case when v_is_owner then p.current_address else null end,
      case when v_is_owner then p.permanent_address else null end,
      p.work_type,
      p.skills,
      p.avatar_url,
      p.cover_url,
      p.organization_name,
      p.organization_type,
      p.organization_details,
      case when v_is_owner then p.contact_person else null end,
      p.experience,
      p.availability,
      p.expected_wage,
      p.portfolio
    from public.profiles p
    where p.id = p_profile_id
      and (v_is_owner or p.account_status = 'active');
end;
$function$;

revoke all on function public.get_profile_for_viewer(uuid) from public, anon;
grant execute on function public.get_profile_for_viewer(uuid) to authenticated;
