package com.company.attendance

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.company.attendance.databinding.ItemLateWorkerBinding
import kotlin.math.absoluteValue

class LateWorkerAdapter(
    private val workers: List<LateWorker>,
    private val onTimeClick: (LateWorker) -> Unit
) : RecyclerView.Adapter<LateWorkerAdapter.LateWorkerViewHolder>() {

    class LateWorkerViewHolder(val binding: ItemLateWorkerBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LateWorkerViewHolder {
        val binding = ItemLateWorkerBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return LateWorkerViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LateWorkerViewHolder, position: Int) {
        val worker = workers[position]
        holder.binding.tvWorkerName.text = worker.name
        holder.binding.tvWorkerRole.text = "Staff Member" // Default role
        
        // Initials Logic
        val initials = worker.name.split(" ")
            .filter { it.isNotEmpty() }
            .take(2)
            .map { it[0].uppercase() }
            .joinToString("")
        holder.binding.tvInitials.text = initials

        // Dynamic Avatar Color
        val colors = listOf("#D3E3FD", "#D4E8E9", "#FDE0D3", "#E2D5F2", "#E2E2E6")
        val colorHex = colors[worker.id.hashCode().absoluteValue % colors.size]
        holder.binding.vAvatarBg.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor(colorHex))

        holder.binding.cbLateStatus.isChecked = worker.isLate
        holder.binding.cbLateStatus.setOnCheckedChangeListener { _, isChecked ->
            worker.isLate = isChecked
        }
    }

    override fun getItemCount(): Int = workers.size
}
