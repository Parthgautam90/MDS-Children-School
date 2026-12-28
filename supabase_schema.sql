-- MDS Children School: Supabase schema
-- Run in Supabase SQL Editor. Create the first admin auth user in Authentication,
-- then insert their UUID into public.admin_users.
create extension if not exists pgcrypto;

create table if not exists public.admin_users(
 user_id uuid primary key references auth.users(id) on delete cascade,
 created_at timestamptz not null default now()
);
create table if not exists public.students(
 id uuid primary key default gen_random_uuid(),
 auth_user_id uuid unique references auth.users(id) on delete cascade,
 student_id text unique not null,
 full_name text not null,
 class_name text,
 section text,
 parent_phone text,
 created_at timestamptz not null default now()
);
create table if not exists public.teachers(
 id uuid primary key default gen_random_uuid(),
 auth_user_id uuid unique references auth.users(id) on delete cascade,
 teacher_id text unique not null,
 full_name text not null,
 email text unique not null,
 subject text,
 created_at timestamptz not null default now()
);
create table if not exists public.marks(
 id uuid primary key default gen_random_uuid(),
 student_id text not null references public.students(student_id) on delete cascade,
 exam_name text not null, subject text not null,
 marks_obtained numeric(7,2) not null check(marks_obtained>=0),
 maximum_marks numeric(7,2) not null check(maximum_marks>0 and marks_obtained<=maximum_marks),
 exam_date date, created_at timestamptz not null default now()
);
create table if not exists public.attendance(
 id uuid primary key default gen_random_uuid(),
 student_id text not null references public.students(student_id) on delete cascade,
 attendance_date date not null, status text not null check(status in ('present','absent','late')),
 unique(student_id,attendance_date)
);
create table if not exists public.classwork_homework(
 id uuid primary key default gen_random_uuid(),
 class_name text not null, subject text not null,
 work_type text not null check(work_type in ('homework','classwork')),
 title text not null, instructions text,
 due_date date, created_at timestamptz not null default now()
);
create table if not exists public.fees(
 id uuid primary key default gen_random_uuid(),
 student_id text not null references public.students(student_id) on delete cascade,
 fee_period text not null, amount numeric(10,2) not null check(amount>=0),
 status text not null check(status in ('pending','paid','partial')),
 paid_date date, created_at timestamptz not null default now()
);
create table if not exists public.notices(
 id uuid primary key default gen_random_uuid(), title text not null, body text not null,
 publish_date date, status text not null default 'draft' check(status in ('draft','published')),
 created_at timestamptz not null default now()
);
create table if not exists public.site_settings(
 id integer primary key check(id=1), settings jsonb not null default '{}'::jsonb,
 updated_at timestamptz not null default now()
);
create table if not exists public.gallery(
 id uuid primary key default gen_random_uuid(), image_url text not null, caption text,
 category text, display_order integer not null default 0, created_at timestamptz not null default now()
);

create or replace function public.is_admin()
returns boolean language sql stable security definer set search_path=public
as $$ select exists(select 1 from public.admin_users where user_id=auth.uid()); $$;
revoke all on function public.is_admin() from public;
grant execute on function public.is_admin() to authenticated;

alter table public.admin_users enable row level security;
alter table public.students enable row level security;
alter table public.teachers enable row level security;
alter table public.marks enable row level security;
alter table public.attendance enable row level security;
alter table public.classwork_homework enable row level security;
alter table public.fees enable row level security;
alter table public.notices enable row level security;
alter table public.site_settings enable row level security;
alter table public.gallery enable row level security;

-- Admin-only management policies
create policy "admin manage students" on public.students for all to authenticated using(public.is_admin()) with check(public.is_admin());
create policy "admin manage teachers" on public.teachers for all to authenticated using(public.is_admin()) with check(public.is_admin());
create policy "admin manage marks" on public.marks for all to authenticated using(public.is_admin()) with check(public.is_admin());
create policy "admin manage attendance" on public.attendance for all to authenticated using(public.is_admin()) with check(public.is_admin());
create policy "admin manage work" on public.classwork_homework for all to authenticated using(public.is_admin()) with check(public.is_admin());
create policy "admin manage fees" on public.fees for all to authenticated using(public.is_admin()) with check(public.is_admin());
create policy "admin manage notices" on public.notices for all to authenticated using(public.is_admin()) with check(public.is_admin());
create policy "admin manage settings" on public.site_settings for all to authenticated using(public.is_admin()) with check(public.is_admin());
create policy "admin manage gallery" on public.gallery for all to authenticated using(public.is_admin()) with check(public.is_admin());
create policy "admin read own admin row" on public.admin_users for select to authenticated using(user_id=auth.uid());

-- Public website may read only published notices, settings and gallery.
create policy "public read published notices" on public.notices for select to anon,authenticated using(status='published');
create policy "public read site settings" on public.site_settings for select to anon,authenticated using(true);
create policy "public read gallery" on public.gallery for select to anon,authenticated using(true);

-- Student self-read access. Writes remain admin-only.
create policy "student read own profile" on public.students for select to authenticated using(auth_user_id=auth.uid());
create policy "student read own marks" on public.marks for select to authenticated using(exists(select 1 from public.students s where s.student_id=marks.student_id and s.auth_user_id=auth.uid()));
create policy "student read own attendance" on public.attendance for select to authenticated using(exists(select 1 from public.students s where s.student_id=attendance.student_id and s.auth_user_id=auth.uid()));
create policy "student read class work" on public.classwork_homework for select to authenticated using(exists(select 1 from public.students s where s.auth_user_id=auth.uid() and s.class_name=classwork_homework.class_name));
create policy "student read own fees" on public.fees for select to authenticated using(exists(select 1 from public.students s where s.student_id=fees.student_id and s.auth_user_id=auth.uid()));

-- Teachers may read their assigned account and class records; adjust class/subject assignments as school policy requires.
create policy "teacher read own profile" on public.teachers for select to authenticated using(auth_user_id=auth.uid());
