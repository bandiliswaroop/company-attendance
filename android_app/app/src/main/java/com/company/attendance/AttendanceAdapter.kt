package com.company.attendance

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.company.attendance.databinding.ItemAttendanceWorkerBinding
import kotlin.math.absoluteValue

class AttendanceAdapter(
    private val workers: List<AttendanceWorker>
) : RecyclerView.Adapter<AttendanceAdapter.AttendanceViewHolder>() {

    class AttendanceViewHolder(val binding: ItemAttendanceWorkerBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AttendanceViewHolder {
        val binding = ItemAttendanceWorkerBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AttendanceViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AttendanceViewHolder, position: Int) {
        val worker = workers[position]
        holder.binding.tvWorkerName.text = worker.name

        // Initials Logic
        val initials = worker.name.split(" ")
            .filter { it.isNotEmpty() }
            .take(2)
            .map { it[0].uppercase() }
            .joinToString("")
        holder.binding.tvInitials.text = initials

        // Dynamic Avatar Color
        val colors = listOf("#D3E3FD", "#D4E8E9", "#FDE0D3", "#E2D5F2", "#E2E2E6")
        val colorHex = colors[worker.name.hashCode().absoluteValue % colors.size]
        holder.binding.vAvatarBg.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor(colorHex))

        // Set initial state
        holder.binding.toggleGroupAttendance.check(
            if (worker.status == "present") R.id.btn_present else R.id.btn_absent
        )

        holder.binding.toggleGroupAttendance.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                worker.status = if (checkedId == R.id.btn_present) "present" else "absent"
            }
        }
    }

    override fun getItemCount(): Int = workers.size
}
