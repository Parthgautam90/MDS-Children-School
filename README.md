# MDS Children School — Admin Control Centre

A private, responsive admin dashboard starter for MDS Children School.

## Included
- Admin-only sign-in and access check against `public.admin_users`
- Student directory, create student account, edit student details, reset student password
- Teacher account creation and directory
- Marks/results, attendance, homework/classwork, fees
- Website settings, notices, gallery metadata
- Supabase SQL schema with Row Level Security (RLS)
- Server-side Edge Functions for student creation, student password reset and teacher creation

## Important architecture notes
- This is a setup-ready project, not a hosted/live school system. It needs a Supabase project, configuration, deployment and real-device testing.
- The admin console signs in using the admin's email/password. Student accounts are provisioned by the admin and use a generated internal email alias based on Student ID in Supabase Auth. A separate student portal must sign students in using the same alias mapping. Do not let students use the admin console.
- The `admin-create-student`, `admin-reset-student-password`, and `admin-create-teacher` Edge Functions validate the caller's authenticated user against `admin_users` before using the service-role key. The service-role key is only used in Edge Function secrets and MUST NEVER be placed in browser code.
- The password reset function returns a temporary password once to the admin. Share it securely with the relevant student/parent and require a change at first login in a production implementation.
- Marks, attendance and fees are entered by admin in this starter. Teacher-specific permissions and teacher workflows need to be explicitly configured before granting teachers access.
- Website settings are stored as JSON in `site_settings`; the public website must fetch this record to reflect changes. Gallery entries store URLs; configure a Storage bucket and upload workflow separately.
- Student photos and personal data require appropriate parent/guardian consent and careful access controls.

## Setup
1. Create a Supabase project.
2. In SQL Editor, run `supabase_schema.sql`.
3. In Authentication > Users, create the first admin account with a strong password.
4. Copy that user's UUID, then run:
   ```sql
   insert into public.admin_users(user_id) values ('PASTE_ADMIN_AUTH_USER_UUID');
   ```
5. In Project Settings > API, copy the Project URL and anon/public key. Put them into `index.html`:
   ```js
   const SUPABASE_URL="https://YOUR_PROJECT.supabase.co";
   const SUPABASE_ANON_KEY="YOUR_ANON_KEY";
   ```
6. Deploy Edge Functions:
   ```bash
   supabase login
   supabase link --project-ref YOUR_PROJECT_REF
   supabase functions deploy admin-create-student
   supabase functions deploy admin-reset-student-password
   supabase functions deploy admin-create-teacher
   ```
   Set the standard Supabase environment secrets for the project (SUPABASE_URL, SUPABASE_ANON_KEY, SUPABASE_SERVICE_ROLE_KEY). Supabase normally provides these to Edge Functions; verify in your project settings. Never paste the service-role key into `index.html`.
7. Host the admin folder on a private HTTPS site. Add an extra hosting access layer if possible. Do not expose the admin URL publicly in school navigation.
8. Test with a non-admin account and verify that it is denied. Test every RLS policy before real student data is entered.

## Database tables
`students`, `teachers`, `marks`, `attendance`, `classwork_homework`, `fees`, `notices`, `site_settings`, `gallery`, `admin_users`.

## Remaining production work
- Public website integration to read site settings, published notices and gallery.
- Student portal integration for Student ID + password and student-only dashboard.
- Teacher role permissions, class/subject mapping, audit logs, password-change-on-first-login, backups, monitoring, data retention and formal privacy/consent process.
- Add proper edit/delete screens for existing marks, attendance, fees, notices and gallery items; this starter currently provides create flows for these records.


## Unified system files
- `index.html` — public school website; reads website settings, published notices and gallery from Supabase.
- `student.html` — Student ID + password login; reads only the signed-in student's profile, marks, attendance and fees, plus work for their class.
- `admin.html` — private admin dashboard for school management.
- `supabase_schema.sql` — shared database and RLS policies.
- `supabase/functions/` — protected account-creation and password-reset functions.

### Configure all three pages
Replace `YOUR_SUPABASE_URL` and `YOUR_SUPABASE_ANON_KEY` in **index.html**, **student.html**, and **admin.html** with the same Supabase project URL and anon/public key. Do not put the service-role key in any HTML file.

### Student ID login
The student-creation Edge Function provisions an Auth email alias from the Student ID (`studentid@students.mds.local`). The student portal converts the entered Student ID to that same alias for sign-in. Students type only their Student ID and password; they do not need to know the internal alias.

### Deployment layout
Host `index.html`, `student.html`, and `admin.html` together in the same HTTPS site folder. Keep the admin URL private and restrict access. The student portal link is on the public site. The public website reads the shared database automatically after configuration.

### Before real launch
Run the SQL and deploy all three Edge Functions using the setup steps above. Add the first admin to `admin_users`. Test admin, student and anonymous access with dummy records. Confirm that one student cannot read another student's marks, attendance or fees. Add teacher role policies/workflows, secure first-login password change, audit logs, backups, and verify privacy/guardian consent before entering real student data.
