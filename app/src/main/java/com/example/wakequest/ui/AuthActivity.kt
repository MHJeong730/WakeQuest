package com.example.wakequest.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.wakequest.AuthSession
import com.example.wakequest.R
import com.example.wakequest.data.SettingsRepository
import com.example.wakequest.databinding.ActivityAuthBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class AuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthBinding
    private lateinit var auth: FirebaseAuth

    /** 가입 화면에서 돌아오면 이메일을 채우고 로그인하도록 안내한다. */
    private val signUpLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val email = result.data?.getStringExtra(SignUpActivity.EXTRA_EMAIL)
            if (!email.isNullOrEmpty()) binding.inputEmail.setText(email)
            binding.inputPassword.text?.clear()
            Toast.makeText(this, R.string.msg_signup_done_login, Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        binding.btnBack.setOnClickListener { finish() }
        binding.btnLogin.setOnClickListener { attemptLogin() }
        binding.textSignUp.setOnClickListener {
            val intent = Intent(this, SignUpActivity::class.java)
                .putExtra(SignUpActivity.EXTRA_EMAIL, binding.inputEmail.text?.toString()?.trim())
            signUpLauncher.launch(intent)
        }
    }

    private fun attemptLogin() {
        val email = binding.inputEmail.text.toString().trim()
        val password = binding.inputPassword.text.toString().trim()
        if (!validateInput(email, password)) return

        setLoading(true)
        lifecycleScope.launch {
            try {
                auth.signInWithEmailAndPassword(email, password).await()
                AuthSession.onSignedIn(applicationContext)   // 게스트 예약 해제 + 계정 설정 동기화
                Toast.makeText(this@AuthActivity, R.string.msg_login_success, Toast.LENGTH_SHORT).show()
                val isDark = SettingsRepository(this@AuthActivity).isDarkModeEnabled()
                finish()
                ThemeHelper.apply(isDark)   // 계정 설정의 테마로 (뒤에 있는 화면이 다시 그려짐)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                setLoading(false)
                Toast.makeText(this@AuthActivity, AuthErrors.message(this@AuthActivity, e), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun validateInput(email: String, password: String): Boolean {
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, getString(R.string.msg_empty_fields), Toast.LENGTH_SHORT).show()
            return false
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, getString(R.string.msg_invalid_email), Toast.LENGTH_SHORT).show()
            return false
        }
        if (password.length < 6) {
            Toast.makeText(this, getString(R.string.msg_short_password), Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    private fun setLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnLogin.isEnabled = !isLoading
        binding.textSignUp.isEnabled = !isLoading
    }
}
