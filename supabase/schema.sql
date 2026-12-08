-- Outsy PostgreSQL / Supabase Database Schema
-- Run this script in your Supabase Project SQL Editor.

create extension if not exists "pgcrypto";

-- 1. PROFILES
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  name text not null default '',
  username text unique not null,
  city text not null default 'Lahore',
  bio text not null default '',
  avatar_url text,
  interests text[] not null default '{}',
  share_location boolean not null default false,
  profile_public boolean not null default true,
  fcm_token text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 2. CATEGORIES
create table if not exists public.categories (
  id text primary key,
  display_name text not null,
  group_name text not null
);

-- 3. INTERESTS
create table if not exists public.interests (
  id uuid primary key default gen_random_uuid(),
  name text unique not null,
  category_group text not null
);

-- 4. ACTIVITIES
create table if not exists public.activities (
  id uuid primary key default gen_random_uuid(),
  title text not null,
  category text not null,
  description text not null,
  activity_date text not null,
  activity_time text not null,
  venue text not null,
  city text not null,
  host_id uuid not null references public.profiles(id) on delete cascade,
  host_name text not null default '',
  host_username text not null default '',
  max_participants integer not null check (max_participants >= 2),
  current_participants integer not null default 1 check (current_participants >= 0),
  skill_level text not null default 'ALL_LEVELS',
  estimated_cost_pkr integer not null default 0 check (estimated_cost_pkr >= 0),
  duration_minutes integer not null default 90 check (duration_minutes >= 15),
  energy_level text not null default 'MEDIUM',
  is_outdoor boolean not null default true,
  is_solo_friendly boolean not null default false,
  image_url text,
  is_cancelled boolean not null default false,
  created_at timestamptz not null default now()
);

create index if not exists idx_activities_city on public.activities(city);
create index if not exists idx_activities_category on public.activities(category);

