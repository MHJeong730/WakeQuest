package com.example.wakequest.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.example.wakequest.AlarmPermissions
import com.example.wakequest.R
import com.example.wakequest.databinding.ActivityPermissionSetupBinding
import com.example.wakequest.databinding.ItemPermissionRowBinding

/** 알람·미션에 필요한 권한을 한 화면에서 안내하고 받는다. 처음 실행 때와 설정 화면에서 연다. */
class PermissionSetupActivity : AppCompatActivity() {

    private enum class Item(@StringRes val title: Int, @StringRes val desc: Int, val minSdk: Int) {
        EXACT(R.string.perm_exact_title, R.string.perm_exact_desc, Build.VERSION_CODES.S),
        NOTIFICATIONS(R.string.perm_notif_title, R.string.perm_notif_desc, Build.VERSION_CODES.TIRAMISU),
        FULL_SCREEN(R.string.perm_fsi_title, R.string.perm_fsi_desc, Build.VERSION_CODES.UPSIDE_DOWN_CAKE),
        OVERLAY(R.string.perm_overlay_title, R.string.perm_overlay_desc, Build.VERSION_CODES.O),
        ACTIVITY(R.string.perm_activity_title, R.string.perm_activity_desc, Build.VERSION_CODES.Q)
    }

    private lateinit var binding: ActivityPermissionSetupBinding
    private val rows = mutableListOf<Pair<Item, ItemPermissionRowBinding>>()
    private var pendingPermission: String? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val permission = pendingPermission
        pendingPermission = null
        // "다시 묻지 않음" 상태면 시스템 창이 뜨지 않으므로 앱 설정 화면으로 보낸다.
        if (!granted && permission != null && !shouldShowRequestPermissionRationale(permission)) {
            Toast.makeText(this, R.string.msg_notification_needed, Toast.LENGTH_SHORT).show()
            openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        }
        refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPermissionSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        Item.entries.filter { Build.VERSION.SDK_INT >= it.minSdk }.forEach { item ->
            val row = ItemPermissionRowBinding.inflate(layoutInflater, binding.layoutPermissionRows, true)
            row.textPermTitle.setText(item.title)
            row.textPermDesc.setText(item.desc)
            row.btnPermAllow.setOnClickListener { request(item) }
            rows += item to row
        }

        binding.btnContinue.setOnClickListener {
            markDone(this)
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()   // 설정 화면에서 돌아오면 상태를 다시 읽는다
    }

    private fun refresh() {
        rows.forEach { (item, row) ->
            val ok = isGranted(item)
            row.btnPermAllow.isVisible = !ok
            row.textPermGranted.isVisible = ok
        }
    }

    private fun isGranted(item: Item): Boolean = when (item) {
        Item.EXACT -> AlarmPermissions.exactAlarms(this)
        Item.NOTIFICATIONS -> AlarmPermissions.notifications(this)
        Item.FULL_SCREEN -> AlarmPermissions.fullScreen(this)
        Item.OVERLAY -> AlarmPermissions.overlay(this)
        Item.ACTIVITY -> AlarmPermissions.activityRecognition(this)
    }

    private fun request(item: Item) {
        when (item) {
            Item.EXACT -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                openSettings(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
            }
            Item.NOTIFICATIONS -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                requestRuntime(Manifest.permission.POST_NOTIFICATIONS)
            }
            Item.FULL_SCREEN -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                openSettings(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
            }
            Item.OVERLAY -> openSettings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
            Item.ACTIVITY -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                requestRuntime(Manifest.permission.ACTIVITY_RECOGNITION)
            }
        }
    }

    private fun requestRuntime(permission: String) {
        pendingPermission = permission
        permissionLauncher.launch(permission)
    }

    private fun openSettings(action: String) {
        try {
            startActivity(Intent(action, Uri.parse("package:$packageName")))
        } catch (e: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }
    }

    companion object {
        private const val PREFS = "app_setup"
        private const val KEY_DONE = "permission_setup_done"
        private var shownThisLaunch = false

        /** 처음 실행했거나 꼭 필요한 권한이 빠졌으면 true. 앱을 켤 때마다 최대 한 번만. */
        fun shouldShow(context: Context): Boolean {
            if (shownThisLaunch) return false
            val done = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DONE, false)
            return !done || AlarmPermissions.criticalMissing(context)
        }

        fun open(context: Context) {
            shownThisLaunch = true
            context.startActivity(Intent(context, PermissionSetupActivity::class.java))
        }

        private fun markDone(context: Context) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_DONE, true).apply()
        }
    }
}
