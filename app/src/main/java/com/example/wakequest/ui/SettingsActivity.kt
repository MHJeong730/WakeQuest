package com.example.wakequest.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.wakequest.MainActivity
import com.example.wakequest.R
import com.example.wakequest.databinding.ActivitySettingsBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        auth = Firebase.auth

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

        binding.rowLogin.setOnClickListener {
            val currentUser = auth.currentUser
            if (currentUser != null) {
                // Log out
                auth.signOut()
                updateLoginUI(null)
            } else {
                // Log in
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
        updateLoginUI(auth.currentUser)
    }

    private fun updateLoginUI(user: com.google.firebase.auth.FirebaseUser?) {
        if (user != null) {
            binding.textLoginStatus.text = "Log Out"
            binding.textUserEmail.text = user.email ?: "Logged in"
        } else {
            binding.textLoginStatus.text = "Login / Sign Up"
            binding.textUserEmail.text = ""
        }
    }
}