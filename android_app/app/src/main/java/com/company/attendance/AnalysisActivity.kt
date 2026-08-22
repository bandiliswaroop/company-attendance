package com.company.attendance

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.company.attendance.databinding.ActivityAnalysisBinding
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class AnalysisActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAnalysisBinding
    private lateinit var adapter: AnalysisAdapter
    private var analysisList = mutableListOf<AnalysisWorker>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAnalysisBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupHeader()
        setupBottomNavigation()
        setupRecyclerView()
    }

    private var lastSyncTime: Long = 0

    override fun onResume() {
        super.onResume()
        binding.bottomNavigation.selectedItemId = R.id.nav_history
        
        // --- INSTANT LOAD: Load cached analysis data first ---
        val cached = WorkerCache.loadAnalysis(this)
        if (cached.isNotEmpty()) {
            updateUI(cached)
        }
        
        // --- FRESHNESS GATE: Only refresh if data is > 15s old ---
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastSyncTime > 15000) {
            fetchAnalysisData()
        }
    }

    private fun updateUI(data: List<AnalysisWorker>) {
        val total = data.size
        val presentCount = data.count { it.status.lowercase() == "present" }
        val absentCount = data.count { it.status.lowercase() == "absent" }
        val lateCount = data.count { it.status.lowercase() == "late" }

        binding.tvPresentCount.text = presentCount.toString()
        binding.tvAbsentCount.text = absentCount.toString()
        binding.tvLateCount.text = lateCount.toString()
        
        // --- EXECUTIVE SCORE: Efficiency Percentage ---
        if (total > 0) {
            val score = ((presentCount + (lateCount * 0.5)) / total * 100).toInt()
            binding.tvTitleMain.text = "$score% Efficiency"
            binding.tvDateFormatted.text = "Based on $total total workforce records today"
        } else {
            binding.tvTitleMain.text = "No Data"
            binding.tvDateFormatted.text = "Sync pending from cities..."
        }

        analysisList.clear()
        analysisList.addAll(data)
        adapter.notifyDataSetChanged()
    }

    private fun setupHeader() {
        binding.header.tvHeaderTitle.text = "History & Analysis"
        binding.header.btnMenu.setOnClickListener {
            finish()
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.visibility = android.view.View.GONE
    }

    private fun setupRecyclerView() {
        adapter = AnalysisAdapter(analysisList)
        binding.rvAnalysis.layoutManager = LinearLayoutManager(this)
        binding.rvAnalysis.adapter = adapter
    }

    private fun fetchAnalysisData() {
        runOnUiThread { binding.progressRefresh.visibility = android.view.View.VISIBLE }
        thread {
            try {
                // Fetch daily analysis from reports API
                val url = URL("${NetworkConfig.BASE_URL}reports.php?type=analysis")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"

                if (conn.responseCode == 200) {
                    val response = conn.inputStream.bufferedReader().use { it.readText() }
                    val jsonArray = JSONArray(response)
                    
                    val newAnalysis = mutableListOf<AnalysisWorker>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        
                        // Parse joined data from Supabase
                        val workerObj = obj.getJSONObject("workers")
                        val cityObj = obj.getJSONObject("cities")
                        
                        newAnalysis.add(AnalysisWorker(
                            obj.getString("worker_id"),
                            workerObj.getString("name"),
                            workerObj.optString("phone", ""),
                            cityObj.getString("name"),
                            obj.getString("status")
                        ))
                    }

                    runOnUiThread {
                        lastSyncTime = System.currentTimeMillis()
                        updateUI(newAnalysis)
                        binding.progressRefresh.visibility = android.view.View.GONE
                        
                        // Save to device cache in background
                        WorkerCache.saveAnalysis(this@AnalysisActivity, newAnalysis)
                    }
                } else {
                    runOnUiThread { binding.progressRefresh.visibility = android.view.View.GONE }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressRefresh.visibility = android.view.View.GONE
                    Toast.makeText(this, "Error fetching analysis: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
