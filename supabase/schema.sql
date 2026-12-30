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

-- Auto-create profile row when a user signs up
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
  status text not null default 'ACTIVE' check (status in ('ACTIVE','SOLD')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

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
