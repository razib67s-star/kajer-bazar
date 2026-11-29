create or replace function public.admin_list_support_tickets()
returns table (id uuid,user_id uuid,user_name text,category text,subject text,body text,status text,admin_reply text,created_at timestamptz)
language plpgsql security definer set search_path=public as $$
begin
 if auth.uid() is null or not public.is_current_user_admin() then raise exception 'admin access required'; end if;
 return query select t.id,t.user_id,coalesce(p.full_name,''),t.category,t.subject,t.body,t.status,coalesce(t.admin_reply,''),t.created_at
 from public.support_tickets t left join public.profiles p on p.id=t.user_id
 order by case when t.status in ('open','pending') then 0 else 1 end,t.created_at desc limit 300;
end; $$;
create or replace function public.admin_update_support_ticket(p_ticket_id uuid,p_status text,p_reply text)
returns boolean language plpgsql security definer set search_path=public as $$
begin
 if auth.uid() is null or not public.is_current_user_admin() then raise exception 'admin access required'; end if;
 if p_status not in ('open','in_progress','resolved','closed') then raise exception 'invalid ticket status'; end if;
 if length(coalesce(p_reply,''))>3000 then raise exception 'reply too long'; end if;
 update public.support_tickets set status=p_status,admin_reply=nullif(trim(coalesce(p_reply,'')),''),updated_at=now() where id=p_ticket_id;
 return found;
end; $$;
revoke all on function public.admin_list_support_tickets() from public,anon;
revoke all on function public.admin_update_support_ticket(uuid,text,text) from public,anon;
grant execute on function public.admin_list_support_tickets() to authenticated;
grant execute on function public.admin_update_support_ticket(uuid,text,text) to authenticated;