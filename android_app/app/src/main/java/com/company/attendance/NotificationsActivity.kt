package com.company.attendance

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.company.attendance.databinding.ActivityNotificationsBinding
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class NotificationsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNotificationsBinding
    private lateinit var adapter: NotificationAdapter
    private var notificationList = mutableListOf<Notification>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNotificationsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupHeader()
        setupBottomNavigation()
        setupRecyclerView()
        fetchNotifications()
    }

    override fun onResume() {
        super.onResume()
        // Notifications are sub-pages of Dashboard, no specific tab highlight needed 
        // or we can fallback to Dashboard highlight
        binding.bottomNavigation.selectedItemId = R.id.nav_dashboard
    }

    private fun setupHeader() {
        binding.header.tvHeaderTitle.text = "System Alerts"
        binding.header.btnMenu.setOnClickListener {
            finish()
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.visibility = android.view.View.GONE
    }

    private fun setupRecyclerView() {
        adapter = NotificationAdapter(notificationList)
        binding.rvNotifications.layoutManager = LinearLayoutManager(this)
        binding.rvNotifications.adapter = adapter
    }

    private fun fetchNotifications() {
        thread {
            try {
                val url = URL("${NetworkConfig.BASE_URL}notifications.php")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"

                if (conn.responseCode == 200) {
                    val response = conn.inputStream.bufferedReader().use { it.readText() }
                    val jsonArray = JSONArray(response)
                    
                    val newList = mutableListOf<Notification>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        newList.add(Notification(
                            obj.getString("id"),
                            obj.getString("message"),
                            obj.getString("created_at"),
                            obj.getBoolean("read")
                        ))
                    }

                    runOnUiThread {
                        notificationList.clear()
                        notificationList.addAll(newList)
                        adapter.notifyDataSetChanged()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "Failed to load notifications", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

data class Notification(val id: String, val message: String, val time: String, val read: Boolean)
