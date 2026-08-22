package com.company.attendance

import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.company.attendance.databinding.ActivityLateAttendanceBinding
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.*
import kotlin.concurrent.thread

class LateAttendanceActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLateAttendanceBinding
    private lateinit var adapter: LateWorkerAdapter
    private var workerList = mutableListOf<LateWorker>()
    private var cityId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLateAttendanceBinding.inflate(layoutInflater)
        setContentView(binding.root)

        cityId = intent.getStringExtra("city_id")
        setupHeader()
        setupRecyclerView()

        // --- INSTANT LOAD: Load from cache first ---
        cityId?.let { id ->
            val cachedWorkers = WorkerCache.loadLateWorkers(this, id)
            if (cachedWorkers.isNotEmpty()) {
                workerList.clear()
                workerList.addAll(cachedWorkers)
                adapter.notifyDataSetChanged()
            }
        }

        fetchWorkers()

        binding.btnSaveLate.setOnClickListener {
            submitLateEntries()
        }

        checkShiftWindow()
    }

    private fun checkShiftWindow() {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        // Morning: 8-11, Afternoon/Evening: 13-23
        val isOpen = (hour in 8..10) || (hour in 13..22)
        
        if (!isOpen) {
            binding.btnSaveLate.isEnabled = false
            binding.btnSaveLate.alpha = 0.5f
            binding.btnSaveLate.text = "Attendance Closed"
            Toast.makeText(this, "Attendance Marking is only allowed 8am-11am & 1pm-11pm", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupHeader() {
        binding.header.tvHeaderTitle.text = "Late Attendance"
        binding.header.btnMenu.setOnClickListener {
            onBackPressed()
        }
    }

    private fun setupRecyclerView() {
        adapter = LateWorkerAdapter(workerList) { worker ->
            showTimePicker(worker)
        }
        binding.rvLateWorkers.layoutManager = LinearLayoutManager(this)
        binding.rvLateWorkers.adapter = adapter
    }

    private fun showTimePicker(worker: LateWorker) {
        val calendar = Calendar.getInstance()
        val timePicker = TimePickerDialog(this, { _, hour, minute ->
            val timeString = String.format("%02d:%02d:00", hour, minute)
            worker.time = timeString
            adapter.notifyDataSetChanged()
        }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true)
        timePicker.show()
    }

    private fun fetchWorkers() {
        runOnUiThread {
            binding.progressRefresh.visibility = android.view.View.VISIBLE
        }
        
        thread {
            try {
                // Fetch ONLY workers marked as ABSENT today for this city
                val url = URL("${NetworkConfig.BASE_URL}attendance.php?action=absent&city_id=$cityId")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"

                if (conn.responseCode == 200) {
                    val response = conn.inputStream.bufferedReader().use { it.readText() }
                    val jsonArray = JSONArray(response)
                    
                    val newWorkers = mutableListOf<LateWorker>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        newWorkers.add(LateWorker(
                            obj.getString("id"),
                            obj.getString("name"),
                            "09:00:00",
                            false
                        ))
                    }

                    runOnUiThread {
                        workerList.clear()
                        workerList.addAll(newWorkers)
                        adapter.notifyDataSetChanged()
                        binding.progressRefresh.visibility = android.view.View.GONE
                        
                        // Save cache silently in background
                        thread {
                            cityId?.let { WorkerCache.saveLateWorkers(this@LateAttendanceActivity, it, newWorkers) }
                        }
                    }
                } else {
                    runOnUiThread { binding.progressRefresh.visibility = android.view.View.GONE }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressRefresh.visibility = android.view.View.GONE
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun submitLateEntries() {
        val selectedWorkers = workerList.filter { it.isLate }
        if (selectedWorkers.isEmpty()) {
            Toast.makeText(this, "No workers selected", Toast.LENGTH_SHORT).show()
            return
        }

        thread {
            try {
                val url = URL("${NetworkConfig.BASE_URL}attendance.php?action=late")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")

                val jsonArray = JSONArray()
                for (worker in selectedWorkers) {
                    val obj = JSONObject()
                    obj.put("worker_id", worker.id)
                    obj.put("time", worker.time)
                    jsonArray.put(obj)
                }

                val writer = OutputStreamWriter(conn.outputStream)
                writer.write(jsonArray.toString())
                writer.flush()

                val responseCode = conn.responseCode
                val responseBody = if (responseCode in 200..299) {
                    conn.inputStream.bufferedReader().use { it.readText() }
                } else {
                    conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "Unknown Error"
                }

                if (responseCode == 200 || responseCode == 201) {
                    runOnUiThread {
                        Toast.makeText(this, "Late entries saved successfully", Toast.LENGTH_LONG).show()
                        finish()
                    }
                } else {
                    runOnUiThread {
                        // Show detailed error for debugging
                        Toast.makeText(this, "Error: $responseBody", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "Connection Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}

data class LateWorker(val id: String, val name: String, var time: String, var isLate: Boolean)
