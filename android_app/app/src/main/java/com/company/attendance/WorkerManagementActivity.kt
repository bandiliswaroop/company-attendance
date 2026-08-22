package com.company.attendance

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.company.attendance.databinding.ActivityWorkerManagementBinding
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class WorkerManagementActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWorkerManagementBinding
    private lateinit var adapter: WorkerAdapter
    private var workerList = mutableListOf<Worker>()
    private var cityId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWorkerManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)

        cityId = intent.getStringExtra("city_id")

        setupHeader()
        setupBottomNavigation()
        setupRecyclerView()

        binding.fabAddWorker.setOnClickListener {
            showAddWorkerDialog()
        }
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNavigation.selectedItemId = R.id.nav_workers
        fetchWorkers()
    }

    private fun setupRecyclerView() {
        adapter = WorkerAdapter(workerList, 
            onDelete = { worker -> deleteWorker(worker) },
            onCall = { worker -> callWorker(worker) }
        )
        binding.rvWorkers.layoutManager = LinearLayoutManager(this)
        binding.rvWorkers.adapter = adapter
    }

    private fun callWorker(worker: Worker) {
        if (worker.phone.isNullOrBlank()) {
            Toast.makeText(this, "No phone number available", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_DIAL)
        intent.data = Uri.parse("tel:${worker.phone}")
        startActivity(intent)
    }

    private fun setupHeader() {
        binding.header.tvHeaderTitle.text = "Workers - ${intent.getStringExtra("city_name") ?: "City"}"
        binding.header.btnMenu.setOnClickListener {
            finish() // Use finish to return to the previous screen (Dashboard)
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.visibility = android.view.View.GONE
    }

    private fun fetchWorkers() {
        runOnUiThread { binding.progressRefresh.visibility = android.view.View.VISIBLE }
        thread {
            try {
                val url = URL("${NetworkConfig.BASE_URL}workers.php?city_id=$cityId")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"

                if (conn.responseCode == 200) {
                    val response = conn.inputStream.bufferedReader().use { it.readText() }
                    val jsonArray = JSONArray(response)
                    
                    val newWorkers = mutableListOf<Worker>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        newWorkers.add(Worker(
                            obj.getString("id"),
                            obj.getString("name"),
                            obj.optString("phone", "")
                        ))
                    }

                    runOnUiThread {
                        workerList.clear()
                        workerList.addAll(newWorkers)
                        adapter.notifyDataSetChanged()
                        binding.tvStaffCount.text = "Total: ${newWorkers.size} Staff"
                        binding.progressRefresh.visibility = android.view.View.GONE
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

    private fun showAddWorkerDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_worker, null)
        val etName = dialogView.findViewById<EditText>(R.id.et_worker_name)
        val etPhone = dialogView.findViewById<EditText>(R.id.et_worker_phone)
        val btnSave = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_save_worker)
        val btnClose = dialogView.findViewById<android.widget.ImageView>(R.id.btn_close)

        val dialog = AlertDialog.Builder(this, R.style.Theme_Attendance_Dialog)
            .setView(dialogView)
            .create()

        btnSave.setOnClickListener {
            addWorker(etName.text.toString(), etPhone.text.toString())
            dialog.dismiss()
        }

        btnClose.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun addWorker(name: String, phone: String) {
        if (name.isBlank()) return
        thread {
            try {
                val url = URL("${NetworkConfig.BASE_URL}workers.php")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")

                val body = JSONObject()
                body.put("name", name)
                body.put("phone", phone)
                body.put("city_id", cityId)

                val writer = OutputStreamWriter(conn.outputStream)
                writer.write(body.toString())
                writer.flush()

                if (conn.responseCode == 200) {
                    fetchWorkers()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "Add failed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun deleteWorker(worker: Worker) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_confirm_delete, null)
        val tvTitle = dialogView.findViewById<TextView>(R.id.tv_dialog_title)
        val tvMessage = dialogView.findViewById<TextView>(R.id.tv_dialog_message)
        val btnCancel = dialogView.findViewById<View>(R.id.btn_cancel)
        val btnDelete = dialogView.findViewById<View>(R.id.btn_delete)

        tvTitle.text = "Confirm Deletion"
        tvMessage.text = "Are you sure you want to remove ${worker.name}? This will also delete all of their attendance records permanently."

        val dialog = AlertDialog.Builder(this, R.style.Theme_Attendance_Dialog)
            .setView(dialogView)
            .create()

        btnCancel.setOnClickListener { dialog.dismiss() }
        btnDelete.setOnClickListener {
            performDelete(worker)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun performDelete(worker: Worker) {
        thread {
            try {
                val url = URL("${NetworkConfig.BASE_URL}workers.php?id=${worker.id}")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "DELETE"

                if (conn.responseCode == 200) {
                    fetchWorkers()
                } else {
                    runOnUiThread {
                        Toast.makeText(this, "Server rejected deletion", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "Connect failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

data class Worker(val id: String, val name: String, val phone: String?)
