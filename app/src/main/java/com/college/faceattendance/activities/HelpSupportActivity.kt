package com.college.faceattendance.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import android.widget.Toast
import com.college.faceattendance.R
import com.college.faceattendance.databinding.ActivityHelpSupportBinding

class HelpSupportActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHelpSupportBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHelpSupportBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.profile_help_support)

        listOf(
            binding.faqQuestion1 to binding.faqAnswer1,
            binding.faqQuestion2 to binding.faqAnswer2,
            binding.faqQuestion3 to binding.faqAnswer3
        ).forEach { (question, answer) ->
            question.setOnClickListener {
                answer.visibility = if (answer.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            }
        }
        binding.btnContactEmail.setOnClickListener {
            openIntent(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support@faceattendance.com")))
        }
        binding.btnContactPhone.setOnClickListener {
            openIntent(Intent(Intent.ACTION_DIAL, Uri.parse("tel:+10000000000")))
        }
    }

    private fun openIntent(intent: Intent) {
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
        } else {
            Toast.makeText(this, R.string.common_no_handler, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
