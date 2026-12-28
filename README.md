# MDS Children School — Website + Management System

Responsive public school website, Student ID portal and admin dashboard for MDS Children School, Kota.

## Included
- `index.html`: public website, contact/admission WhatsApp enquiry, published notices and gallery.
- `student.html`: Student ID + password sign-in; profile, marks/progress graph, attendance, classwork/homework and fee records.
- `admin.html`: admin-only sign-in; create student IDs/accounts, edit student details, reset student passwords, create teacher accounts, enter marks, attendance, homework/classwork and fees, update website settings, publish notices and add gallery image URLs.
- `supabase_schema.sql`: database tables and Row Level Security policies.
- `supabase/functions/`: protected server-side account creation and password reset functions.
- `.github/workflows/deploy-pages.yml`: static GitHub Pages deployment workflow.

## Important: not live yet
The code is uploaded to GitHub, but it is **not connected to a Supabase project**. No database or login can work until a Supabase project is created, the SQL is run, the three Edge Functions are deployed, and the project URL/anon key are configured in all three HTML files. Do not enter real student records until the security tests below pass.

## 1. Supabase setup (required)
1. Create a Supabase project.
2. Open **SQL Editor**, paste and run the complete `supabase_schema.sql`.
3. Open **Authentication → Users** and create the first admin account with a strong password.
4. Copy the admin user's UUID and run this in SQL Editor:
   ```sql
   insert into public.admin_users(user_id)
   values ('PASTE_ADMIN_AUTH_USER_UUID');
   ```
5. Open **Project Settings → API** and copy the Project URL and anon/public key.
6. In `index.html`, `student.html`, and `admin.html`, replace the placeholder values:
   ```js
   const SUPABASE_URL="YOUR_SUPABASE_URL";
   const SUPABASE_ANON_KEY="YOUR_SUPABASE_ANON_KEY";
   ```
   Use the same project URL and anon/public key in all three files. The anon key is intended for browser use only with correctly tested RLS.
7. Install the Supabase CLI. From this repository folder run:
   ```bash
   supabase login
   supabase link --project-ref YOUR_PROJECT_REF
   supabase functions deploy admin-create-student
   supabase functions deploy admin-reset-student-password
   supabase functions deploy admin-create-teacher
   ```
8. Check the Edge Functions' standard environment variables. Supabase normally provides `SUPABASE_URL`, `SUPABASE_ANON_KEY`, and `SUPABASE_SERVICE_ROLE_KEY` to deployed functions. **Never put the service-role key in HTML, GitHub, chat, or any public repository.**
9. Sign in to `admin.html` with the admin account. Only users whose UUID is present in `admin_users` should pass the admin check.

## 2. GitHub Pages deployment
1. In this repository, open **Settings → Pages**.
2. Under **Build and deployment → Source**, select **GitHub Actions**.
3. The workflow deploys on pushes to `main`. You can also run it from **Actions → Deploy MDS Children School website → Run workflow**.
4. After a successful run, GitHub shows the published URL in the workflow's `github-pages` environment.

GitHub Pages hosts static HTML only. It does not host the Supabase database or Edge Functions. The admin page is a static page too; its access is controlled by Supabase authentication and RLS, not by hiding its URL.

## 3. Student account workflow
1. Admin creates a student with a unique Student ID and initial password.
2. The protected Edge Function creates an Auth account using an internal alias derived from the Student ID (`<studentid>@students.mds.local`) and inserts the matching profile.
3. Share the Student ID and initial password privately with the parent/student.
4. Student signs in at `student.html` using only Student ID and password.

## 4. Gallery
Upload photos to a Supabase Storage bucket named `school-gallery`, set appropriate bucket policies, then paste each public image URL into the admin gallery form. Only publish photos for which the school has required parent/guardian permission. Do not upload sensitive documents.

## 5. Before real student data / production use
- Test anonymous, admin, student and teacher-account access with dummy records.
- Verify student A cannot read student B's marks, attendance or fees.
- Verify anonymous visitors can read only published notices and intended public website data.
- Teacher account creation exists, but a teacher portal and teacher-specific class/subject permissions are **not implemented**. Do not issue teacher logins for daily school operations yet.
- Current admin UI provides create flows for marks, attendance, work, fees, notices and gallery. Full edit/delete screens for these records, bulk attendance, in-app image upload, password-change-on-first-login, audit logs, backups and monitoring remain to be built.
- Review privacy, parent/guardian consent, data retention and account-removal procedures with the school.
- Use HTTPS, strong unique passwords and MFA for admin accounts where available.

## School details
- MDS Children School, Kota, Rajasthan
- Phone: 7340116146
- Instagram: @mdsschoolkota
- Tagline: Learn • Explore • Create Memories
