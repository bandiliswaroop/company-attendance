package com.company.attendance

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.company.attendance.databinding.ActivityLoginBinding
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // --- AUTO-LOGIN: Check for saved session ---
        val prefs = getSharedPreferences("user_prefs", MODE_PRIVATE)
        val savedRole = prefs.getString("role", null)
        val savedCityId = prefs.getString("city_id", null)

        if (savedRole != null) {
            if (savedRole == "admin") {
                startActivity(Intent(this, OwnerDashboardActivity::class.java))
                finish()
                return
            } else if (savedCityId != null) {
                val intent = Intent(this, AssistantDashboardActivity::class.java)
                intent.putExtra("city_id", savedCityId)
                startActivity(intent)
                finish()
                return
            }
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnLogin.setOnClickListener {
            performLogin()
        }

        binding.tvForgotPassword.setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
        }

        binding.tvSignup.setOnClickListener {
            startActivity(Intent(this, SignupActivity::class.java))
        }
    }

    private fun performLogin() {
        val username = binding.etUsername.text.toString()
        val password = binding.etPassword.text.toString()

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        // Show loading and disable button
        binding.llLoading.visibility = android.view.View.VISIBLE
        binding.btnLogin.isEnabled = false

        thread {
            try {
                // Connect to our PHP Backend
                val url = URL("${NetworkConfig.BASE_URL}auth.php")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")

                val body = JSONObject()
                body.put("username", username)
                body.put("password", password)

                val writer = OutputStreamWriter(conn.outputStream)
                writer.write(body.toString())
                writer.flush()

                if (conn.responseCode == 200) {
                    val response = conn.inputStream.bufferedReader().use { it.readText() }
                    val jsonResponse = JSONObject(response)

                    runOnUiThread {
                        if (jsonResponse.getString("status") == "success") {
                            val user = jsonResponse.getJSONObject("data")
                            val role = user.getString("role")
                            
                            // Save session for auto-login
                            val prefs = getSharedPreferences("user_prefs", MODE_PRIVATE)
                            val editor = prefs.edit()
                            editor.putString("role", role)
                            if (role != "admin") {
                                editor.putString("city_id", user.optString("city_id", ""))
                            }
                            editor.apply()
                            
                            // Hide loading before moving
                            binding.llLoading.visibility = android.view.View.GONE

                            // Navigate based on role
                            if (role == "admin") {
                                startActivity(Intent(this, OwnerDashboardActivity::class.java))
                            } else {
                                val intent = Intent(this, AssistantDashboardActivity::class.java)
                                intent.putExtra("city_id", user.getString("city_id"))
                                startActivity(intent)
                            }
                            finish()
                        } else {
                            binding.llLoading.visibility = android.view.View.GONE
                            binding.btnLogin.isEnabled = true
                            Toast.makeText(this, jsonResponse.getString("message"), Toast.LENGTH_LONG).show()
                        }
                    }
                } else {
                    runOnUiThread {
                        binding.llLoading.visibility = android.view.View.GONE
                        binding.btnLogin.isEnabled = true
                        Toast.makeText(this, "Server Error: ${conn.responseCode}", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.llLoading.visibility = android.view.View.GONE
                    binding.btnLogin.isEnabled = true
                    Toast.makeText(this, "Connection Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
