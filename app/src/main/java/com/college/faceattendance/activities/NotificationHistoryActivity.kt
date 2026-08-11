package com.college.faceattendance.activities

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.college.faceattendance.R
import com.college.faceattendance.adapters.NotificationHistoryAdapter
import com.college.faceattendance.databinding.ActivityNotificationHistoryBinding
import com.college.faceattendance.repositories.NotificationRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class NotificationHistoryActivity : AppCompatActivity() {
    private lateinit var binding: ActivityNotificationHistoryBinding
    private lateinit var adapter: NotificationHistoryAdapter
    private val repository by lazy { NotificationRepository(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNotificationHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.notification_history_title)
        adapter = NotificationHistoryAdapter(
            onClick = { record -> markAsRead(record.id) },
            onLongClick = { record -> confirmDelete(record.id) }
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
        loadNotifications()
    }

    private fun loadNotifications() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId == null) {
            finish()
            return
        }
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            val result = repository.getNotificationRecordsForUser(userId)
            binding.progressBar.visibility = View.GONE
            val records = result.getOrNull().orEmpty()
            adapter.submitList(records)
            binding.tvEmpty.visibility = if (records.isEmpty()) View.VISIBLE else View.GONE
            result.exceptionOrNull()?.let {
                AlertDialog.Builder(this@NotificationHistoryActivity)
                    .setMessage(R.string.common_error)
                    .setPositiveButton(R.string.common_retry) { _, _ -> loadNotifications() }
                    .setNegativeButton(R.string.common_cancel, null)
                    .show()
            }
        }
    }

    private fun markAsRead(id: String) {
        lifecycleScope.launch {
            repository.markNotificationAsRead(id)
            loadNotifications()
        }
    }

    private fun confirmDelete(id: String): Boolean {
        AlertDialog.Builder(this)
            .setTitle(R.string.common_delete)
            .setMessage(R.string.notification_delete_confirmation)
            .setPositiveButton(R.string.common_delete) { _, _ ->
                lifecycleScope.launch {
                    repository.deleteNotification(id)
                    loadNotifications()
                }
            }
            .setNegativeButton(R.string.common_cancel, null)
            .show()
        return true
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
