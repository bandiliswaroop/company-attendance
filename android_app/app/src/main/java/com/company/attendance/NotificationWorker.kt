package com.company.attendance

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

class NotificationWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        return try {
            val url = URL("${NetworkConfig.BASE_URL}notifications.php")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"

            if (conn.responseCode == 200) {
                val response = conn.inputStream.bufferedReader().use { it.readText() }
                val jsonArray = JSONArray(response)

                if (jsonArray.length() > 0) {
                    val sharedPref = applicationContext.getSharedPreferences("Notifications", Context.MODE_PRIVATE)
                    val lastNotifiedId = sharedPref.getString("last_notified_id", "")

                    // Loop through new messages
                    var newFound = 0
                    for (i in 0 until jsonArray.length()) {
                        val notification = jsonArray.getJSONObject(i)
                        val currentId = notification.getString("id")
                        val message = notification.getString("message")

                        // Stop if we hit an alert we've already shown
                        if (currentId == lastNotifiedId) break

                        // Limit individual buzzes to the latest 5 to avoid "Notification Spam" 
                        // but ensure the ID tracking catches up.
                        if (newFound < 5) {
                            NotificationHelper.showNotification(
                                applicationContext,
                                currentId.hashCode(),
                                "Workforce Alert",
                                message
                            )
                            newFound++
                        }
                    }

                    // Update the tracker to the very top (newest) item
                    val newestId = jsonArray.getJSONObject(0).getString("id")
                    sharedPref.edit().putString("last_notified_id", newestId).apply()
                }
            }
            Result.success()
        } catch (e: Exception) {
            // Rethrow or return failure for retry if it's a temporary network issue
            Result.retry()
        }
    }
}
