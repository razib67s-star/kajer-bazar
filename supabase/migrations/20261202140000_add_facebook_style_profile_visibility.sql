alter table public.profiles
  add column if not exists profile_visibility text not null default 'public';

alter table public.profiles
  drop constraint if exists profiles_profile_visibility_check;

alter table public.profiles
  add constraint profiles_profile_visibility_check
  check (profile_visibility in ('public', 'private'));

create or replace function public.set_my_profile_visibility(p_visibility text)
returns void
language plpgsql
security definer
set search_path to ''
as $function$
begin
  if auth.uid() is null then
    raise exception 'authentication_required' using errcode = '28000';
  end if;
  if p_visibility not in ('public', 'private') then
    raise exception 'invalid_profile_visibility' using errcode = '22023';
  end if;
  update public.profiles
  set profile_visibility = p_visibility
  where id = auth.uid();
  if not found then
    raise exception 'profile_not_found' using errcode = 'P0002';
  end if;
end;
$function$;

revoke all on function public.set_my_profile_visibility(text) from public, anon;
grant execute on function public.set_my_profile_visibility(text) to authenticated;

create or replace function public.get_my_profile_visibility()
returns text
language sql
stable
security definer
set search_path to ''
as $function$
  select p.profile_visibility
  from public.profiles p
  where p.id = auth.uid()
    and auth.uid() is not null;
$function$;

revoke all on function public.get_my_profile_visibility() from public, anon;
grant execute on function public.get_my_profile_visibility() to authenticated;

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
      and (v_is_owner or (p.account_status = 'active' and p.profile_visibility = 'public'));
end;
$function$;

revoke all on function public.get_profile_for_viewer(uuid) from public, anon;
grant execute on function public.get_profile_for_viewer(uuid) to authenticated;