package com.company.attendance

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.company.attendance.databinding.ActivityAssistantDashboardBinding

class AssistantDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAssistantDashboardBinding
    private var cityId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAssistantDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        cityId = intent.getStringExtra("city_id")
        setupHeader()
        setupBottomNavigation()

        binding.cardMarkAttendance.setOnClickListener {
            val intent = Intent(this, AttendanceActivity::class.java)
            intent.putExtra("city_id", cityId)
            startActivity(intent)
        }

        binding.cardLateAttendance.setOnClickListener {
            val intent = Intent(this, LateAttendanceActivity::class.java)
            intent.putExtra("city_id", cityId)
            startActivity(intent)
        }

        binding.cardManageWorkers.setOnClickListener {
            val intent = Intent(this, WorkerManagementActivity::class.java)
            intent.putExtra("city_id", cityId)
            startActivity(intent)
        }
    }

    private fun setupHeader() {
        binding.header.tvHeaderTitle.text = "Executive Core"
        // btnMenu is normally back, but on Dashboard it can be used for extra menu items
        binding.header.btnMenu.setOnClickListener {
            onBackPressed()
        }
        
        // Profile/Logout Action
        binding.header.ivProfile.setOnClickListener {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout") { _, _ ->
                    WorkerCache.clearAll(this)
                    startActivity(android.content.Intent(this, LoginActivity::class.java))
                    finish()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun setupBottomNavigation() {
        // Completely remove bottom navigation for Assistant
        binding.bottomNavigation.visibility = android.view.View.GONE
    }
}
