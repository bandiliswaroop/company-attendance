import { createClient } from "https://esm.sh/@supabase/supabase-js@2.39.7"

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
}

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? ""
const SUPABASE_SERVICE_ROLE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? ""

const supabase = createClient(SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY)

function getIST(): { today: string, currentHour: number, nowISO: string } {
  const now = new Date()
  const istDate = new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Kolkata' }).format(now) 
  const istHour = parseInt(new Intl.DateTimeFormat('en-GB', { timeZone: 'Asia/Kolkata', hour: 'numeric', hour12: false }).format(now))
  return { today: istDate, currentHour: istHour, nowISO: now.toISOString() }
}

function isAttendanceWindowOpen(hour: number): boolean {
  return (hour >= 8 && hour < 11) || (hour >= 13 && hour < 23)
}

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders })

  const url = new URL(req.url)
  const path = url.pathname.replace(/\/$/, "").split("/").pop()?.replace(".php", "")
  
  try {
    const method = req.method
    let body: any = {}
    if (["POST", "PUT", "PATCH"].includes(method)) {
      try { body = await req.json() } catch { body = {} }
    }
    const query = Object.fromEntries(url.searchParams.entries())
    const { today, currentHour, nowISO } = getIST()

    let responseData: any = { status: "error", message: `Invalid endpoint: ${path}` }

    switch (path) {
      case "auth":
        if (method === "POST") {
          const { username, password } = body
          const { data: user, error } = await supabase.from("users").select("*").eq("username", username).eq("password", password).single()
          if (error || !user) responseData = { status: "error", message: "Invalid credentials" }
          else if (user.status === "blocked") responseData = { status: "error", message: "Account blocked" }
          else responseData = { status: "success", data: user }
        }
        break;

      case "signup":
        if (method === "POST") {
          const { username, email, role } = body
          
          // 1. Single Owner Policy: Check if trying to sign up as admin
          if (role === "admin") {
            const { data: adminExists } = await supabase.from("users").select("id").eq("role", "admin").single()
            if (adminExists) {
              responseData = { status: "error", message: "An Owner account already exists. Only one owner is allowed." }
              return new Response(JSON.stringify(responseData), { headers: { ...corsHeaders, "Content-Type": "application/json" } })
            }
          }

          // 2. Uniqueness Check: Check username/email
          const { data: existing } = await supabase.from("users").select("id").or(`username.eq.${username},email.eq.${email}`).single()
          if (existing) {
            responseData = { status: "error", message: "Username or Email already registered" }
          } else {
             const { data, error } = await supabase.from("users").insert([{ ...body, status: "active" }]).select().single()
             responseData = error ? { status: "error", message: error.message } : { status: "success", data }
          }
        }
        break;

      case "cities":
        if (method === "GET") {
          const isPulseRequested = query.pulse === "true"
          const select = isPulseRequested 
            ? "id, name, workers(id), users(id, username, status), attendance(status, date)" 
            : "id, name, workers(id), users(id, username, status)"
          
          let q = supabase.from("cities").select(select).eq("users.role", "assistant")
          if (isPulseRequested) q = q.eq("attendance.date", today)
          
          const { data: cities } = await q.order("name")
          const formatted = cities?.map(c => {
            const workers = c.workers?.length || 0
            const cityUsers = c.users?.slice(0, 1).map((u: any) => ({ id: u.id, username: u.username, status: u.status || "active" })) || []
            let presentCount = 0
            let isSynced = false
            if (isPulseRequested && c.attendance && c.attendance.length > 0) {
                presentCount = c.attendance.filter((a: any) => a.status === "present").length
                isSynced = true
            }
            return { id: c.id, name: c.name, worker_count: workers, present_count: presentCount, is_synced: isSynced, users: cityUsers }
          })
          return new Response(JSON.stringify(formatted || []), { headers: { ...corsHeaders, "Content-Type": "application/json" } })
        } else if (method === "POST") {
          const { name, assistant_username, assistant_password } = body
          const { data: city, error } = await supabase.from("cities").insert([{ name }]).select().single()
          if (!error && city) {
            if (assistant_username && assistant_password) {
                await supabase.from("users").insert([{ username: assistant_username, password: assistant_password, role: "assistant", city_id: city.id, status: "active" }])
            }
            responseData = { status: "success", message: "City and Assistant created successfully" }
          } else responseData = { status: "error", message: error?.message || "Failed to create city" }
        }
        break;

      case "workers":
        if (method === "GET") {
          let q = supabase.from("workers").select("id, name, phone, city_id, cities(name)")
          if (query.city_id) q = q.eq("city_id", query.city_id)
          const { data } = await q.order("name")
          const formatted = data?.map(w => ({ id: w.id, name: w.name, phone: w.phone, city_id: w.city_id, city_name: w.cities?.name || "Unknown" }))
          return new Response(JSON.stringify(formatted || []), { headers: { ...corsHeaders, "Content-Type": "application/json" } })
        } else if (method === "POST") {
          const { error } = await supabase.from("workers").insert([{ name: body.name, phone: body.phone, city_id: body.city_id }])
          responseData = error ? { status: "error", message: error.message } : { status: "success", message: "Worker added" }
        } else if (method === "DELETE") {
          const { error } = await supabase.from("workers").delete().eq("id", query.id)
          responseData = error ? { status: "error" } : { status: "success", message: "Worker deleted" }
        }
        break;

      case "attendance":
        if (method === "POST") {
          const action = query.action || "bulk"
          if (!isAttendanceWindowOpen(currentHour)) {
            return new Response(JSON.stringify({ status: "error", message: "Attendance window closed. Allowed: 8am-11am & 1pm-11pm." }), { status: 403, headers: { ...corsHeaders, "Content-Type": "application/json" } })
          }
          const payload = Array.isArray(body) ? body.map(r => ({ ...r, date: today })) : [{ ...body, date: today }]
          if (action === "bulk") {
            const { error } = await supabase.from("attendance").upsert(payload, { onConflict: "worker_id,date" })
            if (!error && payload[0]?.city_id) {
              const { data: city } = await supabase.from("cities").select("name").eq("id", payload[0].city_id).single()
              await supabase.from("notifications").insert([{ message: `Attendance synced for ${city?.name || "City"}. Review absent workers.`, city_id: payload[0].city_id }])
              responseData = { status: "success" }
            } else responseData = { status: "error", message: error?.message }
          } else if (action === "late") {
            const { error } = await supabase.from("late_attendance").insert(payload.map(p => ({ ...p, date: today })))
            responseData = error ? { status: "error" } : { status: "success" }
          }
        } else if (method === "GET") {
          const targetDate = query.date || today
          const city_id = query.city_id
          if (query.action === "absent") {
            // Join workers and their late_attendance to filter out those marked late
            const { data } = await supabase.from("attendance").select("worker_id, workers(name, late_attendance(id, date))")
                .eq("status", "absent").eq("date", targetDate).eq("city_id", city_id)
                .eq("workers.late_attendance.date", targetDate)
            
            const formatted = data?.filter(r => !r.workers?.late_attendance?.length).map(r => ({ id: r.worker_id, name: r.workers?.name }))
            return new Response(JSON.stringify(formatted || []), { headers: { ...corsHeaders, "Content-Type": "application/json" } })
          } else if (query.action === "status") {
            const { data } = await supabase.from("workers").select("id, name, attendance(status, date)").eq("city_id", city_id).eq("attendance.date", targetDate)
            const formatted = data?.map(w => ({ id: w.id, name: w.name, today_status: w.attendance?.[0]?.status || null }))
            return new Response(JSON.stringify(formatted || []), { headers: { ...corsHeaders, "Content-Type": "application/json" } })
          }
        }
        break;

      case "users":
        if (method === "GET") {
          const { data } = await supabase.from("users").select("id, username, status, city_id, cities(name)").eq("role", "assistant")
          const formatted = data?.map(u => ({ id: u.id, username: u.username, status: u.status, city_id: u.city_id, city_name: u.cities?.name || "Unassigned" }))
          return new Response(JSON.stringify(formatted || []), { headers: { ...corsHeaders, "Content-Type": "application/json" } })
        } else if (["POST", "PATCH"].includes(method)) {
          const { id, action, ...payload } = body
          if (action === "create" || (method === "POST" && !id && action !== "update")) {
            await supabase.from("users").insert([{ ...payload, role: "assistant", status: "active" }])
          } else {
            await supabase.from("users").update(payload).eq("id", id || query.id)
          }
          responseData = { status: "success", message: "Processed" }
        } else if (method === "DELETE") {
          await supabase.from("users").delete().eq("id", query.id)
          responseData = { status: "success", message: "Deleted" }
        }
        break;

      case "reports":
        if (method === "GET") {
          const type = query.type || "summary"
          if (type === "summary") {
            const { data } = await supabase.from("attendance").select("status").eq("date", today)
            const counts = data?.reduce((acc: any, c) => { acc[c.status] = (acc[c.status] || 0) + 1; return acc; }, { present: 0, absent: 0 })
            responseData = counts || { present: 0, absent: 0 }
          } else if (type === "analysis") {
            const { data: ws } = await supabase.from("workers").select("id, name, phone, city_id, cities(name), attendance(status, date), late_attendance(time, date)")
                .eq("attendance.date", today).eq("late_attendance.date", today)
            const formatted = ws?.map(w => {
              const att = w.attendance?.[0]; const late = w.late_attendance?.[0]
              let status = late ? "late" : (att ? att.status : "pending")
              return status !== "pending" ? { status, worker_id: w.id, workers: { name: w.name, phone: w.phone }, city_id: w.city_id, cities: w.cities || { name: "Unknown" } } : null
            }).filter(Boolean)
            return new Response(JSON.stringify(formatted || []), { headers: { ...corsHeaders, "Content-Type": "application/json" } })
          }
        }
        break;

      case "notifications":
        if (method === "GET") {
          const { data } = await supabase.from("notifications").select("*, cities(name)").order("created_at", { ascending: false }).limit(20)
          return new Response(JSON.stringify(data || []), { headers: { ...corsHeaders, "Content-Type": "application/json" } })
        } else if (["PATCH", "PUT"].includes(method)) {
          await supabase.from("notifications").update({ read: true }).eq("id", query.id)
          responseData = { status: "success" }
        }
        break;

      case "forgot_password":
      case "verify_otp":
      case "reset_password":
        if (path === "forgot_password") {
          const { email } = body
          const { data: user } = await supabase.from("users").select("*").eq("email", email).single()
          if (user) {
            const otp = Math.floor(100000 + Math.random() * 900000).toString()
            const expiry = new Date(Date.now() + 3600000).toISOString()
            await supabase.from("users").update({ reset_token: otp, reset_token_expiry: expiry }).eq("id", user.id)
            const brevoKey = Deno.env.get("BREVO_API_KEY")
            if (brevoKey) {
              const res = await fetch("https://api.brevo.com/v3/smtp/email", {
                method: "POST",
                headers: { "api-key": brevoKey, "Content-Type": "application/json", "Accept": "application/json" },
                body: JSON.stringify({
                  sender: { name: "Workforce Security", email: "fl4989866@gmail.com" },
                  to: [{ email: user.email }],
                  subject: "Password Reset Code",
                  textContent: `Your security code is: ${otp}`
                })
              })
              if (!res.ok) {
                const err = await res.text()
                responseData = { status: "error", message: `Email failed: ${res.status} - ${err}` }
                return new Response(JSON.stringify(responseData), { headers: { ...corsHeaders, "Content-Type": "application/json" } })
              }
            }
            responseData = { status: "success", message: "Security code sent!" }
          } else {
            responseData = { status: "error", message: "No account found with this email" }
          }
        } else if (path === "verify_otp") {
          const { email, otp } = body
          const { data: user } = await supabase.from("users").select("*").eq("email", email).eq("reset_token", otp).single()
          if (user) {
            if (user.reset_token_expiry && new Date(user.reset_token_expiry) < new Date()) {
              responseData = { status: "error", message: "Security code expired. Please request a new one." }
            } else {
              responseData = { status: "success", message: "Code verified" }
            }
          } else {
            responseData = { status: "error", message: "Invalid security code" }
          }
        } else {
          const { email, otp, password, new_password } = body
          const targetPassword = password || new_password
          const { data: user } = await supabase.from("users").select("*").eq("email", email).eq("reset_token", otp).single()
          if (user) {
            if (user.reset_token_expiry && new Date(user.reset_token_expiry) < new Date()) {
              responseData = { status: "error", message: "Security code expired. Please request a new one." }
            } else {
              await supabase.from("users").update({ password: targetPassword, reset_token: null, reset_token_expiry: null }).eq("id", user.id)
              responseData = { status: "success", message: "Password updated successfully!" }
            }
          } else {
            responseData = { status: "error", message: "Invalid code or email" }
          }
        }
        break;
    }

    return new Response(JSON.stringify(responseData), { headers: { ...corsHeaders, "Content-Type": "application/json" } })
  } catch (err) {
    return new Response(JSON.stringify({ status: "error", message: err.message }), { headers: { ...corsHeaders, "Content-Type": "application/json" }, status: 500 })
  }
})
