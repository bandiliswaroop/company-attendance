package com.company.attendance

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.company.attendance.databinding.ActivityAttendanceBinding
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class AttendanceActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAttendanceBinding
    private lateinit var adapter: AttendanceAdapter
    private var workerList = mutableListOf<AttendanceWorker>()
    private var cityId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAttendanceBinding.inflate(layoutInflater)
        setContentView(binding.root)

        cityId = intent.getStringExtra("city_id")
        setupHeader()
        setupRecyclerView()

        // --- INSTANT LOAD: Load from cache first ---
        cityId?.let { id ->
            val cachedWorkers = WorkerCache.loadWorkers(this, id)
            if (cachedWorkers.isNotEmpty()) {
                workerList.clear()
                workerList.addAll(cachedWorkers)
                adapter.notifyDataSetChanged()
            }
        }

        fetchWorkers()

        binding.btnSubmitAttendance.setOnClickListener {
            submitAttendance()
        }

        binding.btnEditAttendance.setOnClickListener {
            unlockSubmission()
        }

        checkShiftWindow()
    }

    private fun unlockSubmission() {
        binding.btnSubmitAttendance.isEnabled = true
        binding.btnSubmitAttendance.alpha = 1.0f
        binding.btnSubmitAttendance.text = "Finalize Attendance"
        binding.btnEditAttendance.visibility = android.view.View.GONE
        Toast.makeText(this, "Editing Mode Enabled", Toast.LENGTH_SHORT).show()
    }

    private fun checkShiftWindow() {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        // Morning: 8-11, Afternoon/Evening: 13-23
        val isOpen = (hour in 8..10) || (hour in 13..22)
        
        if (!isOpen) {
            binding.btnSubmitAttendance.isEnabled = false
            binding.btnSubmitAttendance.alpha = 0.5f
            binding.btnSubmitAttendance.text = "Attendance Closed"
            Toast.makeText(this, "Attendance Marking is only allowed 8am-11am & 1pm-11pm", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupHeader() {
        binding.header.tvHeaderTitle.text = "Executive Core"
        binding.header.btnMenu.setOnClickListener {
            onBackPressed()
        }
    }

    private fun setupRecyclerView() {
        adapter = AttendanceAdapter(workerList)
        binding.rvAttendance.layoutManager = LinearLayoutManager(this)
        binding.rvAttendance.adapter = adapter
    }

    private fun fetchWorkers() {
        thread {
            try {
                // High-Performance Master Sync: Fetch all workers + today's status
                val url = URL("${NetworkConfig.BASE_URL}attendance.php?action=status&city_id=$cityId")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"

                if (conn.responseCode == 200) {
                    val response = conn.inputStream.bufferedReader().use { it.readText() }
                    val jsonArray = JSONArray(response)
                    
                    val newWorkers = mutableListOf<AttendanceWorker>()
                    var anySubmitted = false

                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val status = obj.optString("today_status", "present")
                        
                        // Use a fallback to "present" if null, but track if we found ANY non-null status
                        val isMarked = !obj.isNull("today_status")
                        if (isMarked) anySubmitted = true

                        newWorkers.add(AttendanceWorker(
                            obj.getString("id"),
                            obj.getString("name"),
                            if (isMarked) status else "present"
                        ))
                    }

                    runOnUiThread {
                        workerList.clear()
                        workerList.addAll(newWorkers)
                        adapter.notifyDataSetChanged()
                        
                        if (anySubmitted) {
                            lockSubmission()
                        }

                        // Update cache for next time
                        cityId?.let { WorkerCache.saveWorkers(this@AttendanceActivity, it, newWorkers) }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "Error Syncing: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun lockSubmission() {
        binding.btnSubmitAttendance.isEnabled = false
        binding.btnSubmitAttendance.alpha = 0.6f
        binding.btnSubmitAttendance.text = "Attendance Synced"
        binding.btnEditAttendance.visibility = android.view.View.VISIBLE
    }

    private fun submitAttendance() {
        // Show loading and disable button
        binding.llLoading.visibility = android.view.View.VISIBLE
        binding.btnSubmitAttendance.isEnabled = false

        thread {
            try {
                val url = URL("${NetworkConfig.BASE_URL}attendance.php?action=bulk")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")

                val body = JSONArray()
                for (worker in workerList) {
                    val obj = JSONObject()
                    obj.put("worker_id", worker.id)
                    obj.put("city_id", cityId)
                    obj.put("status", worker.status)
                    body.put(obj)
                }

                val writer = OutputStreamWriter(conn.outputStream)
                writer.write(body.toString())
                writer.flush()

                if (conn.responseCode == 200 || conn.responseCode == 201) {
                    runOnUiThread {
                        binding.llLoading.visibility = android.view.View.GONE
                        Toast.makeText(this, "Attendance Submitted Successfully", Toast.LENGTH_LONG).show()
                        finish()
                    }
                } else {
                    val errorResponse = conn.errorStream?.bufferedReader()?.readText() ?: "Unknown error"
                    runOnUiThread {
                        binding.llLoading.visibility = android.view.View.GONE
                        binding.btnSubmitAttendance.isEnabled = true
                        Toast.makeText(this, "Error: $errorResponse", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.llLoading.visibility = android.view.View.GONE
                    binding.btnSubmitAttendance.isEnabled = true
                    Toast.makeText(this, "Submission Failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}

data class AttendanceWorker(val id: String, val name: String, var status: String)
