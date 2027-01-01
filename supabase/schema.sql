-- =============================================================================
-- BUY SELL INDIA - Complete Supabase Database & Storage Schema (with strict RLS)
-- Run this entire script inside: Supabase Dashboard -> SQL Editor -> New Query
-- =============================================================================

create extension if not exists "pgcrypto";

-- -----------------------------------------------------------------------------
-- 1. Helper Trigger for updated_at
-- -----------------------------------------------------------------------------
create or replace function public.set_updated_at()
returns trigger
language plpgsql
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

-- -----------------------------------------------------------------------------
-- 2. PROFILES (Owner-private account info)
-- -----------------------------------------------------------------------------
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null check (char_length(display_name) between 1 and 80),
  phone text not null check (char_length(phone) between 10 and 15),
  city text not null default 'Mumbai' check (char_length(city) between 1 and 40),
  avatar_url text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.profiles
  add column if not exists state text not null default '',
  add column if not exists district text not null default '',
  add column if not exists village text not null default '';

drop trigger if exists trg_profiles_updated_at on public.profiles;
create trigger trg_profiles_updated_at
  before update on public.profiles
  for each row execute function public.set_updated_at();

alter table public.profiles enable row level security;

drop policy if exists "profiles_select_own" on public.profiles;
create policy "profiles_select_own"
  on public.profiles for select
  to authenticated
  using (auth.uid() = id);

drop policy if exists "profiles_insert_own" on public.profiles;
create policy "profiles_insert_own"
  on public.profiles for insert
  to authenticated
  with check (auth.uid() = id);

drop policy if exists "profiles_update_own" on public.profiles;
create policy "profiles_update_own"
  on public.profiles for update
  to authenticated
  using (auth.uid() = id)
  with check (auth.uid() = id);

drop policy if exists "profiles_delete_own" on public.profiles;
create policy "profiles_delete_own"
  on public.profiles for delete
  to authenticated
  using (auth.uid() = id);

-- Auto-create profile row (and user_settings row when available) when a user signs up
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  insert into public.profiles (id, display_name, phone, city)
  values (
    new.id,
    coalesce(nullif(trim(new.raw_user_meta_data->>'full_name'), ''), 'Marketplace User'),
    coalesce(nullif(trim(new.raw_user_meta_data->>'phone'), ''), '0000000000'),
    coalesce(nullif(trim(new.raw_user_meta_data->>'city'), ''), 'Mumbai')
  )
  on conflict (id) do nothing;

  if to_regclass('public.user_settings') is not null then
    insert into public.user_settings (user_id, location_city_village)
    values (
      new.id,
      coalesce(nullif(trim(new.raw_user_meta_data->>'city'), ''), '')
    )
    on conflict (user_id) do nothing;
  end if;

  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

