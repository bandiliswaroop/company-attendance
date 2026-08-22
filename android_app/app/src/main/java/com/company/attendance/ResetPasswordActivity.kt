package com.company.attendance

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.company.attendance.databinding.ActivityResetPasswordBinding
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class ResetPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityResetPasswordBinding
    private var email: String? = null
    private var otp: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResetPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        email = intent.getStringExtra("email")
        otp = intent.getStringExtra("otp")

        binding.btnResetSubmit.setOnClickListener {
            performPasswordReset()
        }
    }

    private fun performPasswordReset() {
        val password = binding.etNewPassword.text.toString().trim()
        val confirm = binding.etConfirmPassword.text.toString().trim()

        if (password.isEmpty() || confirm.isEmpty()) {
            Toast.makeText(this, "Please fill both password fields", Toast.LENGTH_SHORT).show()
            return
        }

        if (password != confirm) {
            Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show()
            return
        }

        binding.flResetLoading.visibility = View.VISIBLE
        binding.btnResetSubmit.isEnabled = false

        thread {
            try {
                val url = URL("${NetworkConfig.BASE_URL}reset_password.php")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")

                val body = JSONObject()
                body.put("email", email)
                body.put("otp", otp)
                body.put("password", password)

                val writer = OutputStreamWriter(conn.outputStream)
                writer.write(body.toString())
                writer.flush()

                val response = conn.inputStream.bufferedReader().use { it.readText() }
                val jsonResponse = JSONObject(response)

                runOnUiThread {
                    binding.flResetLoading.visibility = View.GONE
                    binding.btnResetSubmit.isEnabled = true

                    if (jsonResponse.getString("status") == "success") {
                        Toast.makeText(this, "Password reset successfully! Please login.", Toast.LENGTH_LONG).show()
                        val intent = Intent(this, LoginActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                        startActivity(intent)
                        finish()
                    } else {
                        Toast.makeText(this, jsonResponse.getString("message"), Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.flResetLoading.visibility = View.GONE
                    binding.btnResetSubmit.isEnabled = true
                    Toast.makeText(this, "Reset failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
