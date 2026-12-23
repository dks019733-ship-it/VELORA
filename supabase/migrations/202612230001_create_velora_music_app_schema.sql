-- VELORA music-app data model. Additive only: legacy teacher tables remain untouched.
create table if not exists public.velora_profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null default '',
  avatar_url text,
  locale text not null default 'th' check (locale in ('th','en')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.velora_user_settings (
  user_id uuid primary key references auth.users(id) on delete cascade,
  language text not null default 'th' check (language in ('th','en')),
  theme text not null default 'dark' check (theme in ('dark','system')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.velora_library_items (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  source text not null check (source in ('youtube_music','local','other')),
  source_track_id text not null,
  title text not null check (char_length(title) between 1 and 500),
  artist text not null default '',
  album text not null default '',
  artwork_url text,
  duration_ms bigint check (duration_ms is null or duration_ms >= 0),
  added_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint velora_library_items_user_source_track_key unique (user_id, source, source_track_id)
);

create table if not exists public.velora_playlists (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  name text not null check (char_length(name) between 1 and 120),
  description text not null default '' check (char_length(description) <= 2000),
  artwork_url text,
  is_public boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint velora_playlists_id_user_key unique (id, user_id)
);

create table if not exists public.velora_playlist_tracks (
  id uuid primary key default gen_random_uuid(),
  playlist_id uuid not null,
  user_id uuid not null,
  position integer not null check (position >= 0),
  source text not null check (source in ('youtube_music','local','other')),
  source_track_id text not null,
  title text not null check (char_length(title) between 1 and 500),
  artist text not null default '',
  album text not null default '',
  artwork_url text,
  duration_ms bigint check (duration_ms is null or duration_ms >= 0),
  created_at timestamptz not null default now(),
  constraint velora_playlist_tracks_playlist_owner_fkey
    foreign key (playlist_id, user_id)
    references public.velora_playlists(id, user_id) on delete cascade,
  constraint velora_playlist_tracks_position_key unique (playlist_id, position)
);

create index if not exists velora_library_items_user_added_idx
  on public.velora_library_items(user_id, added_at desc);
create index if not exists velora_playlists_user_updated_idx
  on public.velora_playlists(user_id, updated_at desc);
create index if not exists velora_playlist_tracks_owner_playlist_idx
  on public.velora_playlist_tracks(user_id, playlist_id, position);

alter table public.velora_profiles enable row level security;
alter table public.velora_user_settings enable row level security;
alter table public.velora_library_items enable row level security;
alter table public.velora_playlists enable row level security;
alter table public.velora_playlist_tracks enable row level security;

drop policy if exists "velora_profiles_select_own" on public.velora_profiles;
create policy "velora_profiles_select_own" on public.velora_profiles
  for select to authenticated using ((select auth.uid()) = id);
drop policy if exists "velora_profiles_insert_own" on public.velora_profiles;
create policy "velora_profiles_insert_own" on public.velora_profiles
  for insert to authenticated with check ((select auth.uid()) = id);
drop policy if exists "velora_profiles_update_own" on public.velora_profiles;
create policy "velora_profiles_update_own" on public.velora_profiles
  for update to authenticated using ((select auth.uid()) = id)
  with check ((select auth.uid()) = id);

drop policy if exists "velora_settings_select_own" on public.velora_user_settings;
create policy "velora_settings_select_own" on public.velora_user_settings
  for select to authenticated using ((select auth.uid()) = user_id);
drop policy if exists "velora_settings_insert_own" on public.velora_user_settings;
create policy "velora_settings_insert_own" on public.velora_user_settings
  for insert to authenticated with check ((select auth.uid()) = user_id);
drop policy if exists "velora_settings_update_own" on public.velora_user_settings;
create policy "velora_settings_update_own" on public.velora_user_settings
  for update to authenticated using ((select auth.uid()) = user_id)
  with check ((select auth.uid()) = user_id);

drop policy if exists "velora_library_select_own" on public.velora_library_items;
create policy "velora_library_select_own" on public.velora_library_items
  for select to authenticated using ((select auth.uid()) = user_id);
drop policy if exists "velora_library_insert_own" on public.velora_library_items;
create policy "velora_library_insert_own" on public.velora_library_items
  for insert to authenticated with check ((select auth.uid()) = user_id);
drop policy if exists "velora_library_update_own" on public.velora_library_items;
create policy "velora_library_update_own" on public.velora_library_items
  for update to authenticated using ((select auth.uid()) = user_id)
  with check ((select auth.uid()) = user_id);
drop policy if exists "velora_library_delete_own" on public.velora_library_items;
create policy "velora_library_delete_own" on public.velora_library_items
  for delete to authenticated using ((select auth.uid()) = user_id);

drop policy if exists "velora_playlists_select_own" on public.velora_playlists;
create policy "velora_playlists_select_own" on public.velora_playlists
  for select to authenticated using ((select auth.uid()) = user_id);
drop policy if exists "velora_playlists_insert_own" on public.velora_playlists;
create policy "velora_playlists_insert_own" on public.velora_playlists
  for insert to authenticated with check ((select auth.uid()) = user_id);
drop policy if exists "velora_playlists_update_own" on public.velora_playlists;
create policy "velora_playlists_update_own" on public.velora_playlists
  for update to authenticated using ((select auth.uid()) = user_id)
  with check ((select auth.uid()) = user_id);
drop policy if exists "velora_playlists_delete_own" on public.velora_playlists;
create policy "velora_playlists_delete_own" on public.velora_playlists
  for delete to authenticated using ((select auth.uid()) = user_id);

drop policy if exists "velora_playlist_tracks_select_own" on public.velora_playlist_tracks;
create policy "velora_playlist_tracks_select_own" on public.velora_playlist_tracks
  for select to authenticated using ((select auth.uid()) = user_id);
drop policy if exists "velora_playlist_tracks_insert_own" on public.velora_playlist_tracks;
create policy "velora_playlist_tracks_insert_own" on public.velora_playlist_tracks
  for insert to authenticated with check (
    (select auth.uid()) = user_id and exists (
      select 1 from public.velora_playlists p
      where p.id = playlist_id and p.user_id = (select auth.uid())
    )
  );
drop policy if exists "velora_playlist_tracks_update_own" on public.velora_playlist_tracks;
create policy "velora_playlist_tracks_update_own" on public.velora_playlist_tracks
  for update to authenticated using ((select auth.uid()) = user_id)
  with check (
    (select auth.uid()) = user_id and exists (
      select 1 from public.velora_playlists p
      where p.id = playlist_id and p.user_id = (select auth.uid())
    )
  );
drop policy if exists "velora_playlist_tracks_delete_own" on public.velora_playlist_tracks;
create policy "velora_playlist_tracks_delete_own" on public.velora_playlist_tracks
  for delete to authenticated using ((select auth.uid()) = user_id);

grant select, insert, update on public.velora_profiles to authenticated;
grant select, insert, update on public.velora_user_settings to authenticated;
grant select, insert, update, delete on public.velora_library_items to authenticated;
grant select, insert, update, delete on public.velora_playlists to authenticated;
grant select, insert, update, delete on public.velora_playlist_tracks to authenticated;
revoke all on public.velora_profiles, public.velora_user_settings,
  public.velora_library_items, public.velora_playlists, public.velora_playlist_tracks
  from anon;
