// Supabase Edge Function: manage-rider
// Deploy via: supabase functions deploy manage-rider
// Uses SUPABASE_SERVICE_ROLE_KEY strictly on the server — NEVER inside Android APKs.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  try {
    const supabaseUrl = Deno.env.get("SUPABASE_URL")!;
    const anonKey = Deno.env.get("SUPABASE_ANON_KEY")!;
    const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
    const authHeader = req.headers.get("Authorization") ?? "";

    // Verify caller is an active Admin
    const callerClient = createClient(supabaseUrl, anonKey, {
      global: { headers: { Authorization: authHeader } },
    });
    const { data: authData, error: authError } = await callerClient.auth.getUser();
    if (authError || !authData?.user) {
      return new Response(JSON.stringify({ error: "Unauthorized" }), { status: 401, headers: corsHeaders });
    }

    const adminClient = createClient(supabaseUrl, serviceKey);
    const { data: callerProfile } = await adminClient
      .from("profiles")
      .select("role, is_active")
      .eq("id", authData.user.id)
      .single();

    if (!callerProfile || callerProfile.role !== "admin" || !callerProfile.is_active) {
      return new Response(JSON.stringify({ error: "Admin authorization required" }), { status: 403, headers: corsHeaders });
    }

    const body = await req.json();
    const action = String(body.action ?? "");

    if (action === "create") {
      const { email, password, full_name, phone, vehicle_info } = body;
      const { data: created, error: createErr } = await adminClient.auth.admin.createUser({
        email,
        password,
        email_confirm: true,
        user_metadata: { full_name, phone, role: "rider" },
      });
      if (createErr || !created.user) {
        return new Response(JSON.stringify({ error: createErr?.message ?? "Failed to create rider" }), { status: 400, headers: corsHeaders });
      }
      await adminClient.from("profiles").upsert({
        id: created.user.id,
        role: "rider",
        full_name,
        email,
        phone,
        vehicle_info: vehicle_info ?? "",
        is_active: true,
      });
      return new Response(JSON.stringify({ ok: true, rider_id: created.user.id }), { status: 200, headers: corsHeaders });
    }

    if (action === "update") {
      const { rider_id, full_name, phone, vehicle_info, is_active } = body;
      await adminClient.from("profiles").update({
        full_name,
        phone,
        vehicle_info,
        is_active,
        updated_at: new Date().toISOString(),
      }).eq("id", rider_id).eq("role", "rider");
      if (is_active === false) {
        await adminClient.from("rider_live").update({ is_online: false }).eq("rider_id", rider_id);
      }
      return new Response(JSON.stringify({ ok: true }), { status: 200, headers: corsHeaders });
    }

    if (action === "deactivate" || action === "remove_access") {
      const { rider_id } = body;
      // Preserve previous delivery history: revoke active access instead of deleting order records
      await adminClient.from("profiles").update({ is_active: false, updated_at: new Date().toISOString() }).eq("id", rider_id).eq("role", "rider");
      await adminClient.from("rider_live").update({ is_online: false }).eq("rider_id", rider_id);
      await adminClient.from("push_tokens").delete().eq("user_id", rider_id);
      return new Response(JSON.stringify({ ok: true }), { status: 200, headers: corsHeaders });
    }

    return new Response(JSON.stringify({ error: "Unsupported action" }), { status: 400, headers: corsHeaders });
  } catch (err) {
    return new Response(JSON.stringify({ error: String(err) }), { status: 500, headers: corsHeaders });
  }
});
