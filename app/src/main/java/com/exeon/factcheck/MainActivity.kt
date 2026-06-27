package com.exeon.factcheck

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.exeon.factcheck.permissions.PermissionManager
import com.exeon.factcheck.service.VerificationModeService
import com.exeon.factcheck.ui.home.HomeScreen
import com.exeon.factcheck.ui.onboarding.OnboardingScreen
import com.exeon.factcheck.ui.theme.ExeonTheme

class MainActivity : ComponentActivity() {
    private lateinit var overlaySettingsLauncher: ActivityResultLauncher<Intent>
    private var shouldStartAfterOverlaySettings = false

    private val modeActiveState = mutableStateOf(false)
    private val permissionMessageState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        modeActiveState.value = VerificationModeService.isRunning

        overlaySettingsLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) {
            if (!shouldStartAfterOverlaySettings) return@registerForActivityResult

            shouldStartAfterOverlaySettings = false
            if (PermissionManager.canDrawOverlays(this)) {
                permissionMessageState.value = null
                startVerificationMode()
            } else {
                permissionMessageState.value =
                    "Overlay permission is needed to show the Exeon bubble over YouTube and X."
            }
        }

        setContent {
            ExeonTheme {
                val context = LocalContext.current
                var onboardingComplete by rememberSaveable {
                    mutableStateOf(isOnboardingComplete())
                }

                DisposableEffect(context) {
                    val receiver = object : BroadcastReceiver() {
                        override fun onReceive(context: Context?, intent: Intent?) {
                            if (intent?.action == VerificationModeService.ACTION_MODE_CHANGED) {
                                modeActiveState.value = intent.getBooleanExtra(
                                    VerificationModeService.EXTRA_IS_ACTIVE,
                                    VerificationModeService.isRunning
                                )
                            }
                        }
                    }

                    ContextCompat.registerReceiver(
                        context,
                        receiver,
                        IntentFilter(VerificationModeService.ACTION_MODE_CHANGED),
                        ContextCompat.RECEIVER_NOT_EXPORTED
                    )

                    onDispose {
                        context.unregisterReceiver(receiver)
                    }
                }

                if (onboardingComplete) {
                    HomeScreen(
                        isVerificationModeActive = modeActiveState.value,
                        permissionMessage = permissionMessageState.value,
                        onStartVerificationMode = ::startVerificationModeOrRequestOverlay,
                        onStopVerificationMode = ::stopVerificationMode,
                        onOpenOverlaySettings = ::openOverlaySettings,
                        onClearPermissionMessage = { permissionMessageState.value = null }
                    )
                } else {
                    OnboardingScreen(
                        onContinue = {
                            markOnboardingComplete()
                            onboardingComplete = true
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        modeActiveState.value = VerificationModeService.isRunning
    }

    private fun startVerificationModeOrRequestOverlay() {
        permissionMessageState.value = null
        if (PermissionManager.canDrawOverlays(this)) {
            startVerificationMode()
        } else {
            shouldStartAfterOverlaySettings = true
            overlaySettingsLauncher.launch(PermissionManager.overlaySettingsIntent(this))
        }
    }

    private fun openOverlaySettings() {
        shouldStartAfterOverlaySettings = false
        overlaySettingsLauncher.launch(PermissionManager.overlaySettingsIntent(this))
    }

    private fun startVerificationMode() {
        VerificationModeService.start(this)
    }

    private fun stopVerificationMode() {
        VerificationModeService.stop(this)
    }

    private fun isOnboardingComplete(): Boolean {
        return getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .getBoolean(KEY_ONBOARDING_COMPLETE, false)
    }

    private fun markOnboardingComplete() {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ONBOARDING_COMPLETE, true)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "exeon_prefs"
        const val KEY_ONBOARDING_COMPLETE = "onboarding_complete"
    }
}
