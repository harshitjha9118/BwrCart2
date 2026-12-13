// Order webhook handler. The webhook secret and Firebase service account are
// server-side Supabase function secrets, never Android client settings.
import { createClient } from "npm:@supabase/supabase-js@2";
import { importPKCS8, SignJWT } from "npm:jose@5";

async function firebaseAccess() {
  const account = JSON.parse(Deno.env.get("FIREBASE_SERVICE_ACCOUNT")!);
  const assertion = await new SignJWT({
    scope: "https://www.googleapis.com/auth/firebase.messaging",
  })
    .setProtectedHeader({ alg: "RS256" }).setIssuer(account.client_email)
    .setAudience("https://oauth2.googleapis.com/token").setIssuedAt()
    .setExpirationTime("1h")
    .sign(await importPKCS8(account.private_key, "RS256"));
  const auth = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion,
    }),
  });
  if (!auth.ok) throw new Error("Firebase authentication failed");
  return {
    project: account.project_id,
    token: (await auth.json()).access_token,
  };
}

Deno.serve(async (req) => {
  const secret = Deno.env.get("PUSH_WEBHOOK_SECRET");
  if (
    req.method !== "POST" || !secret ||
    req.headers.get("x-push-secret") !== secret
  ) {
    return new Response("Unauthorized", { status: 401 });
  }
  try {
    const { record, old_record: old, table } = await req.json();
    if (
      (table && table !== "orders") || !record?.id ||
      (old?.status === record.status && old?.rider_id === record.rider_id)
    ) return new Response("Skipped");
    const db = createClient(
      Deno.env.get("SUPABASE_URL")!,
      Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!,
      {
        auth: { persistSession: false, autoRefreshToken: false },
      },
    );
    // Always check the current row. Supabase may retry an earlier webhook.
    const { data: order } = await db.from("orders").select(
      "id,status,customer_id,rider_id",
    )
      .eq("id", record.id).single().throwOnError();
    if (order.status !== record.status || order.rider_id !== record.rider_id) {
      return new Response("Superseded");
    }

    const recipients = new Map<string, string>();
    if (order.customer_id) recipients.set(order.customer_id, "status");
    if (order.rider_id) {
      recipients.set(
        order.rider_id,
        order.status === "assigned" ? "assignment" : "status",
      );
    }
    if (order.status === "pending") {
      const { data } = await db.from("profiles").select("id").eq(
        "role",
        "admin",
      ).throwOnError();
      for (const admin of data) recipients.set(admin.id, "new_order");
    }
    if (
      !order.rider_id &&
      ["pending", "accepted", "preparing", "ready"].includes(order.status)
    ) {
      const { data: live } = await db.from("rider_live").select("rider_id")
        .eq("online", true).gt(
          "updated_at",
          new Date(Date.now() - 90000).toISOString(),
        ).throwOnError();
      if (live.length) {
        const candidates = live.map((row) => row.rider_id);
        const [riders, busy, declines] = await Promise.all([
          db.from("profiles").select("*").eq("role", "rider").in(
            "id",
            candidates,
          ).throwOnError(),
          db.from("orders").select("rider_id").in("rider_id", candidates)
            .in("status", ["assigned", "arrived_shop", "picked_up"])
            .throwOnError(),
          db.from("rider_declines").select("rider_id").eq("order_id", order.id)
            .throwOnError(),
        ]);
        const skip = new Set(
          [...busy.data, ...declines.data].map((row) => row.rider_id),
        );
        for (const rider of riders.data) {
          if (!skip.has(rider.id) && rider.is_active !== false) {
            recipients.set(rider.id, "offer");
          }
        }
      }
    }
    if (!recipients.size) return new Response("No recipients");
    const { data: tokens } = await db.from("push_tokens").select(
      "token,user_id",
    )
      .in("user_id", [...recipients.keys()]).throwOnError();
    if (!tokens.length) return new Response("No devices");
    const access = await firebaseAccess();
    let sent = 0;
    for (const device of tokens) {
      const type = recipients.get(device.user_id)!;
      const dispatch = type === "offer" || type === "assignment";
      const data = {
        type,
        order_id: String(order.id),
        title: dispatch
          ? "BwrCart delivery request"
          : "BwrCart order #" + order.id,
        body: dispatch
          ? "Open Partner to review the request"
          : String(order.status).replaceAll("_", " "),
      };
      const message = {
        token: device.token,
        data,
        android: { priority: "high", ttl: dispatch ? "30s" : "300s" },
        webpush: { notification: { title: data.title, body: data.body } },
      };
      const response = await fetch(
        `https://fcm.googleapis.com/v1/projects/${access.project}/messages:send`,
        {
          method: "POST",
          headers: {
            Authorization: "Bearer " + access.token,
            "Content-Type": "application/json",
          },
          body: JSON.stringify({ message }),
        },
      );
      if (response.ok) sent++;
      await response.body?.cancel();
    }
    return Response.json({ sent, total: tokens.length }, {
      status: sent ? 200 : 502,
    });
  } catch {
    return new Response("Notification failed", { status: 500 });
  }
});
