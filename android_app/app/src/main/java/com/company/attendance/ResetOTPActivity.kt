package com.company.attendance

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.company.attendance.databinding.ActivityResetOtpBinding
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class ResetOTPActivity : AppCompatActivity() {

    private lateinit var binding: ActivityResetOtpBinding
    private var email: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResetOtpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        email = intent.getStringExtra("email")

        binding.btnOtpBack.setOnClickListener {
            finish()
        }

        binding.btnOtpVerify.setOnClickListener {
            verifyOtp()
        }
    }

    private fun verifyOtp() {
        val otp = binding.etResetOtp.text.toString().trim()
        
        if (otp.length != 6) {
            Toast.makeText(this, "Please enter the 6-digit code", Toast.LENGTH_SHORT).show()
            return
        }

        binding.flOtpLoading.visibility = View.VISIBLE
        binding.btnOtpVerify.isEnabled = false

        thread {
            try {
                val url = URL("${NetworkConfig.BASE_URL}verify_otp.php")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")

                val body = JSONObject()
                body.put("email", email)
                body.put("otp", otp)

                val writer = OutputStreamWriter(conn.outputStream)
                writer.write(body.toString())
                writer.flush()

                val response = conn.inputStream.bufferedReader().use { it.readText() }
                val jsonResponse = JSONObject(response)

                runOnUiThread {
                    binding.flOtpLoading.visibility = View.GONE
                    binding.btnOtpVerify.isEnabled = true

                    if (jsonResponse.getString("status") == "success") {
                        val intent = Intent(this, ResetPasswordActivity::class.java)
                        intent.putExtra("email", email)
                        intent.putExtra("otp", otp)
                        startActivity(intent)
                        finish()
                    } else {
                        Toast.makeText(this, jsonResponse.getString("message"), Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.flOtpLoading.visibility = View.GONE
                    binding.btnOtpVerify.isEnabled = true
                    Toast.makeText(this, "Verification failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
