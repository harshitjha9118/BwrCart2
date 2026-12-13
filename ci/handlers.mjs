// Run with no network permission. Exercise the actual Edge handlers and
// Supabase client against intercepted HTTP, using a one-time RSA key.
import assert from "node:assert/strict";
import { generateKeyPairSync } from "node:crypto";
const { privateKey } = generateKeyPairSync("rsa", { modulusLength: 2048 });
const id = "00000000-0000-4000-8000-000000000001";
const rider = "00000000-0000-4000-8000-000000000002";
Deno.env.set("SUPABASE_URL", "https://stage.invalid");
Deno.env.set("SUPABASE_SERVICE_ROLE_KEY", "test-service");
Deno.env.set(
  "FIREBASE_SERVICE_ACCOUNT",
  JSON.stringify({
    private_key: privateKey.export({ type: "pkcs8", format: "pem" }),
    client_email: "test@example.invalid",
    project_id: "test",
  }),
);
Deno.env.set("PUSH_WEBHOOK_SECRET", "test-secret");
const handlers = [];
Deno.serve = (handler) => handlers.push(handler);
let role = "customer", profileError = false;
const calls = [], messages = [], registered = [], unexpected = [];
const order = {
  id: 12,
  customer_id: "customer",
  status: "pending",
  rider_id: null,
};
globalThis.fetch = async (url, init = {}) => {
  const req = new Request(url, init);
  const { pathname: path, searchParams, host } = new URL(req.url);
  const payload = await req.text();
  calls.push([req.method, path, payload]);
  if (host === "oauth2.googleapis.com") {
    return Response.json({ access_token: "test-auth" });
  }
  if (host === "fcm.googleapis.com") {
    messages.push(JSON.parse(payload).message);
    return Response.json({});
  }
  if (path === "/auth/v1/user") return Response.json({ id });
  if (path === "/auth/v1/admin/users") return Response.json({ id: rider });
  if (path === "/auth/v1/admin/users/" + rider) {
    return Response.json({ id: rider });
  }
  if (path === "/rest/v1/profiles") {
    if (req.method === "POST") {
      registered.push(JSON.parse(payload));
      if (profileError) {
        return Response.json({ message: "rejected" }, { status: 409 });
      }
      return Response.json({ id: rider, role: "rider" });
    }
    if (searchParams.get("role") === "eq.admin") {
      return Response.json([{ id: "admin" }]);
    }
    if (searchParams.get("role") === "eq.rider") {
      return Response.json([{ id: rider }, { id: "busy" }, { id: "declined" }, {
        id: "blocked",
        is_active: false,
      }]);
    }
    return Response.json({ id, role, name: "Admin", phone: null });
  }
  if (path === "/rest/v1/orders") {
    return Response.json(
      searchParams.has("id") ? order : [{ rider_id: "busy" }],
    );
  }
  if (path === "/rest/v1/rider_live") {
    return Response.json(
      [rider, "busy", "declined", "blocked"].map((rider_id) => ({ rider_id })),
    );
  }
  if (path === "/rest/v1/rider_declines") {
    return Response.json([{ rider_id: "declined" }]);
  }
  if (path === "/rest/v1/push_tokens") {
    const users = searchParams.get("user_id");
    return Response.json(
      [rider, "busy", "declined", "blocked", "customer", "admin"].filter((u) =>
        users.includes(u)
      ).map((user_id) => ({ user_id, token: user_id })),
    );
  }
  unexpected.push(path);
  return Response.json({ message: "unhandled" }, { status: 400 });
};
for (const name of ["manage-rider", "send-push"]) {
  await import(
    "file://" + Deno.cwd() + "/supabase/functions/" + name + "/index.ts"
  );
}
const invoke = (i, p, authorize = true) =>
  handlers[i](
    new Request("https://test.invalid", {
      method: "POST",
      headers: authorize
        ? { "Authorization": "Bearer test", "x-push-secret": "test-secret" }
        : {},
      body: JSON.stringify(p),
    }),
  );
const create = {
  action: "create",
  name: "Rider",
  email: "rider@example.invalid",
  password: "test-password",
  phone: "1234567890",
};
assert.equal((await invoke(0, create, false)).status, 401);
assert.equal((await invoke(0, create)).status, 403);
role = "admin";
assert.equal((await invoke(0, { ...create, phone: "12" })).status, 400);
assert.equal((await invoke(0, create)).status, 200);
assert.deepEqual(registered[0], {
  id: rider,
  role: "rider",
  phone: "1234567890",
  name: "Rider",
});
profileError = true;
assert.equal((await invoke(0, create)).status, 409);
assert.deepEqual(calls.at(-1).slice(0, 2), [
  "DELETE",
  "/auth/v1/admin/users/" + rider,
]);
console.log("PASS admin role, validation, profile creation and rollback");
const hook = { table: "orders", record: order };
assert.equal((await invoke(1, hook, false)).status, 401);
assert.equal(
  await (await invoke(1, { ...hook, old_record: order })).text(),
  "Skipped",
);
assert.equal(
  await (await invoke(1, { ...hook, record: { ...order, status: "assigned" } }))
    .text(),
  "Superseded",
);
const send = await invoke(1, hook);
assert.equal(send.status, 200);
assert.deepEqual(
  messages.map((m) => m.token).sort(),
  [rider, "admin", "customer"].sort(),
);
const offer = messages.find((m) => m.token === rider);
assert.equal(offer.data.type, "offer");
assert.equal(offer.android.priority, "high");
assert.equal(offer.data.order_id, "12");
assert.deepEqual(unexpected, []);
console.log(
  "PASS webhook authorization, stale event handling, eligible devices and FCM high-priority payload",
);
