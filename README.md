# Company Attendance

Company Attendance is an Android workforce-management app for recording daily attendance across multiple cities. Owners manage cities, assistants, workers, reports, and notifications; city assistants record attendance and late arrivals for their assigned workforce.

The project includes an Android app, a Supabase PostgreSQL database, and a Supabase Edge Function API.

## What the app does

- Creates a single Owner account and city-level Assistant accounts
- Organises workers by city
- Records present or absent attendance in bulk
- Records late arrivals separately
- Shows daily reports and city attendance status
- Displays recent notifications after attendance is synced
- Supports password-reset codes by email when Brevo is configured

Attendance is accepted in India Standard Time (IST) during **08:00–11:00** and **13:00–23:00**.

## How it works

```text
Android app
    -> Supabase Edge Function (api)
        -> Supabase PostgreSQL tables
            -> cities, users, workers, attendance, late_attendance, notifications
```

1. A user signs in from the Android app.
2. The app calls the Edge Function URL defined in `NetworkConfig.kt`.
3. The API validates the request, applies business rules such as the attendance window, and reads or writes Supabase data.
4. Owners see city-level data and reports; assistants work with the workers assigned to their city.

The Edge Function accepts endpoint names ending in `.php` for compatibility with the Android app—for example, `auth.php`, `workers.php`, and `attendance.php`—even though it is implemented in TypeScript.

## Project structure

```text
android_app/                 Native Android application (Kotlin + XML views)
  app/src/main/java/         Activities, adapters, networking, workers
  app/src/main/res/          Screens, icons, colours, and layouts
supabase/functions/api/      TypeScript Edge Function API
database/schema_postgres.sql Supabase PostgreSQL schema and starter records
backend_template/            Optional PHP/Supabase connection template
```

## Requirements

- Android Studio with JDK 17
- Android SDK 34 and an emulator or Android device (Android 7.0/API 24+)
- Node.js 20+ for the Supabase CLI
- A Supabase project
- A Brevo API key only if you want password-reset emails

## Run the Android app

1. Open `android_app` in Android Studio.
2. Let Gradle sync the project.
3. Check the API URL in:

   ```text
   android_app/app/src/main/java/com/company/attendance/NetworkConfig.kt
   ```

4. Start an emulator or connect an Android device.
5. Select the `app` configuration and click **Run**.

From a terminal on Windows, you can also build a debug APK:

```powershell
cd android_app
.\gradlew.bat assembleDebug
```

The APK will be created under `android_app/app/build/outputs/apk/debug/`.

## Configure Supabase

1. Create a Supabase project.
2. In the Supabase SQL Editor, run `database/schema_postgres.sql`.
3. Authenticate and link the CLI:

   ```powershell
   npx supabase login
   npx supabase link --project-ref YOUR_PROJECT_REF
   ```

4. Set the Edge Function secrets. Do not put these values in source files:

   ```powershell
   npx supabase secrets set SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
   npx supabase secrets set SUPABASE_SERVICE_ROLE_KEY=YOUR_SERVICE_ROLE_KEY
   npx supabase secrets set BREVO_API_KEY=YOUR_BREVO_KEY
   ```

5. Deploy the API:

   ```powershell
   npx supabase functions deploy api
   ```

6. Update `NetworkConfig.kt` with your deployed API base URL:

   ```kotlin
   const val BASE_URL = "https://YOUR_PROJECT_REF.supabase.co/functions/v1/api/"
   ```

## Main API endpoints

| Endpoint | Purpose |
| --- | --- |
| `auth.php` | Sign in |
| `signup.php` | Create an owner or assistant account |
| `cities.php` | Manage cities and view city pulse data |
| `workers.php` | Add, list, and delete workers |
| `attendance.php` | Submit, list, and mark late attendance |
| `users.php` | Manage assistant accounts |
| `reports.php` | Daily summary and analysis |
| `notifications.php` | List and mark notifications as read |
| `forgot_password.php` | Send a reset code |
| `verify_otp.php` / `reset_password.php` | Verify a reset code and update a password |

## Important security notes

This project is a working prototype and needs security hardening before production use:

- Passwords are currently stored and compared as plain text. Replace this with Supabase Auth or strong password hashing.
- The Edge Function uses a service-role key. Keep it only in Supabase secrets; never expose it in the Android app, a `.env` file committed to Git, or a public repository.
- Protect API endpoints with user authentication and enforce role- and city-based access checks.
- Configure Row Level Security (RLS) policies in Supabase.
- Change or remove the sample `admin` / `admin123` database record immediately.

## Git hygiene

Generated dependencies, Android builds, local Gradle settings, editor configuration, and `.env` files are excluded by `.gitignore`. Install dependencies locally instead of committing them.
