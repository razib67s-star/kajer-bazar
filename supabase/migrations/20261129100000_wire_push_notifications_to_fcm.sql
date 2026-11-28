create extension if not exists pg_net;

do $$
begin
  if not exists (
    select 1 from vault.decrypted_secrets
    where name = 'kajer_bazar_push_webhook_secret'
  ) then
    perform vault.create_secret(
      encode(extensions.gen_random_bytes(32), 'hex'),
      'kajer_bazar_push_webhook_secret',
      'Internal authentication between Kajer Bazar database notifications and the push Edge Function'
    );
  end if;

  if not exists (
    select 1 from vault.decrypted_secrets
    where name = 'kajer_bazar_publishable_key'
  ) then
    perform vault.create_secret(
      'sb_publishable_tNW2_Msxl5Hv1vH0iFOvgw__YO8gvBP',
      'kajer_bazar_publishable_key',
      'Public Supabase API key used by the database push dispatcher'
    );
  end if;
end
$$;

create schema if not exists private;
revoke all on schema private from public, anon, authenticated;

create or replace function public.get_push_webhook_secret()
returns text
language sql
security definer
set search_path = pg_catalog, vault
as $$
  select decrypted_secret
  from vault.decrypted_secrets
  where name = 'kajer_bazar_push_webhook_secret'
  limit 1;
$$;

revoke all on function public.get_push_webhook_secret() from public, anon, authenticated;
grant execute on function public.get_push_webhook_secret() to service_role;

create or replace function private.dispatch_push_notification()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, vault, net
as $$
declare
  webhook_secret text;
  publishable_key text;
begin
  select decrypted_secret into webhook_secret
  from vault.decrypted_secrets
  where name = 'kajer_bazar_push_webhook_secret'
  limit 1;

  select decrypted_secret into publishable_key
  from vault.decrypted_secrets
  where name = 'kajer_bazar_publishable_key'
  limit 1;

  if webhook_secret is null or publishable_key is null then
    raise warning 'Kajer Bazar push dispatch secrets are not configured in Vault';
    return new;
  end if;

  perform net.http_post(
    url := 'https://pdofivhvnofjhozjudji.supabase.co/functions/v1/send-push-notification',
    body := jsonb_build_object('record', to_jsonb(new)),
    headers := jsonb_build_object(
      'Content-Type', 'application/json',
      'apikey', publishable_key,
      'x-push-webhook-secret', webhook_secret
    ),
    timeout_milliseconds := 10000
  );

  return new;
end;
$$;

revoke all on function private.dispatch_push_notification() from public, anon, authenticated, service_role;

drop trigger if exists dispatch_push_notification_after_insert on public.notifications;
create trigger dispatch_push_notification_after_insert
after insert on public.notifications
for each row
when (coalesce(new.body, '') <> '')
execute function private.dispatch_push_notification();
