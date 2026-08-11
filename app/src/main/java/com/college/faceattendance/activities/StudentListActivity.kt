package com.college.faceattendance.activities

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.college.faceattendance.adapters.StudentListAdapter
import com.college.faceattendance.databinding.ActivityStudentListBinding
import com.college.faceattendance.repositories.StudentRepository
import kotlinx.coroutines.launch
import timber.log.Timber

class StudentListActivity : AppCompatActivity() {
    private lateinit var binding: ActivityStudentListBinding
    private lateinit var adapter: StudentListAdapter
    private val repository by lazy { StudentRepository(this) }
    private var allStudents = emptyList<com.college.faceattendance.models.Student>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudentListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
        setupSearch()
        setupFab()
        loadData()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupRecyclerView() {
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = StudentListAdapter(
            onItemClick = { student ->
                Toast.makeText(this, student.fullName, Toast.LENGTH_SHORT).show()
            },
            onMenuClick = { student, _ ->
                Toast.makeText(this, "Selected ${student.fullName}", Toast.LENGTH_SHORT).show()
            }
        )
        binding.recyclerView.adapter = adapter
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterStudents(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupFab() {
        binding.fabAddStudent.setOnClickListener {
            startActivity(Intent(this, RegisterStudentActivity::class.java))
        }
    }

    private fun loadData() {
        binding.progressBar.visibility = android.view.View.VISIBLE
        lifecycleScope.launch {
            val result = repository.getAllStudents()
            binding.progressBar.visibility = android.view.View.GONE
            allStudents = result.getOrNull().orEmpty()
            adapter.submitList(allStudents)
            binding.emptyState.visibility = if (allStudents.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
            result.exceptionOrNull()?.let {
                Toast.makeText(this@StudentListActivity, "Showing cached students", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun filterStudents(query: String) {
        adapter.filter(query, allStudents)
        binding.emptyState.visibility = if (adapter.itemCount == 0) android.view.View.VISIBLE else android.view.View.GONE
    }
}
