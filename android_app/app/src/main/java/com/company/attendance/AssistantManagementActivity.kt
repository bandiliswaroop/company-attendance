package com.company.attendance

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.company.attendance.databinding.ActivityAssistantManagementBinding
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class AssistantManagementActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAssistantManagementBinding
    private val assistantList = mutableListOf<Assistant>()
    private val cityList = mutableListOf<City>()
    private lateinit var adapter: AssistantAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAssistantManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupHeader()
        setupBottomNavigation()
        setupRecyclerView()
        
        binding.fabAddAssistant.setOnClickListener {
            showAddAssistantDialog()
        }
    }

    override fun onResume() {
        super.onResume()
        
        // --- INSTANT LOAD: Load cached assistants immediately ---
        val cached = WorkerCache.loadAssistants(this)
        if (cached.isNotEmpty()) {
            assistantList.clear()
            assistantList.addAll(cached)
            adapter.notifyDataSetChanged()
        }
        
        fetchAssistants()
        fetchCities()
    }

    private fun setupHeader() {
        binding.header.tvHeaderTitle.text = "Manage Assistants"
        binding.header.btnMenu.setOnClickListener { 
            finish() 
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.visibility = android.view.View.GONE
    }

    private fun setupRecyclerView() {
        adapter = AssistantAdapter(assistantList, 
            onEdit = { assistant -> showEditDialog(assistant) },
            onDelete = { assistant -> showDeleteConfirm(assistant) }
        )
        binding.rvAssistants.layoutManager = LinearLayoutManager(this)
        binding.rvAssistants.adapter = adapter
    }

    private fun fetchAssistants() {
        runOnUiThread { binding.progressRefresh.visibility = android.view.View.VISIBLE }
        thread {
            try {
                // HIGH SPEED: Fetch assistants (Lite by default)
                val url = URL("${NetworkConfig.BASE_URL}users.php?role=assistant")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"

                if (conn.responseCode == 200) {
                    val response = conn.inputStream.bufferedReader().use { it.readText() }
                    val jsonArray = JSONArray(response)
                    
                    val newList = mutableListOf<Assistant>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        newList.add(Assistant(
                            id = obj.getString("id"),
                            username = obj.getString("username"),
                            cityName = obj.getString("city_name"),
                            cityId = obj.getString("city_id"),
                            status = obj.getString("status")
                        ))
                    }
                    
                    // CACHE SYNC: background
                    WorkerCache.saveAssistants(this, newList)
                    
                    runOnUiThread {
                        assistantList.clear()
                        assistantList.addAll(newList)
                        adapter.notifyDataSetChanged()
                        binding.progressRefresh.visibility = android.view.View.GONE
                    }
                } else {
                    runOnUiThread { binding.progressRefresh.visibility = android.view.View.GONE }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressRefresh.visibility = android.view.View.GONE
                    Toast.makeText(this, "Network Error", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun fetchCities() {
        thread {
            try {
                // LITE MODE: No pulse needed for dropdowns
                val url = URL("${NetworkConfig.BASE_URL}cities.php?pulse=false")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"

                if (conn.responseCode == 200) {
                    val response = conn.inputStream.bufferedReader().use { it.readText() }
                    val jsonArray = JSONArray(response)
                    val newCities = mutableListOf<City>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        newCities.add(City(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            workerCount = obj.optInt("worker_count", 0),
                            presentCount = 0,
                            isSynced = false,
                            assistantId = obj.optString("assistant_id", ""),
                            assistantUsername = obj.optString("assistant_username", ""),
                            assistantStatus = obj.optString("assistant_status", "")
                        ))
                    }
                    cityList.clear()
                    cityList.addAll(newCities)
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    private fun showAddAssistantDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_city, null)
        val etCity = dialogView.findViewById<AutoCompleteTextView>(R.id.et_city_name)
        val etUser = dialogView.findViewById<EditText>(R.id.et_assistant_username)
        val etPass = dialogView.findViewById<EditText>(R.id.et_assistant_password)

        // Change title text
        dialogView.findViewById<android.widget.TextView>(android.R.id.text1)?.let {
            // This is just a guess at the header text in the inflated layout
        }
        
        // Setup AutoComplete with current cities
        val cityNames = cityList.map { it.name }
        val cityAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, cityNames)
        etCity.setAdapter(cityAdapter)
        etCity.setHint("Pick an existing city")
        
        AlertDialog.Builder(this)
            .setTitle("Assign Assistant Login")
            .setView(dialogView)
            .setPositiveButton("Assign") { _, _ ->
                val selectedCityName = etCity.text.toString()
                val selectedCity = cityList.find { it.name.equals(selectedCityName, ignoreCase = true) }
                
                if (selectedCity != null) {
                    addAssistant(selectedCity.id, etUser.text.toString(), etPass.text.toString())
                } else {
                    Toast.makeText(this, "Please select an existing city", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addAssistant(cityId: String, user: String, pass: String) {
        if (user.isBlank() || pass.isBlank()) return
        thread {
            try {
                val url = URL("${NetworkConfig.BASE_URL}users.php")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")

                val body = JSONObject()
                body.put("action", "create")
                body.put("username", user)
                body.put("password", pass)
                body.put("city_id", cityId)
                body.put("role", "assistant")

                val writer = OutputStreamWriter(conn.outputStream)
                writer.write(body.toString())
                writer.flush()

                if (conn.responseCode == 200) {
                    runOnUiThread {
                        Toast.makeText(this, "Assistant assigned successfully", Toast.LENGTH_SHORT).show()
                        fetchAssistants()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { Toast.makeText(this, "Assignment failed", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    private fun showEditDialog(assistant: Assistant) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_city, null)
        val etUser = dialogView.findViewById<EditText>(R.id.et_assistant_username)
        val etPass = dialogView.findViewById<EditText>(R.id.et_assistant_password)
        
        // Repurpose dialog_add_city for editing
        dialogView.findViewById<android.view.View>(R.id.et_city_name).visibility = android.view.View.GONE
        etUser.setText(assistant.username)
        
        AlertDialog.Builder(this)
            .setTitle("Edit Assistant: ${assistant.cityName}")
            .setView(dialogView)
            .setPositiveButton("Update") { _, _ ->
                updateAssistant(assistant.id, etUser.text.toString(), etPass.text.toString())
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateAssistant(id: String, newUser: String, newPass: String) {
        thread {
            try {
                val url = URL("${NetworkConfig.BASE_URL}users.php")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")

                val body = JSONObject()
                body.put("action", "update")
                body.put("id", id)
                body.put("username", newUser)
                if (newPass.isNotEmpty()) body.put("password", newPass)

                val writer = OutputStreamWriter(conn.outputStream)
                writer.write(body.toString())
                writer.flush()

                if (conn.responseCode == 200) {
                    runOnUiThread {
                        Toast.makeText(this, "Assistant updated", Toast.LENGTH_SHORT).show()
                        fetchAssistants()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { Toast.makeText(this, "Update failed", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    private fun showDeleteConfirm(assistant: Assistant) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_confirm_delete, null)
        val tvTitle = dialogView.findViewById<TextView>(R.id.tv_dialog_title)
        val tvMessage = dialogView.findViewById<TextView>(R.id.tv_dialog_message)
        val btnCancel = dialogView.findViewById<View>(R.id.btn_cancel)
        val btnDelete = dialogView.findViewById<View>(R.id.btn_delete)

        tvTitle.text = "Confirm Deletion"
        tvMessage.text = "Are you sure you want to remove the assistant login for ${assistant.cityName}?"

        val dialog = AlertDialog.Builder(this, R.style.Theme_Attendance_Dialog)
            .setView(dialogView)
            .create()

        btnCancel.setOnClickListener { dialog.dismiss() }
        btnDelete.setOnClickListener {
            deleteAssistant(assistant.id)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun deleteAssistant(id: String) {
        thread {
            try {
                val url = URL("${NetworkConfig.BASE_URL}users.php?id=$id")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "DELETE"

                if (conn.responseCode == 200) {
                    runOnUiThread {
                        Toast.makeText(this, "Assistant deleted", Toast.LENGTH_SHORT).show()
                        fetchAssistants()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { Toast.makeText(this, "Delete failed", Toast.LENGTH_SHORT).show() }
            }
        }
    }
}
