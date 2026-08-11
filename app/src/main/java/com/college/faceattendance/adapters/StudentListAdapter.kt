package com.college.faceattendance.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.college.faceattendance.R
import com.college.faceattendance.models.Student

/**
 * Adapter for displaying list of students
 */
class StudentListAdapter(
    private val onItemClick: (Student) -> Unit,
    private val onMenuClick: (Student, View) -> Unit
) : ListAdapter<Student, StudentListAdapter.StudentViewHolder>(StudentDiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StudentViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_student, parent, false)
        return StudentViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: StudentViewHolder, position: Int) {
        val student = getItem(position)
        holder.bind(student)
    }
    
    inner class StudentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val profileImage: ImageView = itemView.findViewById(R.id.ivStudentPhoto)
        private val nameText: TextView = itemView.findViewById(R.id.tvStudentName)
        private val enrollmentText: TextView = itemView.findViewById(R.id.tvEnrollment)
        private val courseText: TextView = itemView.findViewById(R.id.tvCourse)
        private val attendanceText: TextView = itemView.findViewById(R.id.tvAttendance)
        private val menuButton: ImageView = itemView.findViewById(R.id.ivMenu)
        
        fun bind(student: Student) {
            // Set student details
            nameText.text = student.fullName
            enrollmentText.text = student.enrollmentNumber
            courseText.text = "${student.course} - ${student.semester}"
            attendanceText.text = String.format("Attendance: %.1f%%", student.attendancePercentage)
            
            // Load profile image
            if (student.profileImageUrl.isNotEmpty()) {
                Glide.with(itemView.context)
                    .load(student.profileImageUrl)
                    .placeholder(R.drawable.ic_profile)
                    .error(R.drawable.ic_profile)
                    .circleCrop()
                    .into(profileImage)
            } else {
                profileImage.setImageResource(R.drawable.ic_profile)
            }
            
            // Set attendance text color based on percentage
            val textColor = when {
                student.attendancePercentage >= 75.0 -> itemView.context.getColor(R.color.green)
                student.attendancePercentage >= 60.0 -> itemView.context.getColor(R.color.orange)
                else -> itemView.context.getColor(R.color.red)
            }
            attendanceText.setTextColor(textColor)
            
            // Click listeners
            itemView.setOnClickListener {
                onItemClick(student)
            }
            
            menuButton.setOnClickListener {
                onMenuClick(student, it)
            }
        }
    }
    
    /**
     * DiffUtil callback for efficient list updates
     */
    class StudentDiffCallback : DiffUtil.ItemCallback<Student>() {
        override fun areItemsTheSame(oldItem: Student, newItem: Student): Boolean {
            return oldItem.studentId == newItem.studentId
        }
        
        override fun areContentsTheSame(oldItem: Student, newItem: Student): Boolean {
            return oldItem == newItem
        }
    }
    
    /**
     * Filter students by query
     */
    fun filter(query: String, allStudents: List<Student>) {
        val filteredList = if (query.isEmpty()) {
            allStudents
        } else {
            allStudents.filter { student ->
                student.fullName.contains(query, ignoreCase = true) ||
                student.enrollmentNumber.contains(query, ignoreCase = true)
            }
        }
        submitList(filteredList)
    }
}
