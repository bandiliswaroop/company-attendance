package com.company.attendance

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.company.attendance.databinding.ItemAnalysisWorkerBinding
import com.company.attendance.databinding.ItemWorkerBinding

class AnalysisAdapter(private val workers: List<AnalysisWorker>) : RecyclerView.Adapter<AnalysisAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemAnalysisWorkerBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAnalysisWorkerBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val worker = workers[position]
        holder.binding.tvWorkerName.text = worker.name
        holder.binding.tvCityBadge.text = worker.cityName
        
        // --- PREMIUM CHIP LOGIC ---
        val status = worker.status.lowercase()
        holder.binding.chipStatus.text = status.uppercase()
        
        when (status) {
            "present" -> {
                holder.binding.chipStatus.setChipBackgroundColorResource(android.R.color.transparent)
                holder.binding.chipStatus.setTextColor(android.graphics.Color.parseColor("#1B6D32"))
                holder.binding.chipStatus.setChipStrokeColorResource(android.R.color.transparent)
                holder.binding.btnActionCall.visibility = View.GONE
                holder.binding.chipStatus.visibility = View.VISIBLE
            }
            "late" -> {
                holder.binding.chipStatus.setTextColor(android.graphics.Color.parseColor("#854E00"))
                holder.binding.btnActionCall.visibility = View.VISIBLE
                holder.binding.btnActionCall.setImageResource(android.R.drawable.ic_menu_recent_history)
                holder.binding.btnActionCall.setColorFilter(android.graphics.Color.parseColor("#854E00"))
            }
            "absent" -> {
                holder.binding.chipStatus.setTextColor(android.graphics.Color.parseColor("#BA1A1A"))
                holder.binding.btnActionCall.visibility = View.VISIBLE
                holder.binding.btnActionCall.setImageResource(android.R.drawable.ic_menu_call)
                holder.binding.btnActionCall.setColorFilter(android.graphics.Color.parseColor("#BA1A1A"))
            }
        }

        holder.binding.btnActionCall.setOnClickListener {
            val intent = Intent(Intent.ACTION_DIAL)
            intent.data = Uri.parse("tel:${worker.phone}")
            it.context.startActivity(intent)
        }
    }

    override fun getItemCount() = workers.size
}

data class AnalysisWorker(
    val id: String,
    val name: String,
    val phone: String,
    val cityName: String,
    val status: String
)
