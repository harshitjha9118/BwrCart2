# BwrCart Android builds and backend checks

## Installing a test build from a phone

Sign in to GitHub, open [Test and build BwrCart](https://github.com/harshitjha9118/BwrCart2/actions/workflows/build-apks.yml), choose a successful run and scroll to Artifacts. Download the Customer, Rider or Admin archive, extract it in Files and tap the APK. Check the SHA-256 digests in the run summary if needed. After merge the Run workflow menu can rebuild the apps from a browser.

PR builds use a temporary debug certificate. Use a test device or emulator without an existing installation. Preserve installed app data if Android reports a certificate conflict. Do not uninstall a production app to install a test build. Saved addresses are stored locally in Room, so clearing app storage also clears those addresses. An in-place update requires the same package ID, the original signing certificate and a suitable version code.

Main builds can use the existing release keystore through GitHub Actions secrets KEYSTORE_BASE64, STORE_PASSWORD, KEY_PASSWORD and KEY_ALIAS (default upload). Without the keystore they produce debug APKs. Check the signer and version before release. CI does not publish a release or deploy a backend.

## What the checks cover

- Android unit tests include session refresh and role handling with intercepted HTTP responses, plus a Room address edit and reopen test.
- The delivery job runs the earlier [BwrCart database scripts](https://github.com/harshitjha9118/BwrCart/tree/9c84bf4c3de107d8e2a2395403b4550f66d3654a/database) inside disposable PostgreSQL with fixture identities and base tables. It exercises delivery boundaries, order placement, rider availability and refusals, competing claims, assignment, pickup, tracking, confirmation, settlement and push token ownership. It also type-checks the server functions and runs their handlers with intercepted HTTP and a disposable signing key.
- The Android job verifies the APK signatures, package IDs and launchers. Non-main runs use a fresh Android 35 emulator, open staff sign-in and browse the real public catalog through checkout and back from customer sign-in. This needs a reachable catalog and an available menu item. It never submits an order. Look for Android-screens and Test-reports in Actions.

## Existing backend

The public catalog uses shops.active, products.available, products.price and settings.delivery_fee / rider_fee. Mobile clients use the earlier numeric order IDs and RPC names. The Supabase URL, publishable key and Android Firebase clients come from the previous workflow, with overrides for SUPABASE_URL and SUPABASE_ANON_KEY together, ROUTING_API_URL and FIREBASE_GOOGLE_SERVICES_JSON_B64. Never use service credentials in mobile configuration.

The public catalog and delivery-area lookup cannot verify private policies or function definitions. Compare deployed functions with the pinned reference before rollout. Do not apply the older ecosystem migration wholesale. It assumes different identifiers and field names. No migration runs in Actions.

- Verify profiles by role and check orders, rider_live, rider_declines, push_tokens, settlement, review and delivery-boundary access under RLS. Check the orders publication for Realtime. Clients also poll and query available_delivery_offers for eligible riders who cannot read unassigned orders.
- Check place_local_order, report_rider, claim_delivery_offer, respond_delivery, track_my_rider and advance_order. If OTP delivery is enabled, verify my_delivery_otp and confirm_delivery_otp together. The server decides whether a code is required.
- Review and deploy manage-rider to staging with Supabase Auth. It validates the caller and requires an active admin. Rider signup is admin-only. Reversible activation requires profiles.is_active and compatible policies. Without that field, revoking access demotes the profile and bans the Auth account. Verify the schema and access rules before revoking anyone.
- Configure send-push in staging with the Firebase project service account JSON in FIREBASE_SERVICE_ACCOUNT and a high-entropy PUSH_WEBHOOK_SECRET, both server-only. Use a database webhook for orders INSERT and UPDATE with the matching x-push-secret header. Configure gateway authorization for the webhook or use function-level secret authentication for send-push only. Check that a previous webhook is not also sending alerts. Verify register_push_token and unregister_push_token.
- Use dedicated staging accounts for Customer, Admin and two Riders. Confirm session restoration after restart and a network interruption. Verify GPS and PIN editing, set a real shop pickup pin, go online and place a COD order. Check decline, concurrent acceptance, admin assignment, pickup, live position, completion and earnings. Test notification permission denial and grant, lock-screen sound, stopping alerts, and offline status on physical devices. Android notification channels, volume, battery settings and Do Not Disturb affect alerts.

Production authentication, FCM delivery and signed upgrades require separate verification. Never put real account credentials, service keys or keystores in source, issue comments or test artifacts.
