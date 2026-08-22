package com.company.attendance

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.company.attendance.databinding.ItemAssistantBinding
import kotlin.math.absoluteValue

class AssistantAdapter(
    private val assistants: List<Assistant>,
    private val onEdit: (Assistant) -> Unit,
    private val onDelete: (Assistant) -> Unit
) : RecyclerView.Adapter<AssistantAdapter.AssistantViewHolder>() {

    class AssistantViewHolder(val binding: ItemAssistantBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AssistantViewHolder {
        val binding = ItemAssistantBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AssistantViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AssistantViewHolder, position: Int) {
        val assistant = assistants[position]
        holder.binding.tvCityName.text = assistant.cityName
        holder.binding.tvAssistantUsername.text = "User: ${assistant.username}"
        
        // Initials (City initial)
        holder.binding.tvInitials.text = assistant.cityName.take(1).uppercase()
        
        // Dynamic Avatar Color
        val colors = listOf("#D3E3FD", "#D4E8E9", "#FDE0D3", "#E2D5F2", "#E2E2E6")
        val colorHex = colors[assistant.cityId.hashCode().absoluteValue % colors.size]
        holder.binding.vAvatarBg.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor(colorHex))
        
        // Status indicator
        val statusColor = if (assistant.status == "active") "#4CAF50" else "#F44336"
        holder.binding.vStatusIndicator.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor(statusColor))

        holder.binding.btnEditAsst.setOnClickListener { onEdit(assistant) }
        holder.binding.btnDeleteAsst.setOnClickListener { onDelete(assistant) }
    }

    override fun getItemCount(): Int = assistants.size
}
