package com.example.wakequest.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.wakequest.AppScope
import com.example.wakequest.R
import com.example.wakequest.databinding.ActivitySignupBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/** 회원가입 화면: 닉네임·이메일·비밀번호 입력 → 가입 → 로그아웃 → 로그인 화면으로 돌아간다. */
class SignUpActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignupBinding
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        intent.getStringExtra(EXTRA_EMAIL)?.let { binding.inputEmail.setText(it) }

        binding.btnBack.setOnClickListener { finish() }
        binding.textLogin.setOnClickListener { finish() }
        binding.btnSignUp.setOnClickListener { attemptSignUp() }
    }

    private fun attemptSignUp() {
        val nickname = binding.inputNickname.text?.toString()?.trim().orEmpty()
        val email = binding.inputEmail.text?.toString()?.trim().orEmpty()
        val password = binding.inputPassword.text?.toString()?.trim().orEmpty()
        val confirm = binding.inputPasswordConfirm.text?.toString()?.trim().orEmpty()

        val error = validate(nickname, email, password, confirm)
        if (error != null) {
            Toast.makeText(this, error, Toast.LENGTH_SHORT).show()
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            try {
                val user = auth.createUserWithEmailAndPassword(email, password).await().user
                    ?: throw IllegalStateException("User was not created")
                user.updateProfile(
                    UserProfileChangeRequest.Builder().setDisplayName(nickname).build()
                ).await()
                saveProfile(user.uid, nickname, email)
                auth.signOut()   // 가입 직후 자동 로그인 상태를 풀고, 로그인 화면에서 다시 로그인하게 한다.
                setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_EMAIL, email))
                finish()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                setLoading(false)
                Toast.makeText(this@SignUpActivity, AuthErrors.message(this@SignUpActivity, e), Toast.LENGTH_LONG).show()
            }
        }
    }

    /** users/{uid}/profile/main 에 닉네임과 가입 시각을 저장한다 (실패해도 가입은 유지). */
    private suspend fun saveProfile(uid: String, nickname: String, email: String) {
        try {
            withTimeoutOrNull(AppScope.CLOUD_TIMEOUT_MS) {
                FirebaseFirestore.getInstance()
                    .collection("users").document(uid)
                    .collection("profile").document("main")
                    .set(
                        mapOf(
                            "displayName" to nickname,
                            "email" to email,
                            "createdAt" to System.currentTimeMillis()
                        )
                    )
                    .await()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Profile save failed: ${e.message}", e)
        }
    }

    @StringRes
    private fun validate(nickname: String, email: String, password: String, confirm: String): Int? = when {
        nickname.isEmpty() -> R.string.msg_empty_nickname
        email.isEmpty() || password.isEmpty() -> R.string.msg_empty_fields
        !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> R.string.msg_invalid_email
        password.length < 6 -> R.string.msg_short_password
        password != confirm -> R.string.msg_password_mismatch
        else -> null
    }

    private fun setLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnSignUp.isEnabled = !isLoading
        binding.textLogin.isEnabled = !isLoading
    }

    companion object {
        private const val TAG = "SignUpActivity"
        const val EXTRA_EMAIL = "EXTRA_EMAIL"
    }
}
