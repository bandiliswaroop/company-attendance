package com.company.attendance

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.work.*
import com.company.attendance.databinding.ActivityOwnerDashboardBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

class OwnerDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOwnerDashboardBinding
    private lateinit var cityAdapter: CityAdapter
    private var cityList = mutableListOf<City>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOwnerDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // --- DASHBOARD INITIALIZATION ---
        setupHeader()
        setupBottomNavigation()
        setupRecyclerView()
        
        // --- NOTIFICATION INITIALIZATION ---
        NotificationHelper.createNotificationChannel(this)
        checkAndRequestNotifications()
        startNotificationWorker()

        binding.btnNotifications.setOnClickListener {
            val intent = Intent(this, NotificationsActivity::class.java)
            startActivity(intent)
        }

        binding.btnAnalysis.setOnClickListener {
            val intent = Intent(this, AnalysisActivity::class.java)
            startActivity(intent)
        }

        binding.fabAddCity.setOnClickListener {
            showAddCityDialog()
        }
    }

    private var lastSyncTime: Long = 0

    override fun onResume() {
        super.onResume()
        binding.bottomNavigation.selectedItemId = R.id.nav_dashboard
        
        // --- INSTANT LOAD: Load cached cities immediately ---
        val cachedCities = WorkerCache.loadCities(this)
        if (cachedCities.isNotEmpty()) {
            cityList.clear()
            cityList.addAll(cachedCities)
            cityAdapter.notifyDataSetChanged()
            updateTotalWorkforce()
        }
        
        // --- FRESHNESS CHECK: Only fetch from network if data is > 15s old ---
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastSyncTime > 15000) {
            fetchCities()
        } else {
            updateTotalWorkforce()
        }
    }

    private fun updateTotalWorkforce() {
        val totalWorkforce = cityList.sumOf { it.workerCount }
        val syncedCities = cityList.count { it.isSynced }
        val totalCities = cityList.size
        val blockedAssistants = cityList.count { it.assistantStatus == "blocked" }

        binding.tvTotalWorkforce.text = String.format("%,d", totalWorkforce)
        binding.tvSyncStatus.text = "$syncedCities/$totalCities Synced"
        
        if (blockedAssistants > 0) {
            binding.tvSecurityHealth.text = "Warning ($blockedAssistants)"
            binding.tvSecurityHealth.setTextColor(android.graphics.Color.parseColor("#BA1A1A"))
        } else {
            binding.tvSecurityHealth.text = "Healthy"
            binding.tvSecurityHealth.setTextColor(android.graphics.Color.parseColor("#1B6D32"))
        }
    }

    private fun setupHeader() {
        binding.header.tvHeaderTitle.text = "Executive Core"
        // btnMenu is the back icon on the left
        binding.header.btnMenu.setOnClickListener {
            onBackPressed()
        }

        // Profile/Logout Action
        binding.header.ivProfile.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout") { _, _ ->
                    WorkerCache.clearAll(this)
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.selectedItemId = R.id.nav_dashboard
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_dashboard -> true
                R.id.nav_workers -> {
                    val intent = Intent(this, AssistantManagementActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    startActivity(intent)
                    true
                }
                R.id.nav_history -> {
                    val intent = Intent(this, AnalysisActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    startActivity(intent)
                    true
                }
                else -> false
            }
        }
    }

    private fun showAddCityDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_city, null)
        val etCityName = dialogView.findViewById<AutoCompleteTextView>(R.id.et_city_name)
        val etAsstUser = dialogView.findViewById<EditText>(R.id.et_assistant_username)
        val etAsstPass = dialogView.findViewById<EditText>(R.id.et_assistant_password)

        // Setup Autocomplete
        val cities = resources.getStringArray(R.array.indian_cities)
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, cities)
        etCityName.setAdapter(adapter)
        
        AlertDialog.Builder(this)
            .setTitle("Add City & Assistant")
            .setView(dialogView)
            .setPositiveButton("Add") { _, _ ->
                addCity(
                    etCityName.text.toString(),
                    etAsstUser.text.toString(),
                    etAsstPass.text.toString()
                )
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addCity(name: String, asstUser: String, asstPass: String) {
        if (name.isBlank()) return
        thread {
            try {
                val url = URL("${NetworkConfig.BASE_URL}cities.php")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")

                val body = JSONObject()
                body.put("name", name)
                body.put("assistant_username", asstUser)
                body.put("assistant_password", asstPass)

                val writer = OutputStreamWriter(conn.outputStream)
                writer.write(body.toString())
                writer.flush()

                if (conn.responseCode == 200) {
                    fetchCities()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "Failed to add city", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun setupRecyclerView() {
        cityAdapter = CityAdapter(cityList, 
            onItemClick = { city ->
                val intent = Intent(this, WorkerManagementActivity::class.java)
                intent.putExtra("city_id", city.id)
                intent.putExtra("city_name", city.name)
                startActivity(intent)
            },
            onToggleStatus = { city ->
                toggleAssistantStatus(city)
            }
        )
        binding.rvCities.layoutManager = LinearLayoutManager(this)
        binding.rvCities.adapter = cityAdapter
    }

    private fun toggleAssistantStatus(city: City) {
        if (city.assistantId.isEmpty()) return
        
        val oldStatus = city.assistantStatus
        val newStatus = if (oldStatus == "blocked") "active" else "blocked"
        
        // --- SECURITY FEEDBACK: Show loading ---
        val loading = AlertDialog.Builder(this)
            .setView(LayoutInflater.from(this).inflate(com.google.android.material.R.layout.design_layout_tab_icon, null)) // Placeholder view
            .setMessage(if (newStatus == "blocked") "Securing access..." else "Enabling access...")
            .setCancelable(false)
            .create()
        
        // Since we want a nice Material loading, let's use a themed indeterminate progress dialog pattern
        val progressDialog = AlertDialog.Builder(this)
            .setTitle("Processing")
            .setMessage("Please wait while we update security nodes...")
            .setCancelable(false)
            .create()
        
        progressDialog.show()
        
        thread {
            try {
                val url = URL("${NetworkConfig.BASE_URL}users.php")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST" 
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")

                val body = JSONObject()
                body.put("action", "update")
                body.put("id", city.assistantId)
                body.put("status", newStatus)

                val writer = OutputStreamWriter(conn.outputStream)
                writer.write(body.toString())
                writer.flush()

                if (conn.responseCode == 200) {
                    // Success! Refresh the list to be absolutely sure we show backend state
                    runOnUiThread {
                        fetchCities() // This will also dismiss the progress bar and update the UI
                        progressDialog.dismiss()
                        Toast.makeText(this, "Security synchronized with cloud", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    throw Exception("Server Error")
                }
            } catch (e: Exception) {
                runOnUiThread {
                    progressDialog.dismiss()
                    Toast.makeText(this, "Security update failed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun fetchCities() {
        runOnUiThread { binding.progressRefresh.visibility = android.view.View.VISIBLE }
        thread {
            try {
                // DASHBOARD MODE: Explicitly request heavy pulse metrics
                val url = URL("${NetworkConfig.BASE_URL}cities.php?pulse=true")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"

                if (conn.responseCode == 200) {
                    val response = conn.inputStream.bufferedReader().use { it.readText() }
                    val jsonArray = JSONArray(response)
                    
                    val newCities = mutableListOf<City>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        
                        // Parse joined User data
                        val usersArray = obj.optJSONArray("users")
                        var asstId = ""
                        var asstName = "No Assistant"
                        var asstStatus = "active"
                        
                        if (usersArray != null && usersArray.length() > 0) {
                            val userObj = usersArray.getJSONObject(0)
                            asstId = userObj.getString("id")
                            asstName = userObj.getString("username")
                            asstStatus = userObj.optString("status", "active")
                        }

                        newCities.add(City(
                            obj.getString("id"),
                            obj.getString("name"),
                            obj.optInt("worker_count", 0),
                            obj.optInt("present_count", 0),
                            obj.optBoolean("is_synced", false),
                            asstId,
                            asstName,
                            asstStatus
                        ))
                    }

                    // Save to cache in background
                    WorkerCache.saveCities(this@OwnerDashboardActivity, newCities)

                    runOnUiThread {
                        lastSyncTime = System.currentTimeMillis()
                        cityList.clear()
                        cityList.addAll(newCities)
                        cityAdapter.notifyDataSetChanged()
                        updateTotalWorkforce()
                        binding.progressRefresh.visibility = android.view.View.GONE
                    }
                } else {
                    runOnUiThread { binding.progressRefresh.visibility = android.view.View.GONE }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressRefresh.visibility = android.view.View.GONE
                    Toast.makeText(this, "Error fetching cities: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun checkAndRequestNotifications() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val permission = android.Manifest.permission.POST_NOTIFICATIONS
            if (ContextCompat.checkSelfPermission(this, permission) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(this, arrayOf(permission), 101)
            }
        }
    }

    private fun startNotificationWorker() {
        val workRequest = PeriodicWorkRequestBuilder<NotificationWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "CloudAlerts",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }
}

