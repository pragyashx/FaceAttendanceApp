package com.college.faceattendance.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.college.faceattendance.R
import com.college.faceattendance.models.Attendance
import java.text.SimpleDateFormat
import java.util.*

/**
 * Adapter for displaying attendance history
 */
class AttendanceHistoryAdapter(
    private val onItemClick: (Attendance) -> Unit
) : ListAdapter<Attendance, AttendanceHistoryAdapter.AttendanceViewHolder>(AttendanceDiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AttendanceViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_attendance_history, parent, false)
        return AttendanceViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: AttendanceViewHolder, position: Int) {
        val attendance = getItem(position)
        holder.bind(attendance)
    }
    
    inner class AttendanceViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val dateText: TextView = itemView.findViewById(R.id.tvDateTime)
        private val subjectText: TextView = itemView.findViewById(R.id.tvSubject)
        private val statusText: TextView = itemView.findViewById(R.id.tvStatus)
        
        fun bind(attendance: Attendance) {
            // Format date
            val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            val dateString = dateFormat.format(attendance.date.toDate())
            dateText.text = dateString
            
            dateText.text = "$dateString | ${attendance.time}"
            
            // Set subject
            subjectText.text = attendance.subject
            
            // Set status with color
            when (attendance.status) {
                Attendance.STATUS_PRESENT -> {
                    statusText.text = "Present"
                    statusText.setTextColor(itemView.context.getColor(R.color.green))
                }
                Attendance.STATUS_ABSENT -> {
                    statusText.text = "Absent"
                    statusText.setTextColor(itemView.context.getColor(R.color.red))
                }
                Attendance.STATUS_LATE -> {
                    statusText.text = "Late"
                    statusText.setTextColor(itemView.context.getColor(R.color.orange))
                }
                else -> {
                    statusText.text = attendance.status
                    statusText.setTextColor(itemView.context.getColor(R.color.text_secondary))
                }
            }
            
            // Click listener
            itemView.setOnClickListener {
                onItemClick(attendance)
            }
        }
    }
    
    /**
     * DiffUtil callback for efficient list updates
     */
    class AttendanceDiffCallback : DiffUtil.ItemCallback<Attendance>() {
        override fun areItemsTheSame(oldItem: Attendance, newItem: Attendance): Boolean {
            return oldItem.attendanceId == newItem.attendanceId
        }
        
        override fun areContentsTheSame(oldItem: Attendance, newItem: Attendance): Boolean {
            return oldItem == newItem
        }
    }
    
    /**
     * Filter by subject
     */
    fun filterBySubject(subject: String, allRecords: List<Attendance>) {
        val filteredList = if (subject.isEmpty() || subject == "All Subjects") {
            allRecords
        } else {
            allRecords.filter { it.subject == subject }
        }
        submitList(filteredList)
    }
    
    /**
     * Filter by month
     */
    fun filterByMonth(month: Int, year: Int, allRecords: List<Attendance>) {
        if (month == -1) {
            submitList(allRecords)
            return
        }
        
        val filteredList = allRecords.filter { attendance ->
            val calendar = Calendar.getInstance()
            calendar.time = attendance.date.toDate()
            calendar.get(Calendar.MONTH) == month && calendar.get(Calendar.YEAR) == year
        }
        submitList(filteredList)
    }
}
