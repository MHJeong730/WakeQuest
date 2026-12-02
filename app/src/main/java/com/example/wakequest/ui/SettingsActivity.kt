package com.example.wakequest.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.wakequest.MainActivity
import com.example.wakequest.R
import com.example.wakequest.databinding.ActivitySettingsBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Setup Dark Mode Switch
        val sharedPref = getSharedPreferences("wakequest_prefs", Context.MODE_PRIVATE)
        val isDarkModeOn = sharedPref.getBoolean("DARK_MODE", false)
        binding.switchDarkMode.isChecked = isDarkModeOn
        
        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            sharedPref.edit().putBoolean("DARK_MODE", isChecked).apply()
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }
        }

        binding.rowAccount.setOnClickListener {
            val user = FirebaseAuth.getInstance().currentUser
            if (user != null) {
                // Log Out
                FirebaseAuth.getInstance().signOut()
                Toast.makeText(this, getString(R.string.msg_logout_success), Toast.LENGTH_SHORT).show()
                updateAccountUI(null)
            } else {
                // Open Login/Signup
                startActivity(Intent(this, AuthActivity::class.java))
            }
        }

        binding.bottomNavigation.selectedItemId = R.id.nav_settings
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_alarms -> {
                    startActivity(Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    })
                    finish()
                    true
                }
                R.id.nav_stats -> {
                    startActivity(Intent(this, StatsActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    })
                    finish()
                    true
                }
                R.id.nav_settings -> true
                else -> false
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateAccountUI(FirebaseAuth.getInstance().currentUser)
    }

    private fun updateAccountUI(user: FirebaseUser?) {
        if (user != null) {
            binding.textAccountAction.setText(R.string.action_logout)
            binding.textUserEmail.text = user.email ?: ""
        } else {
            binding.textAccountAction.setText(R.string.action_login_signup)
            binding.textUserEmail.text = ""
        }
    }
}