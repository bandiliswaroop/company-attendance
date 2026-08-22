package com.company.attendance

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.concurrent.thread

object WorkerCache {
    private const val CACHE_PREFIX = "workers_cache_"

    fun saveWorkers(context: Context, cityId: String, workers: List<AttendanceWorker>) {
        thread {
            try {
                val jsonArray = JSONArray()
                for (worker in workers) {
                    val obj = JSONObject()
                    obj.put("id", worker.id)
                    obj.put("name", worker.name)
                    obj.put("status", worker.status)
                    jsonArray.put(obj)
                }
                val file = File(context.cacheDir, "$CACHE_PREFIX$cityId.json")
                file.writeText(jsonArray.toString())
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun loadWorkers(context: Context, cityId: String): List<AttendanceWorker> {
        val workers = mutableListOf<AttendanceWorker>()
        try {
            val file = File(context.cacheDir, "$CACHE_PREFIX$cityId.json")
            if (file.exists()) {
                val content = file.readText()
                val jsonArray = JSONArray(content)
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    workers.add(AttendanceWorker(
                        obj.getString("id"),
                        obj.getString("name"),
                        obj.optString("status", "present")
                    ))
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return workers
    }

    fun saveLateWorkers(context: Context, cityId: String, workers: List<LateWorker>) {
        thread {
            try {
                val jsonArray = JSONArray()
                for (worker in workers) {
                    val obj = JSONObject()
                    obj.put("id", worker.id)
                    obj.put("name", worker.name)
                    jsonArray.put(obj)
                }
                val file = File(context.cacheDir, "${CACHE_PREFIX}late_$cityId.json")
                file.writeText(jsonArray.toString())
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun loadLateWorkers(context: Context, cityId: String): List<LateWorker> {
        val workers = mutableListOf<LateWorker>()
        try {
            val file = File(context.cacheDir, "${CACHE_PREFIX}late_$cityId.json")
            if (file.exists()) {
                val content = file.readText()
                val jsonArray = JSONArray(content)
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    workers.add(LateWorker(
                        obj.getString("id"),
                        obj.getString("name"),
                        "09:00:00",
                        false
                    ))
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return workers
    }

    fun saveCities(context: Context, cities: List<City>) {
        thread {
            try {
                val jsonArray = JSONArray()
                for (city in cities) {
                    val obj = JSONObject()
                    obj.put("id", city.id)
                    obj.put("name", city.name)
                    obj.put("workerCount", city.workerCount)
                    obj.put("presentCount", city.presentCount)
                    obj.put("isSynced", city.isSynced)
                    obj.put("assistantId", city.assistantId)
                    obj.put("assistantName", city.assistantUsername)
                    obj.put("assistantStatus", city.assistantStatus)
                    jsonArray.put(obj)
                }
                val file = File(context.cacheDir, "cities_cache.json")
                file.writeText(jsonArray.toString())
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun loadCities(context: Context): List<City> {
        val cities = mutableListOf<City>()
        try {
            val file = File(context.cacheDir, "cities_cache.json")
            if (file.exists()) {
                val content = file.readText()
                val jsonArray = JSONArray(content)
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    cities.add(City(
                        obj.getString("id"),
                        obj.getString("name"),
                        obj.getInt("workerCount"),
                        obj.optInt("presentCount", 0),
                        obj.optBoolean("isSynced", false),
                        obj.getString("assistantId"),
                        obj.getString("assistantName"),
                        obj.getString("assistantStatus")
                    ))
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return cities
    }

    fun clearAll(context: Context) {
        thread {
            try {
                // Clear SharedPreferences
                val prefs = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
                prefs.edit().clear().apply()
                
                // Clear file-based caches
                val cacheFiles = listOf(
                    "workers_cache.json",
                    "late_workers_cache.json",
                    "cities_cache.json",
                    "assistants_cache.json"
                )
                cacheFiles.forEach { filename ->
                    val file = File(context.cacheDir, filename)
                    if (file.exists()) file.delete()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun saveAssistants(context: Context, assistants: List<Assistant>) {
        thread {
            try {
                val arr = JSONArray()
                assistants.forEach { assistant ->
                    val obj = JSONObject()
                    obj.put("id", assistant.id)
                    obj.put("username", assistant.username)
                    obj.put("cityName", assistant.cityName)
                    obj.put("cityId", assistant.cityId)
                    obj.put("status", assistant.status)
                    arr.put(obj)
                }
                val file = File(context.cacheDir, "assistants_cache.json")
                file.writeText(arr.toString())
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun loadAssistants(context: Context): List<Assistant> {
        val assistants = mutableListOf<Assistant>()
        try {
            val file = File(context.cacheDir, "assistants_cache.json")
            if (!file.exists()) return emptyList()
            
            val arr = JSONArray(file.readText())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                assistants.add(Assistant(
                    id = obj.getString("id"),
                    username = obj.getString("username"),
                    cityName = obj.getString("cityName"),
                    cityId = obj.getString("cityId"),
                    status = obj.getString("status")
                ))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return assistants
    }
    fun saveAnalysis(context: Context, data: List<AnalysisWorker>) {
        thread {
            try {
                val arr = JSONArray()
                data.forEach { w ->
                    val obj = JSONObject()
                    obj.put("id", w.id)
                    obj.put("name", w.name)
                    obj.put("phone", w.phone)
                    obj.put("cityName", w.cityName)
                    obj.put("status", w.status)
                    arr.put(obj)
                }
                val file = File(context.cacheDir, "analysis_cache.json")
                file.writeText(arr.toString())
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun loadAnalysis(context: Context): List<AnalysisWorker> {
        val analysis = mutableListOf<AnalysisWorker>()
        try {
            val file = File(context.cacheDir, "analysis_cache.json")
            if (!file.exists()) return emptyList()
            val arr = JSONArray(file.readText())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                analysis.add(AnalysisWorker(
                    obj.getString("id"),
                    obj.getString("name"),
                    obj.getString("phone"),
                    obj.getString("cityName"),
                    obj.getString("status")
                ))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return analysis
    }
}
