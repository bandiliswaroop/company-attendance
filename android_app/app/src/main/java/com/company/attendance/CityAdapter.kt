package com.company.attendance

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.company.attendance.databinding.ItemCityBinding

class CityAdapter(
    private val cities: List<City>,
    private val onItemClick: (City) -> Unit,
    private val onToggleStatus: (City) -> Unit
) : RecyclerView.Adapter<CityAdapter.CityViewHolder>() {

    class CityViewHolder(val binding: ItemCityBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CityViewHolder {
        val binding = ItemCityBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CityViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CityViewHolder, position: Int) {
        val city = cities[position]
        holder.binding.tvCityName.text = city.name
        
        // Stats Calculation
        val total = city.workerCount
        val present = city.presentCount
        val percentage = if (total > 0) (present * 100) / total else 0
        
        holder.binding.tvStatsText.text = "$present/$total marked present"
        holder.binding.tvPercentage.text = "$percentage%"
        holder.binding.progressAttendance.progress = percentage
        
        // Status Chip Logic
        val isBlocked = city.assistantStatus == "blocked"
        holder.binding.chipStatus.text = if (isBlocked) "Restricted" else "Active"
        holder.binding.chipStatus.setTextColor(android.graphics.Color.parseColor(
            if (isBlocked) "#BA1A1A" else "#1B6D32"
        ))
        
        holder.binding.tvAssistantName.text = "Operator: ${city.assistantUsername}"

        holder.binding.chipStatus.setOnClickListener {
            onToggleStatus(city)
        }
        
        holder.itemView.setOnClickListener {
            onItemClick(city)
        }
    }

    override fun getItemCount(): Int = cities.size
}
