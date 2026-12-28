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
  if (!b.teacher_id || !b.full_name || !b.email || String(b.password || "").length < 8) return Response.json({ error: "All fields and an 8-character password are required." }, { status: 400 });
  const { data: created, error: createError } = await admin.auth.admin.createUser({ email: b.email, password: b.password, email_confirm: true, user_metadata: { role: "teacher", teacher_id: b.teacher_id } });
  if (createError) return Response.json({ error: createError.message }, { status: 400 });
  const { error: profileError } = await admin.from("teachers").insert({ auth_user_id: created.user.id, teacher_id: b.teacher_id, full_name: b.full_name, email: b.email, subject: b.subject || null });
  if (profileError) {
    await admin.auth.admin.deleteUser(created.user.id);
    return Response.json({ error: profileError.message }, { status: 400 });
  }
  return Response.json({ teacher_id: b.teacher_id });
});