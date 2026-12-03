package com.example.wakequest.ui

import android.content.Context
import com.example.wakequest.R
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

/** Firebase 인증 예외를 사용자에게 보여줄 문구로 바꾼다. (WeakPassword는 InvalidCredentials의 하위 클래스라 먼저 검사) */
object AuthErrors {
    fun message(context: Context, e: Exception): String = when (e) {
        is FirebaseAuthUserCollisionException -> context.getString(R.string.msg_email_in_use)
        is FirebaseAuthWeakPasswordException -> context.getString(R.string.msg_weak_password)
        is FirebaseAuthInvalidCredentialsException,
        is FirebaseAuthInvalidUserException -> context.getString(R.string.msg_wrong_credentials)
        is FirebaseNetworkException -> context.getString(R.string.msg_network_error)
        else -> e.localizedMessage ?: context.getString(R.string.msg_auth_failed)
    }
}