-- -----------------------------------------------------------------------------
-- 3. PRODUCTS (Marketplace listings)
-- -----------------------------------------------------------------------------
create table if not exists public.products (
  id uuid primary key default gen_random_uuid(),
  seller_id uuid not null references auth.users(id) on delete cascade,
  seller_name text not null check (char_length(seller_name) between 1 and 80),
  seller_city text not null check (char_length(seller_city) between 1 and 40),
  seller_phone text check (seller_phone is null or char_length(seller_phone) between 10 and 15),
  allow_calls boolean not null default true,
  title text not null check (char_length(title) between 3 and 100),
  brand text not null default '' check (char_length(brand) <= 60),
  category text not null check (category in ('MOBILES','VEHICLES','ELECTRONICS','HOME','FASHION','APPLIANCES','BOOKS')),
  condition text not null check (condition in ('BRAND_NEW','LIKE_NEW','GENTLY_USED','REFURBISHED')),
  price_inr bigint not null check (price_inr between 1 and 100000000),
  original_price_inr bigint check (original_price_inr is null or original_price_inr > 0),
  city text not null check (char_length(city) between 1 and 40),
  locality text not null default '' check (char_length(locality) <= 80),
  latitude double precision check (latitude is null or (latitude between -90 and 90)),
  longitude double precision check (longitude is null or (longitude between -180 and 180)),
  description text not null check (char_length(description) between 10 and 2000),
  warranty_info text check (warranty_info is null or char_length(warranty_info) <= 120),
  image_url text check (image_url is null or image_url ~ '^https://'),
  negotiable boolean not null default true,
  featured boolean not null default false,
  status text not null default 'ACTIVE' check (status in ('ACTIVE','SOLD','INACTIVE')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- Additive columns for existing deployments
alter table public.products
  add column if not exists allow_whatsapp boolean not null default true,
  add column if not exists show_phone boolean not null default true,
  add column if not exists seller_avatar_url text;

-- Safely widen products_status_check to support INACTIVE listings
alter table public.products drop constraint if exists products_status_check;
alter table public.products
  add constraint products_status_check check (status in ('ACTIVE','SOLD','INACTIVE'));

create index if not exists idx_products_status_created on public.products (status, created_at desc);
create index if not exists idx_products_seller on public.products (seller_id, created_at desc);
create index if not exists idx_products_city_category on public.products (city, category);

drop trigger if exists trg_products_updated_at on public.products;
create trigger trg_products_updated_at
  before update on public.products
  for each row execute function public.set_updated_at();

alter table public.products enable row level security;

drop policy if exists "products_select_active_or_owner" on public.products;
create policy "products_select_active_or_owner"
  on public.products for select
  to authenticated
  using (status = 'ACTIVE' or seller_id = auth.uid());

drop policy if exists "products_insert_owner" on public.products;
create policy "products_insert_owner"
  on public.products for insert
  to authenticated
  with check (seller_id = auth.uid());

drop policy if exists "products_update_owner" on public.products;
create policy "products_update_owner"
  on public.products for update
  to authenticated
  using (seller_id = auth.uid())
  with check (seller_id = auth.uid());

drop policy if exists "products_delete_owner" on public.products;
create policy "products_delete_owner"
  on public.products for delete
  to authenticated
  using (seller_id = auth.uid());

-- -----------------------------------------------------------------------------
-- 4. SAVED PRODUCTS (User Wishlist - owner only)
-- -----------------------------------------------------------------------------
create table if not exists public.saved_products (
  user_id uuid not null references auth.users(id) on delete cascade,
  product_id uuid not null references public.products(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (user_id, product_id)
);

create index if not exists idx_saved_products_user on public.saved_products (user_id, created_at desc);

alter table public.saved_products enable row level security;

drop policy if exists "saved_select_own" on public.saved_products;
create policy "saved_select_own"
  on public.saved_products for select
  to authenticated
  using (auth.uid() = user_id);

drop policy if exists "saved_insert_own" on public.saved_products;
create policy "saved_insert_own"
  on public.saved_products for insert
  to authenticated
  with check (auth.uid() = user_id);

drop policy if exists "saved_delete_own" on public.saved_products;
create policy "saved_delete_own"
  on public.saved_products for delete
  to authenticated
  using (auth.uid() = user_id);

-- -----------------------------------------------------------------------------
-- 5. OFFERS (Private between buyer and seller + terminal state guard)
-- -----------------------------------------------------------------------------
create table if not exists public.offers (
  id uuid primary key default gen_random_uuid(),
  product_id uuid not null references public.products(id) on delete cascade,
  product_title text not null check (char_length(product_title) between 1 and 100),
  buyer_id uuid not null references auth.users(id) on delete cascade,
  buyer_name text not null check (char_length(buyer_name) between 1 and 80),
  seller_id uuid not null references auth.users(id) on delete cascade,
  seller_name text not null check (char_length(seller_name) between 1 and 80),
  offered_price_inr bigint not null check (offered_price_inr between 1 and 100000000),
  asking_price_inr bigint not null check (asking_price_inr between 1 and 100000000),
  message text not null default '' check (char_length(message) <= 500),
  offer_type text not null check (offer_type in ('OFFER','BUY_REQUEST')),
  status text not null default 'PENDING' check (status in ('PENDING','ACCEPTED','DECLINED')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_offers_buyer on public.offers (buyer_id, created_at desc);
create index if not exists idx_offers_seller on public.offers (seller_id, created_at desc);

create or replace function public.enforce_offer_transition()
returns trigger
language plpgsql
as $$
begin
  if old.status <> 'PENDING' then
    raise exception 'Offer is already finalized and cannot be changed.';
  end if;
  if new.product_id <> old.product_id
     or new.buyer_id <> old.buyer_id
     or new.seller_id <> old.seller_id
     or new.offered_price_inr <> old.offered_price_inr
     or new.asking_price_inr <> old.asking_price_inr then
    raise exception 'Only offer status may be updated by the seller.';
  end if;
  if new.status not in ('ACCEPTED','DECLINED') then
    raise exception 'Invalid offer status transition.';
  end if;
  new.updated_at = now();
  return new;
end;
$$;

drop trigger if exists trg_offers_transition on public.offers;
create trigger trg_offers_transition
  before update on public.offers
  for each row execute function public.enforce_offer_transition();

alter table public.offers enable row level security;

drop policy if exists "offers_select_participant" on public.offers;
create policy "offers_select_participant"
  on public.offers for select
  to authenticated
  using (auth.uid() = buyer_id or auth.uid() = seller_id);

drop policy if exists "offers_insert_buyer" on public.offers;
create policy "offers_insert_buyer"
  on public.offers for insert
  to authenticated
  with check (auth.uid() = buyer_id and buyer_id <> seller_id and status = 'PENDING');

drop policy if exists "offers_update_seller" on public.offers;
create policy "offers_update_seller"
  on public.offers for update
  to authenticated
  using (auth.uid() = seller_id and status = 'PENDING')
  with check (auth.uid() = seller_id and status in ('ACCEPTED','DECLINED'));

-- -----------------------------------------------------------------------------
-- 6. CONVERSATIONS & MESSAGES (In-App Buyer-Seller Chat)
-- -----------------------------------------------------------------------------
create table if not exists public.conversations (
  id uuid primary key default gen_random_uuid(),
  product_id uuid not null references public.products(id) on delete cascade,
  product_title text not null check (char_length(product_title) between 1 and 100),
  product_price_inr bigint not null check (product_price_inr > 0),
  product_image_url text,
  buyer_id uuid not null references auth.users(id) on delete cascade,
  buyer_name text not null check (char_length(buyer_name) between 1 and 80),
  seller_id uuid not null references auth.users(id) on delete cascade,
  seller_name text not null check (char_length(seller_name) between 1 and 80),
  seller_phone text,
  last_message text not null default '' check (char_length(last_message) <= 500),
  last_message_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  unique (product_id, buyer_id)
);

create index if not exists idx_conversations_buyer on public.conversations (buyer_id, last_message_at desc);
create index if not exists idx_conversations_seller on public.conversations (seller_id, last_message_at desc);

alter table public.conversations enable row level security;

drop policy if exists "conversations_select_participant" on public.conversations;
create policy "conversations_select_participant"
  on public.conversations for select
  to authenticated
  using (auth.uid() = buyer_id or auth.uid() = seller_id);

drop policy if exists "conversations_insert_buyer" on public.conversations;
create policy "conversations_insert_buyer"
  on public.conversations for insert
  to authenticated
  with check (auth.uid() = buyer_id and buyer_id <> seller_id);

drop policy if exists "conversations_update_participant" on public.conversations;
create policy "conversations_update_participant"
  on public.conversations for update
  to authenticated
  using (auth.uid() = buyer_id or auth.uid() = seller_id)
  with check (auth.uid() = buyer_id or auth.uid() = seller_id);

create table if not exists public.messages (
  id uuid primary key default gen_random_uuid(),
  conversation_id uuid not null references public.conversations(id) on delete cascade,
  sender_id uuid not null references auth.users(id) on delete cascade,
  sender_name text not null check (char_length(sender_name) between 1 and 80),
  body text not null check (char_length(body) between 1 and 1000),
  created_at timestamptz not null default now()
);

create index if not exists idx_messages_conversation on public.messages (conversation_id, created_at asc);

alter table public.messages enable row level security;

drop policy if exists "messages_select_participant" on public.messages;
create policy "messages_select_participant"
  on public.messages for select
  to authenticated
  using (
    exists (
      select 1 from public.conversations c
      where c.id = conversation_id
        and (c.buyer_id = auth.uid() or c.seller_id = auth.uid())
    )
  );

drop policy if exists "messages_insert_participant" on public.messages;
create policy "messages_insert_participant"
  on public.messages for insert
  to authenticated
  with check (
    sender_id = auth.uid()
    and exists (
      select 1 from public.conversations c
      where c.id = conversation_id
        and (c.buyer_id = auth.uid() or c.seller_id = auth.uid())
    )
  );

-- Trigger to keep conversation preview & timestamp synced automatically
create or replace function public.sync_conversation_last_message()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  update public.conversations
  set last_message = left(new.body, 140),
      last_message_at = new.created_at
  where id = new.conversation_id;
  return new;
end;
$$;

drop trigger if exists trg_messages_sync_conversation on public.messages;
create trigger trg_messages_sync_conversation
  after insert on public.messages
  for each row execute function public.sync_conversation_last_message();

-- -----------------------------------------------------------------------------
-- 7. STORAGE BUCKET: product-photos
-- -----------------------------------------------------------------------------
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
  'product-photos',
  'product-photos',
  true,
  5242880,
  array['image/jpeg', 'image/png', 'image/webp']
)
on conflict (id) do update
set public = excluded.public,
    file_size_limit = excluded.file_size_limit,
    allowed_mime_types = excluded.allowed_mime_types;

drop policy if exists "product_photos_public_read" on storage.objects;
create policy "product_photos_public_read"
  on storage.objects for select
  using (bucket_id = 'product-photos');

drop policy if exists "product_photos_auth_upload_own_folder" on storage.objects;
create policy "product_photos_auth_upload_own_folder"
  on storage.objects for insert
  to authenticated
  with check (
    bucket_id = 'product-photos'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

drop policy if exists "product_photos_delete_own" on storage.objects;
create policy "product_photos_delete_own"
  on storage.objects for delete
  to authenticated
  using (
    bucket_id = 'product-photos'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

-- -----------------------------------------------------------------------------
-- 8. USER SETTINGS (Owner-private preferences synced across devices)
-- -----------------------------------------------------------------------------
create table if not exists public.user_settings (
  user_id uuid primary key references auth.users(id) on delete cascade,
  language_code text not null default 'en' check (language_code in ('en','hi')),
  theme_mode text not null default 'SYSTEM' check (theme_mode in ('SYSTEM','LIGHT','DARK')),
  notif_enabled boolean not null default true,
  notif_chat boolean not null default true,
  notif_inquiry boolean not null default true,
  notif_product_updates boolean not null default true,
  notif_saved_updates boolean not null default true,
  notif_account boolean not null default true,
  location_state text not null default '' check (char_length(location_state) <= 60),
  location_district text not null default '' check (char_length(location_district) <= 60),
  location_city_village text not null default '' check (char_length(location_city_village) <= 80),
  nearby_radius_km integer not null default 10 check (nearby_radius_km in (0, 5, 10, 25, 100)),
  location_permission_pref boolean not null default false,
  show_phone_number boolean not null default true,
  allow_calls boolean not null default true,
  allow_whatsapp boolean not null default true,
  preferred_contact text not null default 'CHAT' check (preferred_contact in ('CHAT','CALL','WHATSAPP')),
  updated_at timestamptz not null default now()
);

drop trigger if exists trg_user_settings_updated_at on public.user_settings;
create trigger trg_user_settings_updated_at
  before update on public.user_settings
  for each row execute function public.set_updated_at();

alter table public.user_settings enable row level security;

drop policy if exists "user_settings_select_own" on public.user_settings;
create policy "user_settings_select_own"
  on public.user_settings for select
  to authenticated
  using (auth.uid() = user_id);

drop policy if exists "user_settings_insert_own" on public.user_settings;
create policy "user_settings_insert_own"
  on public.user_settings for insert
  to authenticated
  with check (auth.uid() = user_id);

drop policy if exists "user_settings_update_own" on public.user_settings;
create policy "user_settings_update_own"
  on public.user_settings for update
  to authenticated
  using (auth.uid() = user_id)
  with check (auth.uid() = user_id);

drop policy if exists "user_settings_delete_own" on public.user_settings;
create policy "user_settings_delete_own"
  on public.user_settings for delete
  to authenticated
  using (auth.uid() = user_id);

-- -----------------------------------------------------------------------------
-- 9. BLOCKED USERS + Bidirectional Messaging/Offer RLS Guard
-- -----------------------------------------------------------------------------
create table if not exists public.blocked_users (
  blocker_id uuid not null references auth.users(id) on delete cascade,
  blocked_user_id uuid not null references auth.users(id) on delete cascade,
  blocked_user_name text not null default 'User' check (char_length(blocked_user_name) between 1 and 80),
  created_at timestamptz not null default now(),
  primary key (blocker_id, blocked_user_id),
  check (blocker_id <> blocked_user_id)
);

create index if not exists idx_blocked_users_blocker on public.blocked_users (blocker_id, created_at desc);
create index if not exists idx_blocked_users_blocked on public.blocked_users (blocked_user_id);

alter table public.blocked_users enable row level security;

drop policy if exists "blocked_users_select_own" on public.blocked_users;
create policy "blocked_users_select_own"
  on public.blocked_users for select
  to authenticated
  using (auth.uid() = blocker_id);

drop policy if exists "blocked_users_insert_own" on public.blocked_users;
create policy "blocked_users_insert_own"
  on public.blocked_users for insert
  to authenticated
  with check (auth.uid() = blocker_id and blocker_id <> blocked_user_id);

drop policy if exists "blocked_users_delete_own" on public.blocked_users;
create policy "blocked_users_delete_own"
  on public.blocked_users for delete
  to authenticated
  using (auth.uid() = blocker_id);

-- Helper used in RLS to block messaging/offers when either party blocked the other
create or replace function public.is_blocked_between(user_a uuid, user_b uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.blocked_users b
    where (b.blocker_id = user_a and b.blocked_user_id = user_b)
       or (b.blocker_id = user_b and b.blocked_user_id = user_a)
  );
$$;

grant execute on function public.is_blocked_between(uuid, uuid) to authenticated;

drop policy if exists "offers_insert_buyer" on public.offers;
create policy "offers_insert_buyer"
  on public.offers for insert
  to authenticated
  with check (
    auth.uid() = buyer_id
    and buyer_id <> seller_id
    and status = 'PENDING'
    and not public.is_blocked_between(buyer_id, seller_id)
  );

drop policy if exists "conversations_insert_buyer" on public.conversations;
create policy "conversations_insert_buyer"
  on public.conversations for insert
  to authenticated
  with check (
    auth.uid() = buyer_id
    and buyer_id <> seller_id
    and not public.is_blocked_between(buyer_id, seller_id)
  );

drop policy if exists "messages_insert_participant" on public.messages;
create policy "messages_insert_participant"
  on public.messages for insert
  to authenticated
  with check (
    sender_id = auth.uid()
    and exists (
      select 1 from public.conversations c
      where c.id = conversation_id
        and (c.buyer_id = auth.uid() or c.seller_id = auth.uid())
        and not public.is_blocked_between(c.buyer_id, c.seller_id)
    )
  );

-- -----------------------------------------------------------------------------
-- 10. SEARCH HISTORY (Owner-private recent searches)
-- -----------------------------------------------------------------------------
create table if not exists public.search_history (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  query text not null check (char_length(query) between 1 and 100),
  created_at timestamptz not null default now()
);

create index if not exists idx_search_history_user on public.search_history (user_id, created_at desc);

alter table public.search_history enable row level security;

drop policy if exists "search_history_select_own" on public.search_history;
create policy "search_history_select_own"
  on public.search_history for select
  to authenticated
  using (auth.uid() = user_id);

drop policy if exists "search_history_insert_own" on public.search_history;
create policy "search_history_insert_own"
  on public.search_history for insert
  to authenticated
  with check (auth.uid() = user_id);

drop policy if exists "search_history_delete_own" on public.search_history;
create policy "search_history_delete_own"
  on public.search_history for delete
  to authenticated
  using (auth.uid() = user_id);

-- -----------------------------------------------------------------------------
-- 11. RECENTLY VIEWED PRODUCTS (Owner-private activity log)
-- -----------------------------------------------------------------------------
create table if not exists public.recently_viewed (
  user_id uuid not null references auth.users(id) on delete cascade,
  product_id uuid not null references public.products(id) on delete cascade,
  viewed_at timestamptz not null default now(),
  primary key (user_id, product_id)
);

create index if not exists idx_recently_viewed_user on public.recently_viewed (user_id, viewed_at desc);

alter table public.recently_viewed enable row level security;

drop policy if exists "recently_viewed_select_own" on public.recently_viewed;
create policy "recently_viewed_select_own"
  on public.recently_viewed for select
  to authenticated
  using (auth.uid() = user_id);

drop policy if exists "recently_viewed_insert_own" on public.recently_viewed;
create policy "recently_viewed_insert_own"
  on public.recently_viewed for insert
  to authenticated
  with check (auth.uid() = user_id);

drop policy if exists "recently_viewed_update_own" on public.recently_viewed;
create policy "recently_viewed_update_own"
  on public.recently_viewed for update
  to authenticated
  using (auth.uid() = user_id)
  with check (auth.uid() = user_id);

drop policy if exists "recently_viewed_delete_own" on public.recently_viewed;
create policy "recently_viewed_delete_own"
  on public.recently_viewed for delete
  to authenticated
  using (auth.uid() = user_id);

-- -----------------------------------------------------------------------------
-- 12. PROBLEM REPORTS & COMPLAINTS (Saved securely for admin review)
-- -----------------------------------------------------------------------------
create table if not exists public.problem_reports (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  category text not null check (category in ('APP_BUG','LOGIN_ISSUE','UPLOAD_ISSUE','CHAT_ISSUE','COMPLAINT','OTHER')),
  description text not null check (char_length(description) between 10 and 2000),
  screenshot_url text check (screenshot_url is null or screenshot_url ~ '^https://'),
  app_version text not null default '' check (char_length(app_version) <= 40),
  device_info text not null default '' check (char_length(device_info) <= 120),
  status text not null default 'OPEN' check (status in ('OPEN','IN_REVIEW','RESOLVED')),
  created_at timestamptz not null default now()
);

create index if not exists idx_problem_reports_user on public.problem_reports (user_id, created_at desc);

alter table public.problem_reports enable row level security;

drop policy if exists "problem_reports_select_own" on public.problem_reports;
create policy "problem_reports_select_own"
  on public.problem_reports for select
  to authenticated
  using (auth.uid() = user_id);

drop policy if exists "problem_reports_insert_own" on public.problem_reports;
create policy "problem_reports_insert_own"
  on public.problem_reports for insert
  to authenticated
  with check (auth.uid() = user_id and status = 'OPEN');

-- -----------------------------------------------------------------------------
-- 13. APP CONFIG (Optional admin-managed support contact & real update details)
-- Leave empty until an administrator adds real support email/phone or release info.
-- -----------------------------------------------------------------------------
create table if not exists public.app_config (
  key text primary key check (char_length(key) between 1 and 60),
  value text not null default '' check (char_length(value) <= 500),
  updated_at timestamptz not null default now()
);

alter table public.app_config enable row level security;

drop policy if exists "app_config_select_authenticated" on public.app_config;
create policy "app_config_select_authenticated"
  on public.app_config for select
  to authenticated
  using (true);

-- Example admin SQL (run manually only with real values):
-- insert into public.app_config (key, value) values
--   ('support_email', 'support@yourdomain.com'),
--   ('support_phone', '+91XXXXXXXXXX'),
--   ('support_hours', 'Mon-Sat, 9 AM - 6 PM IST'),
--   ('latest_version_name', '1.0.1'),
--   ('latest_version_code', '2'),
--   ('update_url', 'https://play.google.com/store/apps/details?id=com.buysellindia.app')
-- on conflict (key) do update set value = excluded.value, updated_at = now();

-- -----------------------------------------------------------------------------
-- 14. STORAGE BUCKET: support-attachments (Private owner-only screenshots)
-- -----------------------------------------------------------------------------
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
  'support-attachments',
  'support-attachments',
  false,
  5242880,
  array['image/jpeg', 'image/png', 'image/webp']
)
on conflict (id) do update
set public = excluded.public,
    file_size_limit = excluded.file_size_limit,
    allowed_mime_types = excluded.allowed_mime_types;

drop policy if exists "support_attachments_select_own" on storage.objects;
create policy "support_attachments_select_own"
  on storage.objects for select
  to authenticated
  using (
    bucket_id = 'support-attachments'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

drop policy if exists "support_attachments_insert_own" on storage.objects;
create policy "support_attachments_insert_own"
  on storage.objects for insert
  to authenticated
  with check (
    bucket_id = 'support-attachments'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

drop policy if exists "support_attachments_delete_own" on storage.objects;
create policy "support_attachments_delete_own"
  on storage.objects for delete
  to authenticated
  using (
    bucket_id = 'support-attachments'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

-- -----------------------------------------------------------------------------
-- 15. SECURE ACCOUNT DELETION RPC (Self-only; never exposes service_role)
-- -----------------------------------------------------------------------------
create or replace function public.delete_my_account()
returns void
language plpgsql
security definer
set search_path = public, auth
as $$
declare
  target_uid uuid := auth.uid();
begin
  if target_uid is null then
    raise exception 'Authentication required to delete account.';
  end if;

  -- Remove user-owned auth row; FK cascades clean profiles, products, saved items,
  -- conversations, messages, offers, settings, history, blocked_users, and reports.
  delete from auth.users where id = target_uid;
end;
$$;

revoke all on function public.delete_my_account() from public;
grant execute on function public.delete_my_account() to authenticated;

-- =============================================================================
-- FINAL MASTER UPDATE: Additive & Idempotent Schema Upgrade (Preserves All Data)
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 16. PROFILE ROLES, VERIFICATION, MEMBERSHIP & ANTI-ESCALATION GUARD
-- -----------------------------------------------------------------------------
alter table public.profiles
  add column if not exists role text not null default 'USER' check (role in ('USER','ADMIN')),
  add column if not exists is_banned boolean not null default false,
  add column if not exists is_verified_seller boolean not null default false,
  add column if not exists verification_status text not null default 'NONE'
    check (verification_status in ('NONE','PENDING','VERIFIED','REJECTED')),
  add column if not exists membership_tier text not null default 'FREE'
    check (membership_tier in ('FREE','PREMIUM_MONTHLY','PREMIUM_6M','PREMIUM_YEARLY')),
  add column if not exists membership_expires_at timestamptz;

create or replace function public.is_admin(uid uuid default auth.uid())
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.profiles p
    where p.id = uid and p.role = 'ADMIN' and p.is_banned = false
  );
$$;

grant execute on function public.is_admin(uuid) to authenticated;

-- Prevent ordinary users from self-promoting role, verified badge, ban state, or membership tier
create or replace function public.guard_profile_privileged_columns()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  if auth.uid() is not null and not public.is_admin(auth.uid()) then
    if new.role is distinct from old.role
       or new.is_banned is distinct from old.is_banned
       or new.is_verified_seller is distinct from old.is_verified_seller
       or new.verification_status is distinct from old.verification_status
       or new.membership_tier is distinct from old.membership_tier
       or new.membership_expires_at is distinct from old.membership_expires_at then
      raise exception 'Only administrators may update role, verification, ban, or membership fields.';
    end if;
  end if;
  return new;
end;
$$;

drop trigger if exists trg_guard_profile_privileged on public.profiles;
create trigger trg_guard_profile_privileged
  before update on public.profiles
  for each row execute function public.guard_profile_privileged_columns();

drop policy if exists "profiles_select_admin" on public.profiles;
create policy "profiles_select_admin"
  on public.profiles for select
  to authenticated
  using (public.is_admin(auth.uid()));

drop policy if exists "profiles_update_admin" on public.profiles;
create policy "profiles_update_admin"
  on public.profiles for update
  to authenticated
  using (public.is_admin(auth.uid()))
  with check (public.is_admin(auth.uid()));

-- -----------------------------------------------------------------------------
-- 17. PRODUCTS: Extended Details, 22 Categories, 5 Conditions & Featured Fields
-- -----------------------------------------------------------------------------
alter table public.products
  add column if not exists category_id text not null default 'mobile_tablets',
  add column if not exists subcategory_id text not null default '',
  add column if not exists model text not null default '' check (char_length(model) <= 80),
  add column if not exists state text not null default '' check (char_length(state) <= 60),
  add column if not exists district text not null default '' check (char_length(district) <= 60),
  add column if not exists village text not null default '' check (char_length(village) <= 80),
  add column if not exists pin_code text not null default '' check (char_length(pin_code) <= 10),
  add column if not exists full_address text not null default '' check (char_length(full_address) <= 240),
  add column if not exists featured_plan text,
  add column if not exists featured_until timestamptz;

-- Widen category check constraint to accept all 22 categories + legacy keys
alter table public.products drop constraint if exists products_category_check;
alter table public.products
  add constraint products_category_check check (
    category in (
      'MOBILE_TABLETS','ELECTRONICS','LAPTOP_COMPUTERS','CARS','BIKE_SCOOTER','CYCLE',
      'HOME_FURNITURE','HOME_APPLIANCES','FASHION_CLOTHING','BOOKS_EDUCATION',
      'SPORTS_FITNESS','AGRICULTURE_FARMING','ANIMALS_LIVESTOCK','INDUSTRIAL_COMMERCIAL',
      'TOOLS_HARDWARE','BABY_KIDS','MUSICAL_INSTRUMENTS','KITCHEN_DINING',
      'BUILDING_MATERIAL','PROPERTY_REAL_ESTATE','SERVICES','OTHER_USED',
      -- Legacy keys kept compatible so old rows never break
      'MOBILES','VEHICLES','HOME','FASHION','APPLIANCES','BOOKS'
    )
  );

-- Widen condition check constraint to accept all 5 new conditions + legacy values
alter table public.products drop constraint if exists products_condition_check;
alter table public.products
  add constraint products_condition_check check (
    condition in (
      'LIKE_NEW','EXCELLENT','GOOD','FAIR','FOR_PARTS',
      'BRAND_NEW','GENTLY_USED','REFURBISHED'
    )
  );

-- Backfill category_id cleanly for existing legacy rows
update public.products
set category_id = case category
  when 'MOBILES' then 'mobile_tablets'
  when 'VEHICLES' then 'cars'
  when 'ELECTRONICS' then 'electronics'
  when 'HOME' then 'home_furniture'
  when 'FASHION' then 'fashion_clothing'
  when 'APPLIANCES' then 'home_appliances'
  when 'BOOKS' then 'books_education'
  else category_id
end
where category_id = 'mobile_tablets' and category in ('VEHICLES','ELECTRONICS','HOME','FASHION','APPLIANCES','BOOKS');

create index if not exists idx_products_category_sub on public.products (category_id, subcategory_id);
create index if not exists idx_products_location_pin on public.products (state, district, pin_code);

drop policy if exists "products_select_admin" on public.products;
create policy "products_select_admin"
  on public.products for select
  to authenticated
  using (public.is_admin(auth.uid()));

drop policy if exists "products_update_admin" on public.products;
create policy "products_update_admin"
  on public.products for update
  to authenticated
  using (public.is_admin(auth.uid()))
  with check (public.is_admin(auth.uid()));

drop policy if exists "products_delete_admin" on public.products;
create policy "products_delete_admin"
  on public.products for delete
  to authenticated
  using (public.is_admin(auth.uid()));

-- -----------------------------------------------------------------------------
-- 18. CATEGORIES (22 Main Categories) & SUBCATEGORIES (Admin-Manageable)
-- -----------------------------------------------------------------------------
create table if not exists public.categories (
  id text primary key check (char_length(id) between 2 and 60),
  name_en text not null check (char_length(name_en) between 2 and 80),
  name_hi text not null check (char_length(name_hi) between 2 and 80),
  icon_key text not null default 'category',
  sort_order integer not null default 100,
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);

create table if not exists public.subcategories (
  id text primary key check (char_length(id) between 2 and 80),
  category_id text not null references public.categories(id) on delete cascade,
  name_en text not null check (char_length(name_en) between 2 and 80),
  name_hi text not null check (char_length(name_hi) between 2 and 80),
  sort_order integer not null default 100,
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);

alter table public.categories enable row level security;
alter table public.subcategories enable row level security;

drop policy if exists "categories_read_all" on public.categories;
create policy "categories_read_all"
  on public.categories for select to authenticated using (true);

drop policy if exists "categories_write_admin" on public.categories;
create policy "categories_write_admin"
  on public.categories for all to authenticated
  using (public.is_admin(auth.uid())) with check (public.is_admin(auth.uid()));

drop policy if exists "subcategories_read_all" on public.subcategories;
create policy "subcategories_read_all"
  on public.subcategories for select to authenticated using (true);

drop policy if exists "subcategories_write_admin" on public.subcategories;
create policy "subcategories_write_admin"
  on public.subcategories for all to authenticated
  using (public.is_admin(auth.uid())) with check (public.is_admin(auth.uid()));

-- Seed 22 Main Categories idempotently
insert into public.categories (id, name_en, name_hi, icon_key, sort_order) values
  ('mobile_tablets', 'Mobile & Tablets', 'मोबाइल और टैबलेट', 'smartphone', 1),
  ('electronics', 'Electronics', 'इलेक्ट्रॉनिक्स', 'devices', 2),
  ('laptop_computers', 'Laptop & Computers', 'लैपटॉप और कंप्यूटर', 'laptop', 3),
  ('cars', 'Cars', 'कारें', 'directions_car', 4),
  ('bike_scooter', 'Bike & Scooter', 'बाइक और स्कूटर', 'two_wheeler', 5),
  ('cycle', 'Cycle', 'साइकिल', 'pedal_bike', 6),
  ('home_furniture', 'Home & Furniture', 'घर और फर्नीचर', 'chair', 7),
  ('home_appliances', 'Home Appliances', 'घरेलू उपकरण', 'electric_bolt', 8),
  ('fashion_clothing', 'Fashion & Clothing', 'फैशन और कपड़े', 'checkroom', 9),
  ('books_education', 'Books & Education', 'किताबें और शिक्षा', 'menu_book', 10),
  ('sports_fitness', 'Sports & Fitness', 'खेल और फिटनेस', 'fitness_center', 11),
  ('agriculture_farming', 'Agriculture & Farming', 'कृषि और खेती', 'agriculture', 12),
  ('animals_livestock', 'Animals & Livestock', 'पशु और मवेशी', 'pets', 13),
  ('industrial_commercial', 'Industrial & Commercial', 'औद्योगिक उपकरण', 'factory', 14),
  ('tools_hardware', 'Tools & Hardware', 'औजार और हार्डवेयर', 'handyman', 15),
  ('baby_kids', 'Baby & Kids Products', 'बेबी और बच्चों का सामान', 'child_friendly', 16),
  ('musical_instruments', 'Musical Instruments', 'वाद्य यंत्र', 'music_note', 17),
  ('kitchen_dining', 'Kitchen & Dining', 'रसोई और डाइनिंग', 'kitchen', 18),
  ('building_material', 'Building & Construction', 'निर्माण सामग्री', 'construction', 19),
  ('property_real_estate', 'Property & Real Estate', 'प्रॉपर्टी और रियल एस्टेट', 'home_work', 20),
  ('services', 'Services', 'सेवाएं', 'build', 21),
  ('other_used', 'Other Used Items', 'अन्य पुराना सामान', 'category', 22)
on conflict (id) do update set
  name_en = excluded.name_en,
  name_hi = excluded.name_hi,
  sort_order = excluded.sort_order;

-- -----------------------------------------------------------------------------
-- 19. MONETIZATION: Orders, Refunds, Verification Requests & Local Business Ads
-- NOTE: Client CANNOT set monetization_orders.status = 'PAID'. Only a verified
-- server-side payment webhook (or admin reconciliation) may mark orders PAID.
-- -----------------------------------------------------------------------------
create table if not exists public.monetization_orders (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  listing_id uuid references public.products(id) on delete set null,
  order_type text not null check (order_type in ('FEATURED','MEMBERSHIP','LOCAL_AD')),
  plan_code text not null check (char_length(plan_code) between 2 and 40),
  amount_inr integer not null check (amount_inr between 1 and 500000),
  status text not null default 'PENDING_GATEWAY'
    check (status in ('PENDING_GATEWAY','PAID','FAILED','REFUND_REQUESTED','REFUNDED')),
  gateway_ref text not null default '' check (char_length(gateway_ref) <= 120),
  notes text not null default '' check (char_length(notes) <= 300),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

drop trigger if exists trg_monetization_orders_updated on public.monetization_orders;
create trigger trg_monetization_orders_updated
  before update on public.monetization_orders
  for each row execute function public.set_updated_at();

alter table public.monetization_orders enable row level security;

drop policy if exists "monetization_orders_select_own_or_admin" on public.monetization_orders;
create policy "monetization_orders_select_own_or_admin"
  on public.monetization_orders for select to authenticated
  using (auth.uid() = user_id or public.is_admin(auth.uid()));

drop policy if exists "monetization_orders_insert_pending" on public.monetization_orders;
create policy "monetization_orders_insert_pending"
  on public.monetization_orders for insert to authenticated
  with check (auth.uid() = user_id and status = 'PENDING_GATEWAY' and gateway_ref = '');

drop policy if exists "monetization_orders_admin_update" on public.monetization_orders;
create policy "monetization_orders_admin_update"
  on public.monetization_orders for update to authenticated
  using (public.is_admin(auth.uid())) with check (public.is_admin(auth.uid()));

create table if not exists public.verification_requests (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  business_name text not null default '' check (char_length(business_name) <= 100),
  document_note text not null default '' check (char_length(document_note) <= 400),
  status text not null default 'PENDING' check (status in ('PENDING','VERIFIED','REJECTED')),
  admin_note text not null default '' check (char_length(admin_note) <= 300),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.verification_requests enable row level security;

drop policy if exists "verification_req_select_own_or_admin" on public.verification_requests;
create policy "verification_req_select_own_or_admin"
  on public.verification_requests for select to authenticated
  using (auth.uid() = user_id or public.is_admin(auth.uid()));

drop policy if exists "verification_req_insert_own" on public.verification_requests;
create policy "verification_req_insert_own"
  on public.verification_requests for insert to authenticated
  with check (auth.uid() = user_id and status = 'PENDING');

drop policy if exists "verification_req_admin_update" on public.verification_requests;
create policy "verification_req_admin_update"
  on public.verification_requests for update to authenticated
  using (public.is_admin(auth.uid())) with check (public.is_admin(auth.uid()));

create table if not exists public.local_business_ads (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid references auth.users(id) on delete set null,
  business_name text not null check (char_length(business_name) between 2 and 100),
  headline text not null check (char_length(headline) between 4 and 120),
  description text not null default '' check (char_length(description) <= 400),
  city text not null default 'All India' check (char_length(city) <= 60),
  contact_phone text not null default '' check (char_length(contact_phone) <= 20),
  target_url text check (target_url is null or target_url ~ '^https://'),
  placement text not null default 'HOME_FEED' check (placement in ('HOME_FEED','SEARCH_FEED')),
  status text not null default 'PENDING' check (status in ('PENDING','ACTIVE','PAUSED','REJECTED')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.local_business_ads enable row level security;

drop policy if exists "local_ads_select_active_own_admin" on public.local_business_ads;
create policy "local_ads_select_active_own_admin"
  on public.local_business_ads for select to authenticated
  using (status = 'ACTIVE' or owner_id = auth.uid() or public.is_admin(auth.uid()));

drop policy if exists "local_ads_insert_pending" on public.local_business_ads;
create policy "local_ads_insert_pending"
  on public.local_business_ads for insert to authenticated
  with check (owner_id = auth.uid() and status = 'PENDING');

drop policy if exists "local_ads_admin_update" on public.local_business_ads;
create policy "local_ads_admin_update"
  on public.local_business_ads for update to authenticated
  using (public.is_admin(auth.uid())) with check (public.is_admin(auth.uid()));

drop policy if exists "local_ads_admin_delete" on public.local_business_ads;
create policy "local_ads_admin_delete"
  on public.local_business_ads for delete to authenticated
  using (public.is_admin(auth.uid()));

-- -----------------------------------------------------------------------------
-- 20. PROBLEM REPORTS: Add listing_id & Admin Moderation Policies
-- -----------------------------------------------------------------------------
alter table public.problem_reports
  add column if not exists listing_id uuid references public.products(id) on delete set null;

drop policy if exists "problem_reports_select_admin" on public.problem_reports;
create policy "problem_reports_select_admin"
  on public.problem_reports for select to authenticated
  using (public.is_admin(auth.uid()));

drop policy if exists "problem_reports_update_admin" on public.problem_reports;
create policy "problem_reports_update_admin"
  on public.problem_reports for update to authenticated
  using (public.is_admin(auth.uid())) with check (public.is_admin(auth.uid()));

drop policy if exists "blocked_users_select_admin" on public.blocked_users;
create policy "blocked_users_select_admin"
  on public.blocked_users for select to authenticated
  using (public.is_admin(auth.uid()));

drop policy if exists "app_config_write_admin" on public.app_config;
create policy "app_config_write_admin"
  on public.app_config for all to authenticated
  using (public.is_admin(auth.uid())) with check (public.is_admin(auth.uid()));

-- Default safe monetization feature flags (do not overwrite existing admin values)
insert into public.app_config (key, value) values
  ('ads_enabled', 'true'),
  ('transaction_commission_enabled', 'false'),
  ('payment_gateway_configured', 'false')
on conflict (key) do nothing;

-- -----------------------------------------------------------------------------
-- 21. ADMIN DASHBOARD STATS RPC (Strictly Admin-Gated)
-- -----------------------------------------------------------------------------
create or replace function public.admin_dashboard_stats()
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
begin
  if not public.is_admin(auth.uid()) then
    raise exception 'Admin access required.';
  end if;

  return jsonb_build_object(
    'total_users', (select count(*) from public.profiles),
    'total_products', (select count(*) from public.products),
    'active_products', (select count(*) from public.products where status = 'ACTIVE'),
    'sold_products', (select count(*) from public.products where status = 'SOLD'),
    'reported_items', (select count(*) from public.problem_reports where status <> 'RESOLVED'),
    'pending_verifications', (select count(*) from public.verification_requests where status = 'PENDING'),
    'pending_ads', (select count(*) from public.local_business_ads where status = 'PENDING'),
    'pending_orders', (select count(*) from public.monetization_orders where status in ('PENDING_GATEWAY','REFUND_REQUESTED'))
  );
end;
$$;

revoke all on function public.admin_dashboard_stats() from public;
grant execute on function public.admin_dashboard_stats() to authenticated;

-- NOTE: To grant admin access to YOUR verified account, run this manually inside
-- Supabase Dashboard -> SQL Editor (never hardcode admin credentials in the app):
-- update public.profiles set role = 'ADMIN' where id = '<YOUR_AUTH_USER_UUID>';

-- -----------------------------------------------------------------------------
-- 22. BROADCAST NOTIFICATIONS (Auto-notify ALL users on every new product listing)
-- -----------------------------------------------------------------------------
create table if not exists public.notifications (
  id uuid primary key default gen_random_uuid(),
  product_id uuid references public.products(id) on delete cascade,
  actor_id uuid references auth.users(id) on delete set null,
  type text not null default 'NEW_PRODUCT'
    check (type in ('NEW_PRODUCT','CHAT','INQUIRY','SAVED_UPDATE','ACCOUNT')),
  title text not null check (char_length(title) between 1 and 120),
  body text not null default '' check (char_length(body) <= 300),
  city text not null default '' check (char_length(city) <= 60),
  price_inr bigint check (price_inr is null or price_inr > 0),
  image_url text check (image_url is null or image_url ~ '^https://'),
  created_at timestamptz not null default now()
);

create index if not exists idx_notifications_created on public.notifications (created_at desc);

alter table public.notifications enable row level security;

drop policy if exists "notifications_select_authenticated" on public.notifications;
create policy "notifications_select_authenticated"
  on public.notifications for select
  to authenticated
  using (true);

drop policy if exists "notifications_delete_admin" on public.notifications;
create policy "notifications_delete_admin"
  on public.notifications for delete
  to authenticated
  using (public.is_admin(auth.uid()));

create or replace function public.notify_all_on_new_product()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  if new.status = 'ACTIVE' then
    insert into public.notifications (
      product_id,
      actor_id,
      type,
      title,
      body,
      city,
      price_inr,
      image_url
    ) values (
      new.id,
      new.seller_id,
      'NEW_PRODUCT',
      left(new.title, 120),
      left(coalesce(nullif(trim(new.seller_name), ''), 'Seller') || ' • ' || new.city || ' • ₹' || new.price_inr::text, 300),
      left(new.city, 60),
      new.price_inr,
      case when new.image_url ~ '^https://' then new.image_url else null end
    );
  end if;
  return new;
end;
$$;

drop trigger if exists trg_products_notify_all on public.products;
create trigger trg_products_notify_all
  after insert on public.products
  for each row execute function public.notify_all_on_new_product();

-- Backfill recent active products once so existing listings appear in Notifications immediately
insert into public.notifications (product_id, actor_id, type, title, body, city, price_inr, image_url, created_at)
select
  p.id,
  p.seller_id,
  'NEW_PRODUCT',
  left(p.title, 120),
  left(coalesce(nullif(trim(p.seller_name), ''), 'Seller') || ' • ' || p.city || ' • ₹' || p.price_inr::text, 300),
  left(p.city, 60),
  p.price_inr,
  case when p.image_url ~ '^https://' then p.image_url else null end,
  p.created_at
from public.products p
where p.status = 'ACTIVE'
  and not exists (
    select 1 from public.notifications n where n.product_id = p.id
  )
order by p.created_at desc
limit 30;

notify pgrst, 'reload schema';
