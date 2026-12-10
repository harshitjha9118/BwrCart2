# BwrCart Ecosystem – Backend Schema & Configuration Notes

## Live Introspection Limitations in This Sandbox
The AI Studio build sandbox does not have live network access to introspect your private Postgres catalog, RLS policies, or `BwrCart2` GitHub repository files directly, nor does it hold your project's public `SUPABASE_ANON_KEY` or Firebase `google-services.json` files.

## What Was Implemented
1. **Multi-Module Android Ecosystem**:
   - `:core` — Shared Supabase Auth/PostgREST/RPC/Storage/Edge Function client, encrypted token storage (Android Keystore AES-GCM + DataStore), real OpenStreetMap (`osmdroid`) composable, polygon & geo math, and shared design components.
   - `:app` (`in.bwrcart.app.customer`) — Existing premium BwrCart Customer UI upgraded to real Supabase backend calls with zero sample stores/products, zero simulated order progression, and zero fake riders.
   - `:partner` (`in.bwrcart.app.partner`) — Full Zomato-inspired BwrCart Partner delivery app with foreground GPS tracking service (`foregroundServiceType="location"`), loud incoming order alert popup, atomic acceptance, pickup/delivery swipe flows, earnings & COD ledgers, and FCM dispatch notifications.
   - `:admin` (`in.bwrcart.app.admin`) — Full BwrCart Admin app with KPI dashboard & charts, real-time order management + manual assignment, Shop & Product management with Android Photo Picker uploads, Rider creation via `manage-rider` Edge Function, live rider OpenStreetMap, Customer directory, Financial CSV reports, Payout & COD settlements, polygon Delivery Area editor, and Business Settings.

2. **Non-Destructive SQL Migration**:
   - See `supabase/migrations/20261209_bwrcart_ecosystem_non_destructive.sql` and `supabase/functions/manage-rider/index.ts`.
   - Before running the SQL migration on `https://drvnmwrgioobwhtcsccx.supabase.co`, verify if any existing column names or RPC parameter names differ in your live database (for example `shop_id` vs `restaurant_id`, `price_inr` vs `price`, or existing `place_local_order` argument names) and adjust the mapping in `core/src/main/java/in/bwrcart/core/network/SupabaseDtos.kt` if needed.

## Required Credentials Before Release / Device Testing
1. **Supabase Public Anon Key**: Configure `SUPABASE_ANON_KEY` in AI Studio **Secrets** (and GitHub Actions Secrets for CI).
2. **Firebase `google-services.json` (`bwrcart-a6de6`)**: Download from Firebase Console with Android apps registered for all three package names (`in.bwrcart.app.customer`, `in.bwrcart.app.partner`, `in.bwrcart.app.admin`) and place in `app/google-services.json`, `partner/google-services.json`, and `admin/google-services.json` (or inject via GitHub Actions Secrets).
3. **Release Signing Secrets (GitHub Actions)**: Configure `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` in GitHub repository secrets. Never commit `.jks` keystores or passwords.
4. **GitHub Push**: Use AI Studio's built-in **Push to GitHub** / **Export ZIP** option to push this updated multi-module project into `https://github.com/harshitjha9118/BwrCart2`.
