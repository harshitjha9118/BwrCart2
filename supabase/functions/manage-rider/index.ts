// Only the Edge runtime has access to the admin client.
import { createClient } from "npm:@supabase/supabase-js@2";

const headers = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers":
    "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};
const reply = (body: object, status = 200) =>
  Response.json(body, { headers, status });

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response(null, { headers });
  if (req.method !== "POST") return reply({ error: "POST required" }, 405);
  const token = req.headers.get("Authorization")?.match(/^Bearer (.+)$/i)?.[1];
  if (!token) return reply({ error: "Sign in required" }, 401);

  try {
    const db = createClient(
      Deno.env.get("SUPABASE_URL")!,
      Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!,
      {
        auth: { persistSession: false, autoRefreshToken: false },
      },
    );
    const { data: { user }, error } = await db.auth.getUser(token);
    if (error || !user) return reply({ error: "Invalid session" }, 401);
    // Existing projects use name. Use the actual profile shape for optional fields.
    const { data: admin } = await db.from("profiles").select("*").eq(
      "id",
      user.id,
    ).single();
    if (admin?.role !== "admin" || admin.is_active === false) {
      return reply({ error: "Admin required" }, 403);
    }

    const body = await req.json();
    const action = body.action;
    const name = String(body.name ?? body.full_name ?? "").trim();
    const phone = String(body.phone ?? "");
    if (
      ["create", "update"].includes(action) &&
      (!name || name.length > 100 || !/^\d{10}$/.test(phone))
    ) {
      return reply({ error: "Enter a name and a ten-digit phone number" }, 400);
    }
    const details: Record<string, unknown> = { phone };
    if ("name" in admin) details.name = name;
    if ("full_name" in admin) details.full_name = name;
    if ("vehicle_info" in admin && body.vehicle_info != null) {
      details.vehicle_info = String(body.vehicle_info).trim();
    }

    if (action === "create") {
      const email = String(body.email ?? "").trim().toLowerCase();
      if (
        !email.includes("@") || typeof body.password !== "string" ||
        body.password.length < 8
      ) {
        return reply({
          error: "Email and password of at least 8 characters required",
        }, 400);
      }
      const created = await db.auth.admin.createUser({
        email,
        password: body.password,
        email_confirm: true,
        user_metadata: { name, full_name: name, phone },
      });
      if (created.error || !created.data.user) {
        return reply({
          error: created.error?.message ?? "Account creation failed",
        }, 400);
      }
      const id = created.data.user.id;
      if ("email" in admin) details.email = email;
      const saved = await db.from("profiles").upsert({
        ...details,
        id,
        role: "rider",
      })
        .select("id,role").single();
      if (saved.error || saved.data?.role !== "rider") {
        // Only roll back the Auth user returned by this specific create operation.
        const rollback = await db.auth.admin.deleteUser(id);
        return reply({
          error: rollback.error
            ? "Incomplete rider setup. Review the new account in Auth."
            : "Rider profile was rejected. Check the profiles schema.",
        }, 409);
      }
      return reply({ ok: true, id, rider_id: id });
    }

    const id = body.rider_id ?? body.id;
    if (typeof id !== "string" || !id) {
      return reply({ error: "Rider ID required" }, 400);
    }
    const target = await db.from("profiles").select("*").eq("id", id).eq(
      "role",
      "rider",
    ).single();
    if (target.error || !target.data) {
      return reply({ error: "Rider not found" }, 404);
    }
    if (action === "update") {
      await db.from("profiles").update(details).eq("id", id).eq("role", "rider")
        .select("id").single().throwOnError();
    } else if (
      ["set_active", "deactivate", "remove_access", "delete"].includes(action)
    ) {
      if (action === "set_active" && typeof body.is_active !== "boolean") {
        return reply({ error: "Choose active or inactive" }, 400);
      }
      const active = action === "set_active" && body.is_active;
      if (!("is_active" in target.data) && action === "set_active") {
        return reply({
          error:
            "Enable the optional rider status column before changing access.",
        }, 409);
      }
      if (!active) {
        const busy = await db.from("orders").select("id").eq("rider_id", id)
          .in("status", ["assigned", "arrived_shop", "picked_up"]).limit(1)
          .throwOnError();
        if (busy.data.length) {
          return reply(
            { error: "Finish or reassign active deliveries first" },
            409,
          );
        }
      }
      const auth = await db.auth.admin.updateUserById(id, {
        ban_duration: active ? "none" : "876000h",
      });
      if (auth.error) {
        return reply({ error: "Rider access update failed" }, 409);
      }
      const patch = "is_active" in target.data
        ? { is_active: active }
        : { role: "customer" };
      await db.from("profiles").update(patch).eq("id", id).eq("role", "rider")
        .select("id").single().throwOnError();
      if (!active) {
        await db.from("rider_live").update({
          online: false,
          lat: null,
          lng: null,
        }).eq("rider_id", id).throwOnError();
        await db.from("push_tokens").delete().eq("user_id", id).throwOnError();
      }
    } else return reply({ error: "Unsupported rider action" }, 400);
    return reply({ ok: true, rider_id: id });
  } catch {
    return reply({
      error: "Rider operation could not be completed. Refresh before retrying.",
    }, 500);
  }
});