-- 5. ACTIVITY MEMBERS
create table if not exists public.activity_members (
  activity_id uuid not null references public.activities(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  role text not null default 'member' check (role in ('host', 'member')),
  joined_at timestamptz not null default now(),
  primary key (activity_id, user_id)
);

-- 6. JOIN REQUESTS
create table if not exists public.join_requests (
  id uuid primary key default gen_random_uuid(),
  activity_id uuid not null references public.activities(id) on delete cascade,
  requester_id uuid not null references public.profiles(id) on delete cascade,
  note text not null default '',
  status text not null default 'PENDING' check (status in ('PENDING', 'ACCEPTED', 'REJECTED')),
  created_at timestamptz not null default now(),
  unique (activity_id, requester_id)
);

-- 7. SAVED ACTIVITIES
create table if not exists public.saved_activities (
  user_id uuid not null references public.profiles(id) on delete cascade,
  activity_id uuid not null references public.activities(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (user_id, activity_id)
);

-- 8. NOTIFICATIONS
create table if not exists public.notifications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  type text not null,
  title text not null,
  message text not null,
  activity_id uuid references public.activities(id) on delete set null,
  is_read boolean not null default false,
  created_at timestamptz not null default now()
);

-- 9. FEEDBACK
create table if not exists public.feedback (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  rating integer not null check (rating between 1 and 5),
  message text not null,
  created_at timestamptz not null default now()
);

-- 10. REPORTS (Safety & Moderation)
create table if not exists public.reports (
  id uuid primary key default gen_random_uuid(),
  reporter_id uuid not null references public.profiles(id) on delete cascade,
  target_type text not null check (target_type in ('user', 'activity')),
  target_id text not null,
  reason text not null,
  details text not null default '',
  status text not null default 'OPEN',
  created_at timestamptz not null default now()
);

-- ==========================================
-- ROW LEVEL SECURITY (RLS)
-- ==========================================
alter table public.profiles enable row level security;
alter table public.categories enable row level security;
alter table public.interests enable row level security;
alter table public.activities enable row level security;
alter table public.activity_members enable row level security;
alter table public.join_requests enable row level security;
alter table public.saved_activities enable row level security;
alter table public.notifications enable row level security;
alter table public.feedback enable row level security;
alter table public.reports enable row level security;

-- Profiles policies
create policy "Public profiles are viewable by authenticated users"
  on public.profiles for select to authenticated using (profile_public = true or auth.uid() = id);
create policy "Users can insert own profile"
  on public.profiles for insert to authenticated with check (auth.uid() = id);
create policy "Users can update own profile"
  on public.profiles for update to authenticated using (auth.uid() = id);

-- Categories & Interests (read-only for clients)
create policy "Categories readable by everyone"
  on public.categories for select to authenticated using (true);
create policy "Interests readable by everyone"
  on public.interests for select to authenticated using (true);

-- Activities policies
create policy "Activities readable by authenticated users"
  on public.activities for select to authenticated using (true);
create policy "Hosts can create activities"
  on public.activities for insert to authenticated with check (auth.uid() = host_id);
create policy "Hosts can update own activities"
  on public.activities for update to authenticated using (auth.uid() = host_id);

-- Activity Members policies
create policy "Members viewable by authenticated users"
  on public.activity_members for select to authenticated using (true);
create policy "Users can join or hosts can add members"
  on public.activity_members for insert to authenticated
  with check (
    auth.uid() = user_id or
    exists (select 1 from public.activities a where a.id = activity_id and a.host_id = auth.uid())
  );
create policy "Users can leave or hosts can remove members"
  on public.activity_members for delete to authenticated
  using (
    auth.uid() = user_id or
    exists (select 1 from public.activities a where a.id = activity_id and a.host_id = auth.uid())
  );

-- Join Requests policies
create policy "Requesters and hosts can view join requests"
  on public.join_requests for select to authenticated
  using (
    auth.uid() = requester_id or
    exists (select 1 from public.activities a where a.id = activity_id and a.host_id = auth.uid())
  );
create policy "Users can create own join requests"
  on public.join_requests for insert to authenticated with check (auth.uid() = requester_id);
create policy "Hosts can accept or reject join requests"
  on public.join_requests for update to authenticated
  using (exists (select 1 from public.activities a where a.id = activity_id and a.host_id = auth.uid()));

-- Saved Activities policies
create policy "Users manage own saved activities"
  on public.saved_activities for all to authenticated
  using (auth.uid() = user_id) with check (auth.uid() = user_id);

-- Notifications policies
create policy "Users read and update own notifications"
  on public.notifications for all to authenticated
  using (auth.uid() = user_id) with check (auth.uid() = user_id);

-- Feedback & Reports policies
create policy "Users submit own feedback"
  on public.feedback for insert to authenticated with check (auth.uid() = user_id);
create policy "Users submit own reports"
  on public.reports for insert to authenticated with check (auth.uid() = reporter_id);

-- ==========================================
-- STORAGE BUCKETS & POLICIES
-- ==========================================
insert into storage.buckets (id, name, public) values ('activity-images', 'activity-images', true) on conflict do nothing;
insert into storage.buckets (id, name, public) values ('avatars', 'avatars', true) on conflict do nothing;

create policy "Authenticated users upload activity images"
  on storage.objects for insert to authenticated
  with check (bucket_id in ('activity-images', 'avatars') and auth.uid()::text = (storage.foldername(name))[1]);

create policy "Public read access for activity images and avatars"
  on storage.objects for select to public
  using (bucket_id in ('activity-images', 'avatars'));

-- ==========================================
-- TABLE PRIVILEGES (RLS policies do not grant SQL table privileges)
-- ==========================================
grant usage on schema public to authenticated;
grant select, insert, update on table public.profiles to authenticated;
grant select on table public.categories, public.interests to authenticated;
grant select, insert, update on table public.activities to authenticated;
grant select, insert, delete on table public.activity_members to authenticated;
grant select, insert, update on table public.join_requests to authenticated;
grant select, insert, delete on table public.saved_activities to authenticated;
grant select, insert, update on table public.notifications to authenticated;
grant insert on table public.feedback to authenticated;
grant insert on table public.reports to authenticated;
