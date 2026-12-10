-- =============================================================================
-- BwrCart Ecosystem Non-Destructive SQL Migration
-- Target Supabase Project: https://drvnmwrgioobwhtcsccx.supabase.co
-- Rules:
--   * Strictly NON-DESTRUCTIVE (no DROP TABLE / DROP COLUMN / TRUNCATE).
--   * Safe to run alongside existing BwrCart2 tables and data.
--   * Review against your live schema in Supabase Dashboard -> SQL Editor
--     before applying if any column names differ.
-- =============================================================================

create extension if not exists pgcrypto;

-- 1. Core tables (only created if missing; existing rows remain intact)
create table if not exists public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    role text not null default 'customer' check (role in ('customer', 'rider', 'admin')),
    full_name text not null default '',
    email text,
    phone text,
    avatar_url text,
    vehicle_info text,
    is_active boolean not null default true,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

alter table public.profiles add column if not exists vehicle_info text;
alter table public.profiles add column if not exists is_active boolean not null default true;
alter table public.profiles add column if not exists avatar_url text;

create table if not exists public.shops (
    id uuid primary key default gen_random_uuid(),
    name text not null,
    service_tab text not null default 'FOOD',
    category text not null default 'restaurants',
    description text not null default '',
    contact_phone text,
    address text not null default '',
    locality text not null default 'Barua Sagar',
    latitude double precision not null default 25.3778,
    longitude double precision not null default 78.7364,
    logo_url text,
    cover_url text,
    is_pure_veg boolean not null default true,
    is_open boolean not null default true,
    is_active boolean not null default true,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.products (
    id uuid primary key default gen_random_uuid(),
    shop_id uuid not null references public.shops(id) on delete restrict,
    name text not null,
    category text not null default 'General',
    description text not null default '',
    pack_info text not null default '',
    price_inr integer not null check (price_inr >= 0),
    image_url text,
    is_veg boolean not null default true,
    is_available boolean not null default true,
    is_active boolean not null default true,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.settings (
    id integer primary key default 1,
    delivery_fee_inr integer not null default 25,
    rider_earning_inr integer not null default 20,
    accepting_orders boolean not null default true,
    open_hour_ist integer not null default 6,
    close_hour_ist integer not null default 22,
    support_phone text not null default '9118572113',
    service_area_name text not null default 'Barua Sagar, Jhansi (284201)',
    request_expiry_seconds integer not null default 45,
    updated_at timestamptz not null default now()
);

insert into public.settings (id) values (1) on conflict (id) do nothing;

create table if not exists public.delivery_boundary (
    id integer primary key default 1,
    polygon_json jsonb not null default '[]'::jsonb,
    updated_by uuid references public.profiles(id),
    updated_at timestamptz not null default now()
);

create table if not exists public.orders (
    id text primary key,
    idempotency_key text unique,
    customer_id uuid not null references public.profiles(id),
    shop_id uuid not null references public.shops(id),
    shop_name text not null,
    shop_address text not null default '',
    shop_phone text,
    shop_lat double precision not null default 25.3778,
    shop_lng double precision not null default 78.7364,
    rider_id uuid references public.profiles(id),
    rider_name text,
    rider_phone text,
    items jsonb not null default '[]'::jsonb,
    subtotal_inr integer not null default 0,
    delivery_charge_inr integer not null default 25,
    rider_earning_inr integer not null default 20,
    total_inr integer not null default 0,
    payment_method text not null default 'COD',
    status text not null default 'pending',
    customer_name text not null default '',
    customer_phone text not null default '',
    delivery_address text not null default '',
    house_number text not null default '',
    street text not null default '',
    landmark text not null default '',
    pin_code text not null default '',
    delivery_lat double precision not null default 25.3778,
    delivery_lng double precision not null default 78.7364,
    pickup_instructions text not null default '',
    rejected_rider_ids uuid[] not null default '{}',
    offer_expires_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.rider_live (
    rider_id uuid primary key references public.profiles(id) on delete cascade,
    is_online boolean not null default false,
    latitude double precision,
    longitude double precision,
    accuracy_meters real,
    heading real,
    online_since timestamptz,
    updated_at timestamptz not null default now()
);

create table if not exists public.rider_settlements (
    id uuid primary key default gen_random_uuid(),
    idempotency_key text unique,
    rider_id uuid not null references public.profiles(id),
    amount_inr integer not null check (amount_inr > 0),
    transaction_ref text not null,
    recorded_by uuid references public.profiles(id),
    settled_at timestamptz not null default now()
);

create table if not exists public.cod_deposits (
    id uuid primary key default gen_random_uuid(),
    idempotency_key text unique,
    rider_id uuid not null references public.profiles(id),
    amount_inr integer not null check (amount_inr > 0),
    transaction_ref text not null,
    recorded_by uuid references public.profiles(id),
    deposited_at timestamptz not null default now()
);

create table if not exists public.order_reviews (
    id uuid primary key default gen_random_uuid(),
    order_id text unique not null references public.orders(id) on delete cascade,
    customer_id uuid not null references public.profiles(id),
    shop_id uuid references public.shops(id),
    stars integer not null check (stars between 1 and 5),
    comment text not null default '',
    created_at timestamptz not null default now()
);

create table if not exists public.push_tokens (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.profiles(id) on delete cascade,
    app_role text not null check (app_role in ('customer', 'rider', 'admin')),
    fcm_token text not null unique,
    platform text not null default 'android',
    updated_at timestamptz not null default now()
);

-- 2. Helper role check function
create or replace function public.bwrcart_current_role()
returns text
language sql
stable
security definer
set search_path = public
as $$
    select case when is_active then role else 'deactivated' end
    from public.profiles
    where id = auth.uid();
$$;

-- 3. Polygon delivery area check (ray-casting against delivery_boundary.polygon_json)
create or replace function public.in_delivery_area(p_lat double precision, p_lng double precision)
returns boolean
language plpgsql
stable
security definer
set search_path = public
as $$
declare
    pts jsonb;
    n integer;
    i integer;
    j integer;
    xi double precision;
    yi double precision;
    xj double precision;
    yj double precision;
    inside boolean := false;
begin
    select polygon_json into pts from public.delivery_boundary where id = 1;
    if pts is null or jsonb_typeof(pts) <> 'array' or jsonb_array_length(pts) < 3 then
        -- Fallback bounding box around Barua Sagar until admin saves custom polygon
        return (p_lat between 25.3200 and 25.4350) and (p_lng between 78.6750 and 78.8000);
    end if;

    n := jsonb_array_length(pts);
    j := n - 1;
    for i in 0..(n - 1) loop
        yi := (pts->i->>'lat')::double precision;
        xi := (pts->i->>'lng')::double precision;
        yj := (pts->j->>'lat')::double precision;
        xj := (pts->j->>'lng')::double precision;
        if ((yi > p_lat) <> (yj > p_lat)) and
           (p_lng < (xj - xi) * (p_lat - yi) / nullif((yj - yi), 0) + xi) then
            inside := not inside;
        end if;
        j := i;
    end loop;
    return inside;
end;
$$;

-- 4. Save delivery boundary polygon (Admin only)
create or replace function public.save_delivery_boundary(p_polygon jsonb)
returns boolean
language plpgsql
security definer
set search_path = public
as $$
begin
    if public.bwrcart_current_role() <> 'admin' then
        raise exception 'Admin role required';
    end if;
    if jsonb_typeof(p_polygon) <> 'array' or jsonb_array_length(p_polygon) < 3 then
        raise exception 'At least 3 polygon points are required';
    end if;
    insert into public.delivery_boundary (id, polygon_json, updated_by, updated_at)
    values (1, p_polygon, auth.uid(), now())
    on conflict (id) do update set
        polygon_json = excluded.polygon_json,
        updated_by = excluded.updated_by,
        updated_at = now();
    return true;
end;
$$;

-- 5. Server-validated COD order placement (Customer)
create or replace function public.place_local_order(
    p_idempotency_key text,
    p_shop_id uuid,
    p_items jsonb,
    p_customer_name text,
    p_customer_phone text,
    p_house_number text,
    p_street text,
    p_landmark text,
    p_pin_code text,
    p_delivery_lat double precision,
    p_delivery_lng double precision
)
returns public.orders
language plpgsql
security definer
set search_path = public
as $$
declare
    v_existing public.orders;
    v_shop public.shops;
    v_settings public.settings;
    v_item jsonb;
    v_prod public.products;
    v_qty integer;
    v_subtotal integer := 0;
    v_snapshot jsonb := '[]'::jsonb;
    v_order_id text;
    v_full_address text;
    v_created public.orders;
begin
    if auth.uid() is null then
        raise exception 'Authentication required';
    end if;

    select * into v_existing from public.orders where idempotency_key = p_idempotency_key;
    if found then
        return v_existing;
    end if;

    select * into v_settings from public.settings where id = 1;
    if not coalesce(v_settings.accepting_orders, true) then
        raise exception 'BwrCart is currently not accepting new orders';
    end if;

    if not public.in_delivery_area(p_delivery_lat, p_delivery_lng) then
        raise exception 'Selected delivery pin is outside the Barua Sagar delivery boundary';
    end if;

    select * into v_shop from public.shops where id = p_shop_id and is_active = true and is_open = true;
    if not found then
        raise exception 'Selected shop is currently closed or unavailable';
    end if;

    for v_item in select * from jsonb_array_elements(p_items) loop
        v_qty := greatest(1, least(20, coalesce((v_item->>'quantity')::integer, 1)));
        select * into v_prod from public.products
        where id = (v_item->>'product_id')::uuid
          and shop_id = p_shop_id
          and is_active = true
          and is_available = true;
        if not found then
            raise exception 'One or more products are currently out of stock';
        end if;
        v_subtotal := v_subtotal + (v_prod.price_inr * v_qty);
        v_snapshot := v_snapshot || jsonb_build_object(
            'product_id', v_prod.id,
            'name', v_prod.name,
            'quantity', v_qty,
            'unit_price_inr', v_prod.price_inr,
            'is_veg', v_prod.is_veg
        );
    end loop;

    if v_subtotal <= 0 then
        raise exception 'Order must contain at least one valid product';
    end if;

    v_order_id := 'BWR-' || upper(substr(encode(gen_random_bytes(4), 'hex'), 1, 6));
    v_full_address := trim(both ', ' from concat_ws(', ', nullif(p_house_number, ''), nullif(p_street, ''), nullif(p_landmark, ''), nullif(p_pin_code, '')));

    insert into public.orders (
        id, idempotency_key, customer_id, shop_id, shop_name, shop_address, shop_phone,
        shop_lat, shop_lng, items, subtotal_inr, delivery_charge_inr, rider_earning_inr,
        total_inr, payment_method, status, customer_name, customer_phone,
        delivery_address, house_number, street, landmark, pin_code,
        delivery_lat, delivery_lng, offer_expires_at
    ) values (
        v_order_id, p_idempotency_key, auth.uid(), v_shop.id, v_shop.name, v_shop.address, v_shop.contact_phone,
        v_shop.latitude, v_shop.longitude, v_snapshot, v_subtotal,
        coalesce(v_settings.delivery_fee_inr, 25), coalesce(v_settings.rider_earning_inr, 20),
        v_subtotal + coalesce(v_settings.delivery_fee_inr, 25), 'COD', 'pending',
        p_customer_name, p_customer_phone, v_full_address, p_house_number, p_street, p_landmark, p_pin_code,
        p_delivery_lat, p_delivery_lng,
        now() + make_interval(secs => coalesce(v_settings.request_expiry_seconds, 45))
    ) returning * into v_created;

    return v_created;
end;
$$;

-- 6. Rider GPS heartbeat & online toggle
create or replace function public.report_rider(
    p_is_online boolean,
    p_lat double precision,
    p_lng double precision,
    p_accuracy real default null,
    p_heading real default null
)
returns boolean
language plpgsql
security definer
set search_path = public
as $$
begin
    if public.bwrcart_current_role() <> 'rider' then
        raise exception 'Active rider role required';
    end if;
    insert into public.rider_live (rider_id, is_online, latitude, longitude, accuracy_meters, heading, online_since, updated_at)
    values (
        auth.uid(),
        p_is_online,
        p_lat,
        p_lng,
        p_accuracy,
        p_heading,
        case when p_is_online then now() else null end,
        now()
    )
    on conflict (rider_id) do update set
        is_online = excluded.is_online,
        latitude = coalesce(excluded.latitude, public.rider_live.latitude),
        longitude = coalesce(excluded.longitude, public.rider_live.longitude),
        accuracy_meters = coalesce(excluded.accuracy_meters, public.rider_live.accuracy_meters),
        heading = coalesce(excluded.heading, public.rider_live.heading),
        online_since = case
            when excluded.is_online and not public.rider_live.is_online then now()
            when not excluded.is_online then null
            else public.rider_live.online_since
        end,
        updated_at = now();
    return true;
end;
$$;

-- 7. Atomic rider delivery accept / reject (prevents race condition double-accept)
create or replace function public.respond_delivery(
    p_order_id text,
    p_accept boolean
)
returns public.orders
language plpgsql
security definer
set search_path = public
as $$
declare
    v_order public.orders;
    v_rider public.profiles;
    v_online boolean;
begin
    if public.bwrcart_current_role() <> 'rider' then
        raise exception 'Active rider role required';
    end if;

    select * into v_rider from public.profiles where id = auth.uid();
    select is_online into v_online from public.rider_live where rider_id = auth.uid();

    select * into v_order from public.orders where id = p_order_id for update;
    if not found then
        raise exception 'Order not found';
    end if;

    if p_accept then
        if not coalesce(v_online, false) then
            raise exception 'Go online to accept delivery requests';
        end if;
        if v_order.rider_id is not null or v_order.status not in ('pending', 'accepted', 'preparing', 'ready') then
            raise exception 'Order has already been accepted by another rider or is no longer available';
        end if;
        update public.orders
        set rider_id = auth.uid(),
            rider_name = v_rider.full_name,
            rider_phone = v_rider.phone,
            status = 'assigned',
            updated_at = now()
        where id = p_order_id
        returning * into v_order;
    else
        update public.orders
        set rejected_rider_ids = array_append(rejected_rider_ids, auth.uid()),
            updated_at = now()
        where id = p_order_id and rider_id is null
        returning * into v_order;
    end if;

    return v_order;
end;
$$;

-- 8. Authorized order status advancement (Rider or Admin)
create or replace function public.advance_order(
    p_order_id text,
    p_next_status text
)
returns public.orders
language plpgsql
security definer
set search_path = public
as $$
declare
    v_role text := public.bwrcart_current_role();
    v_order public.orders;
begin
    select * into v_order from public.orders where id = p_order_id for update;
    if not found then
        raise exception 'Order not found';
    end if;

    if v_role = 'rider' then
        if v_order.rider_id <> auth.uid() then
            raise exception 'Only the assigned rider can update this order';
        end if;
        if v_order.status = 'delivered' or v_order.status = 'cancelled' then
            return v_order; -- idempotent guard against duplicate delivery confirm
        end if;
        if p_next_status not in ('arrived_shop', 'picked_up', 'delivered') then
            raise exception 'Invalid rider status transition';
        end if;
    elsif v_role <> 'admin' then
        raise exception 'Unauthorized status change';
    end if;

    update public.orders
    set status = p_next_status,
        updated_at = now()
    where id = p_order_id
    returning * into v_order;

    return v_order;
end;
$$;

-- 9. Live rider tracking for customer (returns actual coordinates only for customer's assigned rider)
create or replace function public.track_my_rider(p_order_id text)
returns jsonb
language plpgsql
stable
security definer
set search_path = public
as $$
declare
    v_order public.orders;
    v_live public.rider_live;
begin
    select * into v_order from public.orders where id = p_order_id and customer_id = auth.uid();
    if not found or v_order.rider_id is null then
        return jsonb_build_object('assigned', false);
    end if;
    select * into v_live from public.rider_live where rider_id = v_order.rider_id;
    return jsonb_build_object(
        'assigned', true,
        'rider_id', v_order.rider_id,
        'rider_name', v_order.rider_name,
        'rider_phone', v_order.rider_phone,
        'latitude', v_live.latitude,
        'longitude', v_live.longitude,
        'updated_at', v_live.updated_at
    );
end;
$$;

-- 10. Customer 60-second order cancellation
create or replace function public.cancel_customer_order(p_order_id text)
returns public.orders
language plpgsql
security definer
set search_path = public
as $$
declare
    v_order public.orders;
begin
    select * into v_order from public.orders where id = p_order_id and customer_id = auth.uid() for update;
    if not found then
        raise exception 'Order not found';
    end if;
    if v_order.status in ('picked_up', 'delivered', 'cancelled') then
        raise exception 'Order can no longer be cancelled';
    end if;
    if extract(epoch from (now() - v_order.created_at)) > 60 then
        raise exception '60-second cancellation window has expired';
    end if;
    update public.orders
    set status = 'cancelled', updated_at = now()
    where id = p_order_id
    returning * into v_order;
    return v_order;
end;
$$;

-- 11. Customer 5-star review submission
create or replace function public.review_order(
    p_order_id text,
    p_stars integer,
    p_comment text default ''
)
returns public.order_reviews
language plpgsql
security definer
set search_path = public
as $$
declare
    v_order public.orders;
    v_review public.order_reviews;
begin
    select * into v_order from public.orders
    where id = p_order_id and customer_id = auth.uid() and status = 'delivered';
    if not found then
        raise exception 'Only delivered orders can be reviewed';
    end if;
    insert into public.order_reviews (order_id, customer_id, shop_id, stars, comment)
    values (p_order_id, auth.uid(), v_order.shop_id, greatest(1, least(5, p_stars)), coalesce(p_comment, ''))
    on conflict (order_id) do update set
        stars = excluded.stars,
        comment = excluded.comment
    returning * into v_review;
    return v_review;
end;
$$;

-- 12. Admin Rider Payout Settlement (prevents overpayment & duplicates)
create or replace function public.record_rider_settlement(
    p_idempotency_key text,
    p_rider_id uuid,
    p_amount_inr integer,
    p_transaction_ref text
)
returns public.rider_settlements
language plpgsql
security definer
set search_path = public
as $$
declare
    v_existing public.rider_settlements;
    v_earned integer;
    v_paid integer;
    v_row public.rider_settlements;
begin
    if public.bwrcart_current_role() <> 'admin' then
        raise exception 'Admin role required';
    end if;
    select * into v_existing from public.rider_settlements where idempotency_key = p_idempotency_key;
    if found then return v_existing; end if;

    select coalesce(sum(rider_earning_inr), 0) into v_earned
    from public.orders where rider_id = p_rider_id and status = 'delivered';

    select coalesce(sum(amount_inr), 0) into v_paid
    from public.rider_settlements where rider_id = p_rider_id;

    if p_amount_inr <= 0 or p_amount_inr > (v_earned - v_paid) then
        raise exception 'Settlement amount exceeds remaining payable balance (₹%)', (v_earned - v_paid);
    end if;

    insert into public.rider_settlements (idempotency_key, rider_id, amount_inr, transaction_ref, recorded_by)
    values (p_idempotency_key, p_rider_id, p_amount_inr, p_transaction_ref, auth.uid())
    returning * into v_row;
    return v_row;
end;
$$;

-- 13. Admin COD Cash Deposit Recording (prevents exceeding outstanding COD balance)
create or replace function public.record_cod_deposit(
    p_idempotency_key text,
    p_rider_id uuid,
    p_amount_inr integer,
    p_transaction_ref text
)
returns public.cod_deposits
language plpgsql
security definer
set search_path = public
as $$
declare
    v_existing public.cod_deposits;
    v_collected integer;
    v_deposited integer;
    v_row public.cod_deposits;
begin
    if public.bwrcart_current_role() <> 'admin' then
        raise exception 'Admin role required';
    end if;
    select * into v_existing from public.cod_deposits where idempotency_key = p_idempotency_key;
    if found then return v_existing; end if;

    select coalesce(sum(total_inr), 0) into v_collected
    from public.orders where rider_id = p_rider_id and status = 'delivered' and payment_method = 'COD';

    select coalesce(sum(amount_inr), 0) into v_deposited
    from public.cod_deposits where rider_id = p_rider_id;

    if p_amount_inr <= 0 or p_amount_inr > (v_collected - v_deposited) then
        raise exception 'Deposit exceeds rider outstanding COD cash balance (₹%)', (v_collected - v_deposited);
    end if;

    insert into public.cod_deposits (idempotency_key, rider_id, amount_inr, transaction_ref, recorded_by)
    values (p_idempotency_key, p_rider_id, p_amount_inr, p_transaction_ref, auth.uid())
    returning * into v_row;
    return v_row;
end;
$$;

-- 14. FCM Push Token Registration / Removal
create or replace function public.register_push_token(p_fcm_token text, p_app_role text)
returns boolean
language plpgsql
security definer
set search_path = public
as $$
begin
    if auth.uid() is null then
        raise exception 'Authentication required';
    end if;
    insert into public.push_tokens (user_id, app_role, fcm_token, platform, updated_at)
    values (auth.uid(), p_app_role, p_fcm_token, 'android', now())
    on conflict (fcm_token) do update set
        user_id = auth.uid(),
        app_role = excluded.app_role,
        updated_at = now();
    return true;
end;
$$;

create or replace function public.unregister_push_token(p_fcm_token text)
returns boolean
language plpgsql
security definer
set search_path = public
as $$
begin
    delete from public.push_tokens where fcm_token = p_fcm_token and user_id = auth.uid();
    return true;
end;
$$;
