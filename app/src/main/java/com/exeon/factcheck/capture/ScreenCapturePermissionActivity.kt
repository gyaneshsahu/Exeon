package com.exeon.factcheck.capture

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.exeon.factcheck.R
import com.exeon.factcheck.permissions.PermissionManager
import com.exeon.factcheck.service.VerificationModeService

class ScreenCapturePermissionActivity : ComponentActivity() {
    private var hasLaunchedPermission = false

    private val screenCaptureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            VerificationModeService.captureScreen(
                context = this,
                resultCode = result.resultCode,
                resultData = result.data!!
            )
        } else {
            VerificationModeService.reportCaptureError(this)
        }
        finish()
        overridePendingTransition(0, 0)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        overridePendingTransition(0, 0)

        if (savedInstanceState != null) {
            hasLaunchedPermission = savedInstanceState.getBoolean(KEY_LAUNCHED_PERMISSION)
        }

        if (!hasLaunchedPermission) {
            maybeExplainThenLaunchPermission()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(KEY_LAUNCHED_PERMISSION, hasLaunchedPermission)
        super.onSaveInstanceState(outState)
    }

    private fun maybeExplainThenLaunchPermission() {
        if (hasSeenScreenCaptureExplanation()) {
            launchPermission()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Screen capture permission")
            .setMessage(getString(R.string.screen_capture_privacy_note))
            .setPositiveButton("Continue") { _, _ ->
                markScreenCaptureExplanationSeen()
                launchPermission()
            }
            .setNegativeButton("Cancel") { _, _ ->
                VerificationModeService.reportCaptureError(this)
                finish()
                overridePendingTransition(0, 0)
            }
            .setOnCancelListener {
                VerificationModeService.reportCaptureError(this)
                finish()
                overridePendingTransition(0, 0)
            }
            .show()
    }

    private fun launchPermission() {
        hasLaunchedPermission = true
        screenCaptureLauncher.launch(PermissionManager.screenCaptureIntent(this))
    }

    private fun hasSeenScreenCaptureExplanation(): Boolean {
        return getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SCREEN_CAPTURE_EXPLAINED, false)
    }

    private fun markScreenCaptureExplanationSeen() {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SCREEN_CAPTURE_EXPLAINED, true)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "exeon_prefs"
        private const val KEY_SCREEN_CAPTURE_EXPLAINED = "screen_capture_explained"
        private const val KEY_LAUNCHED_PERMISSION = "launched_permission"

        fun intent(context: Context): Intent {
            return Intent(context, ScreenCapturePermissionActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
        }
    }
}
