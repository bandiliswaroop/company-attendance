package com.company.attendance

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.company.attendance.databinding.ItemWorkerBinding
import kotlin.math.absoluteValue

class WorkerAdapter(
    private val workers: List<Worker>,
    private val onDelete: (Worker) -> Unit,
    private val onCall: (Worker) -> Unit
) : RecyclerView.Adapter<WorkerAdapter.WorkerViewHolder>() {

    class WorkerViewHolder(val binding: ItemWorkerBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WorkerViewHolder {
        val binding = ItemWorkerBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return WorkerViewHolder(binding)
    }

    override fun onBindViewHolder(holder: WorkerViewHolder, position: Int) {
        val worker = workers[position]
        holder.binding.tvWorkerName.text = worker.name
        holder.binding.tvWorkerPhone.text = worker.phone ?: "No phone"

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

        holder.binding.btnDeleteWorker.setOnClickListener {
            onDelete(worker)
        }

        holder.binding.btnCallWorker.setOnClickListener {
            onCall(worker)
        }
    }

    override fun getItemCount(): Int = workers.size
}
