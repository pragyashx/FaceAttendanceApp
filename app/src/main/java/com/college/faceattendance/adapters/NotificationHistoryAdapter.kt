package com.college.faceattendance.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.college.faceattendance.R
import com.college.faceattendance.databinding.ItemNotificationBinding
import com.college.faceattendance.repositories.NotificationRepository.NotificationRecord
import java.text.DateFormat

class NotificationHistoryAdapter(
    private val onClick: (NotificationRecord) -> Unit,
    private val onLongClick: (NotificationRecord) -> Boolean
) : ListAdapter<NotificationRecord, NotificationHistoryAdapter.ViewHolder>(DIFF) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(ItemNotificationBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    inner class ViewHolder(private val binding: ItemNotificationBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(record: NotificationRecord) {
            binding.tvNotificationTitle.text = record.title
            binding.tvNotificationBody.text = record.body
            binding.tvNotificationTime.text = DateFormat.getDateTimeInstance().format(record.timestamp.toDate())
            binding.tvUnread.visibility = if (record.read) android.view.View.GONE else android.view.View.VISIBLE
            binding.root.setOnClickListener { onClick(record) }
            binding.root.setOnLongClickListener { onLongClick(record) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<NotificationRecord>() {
            override fun areItemsTheSame(oldItem: NotificationRecord, newItem: NotificationRecord) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: NotificationRecord, newItem: NotificationRecord) = oldItem == newItem
        }
    }
}
