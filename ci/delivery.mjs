// Run the reference project's own PL/pgSQL in an ephemeral PostgreSQL instance.
// No Supabase URL, key, live tables or customer information are used.
import { PGlite } from '@electric-sql/pglite'
import { readFileSync } from 'node:fs'
import assert from 'node:assert/strict'

const db = new PGlite()
const sql = async query => (await db.query(query)).rows
const uid = n => `00000000-0000-4000-8000-00000000000${n}`
const as = n => db.exec(`set test.uid = '${uid(n)}'`)
const install = file => db.exec(readFileSync(`${process.argv[2]}/${file}.sql`, 'utf8'))
await db.exec(`
  create role anon;
  create role authenticated;
  create schema auth;
  create table auth.users(id uuid primary key);
  create function auth.uid() returns uuid language sql as $$ select current_setting('test.uid')::uuid $$;
  create table profiles(id uuid primary key, role text);
  create function public.is_admin() returns boolean language sql as $$ select role='admin' from public.profiles where id=auth.uid() $$;
  create table shops(id bigint primary key, name text, address text, active boolean, pickup_lat float, pickup_lng float);
  create table products(id bigint primary key, shop_id bigint, name text, price numeric, available boolean);
  create table settings(id int primary key, delivery_fee numeric, rider_fee numeric);
  create table orders(id bigint generated always as identity primary key, customer_id uuid, customer_name text,
    phone text, address text, items jsonb, subtotal numeric, delivery_fee numeric, rider_fee numeric,
    total numeric generated always as (subtotal + delivery_fee) stored, payment_method text default 'COD',
    status text default 'pending', rider_id uuid, created_at timestamptz default now());
  insert into profiles values ('${uid(1)}','customer'), ('${uid(2)}','rider'), ('${uid(3)}','rider'), ('${uid(4)}','admin');
  insert into auth.users select id from profiles;
  insert into shops values (1,'Test shop','Pickup address',true,25.37,78.73);
  insert into products values (2,1,'Test product',80,true);
  insert into settings values (1,25,20);
`)
for (const file of ['upgrade','location','rider-live','dispatch','direct-dispatch','customer-features','wallet','cod-settlement','push','push-logout','boundary-admin']) await install(file)
const setBoundary = "select save_delivery_boundary('[[78,25],[79,25],[79,26],[78,26]]')"
await as(1)
await assert.rejects(sql(setBoundary), /Admin required/)
await as(4)
await sql(setBoundary)
const token = "isolated-test-registration-token"
await as(2)
await sql(`select register_push_token('${token}')`)
await as(3)
await sql(`select unregister_push_token('${token}')`)
assert.equal((await sql('select user_id from push_tokens'))[0].user_id, uid(2))
await sql(`select register_push_token('${token}')`)
assert.equal((await sql('select user_id from push_tokens'))[0].user_id, uid(3))
await sql(`select unregister_push_token('${token}')`)
assert.equal((await sql('select user_id from push_tokens')).length, 0)
const place = `select place_local_order(p_name=>'Test',p_phone=>'1234567890',p_address=>'Test street, PIN 284201',
    p_lat=>25.37,p_lng=>78.73,p_items=>'[{"id":"2","qty":2}]') as id`
const offers = () => sql('select * from available_delivery_offers()')
await as(1)
await assert.rejects(sql(place.replace('25.37','27.00')), /Delivery unavailable/)
assert.equal((await sql(place))[0].id, 1)
await as(2)
assert.equal((await offers()).length, 0)
await sql('select report_rider(true,25.37,78.73)')
assert.equal(Number((await offers())[0].total),185)
await sql('select claim_delivery_offer(1,false)')
assert.equal((await offers()).length, 0)
await as(3)
await sql('select report_rider(true,25.38,78.74)')
assert.equal((await offers()).length, 1)
await sql('select claim_delivery_offer(1,true)')
await as(2)
await assert.rejects(sql('select claim_delivery_offer(1,true)'), /already taken/)
await as(3)
await sql("select advance_order(1,'picked_up')")
await as(1)
assert.equal((await sql('select * from track_my_rider(1)'))[0].lat, 25.38)
await as(3)
await sql("select advance_order(1,'delivered')")
await as(1)
await sql("select review_order(1,5,'Delivered')")
assert.equal((await sql('select * from track_my_rider(1)')).length,0)
await sql(place)
await as(4)
await sql(`select record_rider_settlement('${uid(3)}',20,'Test payout')`)
await sql(`select record_cod_deposit('${uid(3)}',185,'Test deposit')`)
for (const status of ['accepted','preparing','ready','assigned']) {
  await sql(`select advance_order(2,'${status}','${uid(2)}')`)
}
await as(2)
await assert.rejects(sql("select advance_order(2,'picked_up')"), /Accept delivery first/)
await sql('select respond_delivery(2,true)')
await sql("select advance_order(2,'picked_up')")
await install('delivery-otp')
await assert.rejects(sql("select advance_order(2,'delivered')"), /OTP required/)
await as(1)
const [{code}] = await sql('select my_delivery_otp(2) as code')
await as(2)
assert.equal((await sql(`select confirm_delivery_otp(2,'${code}') as ok`))[0].ok,true)
await sql('select report_rider(false,null,null)')
assert.equal((await sql("select * from orders where status='delivered'")).length,2)
await db.close()
console.log('Passed direct dispatch, decline, competing claim, tracking, settlement, assignment, pickup and delivery verification')
