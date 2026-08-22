package com.company.attendance

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.company.attendance.databinding.ActivityForgotPasswordBinding
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityForgotPasswordBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnForgotBack.setOnClickListener {
            finish()
        }

        binding.btnForgotSend.setOnClickListener {
            sendRecoveryRequest()
        }
    }

    private fun sendRecoveryRequest() {
        val email = binding.etForgotEmail.text.toString().trim()

        if (email.isEmpty()) {
            Toast.makeText(this, "Please enter your registered email", Toast.LENGTH_SHORT).show()
            return
        }

        binding.flForgotLoading.visibility = View.VISIBLE
        binding.btnForgotSend.isEnabled = false

        thread {
            try {
                val url = URL("${NetworkConfig.BASE_URL}forgot_password.php")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")

                val body = JSONObject()
                body.put("email", email)

                val writer = OutputStreamWriter(conn.outputStream)
                writer.write(body.toString())
                writer.flush()

                val response = conn.inputStream.bufferedReader().use { it.readText() }
                val jsonResponse = JSONObject(response)

                runOnUiThread {
                    binding.flForgotLoading.visibility = View.GONE
                    binding.btnForgotSend.isEnabled = true

                    if (jsonResponse.getString("status") == "success") {
                        val intent = Intent(this, ResetOTPActivity::class.java)
                        intent.putExtra("email", email)
                        startActivity(intent)
                        Toast.makeText(this, "Security code sent! Check your logs/mail.log", Toast.LENGTH_LONG).show()
                        finish()
                    } else {
                        Toast.makeText(this, jsonResponse.getString("message"), Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.flForgotLoading.visibility = View.GONE
                    binding.btnForgotSend.isEnabled = true
                    Toast.makeText(this, "Request failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
