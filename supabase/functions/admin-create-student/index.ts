import { createClient } from "https://esm.sh/@supabase/supabase-js@2";
Deno.serve(async (req) => {
  if (req.method !== "POST") return new Response("Method not allowed", { status: 405 });
  const url = Deno.env.get("SUPABASE_URL")!;
  const anon = Deno.env.get("SUPABASE_ANON_KEY")!;
  const service = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
  const caller = createClient(url, anon, { global: { headers: { Authorization: req.headers.get("Authorization") || "" } } });
  const { data: { user } } = await caller.auth.getUser();
  if (!user) return Response.json({ error: "Unauthorised" }, { status: 401 });
  const admin = createClient(url, service);
  const { data: allowed } = await admin.from("admin_users").select("user_id").eq("user_id", user.id).maybeSingle();
  if (!allowed) return Response.json({ error: "Admin access required" }, { status: 403 });
  const b = await req.json();
  const sid = String(b.student_id || "").trim().toUpperCase();
  const name = String(b.full_name || "").trim();
  const pass = String(b.password || "");
  if (!sid || !name || pass.length < 8) return Response.json({ error: "Student ID, name and password (minimum 8 characters) are required." }, { status: 400 });
  const email = `${sid.toLowerCase().replace(/[^a-z0-9._-]/g, "")}@students.mds.local`;
  const { data: created, error: createError } = await admin.auth.admin.createUser({ email, password: pass, email_confirm: true, user_metadata: { role: "student", student_id: sid } });
  if (createError) return Response.json({ error: createError.message }, { status: 400 });
  const { error: profileError } = await admin.from("students").insert({ auth_user_id: created.user.id, student_id: sid, full_name: name, class_name: b.class_name || null, section: b.section || null, parent_phone: b.parent_phone || null });
  if (profileError) {
    await admin.auth.admin.deleteUser(created.user.id);
    return Response.json({ error: profileError.message }, { status: 400 });
  }
  return Response.json({ student_id: sid });
});