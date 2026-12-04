-- Infinity Termux Bridge: private queue, device tokens stored as SHA-256 hashes.
create schema if not exists private;
revoke all on schema private from public, anon, authenticated;
grant usage on schema private to postgres, service_role;

create table if not exists private.infinity_bridge_devices (
  id uuid primary key,
  name text not null,
  token_hash bytea not null,
  enabled boolean not null default true,
  last_seen_at timestamptz,
  last_seen_meta jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);
create table if not exists private.infinity_bridge_jobs (
  id uuid primary key default gen_random_uuid(),
  device_id uuid not null references private.infinity_bridge_devices(id),
  action text not null,
  payload jsonb not null default '{}'::jsonb,
  status text not null default 'pending' check (status in ('pending','claimed','completed','failed','cancelled')),
  approved boolean not null default false,
  requested_by text not null default 'chatgpt',
  created_at timestamptz not null default now(),
  claimed_at timestamptz,
  finished_at timestamptz,
  result jsonb,
  error text
);
create index if not exists infinity_bridge_jobs_poll_idx
 on private.infinity_bridge_jobs(device_id,status,approved,created_at);
create table if not exists private.infinity_bridge_events (
 id bigint generated always as identity primary key,
 device_id uuid references private.infinity_bridge_devices(id),
 job_id uuid references private.infinity_bridge_jobs(id),
 event text not null,
 detail jsonb not null default '{}'::jsonb,
 created_at timestamptz not null default now()
);
alter table private.infinity_bridge_devices enable row level security;
alter table private.infinity_bridge_jobs enable row level security;
alter table private.infinity_bridge_events enable row level security;

create or replace function public.infinity_bridge_claim(p_device_id uuid,p_token text)
returns jsonb language plpgsql security definer set search_path=''
as $$
declare v_job private.infinity_bridge_jobs%rowtype;
begin
 if not exists(select 1 from private.infinity_bridge_devices d where d.id=p_device_id and d.enabled
   and d.token_hash=extensions.digest(convert_to(coalesce(p_token,''),'UTF8'),'sha256')) then
   raise exception 'bridge authentication failed' using errcode='28000';
 end if;
 update private.infinity_bridge_devices set last_seen_at=now(),
   last_seen_meta=jsonb_build_object('agent','infinity-termux','protocol',1) where id=p_device_id;
 select * into v_job from private.infinity_bridge_jobs
   where device_id=p_device_id and status='pending' and approved=true
   order by created_at for update skip locked limit 1;
 if not found then return jsonb_build_object('ok',true,'job',null); end if;
 update private.infinity_bridge_jobs set status='claimed',claimed_at=now() where id=v_job.id;
 insert into private.infinity_bridge_events(device_id,job_id,event,detail)
   values(p_device_id,v_job.id,'claimed',jsonb_build_object('action',v_job.action));
 return jsonb_build_object('ok',true,'job',jsonb_build_object('id',v_job.id,'action',v_job.action,'payload',v_job.payload));
end $$;

create or replace function public.infinity_bridge_complete(
 p_device_id uuid,p_token text,p_job_id uuid,p_status text,
 p_result jsonb default '{}'::jsonb,p_error text default null)
returns jsonb language plpgsql security definer set search_path=''
as $$
declare v_rows integer;
begin
 if p_status not in ('completed','failed') then raise exception 'invalid job status'; end if;
 if not exists(select 1 from private.infinity_bridge_devices d where d.id=p_device_id and d.enabled
   and d.token_hash=extensions.digest(convert_to(coalesce(p_token,''),'UTF8'),'sha256')) then
   raise exception 'bridge authentication failed' using errcode='28000';
 end if;
 update private.infinity_bridge_jobs set status=p_status,result=coalesce(p_result,'{}'::jsonb),
   error=p_error,finished_at=now() where id=p_job_id and device_id=p_device_id and status='claimed';
 get diagnostics v_rows=row_count;
 if v_rows=0 then raise exception 'job not found or not claimable'; end if;
 insert into private.infinity_bridge_events(device_id,job_id,event,detail)
   values(p_device_id,p_job_id,p_status,jsonb_build_object('error',p_error));
 return jsonb_build_object('ok',true,'job_id',p_job_id,'status',p_status);
end $$;

create or replace function public.infinity_bridge_heartbeat(p_device_id uuid,p_token text,p_meta jsonb default '{}'::jsonb)
returns jsonb language plpgsql security definer set search_path=''
as $$
begin
 update private.infinity_bridge_devices set last_seen_at=now(),last_seen_meta=coalesce(p_meta,'{}'::jsonb)
  where id=p_device_id and enabled and token_hash=extensions.digest(convert_to(coalesce(p_token,''),'UTF8'),'sha256');
 if not found then raise exception 'bridge authentication failed' using errcode='28000'; end if;
 return jsonb_build_object('ok',true,'device_id',p_device_id,'server_time',now());
end $$;

revoke all on function public.infinity_bridge_claim(uuid,text) from public;
revoke all on function public.infinity_bridge_complete(uuid,text,uuid,text,jsonb,text) from public;
revoke all on function public.infinity_bridge_heartbeat(uuid,text,jsonb) from public;
grant execute on function public.infinity_bridge_claim(uuid,text) to anon,authenticated,service_role;
grant execute on function public.infinity_bridge_complete(uuid,text,uuid,text,jsonb,text) to anon,authenticated,service_role;
grant execute on function public.infinity_bridge_heartbeat(uuid,text,jsonb) to anon,authenticated,service_role;
